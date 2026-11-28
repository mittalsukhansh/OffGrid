import importlib.util
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location(
    "field_session", Path(__file__).with_name("physical-test-session.py")
)
field_session = importlib.util.module_from_spec(spec)
spec.loader.exec_module(field_session)


class FieldSetupTest(unittest.TestCase):
    def phone(self, app, qemu="0", api="34"):
        properties = {"ro.kernel.qemu": qemu, "ro.boot.qemu": "",
                      "ro.build.version.sdk": api, "ro.build.version.release": "14",
                      "ro.product.model": "Test model", "ro.product.manufacturer": "Test maker"}

        def command(serial, *args):
            self.assertEqual(serial, "private-adb-serial")
            if args[:2] == ("shell", "getprop"):
                return properties[args[2]]
            if args == ("shell", "pm", "path", field_session.PACKAGE):
                return "package:/data/app/offgrid/base.apk"
            self.assertEqual(args[:2], ("pull", "/data/app/offgrid/base.apk"))
            Path(args[2]).write_bytes(app)
            return ""
        return command

    def test_phone_requires_same_installed_apk_and_does_not_return_serial(self):
        with tempfile.TemporaryDirectory() as temp:
            artifact = Path(temp) / "published.apk"
            artifact.write_bytes(b"expected apk")
            expected = field_session.digest(artifact)
            with patch.object(field_session, "adb", side_effect=self.phone(b"expected apk")):
                result = field_session.inspect_phone("A", "private-adb-serial", expected)
                self.assertTrue(result["installedApkMatches"])
                self.assertNotIn("private-adb-serial", str(result))
            with patch.object(field_session, "adb", side_effect=self.phone(b"older apk")):
                with self.assertRaisesRegex(ValueError, "different APK"):
                    field_session.inspect_phone("B", "private-adb-serial", expected)

    def test_emulator_and_unsupported_phone_cannot_count_as_setup(self):
        for kwargs, message in [({"qemu": "1"}, "emulator"), ({"api": "25"}, "API 26")]:
            with self.subTest(kwargs=kwargs):
                with patch.object(field_session, "adb", side_effect=self.phone(b"", **kwargs)):
                    with self.assertRaisesRegex(ValueError, message):
                        field_session.inspect_phone("A", "private-adb-serial", "")
