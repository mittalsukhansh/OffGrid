#!/usr/bin/env python3
"""Isolated TLS 1.3 prototype with QR-equivalent certificate pins and ephemeral X25519."""
import pathlib
import shutil
import socket
import ssl
import subprocess
import tempfile
import threading


def identity(openssl, folder, name):
    cert = folder / (name + ".pem")
    key = folder / (name + ".key")
    subprocess.run(
        [openssl, "req", "-x509", "-newkey", "ec", "-pkeyopt", "ec_paramgen_curve:P-256",
         "-nodes", "-days", "1", "-subj", "/CN=" + name, "-keyout", key, "-out", cert],
        check=True, capture_output=True,
    )
    return cert, key


def context(role, own, pinned):
    ctx = ssl.SSLContext(role)
    ctx.minimum_version = ssl.TLSVersion.TLSv1_3
    ctx.maximum_version = ssl.TLSVersion.TLSv1_3
    ctx.check_hostname = False  # Authentication uses the out-of-band peer certificate.
    ctx.verify_mode = ssl.CERT_REQUIRED
    ctx.load_cert_chain(*own)
    ctx.load_verify_locations(cafile=str(pinned[0]))
    ctx.set_ecdh_curve("X25519")
    if role == ssl.PROTOCOL_TLS_SERVER:
        ctx.num_tickets = 0
    return ctx


def exchange(alice, bob, alice_pin, bob_pin):
    server = context(ssl.PROTOCOL_TLS_SERVER, bob, bob_pin)
    client = context(ssl.PROTOCOL_TLS_CLIENT, alice, alice_pin)
    left, right = socket.socketpair()
    left.settimeout(5)
    right.settimeout(5)
    errors = []

    def receive():
        try:
            with server.wrap_socket(right, server_side=True) as connected:
                assert connected.version() == "TLSv1.3" and not connected.session_reused
                assert connected.recv(1) == b"A"
                connected.sendall(b"B")
        except Exception as error:
            errors.append(error)
        finally:
            right.close()

    worker = threading.Thread(target=receive)
    worker.start()
    try:
        with client.wrap_socket(left, server_hostname=None) as connected:
            connected.sendall(b"A")
            assert connected.recv(1) == b"B"
    except (ssl.SSLError, OSError) as error:
        errors.append(error)
    finally:
        left.close()
        worker.join(6)
    assert not worker.is_alive()
    return errors


def main():
    openssl = shutil.which("openssl")
    if not openssl:
        raise SystemExit("OpenSSL is required")
    with tempfile.TemporaryDirectory(prefix="offgrid-session-") as temp:
        folder = pathlib.Path(temp)
        alice, bob, stranger = (identity(openssl, folder, name) for name in ("alice", "bob", "stranger"))
        assert not exchange(alice, bob, bob, alice)
        for client_pin, server_pin in ((stranger, alice), (bob, stranger)):
            errors = exchange(alice, bob, client_pin, server_pin)
            assert any(isinstance(error, ssl.SSLCertVerificationError) for error in errors), errors
    print("TLS 1.3 mutual authentication, two-way encrypted traffic and wrong-peer rejection passed.")


if __name__ == "__main__":
    main()
