"""Accept wrapped or unpadded Base64. Never print the input or derived key material."""
import base64
import binascii
import os
import pathlib
import re
import subprocess
import sys

def decode(text):
    text = text.strip().lstrip("\ufeff").strip("\"'`")
    if text.startswith("data:") and ";base64," in text:
        text = text.split(";base64,", 1)[1]
    text = re.sub(r"^-----[^-]+-----", "", text, flags=re.MULTILINE)
    text = re.sub(r"\s+|\\[rn]", "", text)
    return base64.b64decode(text + "=" * (-len(text) % 4), altchars=b"-_", validate=True)

def unavailable(reason):
    print("::warning::Signing configuration: " + reason)
    return False

def restore(path):
    if not all(os.getenv(k) for k in ("KEYSTORE", "STORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")):
        return unavailable("Missing required signing secret.")
    text = os.environ.pop("KEYSTORE")
    text = re.sub(r"^(?:export\s+)?MILOU_RELEASE_KEYSTORE_BASE64\s*=\s*", "", text.strip())
    for _ in range(2):
        try:
            data = decode(text)
        except (ValueError, binascii.Error):
            return unavailable("Keystore value is not valid Base64.")
        if data.startswith(b"0"):
            path.write_bytes(data)
            valid = subprocess.run(["keytool", "-list", "-keystore", str(path),
                "-storetype", "PKCS12", "-storepass:env", "STORE_PASSWORD",
                "-alias", os.environ["KEY_ALIAS"]], stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL).returncode == 0
            if valid:
                return True
            store_ok = subprocess.run(["keytool", "-list", "-keystore", str(path),
                "-storetype", "PKCS12", "-storepass:env", "STORE_PASSWORD"],
                stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL).returncode == 0
            return unavailable("Key alias not found." if store_ok else "PKCS12 file or store password is invalid.")
        try:
            text = data.decode("ascii")
        except UnicodeDecodeError:
            return unavailable("Decoded keystore is not a PKCS12 file.")
    return unavailable("Expected a Base64-encoded PKCS12 file.")

if __name__ == "__main__":
    path = pathlib.Path(sys.argv[1])
    if not restore(path):
        path.unlink(missing_ok=True)
        sys.exit(1)
