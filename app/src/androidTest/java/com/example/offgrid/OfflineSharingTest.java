package com.example.offgrid;

import static org.junit.Assert.*;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.graphics.Bitmap;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.offgrid.mesh.protocol.MeshProtocol;
import com.example.offgrid.mesh.storage.RoomMeshStorage;

import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/** Real crypto and SQLite; transport is direct logical-node delivery, not a Bluetooth test. */
@RunWith(AndroidJUnit4.class)
public class OfflineSharingTest {
    Context context;
    String prefix;
    Peer a, b, c;
    final AtomicLong elapsed = new AtomicLong(1000);
    final List<String> preferences = new ArrayList<>();
    final Set<String> deliveredPackets = new HashSet<>();

    @Before
    public void setup() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        prefix = "share-" + UUID.randomUUID();
        a = new Peer("A");
        b = new Peer("B");
        c = new Peer("C");
        for (Peer p : new Peer[] {a, b, c})
            for (Peer other : new Peer[] {a, b, c})
                if (p != other) p.crypto.importContact(other.crypto.getContactString());
    }

    @After
    public void cleanup() {
        for (Peer p : new Peer[] {a, b, c})
            if (p != null) {
                p.db.close();
                context.deleteDatabase(p.name);
            }
        for (String key : preferences) context.deleteSharedPreferences(key);
    }

    MeshMessage text() throws Exception {
        MeshProtocol.Outgoing sent =
                a.protocol.privateMessage(
                        c.crypto.getLocalId(),
                        "Remove this private text",
                        System.currentTimeMillis());
        a.storage.save(sent.wire, sent.display, true, sent.wire, System.currentTimeMillis());
        return sent.wire;
    }

    MeshMessage queued(Peer peer, String id) throws Exception {
        return peer.store.decodePending(peer.store.dao().pendingById(id));
    }

    @Test
    public void nicknamesAreLocalCanDuplicateAndDoNotChangeIdentityOrTrust() throws Exception {
        String id = c.crypto.getLocalId(), fingerprint = a.crypto.contactFingerprint(id);
        a.crypto.setVerified(id, fingerprint, true);
        a.crypto.setNickname(id, "Chris");
        a.crypto.setNickname(b.crypto.getLocalId(), "Chris");
        assertTrue(a.crypto.nicknameInUse(id, "Chris"));
        assertTrue(a.crypto.isVerified(id));
        a.reloadIdentity();
        assertEquals("Chris", a.crypto.nickname(id));
        assertTrue(a.crypto.isVerified(id));
        assertEquals("", c.crypto.nickname(a.crypto.getLocalId()));
        assertTrue(a.crypto.contactLabel(id).contains(CryptoManager.formatId(id, 8)));
    }

    @Test
    public void authenticatedUnsendErasesBothAppCopiesAndConfirmsWithoutResurrection()
            throws Exception {
        MeshMessage wire = text();
        c.receive(a, wire);
        a.actions.unsend(wire.getMessageId(), System.currentTimeMillis());
        WithdrawalRecord marker = a.store.dao().withdrawal(wire.getMessageId());
        assertEquals("UNSEND_PENDING", a.store.dao().chat(wire.getMessageId()).status);
        MeshProtocol.Incoming response = c.receive(a, queued(a, marker.requestId));
        assertNotNull(response.relay);
        a.receive(c, response.relay);
        assertEquals("UNSENT", a.store.dao().chat(wire.getMessageId()).status);
        assertEquals(
                "Message unsent",
                c.store.decodeChat(c.store.dao().chat(wire.getMessageId())).message.getText());
        c.reopen();
        assertSame(MeshProtocol.Incoming.IGNORED, c.receive(a, wire));
        assertEquals(1, c.store.dao().history().size());
        assertFalse(
                new String(
                                c.store.cipher.decrypt(
                                        "history:" + wire.getMessageId(),
                                        c.store.dao().chat(wire.getMessageId()).content),
                                java.nio.charset.StandardCharsets.UTF_8)
                        .contains(wire.getText()));
    }

    @Test
    public void withdrawalBeforeOriginalAndRetryAreSafe() throws Exception {
        MeshMessage wire = text();
        a.actions.unsend(wire.getMessageId(), System.currentTimeMillis());
        WithdrawalRecord first = a.store.dao().withdrawal(wire.getMessageId());
        MeshMessage request = queued(a, first.requestId);
        c.receive(a, request);
        assertSame(MeshProtocol.Incoming.IGNORED, c.receive(a, wire));
        assertTrue(c.store.dao().history().isEmpty());
        a.actions.unsend(wire.getMessageId(), System.currentTimeMillis());
        WithdrawalRecord retry = a.store.dao().withdrawal(wire.getMessageId());
        assertNotEquals(first.requestId, retry.requestId);
        MeshProtocol.Incoming confirmed = c.receive(a, queued(a, retry.requestId));
        assertNotNull(confirmed.relay);
        a.receive(c, confirmed.relay);
        assertTrue(a.store.dao().withdrawal(wire.getMessageId()).confirmed);
    }

    @Test
    public void anotherAuthorCannotWithdrawOrConfirmSomeoneElsesMessage() throws Exception {
        MeshMessage wire = text();
        c.receive(a, wire);
        MeshMessage forged =
                b.crypto.control(
                        c.crypto.getLocalId(),
                        new JSONObject()
                                .put("kind", "withdraw")
                                .put("mid", wire.getMessageId())
                                .put("when", wire.getTimestamp())
                                .toString());
        assertSame(MeshProtocol.Incoming.IGNORED, c.receive(b, forged));
        assertNull(c.store.dao().withdrawal(wire.getMessageId()));
        a.actions.unsend(wire.getMessageId(), System.currentTimeMillis());
        WithdrawalRecord marker = a.store.dao().withdrawal(wire.getMessageId());
        MeshMessage fakeAck =
                b.crypto.control(
                        a.crypto.getLocalId(),
                        new JSONObject()
                                .put("kind", "withdraw_ack")
                                .put("mid", wire.getMessageId())
                                .put("request", marker.requestId)
                                .toString());
        assertSame(MeshProtocol.Incoming.IGNORED, a.receive(b, fakeAck));
        assertFalse(a.store.dao().withdrawal(wire.getMessageId()).confirmed);
    }

    byte[] photo() {
        Bitmap bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(0xff3488cc);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, output);
        bitmap.recycle();
        return output.toByteArray();
    }

    MediaRecord offer(byte[] file, String mime) throws Exception {
        a.actions.offer(c.crypto.getLocalId(), file, mime, System.currentTimeMillis());
        MediaRecord record = a.store.dao().activeMedia().get(0);
        MeshProtocol.Incoming received = c.receive(a, queued(a, record.id));
        assertNotNull(received.relay);
        a.receive(c, received.relay);
        return record;
    }

    void drain(Peer from, Peer to) throws Exception {
        // Deliver each signed packet only once per pass; persistent replay protection handles later
        // repeats.
        List<PendingRecord> rows = from.store.dao().pending();
        for (PendingRecord row : rows) {
            MeshMessage packet = from.store.decodePending(row);
            if (!deliveredPackets.add(from.label + ":" + to.label + ":" + packet.getMessageId()))
                continue;
            MeshProtocol.Incoming result = to.receive(from, packet);
            if (result.relay != null) from.receive(to, result.relay);
        }
    }

    @Test
    public void reorderedDuplicateChunksAndPartialProgressSurviveRestart() throws Exception {
        Bitmap bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888);
        int[] pixels = new int[128 * 128];
        java.util.Random random = new java.util.Random(42);
        for (int i = 0; i < pixels.length; i++) pixels[i] = 0xff000000 | random.nextInt(0x1000000);
        bitmap.setPixels(pixels, 0, 128, 0, 0, 128, 128);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 75, output);
        bitmap.recycle();
        byte[] image = output.toByteArray();
        MediaRecord record = offer(image, "image/jpeg");
        assertTrue(record.chunkCount > 4);
        for (int index : new int[] {2, 0, 2, 1}) {
            byte[] part =
                    Arrays.copyOfRange(
                            image,
                            index * MediaTransfers.CHUNK,
                            Math.min(image.length, (index + 1) * MediaTransfers.CHUNK));
            MeshMessage chunk =
                    a.crypto.control(
                            c.crypto.getLocalId(),
                            new JSONObject()
                                    .put("kind", "media_chunk")
                                    .put("mid", record.id)
                                    .put("index", index)
                                    .put(
                                            "data",
                                            Base64.getUrlEncoder()
                                                    .withoutPadding()
                                                    .encodeToString(part))
                                    .toString());
            MeshProtocol.Incoming response = c.receive(a, chunk);
            if (response.relay != null) a.receive(c, response.relay);
        }
        assertEquals(3, c.store.dao().parts(record.id).size());
        c.reopen();
        assertEquals(3, BitSet.valueOf(c.store.dao().media(record.id).received).cardinality());
        for (int n = 0; n < 80 && !a.store.dao().chat(record.id).status.equals("DELIVERED"); n++) {
            elapsed.addAndGet(5000);
            a.actions.pump(System.currentTimeMillis(), elapsed.get());
            drain(a, c);
        }
        assertEquals("DELIVERED", a.store.dao().chat(record.id).status);
        assertArrayEquals(image, c.actions.attachment(record.id));
    }

    @Test
    public void imageChunksCompleteOnlyAfterIntegrityValidationAndSurviveRestart()
            throws Exception {
        byte[] image = photo();
        MediaRecord record = offer(image, "image/jpeg");
        assertEquals("TRANSFERRING", a.store.dao().chat(record.id).status);
        c.reopen();
        for (int n = 0; n < 30 && !a.store.dao().chat(record.id).status.equals("DELIVERED"); n++) {
            elapsed.addAndGet(5000);
            a.actions.pump(System.currentTimeMillis(), elapsed.get());
            drain(a, c);
        }
        assertEquals("DELIVERED", a.store.dao().chat(record.id).status);
        assertEquals("READY", c.store.dao().chat(record.id).status);
        assertArrayEquals(image, c.actions.attachment(record.id));
        MeshMessage late =
                c.crypto.control(
                        a.crypto.getLocalId(),
                        new JSONObject()
                                .put("kind", "media_status")
                                .put("mid", record.id)
                                .put("bits", "")
                                .toString());
        a.receive(c, late);
        assertEquals("DELIVERED", a.store.dao().chat(record.id).status);
    }

    @Test
    public void corruptChunkNeverProducesDeliveredAndUnsendCancelsAttachment() throws Exception {
        byte[] image = photo();
        MediaRecord record = offer(image, "image/jpeg");
        for (int i = 0; i < record.chunkCount; i++) {
            byte[] part =
                    Arrays.copyOfRange(
                            image,
                            i * MediaTransfers.CHUNK,
                            Math.min(image.length, (i + 1) * MediaTransfers.CHUNK));
            part[0] ^= 1;
            MeshMessage chunk =
                    a.crypto.control(
                            c.crypto.getLocalId(),
                            new JSONObject()
                                    .put("kind", "media_chunk")
                                    .put("mid", record.id)
                                    .put("index", i)
                                    .put(
                                            "data",
                                            Base64.getUrlEncoder()
                                                    .withoutPadding()
                                                    .encodeToString(part))
                                    .toString());
            MeshProtocol.Incoming response = c.receive(a, chunk);
            if (response.relay != null) a.receive(c, response.relay);
        }
        assertEquals("FAILED", c.store.dao().media(record.id).state);
        assertNotEquals("DELIVERED", a.store.dao().chat(record.id).status);
        a.actions.unsend(record.id, System.currentTimeMillis());
        WithdrawalRecord marker = a.store.dao().withdrawal(record.id);
        c.receive(a, queued(a, marker.requestId));
        assertEquals(0, c.store.dao().media(record.id).file.length);
        try {
            c.actions.attachment(record.id);
            fail("Withdrawn attachment remained available");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void mediaChunkSizesLimitsAndVideoDurationAreEnforced() throws Exception {
        try {
            a.actions.offer(
                    c.crypto.getLocalId(),
                    new byte[MediaTransfers.IMAGE_MAX + 1],
                    "image/jpeg",
                    System.currentTimeMillis());
            fail("Oversized image accepted");
        } catch (IllegalArgumentException expected) {
        }
        byte[] clip = asset("tiny-video.mp4");
        AttachmentPreparer.validate(clip, "video/mp4");
        byte[] tooLong = asset("too-long-video.mp4");
        try {
            AttachmentPreparer.validate(tooLong, "video/mp4");
            fail("Long video accepted");
        } catch (IllegalArgumentException expected) {
        }
        MediaRecord record = offer(clip, "video/mp4");
        for (int n = 0; n < 40 && !a.store.dao().chat(record.id).status.equals("DELIVERED"); n++) {
            elapsed.addAndGet(5000);
            a.actions.pump(System.currentTimeMillis(), elapsed.get());
            drain(a, c);
        }
        assertEquals("DELIVERED", a.store.dao().chat(record.id).status);
        assertArrayEquals(clip, c.actions.attachment(record.id));
    }

    byte[] asset(String name) throws Exception {
        try (java.io.InputStream input =
                InstrumentationRegistry.getInstrumentation().getContext().getAssets().open(name)) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            return output.toByteArray();
        }
    }

    @Test
    public void chatCiphertextCannotBeReflectedIntoAControlCommand() throws Exception {
        String id = MeshMessage.newId(a.crypto.getLocalId());
        long now = System.currentTimeMillis();
        String body =
                new JSONObject().put("kind", "withdraw").put("mid", id).put("when", now).toString();
        MeshMessage reflected =
                a.crypto.signPacket(
                        MeshMessage.createControl(
                                id,
                                a.crypto.getLocalId(),
                                c.crypto.getLocalId(),
                                a.crypto.encrypt(id, c.crypto.getLocalId(), now, body),
                                a.crypto.getPublicKeyBase64(),
                                now));
        assertSame(MeshProtocol.Incoming.IGNORED, c.receive(a, reflected));
        assertNull(c.store.dao().withdrawal(id));
        assertTrue(c.store.dao().history().isEmpty());
    }

    byte[] largePhoto() {
        Bitmap bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888);
        int[] pixels = new int[128 * 128];
        Random random = new Random(123);
        for (int i = 0; i < pixels.length; i++) pixels[i] = 0xff000000 | random.nextInt(0x1000000);
        bitmap.setPixels(pixels, 0, 128, 0, 0, 128, 128);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output);
        bitmap.recycle();
        byte[] bytes = output.toByteArray();
        assertTrue(bytes.length > 7680 && bytes.length < MediaTransfers.IMAGE_MAX);
        return bytes;
    }

    MeshMessage range(MediaRecord row, int index, byte[] data, Peer sender) throws Exception {
        return sender.crypto.control(
                c.crypto.getLocalId(),
                new JSONObject()
                        .put("kind", "media_range")
                        .put("mid", row.id)
                        .put("index", index)
                        .put("data", Base64.getUrlEncoder().withoutPadding().encodeToString(data))
                        .toString());
    }

    @Test
    public void wifiRangesResumeAsGattBlocksAfterRestartAndStillRequireFinalReceipt()
            throws Exception {
        rangesResume(com.example.offgrid.mesh.transport.TransferProfile.WIFI, "wifi:");
    }

    @Test
    public void wifiDirectRangesPreserveEncryptedIntegrityAndAuthenticatedDelivery()
            throws Exception {
        rangesResume(com.example.offgrid.mesh.transport.TransferProfile.WIFI_DIRECT, "direct:");
    }

    private void rangesResume(
            com.example.offgrid.mesh.transport.TransferProfile profile, String prefix)
            throws Exception {
        byte[] image = largePhoto();
        MediaRecord row = offer(image, "image/jpeg");
        a.actions.transferProfiles(id -> profile);
        elapsed.addAndGet(5000);
        a.actions.pump(System.currentTimeMillis(), elapsed.get());
        MeshMessage bulk = null;
        for (PendingRecord pending : a.store.dao().pending()) {
            MeshMessage packet = a.store.decodePending(pending);
            if (packet.isControl()
                    && new JSONObject(c.crypto.decryptControl(packet))
                            .optString("kind")
                            .equals("media_range")) bulk = packet;
        }
        assertNotNull(bulk);
        assertTrue(bulk.toBytes().length > MeshMessage.MAX_SERIALIZED_BYTES);
        MeshProtocol.Incoming accepted =
                c.protocol.receive(prefix + "A", bulk.toBytes(), System.currentTimeMillis());
        assertNotNull(accepted.relay);
        a.protocol.receive(prefix + "C", accepted.relay.toBytes(), System.currentTimeMillis());
        assertEquals(12, BitSet.valueOf(c.store.dao().media(row.id).received).cardinality());
        assertNotEquals("DELIVERED", a.store.dao().chat(row.id).status);
        c.reopen();
        a.reopen(); // Production default is conservative GATT until a fresh direct-ingress hint.
        for (int i = 0; i < 80 && !a.store.dao().chat(row.id).status.equals("DELIVERED"); i++) {
            elapsed.addAndGet(5000);
            a.actions.pump(System.currentTimeMillis(), elapsed.get());
            for (PendingRecord pending : a.store.dao().pending())
                assertTrue(a.store.decodePending(pending).toBytes().length <= 2048);
            drain(a, c);
        }
        assertEquals("DELIVERED", a.store.dao().chat(row.id).status);
        assertArrayEquals(image, c.actions.attachment(row.id));
    }

    @Test
    public void noRangeCapabilityKeepsLegacyChunksAndPacingEvenOnWifiHint() throws Exception {
        MediaRecord row = offer(largePhoto(), "image/jpeg");
        MeshMessage legacy =
                c.crypto.control(
                        a.crypto.getLocalId(),
                        new JSONObject()
                                .put("kind", "media_status")
                                .put("mid", row.id)
                                .put("bits", "")
                                .toString());
        a.receive(c, legacy);
        a.actions.transferProfiles(id -> com.example.offgrid.mesh.transport.TransferProfile.WIFI);
        elapsed.addAndGet(5000);
        a.actions.pump(System.currentTimeMillis(), elapsed.get());
        elapsed.addAndGet(5000);
        a.actions.pump(System.currentTimeMillis(), elapsed.get());
        int before = a.store.dao().pending().size();
        a.actions.pump(System.currentTimeMillis(), elapsed.get() + 200);
        assertEquals(before, a.store.dao().pending().size());
        assertEquals(2500, a.actions.pumpDelay());
        for (PendingRecord pending : a.store.dao().pending()) {
            MeshMessage packet = a.store.decodePending(pending);
            assertTrue(packet.toBytes().length <= 2048);
            if (packet.isControl())
                assertNotEquals(
                        "media_range",
                        new JSONObject(c.crypto.decryptControl(packet)).optString("kind"));
        }
    }

    @Test
    public void rangesRejectWrongAuthorMisalignmentOversizeAndCiphertextTampering()
            throws Exception {
        byte[] image = largePhoto();
        MediaRecord row = offer(image, "image/jpeg");
        assertSame(
                MeshProtocol.Incoming.IGNORED,
                c.receive(b, range(row, 0, Arrays.copyOf(image, 2560), b)));
        assertSame(
                MeshProtocol.Incoming.IGNORED,
                c.receive(a, range(row, 0, Arrays.copyOf(image, 641), a)));
        assertSame(
                MeshProtocol.Incoming.IGNORED,
                c.receive(a, range(row, 0, Arrays.copyOf(image, 7681), a)));
        MeshMessage valid = range(row, 0, Arrays.copyOf(image, 7680), a);
        JSONObject tampered = valid.toJson();
        String text = tampered.getString("txt");
        tampered.put("txt", (text.charAt(0) == 'A' ? "B" : "A") + text.substring(1));
        assertSame(
                MeshProtocol.Incoming.IGNORED,
                c.protocol.receive(
                        "wifi:A",
                        tampered.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        System.currentTimeMillis()));
        assertTrue(c.store.dao().parts(row.id).isEmpty());
        char[] padding = new char[3000];
        Arrays.fill(padding, 'x');
        JSONObject ordinary =
                a.protocol.publicMessage("hello").wire.toJson().put("padding", new String(padding));
        try {
            MeshMessage.fromBytes(
                    ordinary.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            fail("Oversize ordinary packet accepted");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void rangeReplayAndEveryPartCommitAtomicallyOrRollBackTogether() throws Exception {
        byte[] image = largePhoto();
        MediaRecord row = offer(image, "image/jpeg");
        MeshMessage packet = range(row, 0, Arrays.copyOf(image, 7680), a);
        c.db.getOpenHelper()
                .getWritableDatabase()
                .execSQL(
                        "CREATE TRIGGER fail_bulk BEFORE INSERT ON media_parts BEGIN SELECT"
                                + " RAISE(ABORT,'injected bulk failure'); END");
        try {
            c.protocol.receive("wifi:A", packet.toBytes(), System.currentTimeMillis());
            fail("Injected transaction succeeded");
        } catch (android.database.sqlite.SQLiteException expected) {
        }
        assertEquals(0, c.store.dao().replayed(packet.getMessageId()));
        assertTrue(c.store.dao().parts(row.id).isEmpty());
        assertEquals(0, BitSet.valueOf(c.store.dao().media(row.id).received).cardinality());
        c.db.getOpenHelper().getWritableDatabase().execSQL("DROP TRIGGER fail_bulk");
        assertNotNull(
                c.protocol.receive("wifi:A", packet.toBytes(), System.currentTimeMillis()).wire);
        assertEquals(12, c.store.dao().parts(row.id).size());
        assertEquals(1, c.store.dao().replayed(packet.getMessageId()));
    }

    @Test
    public void pausedOfferSurvivesRestartAndResumesWithoutReplacingItsMessage() throws Exception {
        long now = System.currentTimeMillis();
        a.actions.offer(c.crypto.getLocalId(), photo(), "image/jpeg", now);
        MediaRecord row = a.store.dao().activeMedia().get(0);
        a.actions.transferCommand(row.id, PrivateActions.TransferCommand.PAUSE, now);
        assertTrue(a.store.dao().media(row.id).paused);
        assertFalse(a.actions.deliveryNeedsRelay(row.id));
        assertEquals("PAUSED", a.store.dao().chat(row.id).status);
        assertNull(a.storage.pending(row.id));
        assertFalse(a.storage.pendingIds().contains(row.id));
        assertFalse(a.actions.transferPacketIds(row.id).isEmpty());
        a.reopen();
        a.actions.pump(now + 60_000, elapsed.addAndGet(60_000));
        assertTrue(a.storage.pending().isEmpty());
        assertEquals(
                Arrays.asList(
                        PrivateActions.TransferCommand.RESUME,
                        PrivateActions.TransferCommand.CANCEL),
                a.actions.transferCommands(row.id));
        a.actions.transferCommand(row.id, PrivateActions.TransferCommand.RESUME, now + 60_000);
        assertNotNull(a.storage.pending(row.id));
        assertTrue(a.actions.deliveryNeedsRelay(row.id));
        assertEquals(1, a.store.dao().activeMedia().size());
        drain(a, c);
        for (int n = 0; n < 30 && !a.store.dao().chat(row.id).status.equals("DELIVERED"); n++) {
            a.actions.pump(System.currentTimeMillis(), elapsed.addAndGet(5000));
            drain(a, c);
        }
        assertEquals("DELIVERED", a.store.dao().chat(row.id).status);
    }

    @Test
    public void lateStatusKeepsPauseAndCancellationStopsAssociatedControlsAndChunks()
            throws Exception {
        MediaRecord row = offer(largePhoto(), "image/jpeg");
        long now = System.currentTimeMillis();
        a.actions.pump(now, elapsed.addAndGet(5000));
        assertFalse(a.actions.transferPacketIds(row.id).isEmpty());
        a.actions.transferCommand(row.id, PrivateActions.TransferCommand.PAUSE, now);
        MeshMessage status =
                c.crypto.control(
                        a.crypto.getLocalId(),
                        new JSONObject()
                                .put("kind", "media_status")
                                .put("mid", row.id)
                                .put("bits", "AQ")
                                .put("ranges", true)
                                .toString());
        a.receive(c, status);
        assertEquals("PAUSED", a.store.dao().chat(row.id).status);
        assertEquals(1, BitSet.valueOf(a.store.dao().media(row.id).received).cardinality());
        a.reopen();
        assertTrue(a.storage.pending().isEmpty());
        a.actions.transferCommand(row.id, PrivateActions.TransferCommand.RESUME, now);
        assertFalse(a.store.dao().media(row.id).paused);
        assertEquals(1, BitSet.valueOf(a.store.dao().media(row.id).received).cardinality());
        a.actions.transferCommand(row.id, PrivateActions.TransferCommand.CANCEL, now);
        assertTrue(a.actions.transferPacketIds(row.id).isEmpty());
        assertEquals("CANCELLED", a.store.dao().chat(row.id).status);
        assertArrayEquals(largePhoto(), a.actions.attachment(row.id));
        a.actions.pump(now, elapsed.addAndGet(60_000));
        assertTrue(a.storage.pending().isEmpty());
        a.actions.transferCommand(row.id, PrivateActions.TransferCommand.SEND_AGAIN, now);
        MediaRecord fresh = a.store.dao().activeMedia().get(0);
        assertNotEquals(row.id, fresh.id);
        assertEquals(0, BitSet.valueOf(fresh.received).cardinality());
        assertEquals(0, a.store.dao().chat(fresh.id).progress);
        assertEquals("CANCELLED", a.store.dao().chat(row.id).status);
        assertNull(a.store.dao().withdrawal(row.id));
        assertSame(
                MeshProtocol.Incoming.IGNORED,
                a.receive(
                        c,
                        c.crypto.control(
                                a.crypto.getLocalId(),
                                new JSONObject()
                                        .put("kind", "media_status")
                                        .put("mid", row.id)
                                        .put("bits", "")
                                        .toString())));
    }

    @Test
    public void authenticatedCompletionWhilePausedWinsAndRemovedMediaCannotBeRetried()
            throws Exception {
        byte[] image = photo();
        MediaRecord row = offer(image, "image/jpeg");
        a.actions.transferCommand(
                row.id, PrivateActions.TransferCommand.PAUSE, System.currentTimeMillis());
        MeshProtocol.Incoming result = c.receive(a, range(row, 0, image, a));
        assertNotNull(result.relay);
        a.receive(c, result.relay);
        assertEquals("DELIVERED", a.store.dao().chat(row.id).status);
        assertFalse(a.store.dao().media(row.id).paused);
        assertEquals(
                row.chunkCount, BitSet.valueOf(a.store.dao().media(row.id).received).cardinality());
        assertTrue(a.actions.transferCommands(row.id).isEmpty());
        assertFalse(a.actions.deliveryNeedsRelay(row.id));
        try {
            a.actions.transferCommand(
                    row.id, PrivateActions.TransferCommand.PAUSE, System.currentTimeMillis());
            fail("Delivered transfer was paused");
        } catch (IllegalArgumentException expected) {
        }
        a.actions.unsend(row.id, System.currentTimeMillis());
        assertTrue(a.actions.transferCommands(row.id).isEmpty());
        try {
            a.actions.transferCommand(
                    row.id, PrivateActions.TransferCommand.SEND_AGAIN, System.currentTimeMillis());
            fail("Unsent transfer resurrected");
        } catch (IllegalArgumentException expected) {
        }
    }

    @Test
    public void failedSendAgainRollsBackAndIncomingTransfersCannotBeControlled() throws Exception {
        MediaRecord row = offer(photo(), "image/jpeg");
        try {
            c.actions.transferCommand(
                    row.id, PrivateActions.TransferCommand.CANCEL, System.currentTimeMillis());
            fail("Incoming transfer controlled as outgoing");
        } catch (IllegalArgumentException expected) {
        }
        a.actions.transferCommand(
                row.id, PrivateActions.TransferCommand.CANCEL, System.currentTimeMillis());
        a.db.getOpenHelper()
                .getWritableDatabase()
                .execSQL(
                        "CREATE TRIGGER fail_retry BEFORE INSERT ON pending_messages BEGIN SELECT"
                                + " RAISE(ABORT,'injected retry failure'); END");
        try {
            a.actions.transferCommand(
                    row.id, PrivateActions.TransferCommand.SEND_AGAIN, System.currentTimeMillis());
            fail("Injected retry succeeded");
        } catch (android.database.sqlite.SQLiteException expected) {
        } finally {
            a.db.getOpenHelper().getWritableDatabase().execSQL("DROP TRIGGER fail_retry");
        }
        assertEquals(1, a.store.dao().history().size());
        assertEquals("CANCELLED", a.store.dao().chat(row.id).status);
        assertTrue(a.storage.pending().isEmpty());
    }

    @Test
    public void pauseDoesNotExtendOfferExpiryAndFailedTransferNeedsFreshMessage() throws Exception {
        long now = System.currentTimeMillis();
        a.actions.offer(c.crypto.getLocalId(), photo(), "image/jpeg", now);
        MediaRecord row = a.store.dao().activeMedia().get(0);
        a.actions.transferCommand(row.id, PrivateActions.TransferCommand.PAUSE, now);
        try {
            a.actions.transferCommand(row.id, PrivateActions.TransferCommand.RESUME, now + 600_001);
            fail("Expired offer resumed");
        } catch (IllegalArgumentException expected) {
        }
        a.actions.pump(now + 600_001, elapsed.addAndGet(600_001));
        assertEquals("FAILED", a.store.dao().chat(row.id).status);
        assertFalse(a.store.dao().media(row.id).paused);
        assertTrue(a.storage.pending().isEmpty());
        assertEquals(
                Collections.singletonList(PrivateActions.TransferCommand.SEND_AGAIN),
                a.actions.transferCommands(row.id));
        a.actions.transferCommand(
                row.id, PrivateActions.TransferCommand.SEND_AGAIN, System.currentTimeMillis());
        assertNotEquals(row.id, a.store.dao().activeMedia().get(0).id);
    }

    @Test
    public void contactLinkAndPrivacyPolicyUseSignedIdentity() throws Exception {
        assertEquals(
                c.crypto.getLocalId(),
                a.crypto.importContact(ContactLink.encode(c.crypto.getContactString())));
        assertNull(a.crypto.importContact("https://github.com/mittalsukhansh/OffGrid#contact=bad"));
        long now = System.currentTimeMillis();
        MeshMessage packet = a.protocol.privateMessage(c.crypto.getLocalId(), "blocked", now).wire;
        c.crypto.setBlocked(a.crypto.getLocalId(), true);
        assertSame(MeshProtocol.Incoming.IGNORED, c.receive(a, packet));
        c.reloadIdentity();
        assertTrue(c.crypto.isBlocked(a.crypto.getLocalId()));
        c.reopen();
        c.crypto.setBlocked(a.crypto.getLocalId(), false);
        assertNotNull(c.receive(a, packet).display);

        // D has its own identity, but was never manually added by C.
        Peer d = new Peer("D");
        try {
            d.crypto.importContact(c.crypto.getContactString());
            c.crypto.setContactsOnly(true);
            MeshMessage announce = d.protocol.announcement();
            assertNotNull(c.receive(d, announce).wire);
            assertEquals(0, c.crypto.replayPriority(d.crypto.getLocalId()));
            MeshMessage unknown =
                    d.protocol.privateMessage(c.crypto.getLocalId(), "unknown", now).wire;
            assertSame(MeshProtocol.Incoming.IGNORED, c.receive(d, unknown));
            assertSame(
                    MeshProtocol.Incoming.IGNORED,
                    c.receive(d, d.protocol.publicMessage("unknown public").wire));
            MeshMessage query =
                    d.crypto.control(
                            c.crypto.getLocalId(),
                            new JSONObject()
                                    .put("kind", "media_query")
                                    .put("mid", MeshMessage.newId(d.crypto.getLocalId()))
                                    .toString());
            assertSame(MeshProtocol.Incoming.IGNORED, c.receive(d, query));
            c.crypto.importContact(d.crypto.getContactString());
            assertNotNull(c.receive(d, unknown).display);
        } finally {
            d.db.close();
            context.deleteDatabase(d.name);
        }
    }

    @Test
    public void chatArchiveRestoresWithDifferentStorageKeyAndKeepsQueuesEmpty() throws Exception {
        byte[] image = photo();
        MediaRecord original = offer(image, "image/jpeg");
        MeshMessage removed = text();
        a.actions.unsend(removed.getMessageId(), System.currentTimeMillis());
        char[] passphrase = "an offline test passphrase".toCharArray();
        byte[] archive = ChatBackup.exportArchive(a.store, a.crypto.getLocalId(), passphrase);
        MessageDatabase db = Room.inMemoryDatabaseBuilder(context, MessageDatabase.class).build();
        try {
            javax.crypto.KeyGenerator keys = javax.crypto.KeyGenerator.getInstance("AES");
            keys.init(256);
            MessageStore restored = new MessageStore(db, new StorageCipher(keys.generateKey()));
            assertThrows(
                    Exception.class,
                    () ->
                            ChatBackup.restoreArchive(
                                    restored, c.crypto.getLocalId(), archive, passphrase));
            byte[] tampered = archive.clone();
            tampered[tampered.length - 1] ^= 1;
            assertThrows(
                    Exception.class,
                    () ->
                            ChatBackup.restoreArchive(
                                    restored, a.crypto.getLocalId(), tampered, passphrase));
            assertTrue(restored.dao().history().isEmpty());
            ChatBackup.restoreArchive(restored, a.crypto.getLocalId(), archive, passphrase);
            assertEquals("FAILED", restored.dao().chat(original.id).status);
            assertEquals("UNSEND_EXPIRED", restored.dao().chat(removed.getMessageId()).status);
            assertNotNull(restored.dao().withdrawal(removed.getMessageId()));
            assertEquals(
                    "Unsend requested",
                    restored.decodeChat(restored.dao().chat(removed.getMessageId()))
                            .message
                            .getText());
            assertArrayEquals(
                    image, new PrivateActions(context, restored, a.crypto).attachment(original.id));
            assertFalse(restored.hasAnyPending());
            assertThrows(
                    Exception.class,
                    () ->
                            ChatBackup.restoreArchive(
                                    restored, a.crypto.getLocalId(), archive, passphrase));
            assertEquals(2, restored.dao().history().size());
        } finally {
            db.close();
            Arrays.fill(passphrase, '\0');
        }
    }

    private final class Peer {
        final String name, label;
        CryptoManager crypto;
        MessageDatabase db;
        MessageStore store;
        RoomMeshStorage storage;
        PrivateActions actions;
        MeshProtocol protocol;

        Peer(String label) throws Exception {
            this.label = label;
            name = prefix + label;
            reloadIdentity();
            reopen();
        }

        void reloadIdentity() {
            crypto =
                    new CryptoManager(
                            new ContextWrapper(context) {
                                @Override
                                public SharedPreferences getSharedPreferences(
                                        String key, int mode) {
                                    String scoped = name + key;
                                    preferences.add(scoped);
                                    return context.getSharedPreferences(scoped, mode);
                                }
                            });
        }

        void reopen() throws Exception {
            if (db != null) db.close();
            db = Room.databaseBuilder(context, MessageDatabase.class, name).build();
            store = new MessageStore(db, new StorageCipher());
            storage = new RoomMeshStorage(store, crypto.getLocalId());
            actions = new PrivateActions(context, store, crypto);
            protocol = new MeshProtocol(crypto, storage, new FloodGuard(elapsed::get));
            protocol.extensions(actions);
        }

        MeshProtocol.Incoming receive(Peer peer, MeshMessage packet) throws Exception {
            return protocol.receive(peer.label, packet.toBytes(), System.currentTimeMillis());
        }
    }
}
