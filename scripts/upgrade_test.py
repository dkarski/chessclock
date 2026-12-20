#!/usr/bin/env python3
"""Update without data loss, on the separate .test app (the .debug app is never touched).

    python3 scripts/upgrade_test.py <base-ref>     (a reachable commit or tag of this repository)

Builds the base version in a temporary git worktree, installs it as .test, writes settings into it, then installs the
current tree over it (adb install -r) and checks that the app starts and the settings are still there. Prints PASS or
FAIL. Extend SETTINGS and add your app's own data (database, files) where marked, with a check after the update.
"""
import shutil, struct, subprocess, sys, tempfile, time, zlib
import xml.etree.ElementTree as ET
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from uitest import APP, adb, _put, kill, start, wake

ROOT = Path(__file__).resolve().parent.parent
if len(sys.argv) != 2:
    raise SystemExit("Usage: python3 scripts/upgrade_test.py <base-ref>; only synthetic .test data is used")
BASE = sys.argv[1]
APK_DIR = "app/build/outputs/apk/debug"  # chessclock-<version>-debug.apk; older commits build app-debug.apk
# data/SettingsStore.kt keys with values that differ from the defaults.
SETTINGS = ("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n"
            '    <string name="language">pl</string>\n    <boolean name="vibration" value="false" />\n'
            '    <boolean name="sound" value="false" />\n    <string name="highlight">Frame</string>\n'
            '    <string name="mode">Bronstein</string>\n    <string name="warning">Thirty</string>\n</map>\n')


def utf(text):
    raw = text.encode()
    return struct.pack(">H", len(raw)) + raw


def library_bytes():
    """controls.bin v2: one own entry (selected) with a name, in the format of data/LibraryStore.kt."""
    body = struct.pack(">i", 2) + utf("own-1") + struct.pack(">i", 1) + utf("own-1") + utf("Łódź 7+3") + utf("Moves")
    return body + bytes([1, 7, 3, 7, 3, 0])


def match_bytes():
    """match.bin: a paused 5+3 game with one retained turn, in the format of SessionStore.kt (checksum last)."""
    turn = lambda times, moves: struct.pack(">iq", 0, 3000) + b"".join(
        struct.pack(">qiib", t, 0, m, 0) for t, m in zip(times, moves))
    body = struct.pack(">i", 1) + utf("Bronstein") + utf("Moves") + utf("Thirty") + utf("Paused")
    body += struct.pack(">i", 1) + struct.pack(">iiiii", 5, 0, 5, 0, 0)
    body += struct.pack(">i", 1) + turn([300000, 300000], [0, 0]) + turn([271000, 296000], [3, 2])
    return body + struct.pack(">q", zlib.crc32(body))


def run(*cmd, cwd=ROOT):
    subprocess.run(cmd, cwd=cwd, check=True, capture_output=True)


def build(tree: Path) -> Path:
    run("./gradlew", "-q", ":app:assembleDebug", "-PtestInstall", cwd=tree)
    out = Path(tempfile.mkdtemp()) / "app.apk"
    shutil.copy(next((tree / APK_DIR).glob("*.apk")), out)
    return out


def package(apk: Path) -> str:
    badging = subprocess.check_output(["aapt2", "dump", "badging", str(apk)], text=True)
    return badging.split("package: name='", 1)[1].split("'", 1)[0]


def pull(name: str) -> Path:
    out = Path(tempfile.mkdtemp()) / name.split("/")[-1]
    out.write_bytes(adb("exec-out", "run-as", APP, "cat", name, raw=True))
    return out


def preference_values(xml):
    return {node.attrib["name"]: (node.tag, node.get("value", node.text)) for node in ET.fromstring(xml)}


def fail(message):
    print("FAIL:", message)
    adb("uninstall", APP)
    sys.exit(1)


work = Path(tempfile.mkdtemp())
base_tree = work / "base"
run("git", "worktree", "add", "--detach", str(base_tree), BASE)
# A base older than -PtestInstall would build the .debug app: build it as .test in this disposable worktree instead.
gradle = base_tree / "app/build.gradle.kts"
if "testInstall" not in gradle.read_text():
    gradle.write_text(gradle.read_text().replace('applicationIdSuffix = ".debug"', 'applicationIdSuffix = ".test"'))
try:
    # SDK/JDK come from the environment; never copy signing credentials into a test worktree.
    base_apk, new_apk = build(base_tree), build(ROOT)
finally:
    run("git", "worktree", "remove", "--force", str(base_tree))

# Never install anything but the .test app: the .debug app may hold the developer's own data.
for apk in (base_apk, new_apk):
    if package(apk) != APP:
        print(f"FAIL: {apk.name} is {package(apk)}, not {APP}; nothing was installed")
        sys.exit(1)
adb("uninstall", APP)
if "Success" not in adb("install", str(base_apk)): fail("the base version did not install")
wake(); start(); kill()  # creates the data folders of the base version
prefs_file = work / "settings.xml"; prefs_file.write_text(SETTINGS)
_put(prefs_file, "shared_prefs/settings.xml")
# The app's own files live in no_backup/ and are compared byte for byte after the update.
OWN = {"no_backup/controls.bin": library_bytes(), "no_backup/match.bin": match_bytes()}
for name, data in OWN.items():
    (work / "own.bin").write_bytes(data); _put(work / "own.bin", name)
start(); kill()

if "Success" not in adb("install", "-r", str(new_apk)): fail("the update did not install over the base version")
wake(); start(); time.sleep(2)
if not adb("shell", "pidof", APP).strip(): fail("the updated app is not running")
kill()
# SharedPreferences may reorder XML and add keys on launch.
expected, actual = preference_values(SETTINGS), preference_values(pull("shared_prefs/settings.xml").read_text())
if any(actual.get(key) != value for key, value in expected.items()): fail(f"stored settings changed in the update: {actual}")
for name, data in OWN.items():
    if pull(name).read_bytes() != data: fail(f"{name} changed in the update")
adb("uninstall", APP)
print(f"PASS: {BASE} -> current tree; settings, library and paused game kept")
