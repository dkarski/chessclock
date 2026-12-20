#!/usr/bin/env python3
"""Short UI checks on the device, only in the separate .test app (build assembleDebug -PtestInstall, then install on one serial; docs/DEVICE.md).

    python3 scripts/uitest.py smoke        # Home > Settings > Language/About pages/licence document and back

    python3 scripts/uitest.py search       # Cancel, clear and finish a language search

    UPGRADE_BASE=<commit> python3 scripts/uitest.py upgrade   # update over an earlier build keeps data

As a library for your own checks:

    import sys; sys.path.insert(0, "scripts"); from uitest import *
    wake(); reset(language="pl"); start(); tap("Ustawienia"); ok(find("Wibracje"), "settings"); shot("settings")

Elements are found by text or content description; "Open source*" = starts with. Screenshots go to screenshots/uitest/.
Add a reset of your app's own data (database, files) next to reset(). Remove the app at the end: adb uninstall <APP>
"""
import os
import re
import subprocess
import sys
import tempfile
import time
from pathlib import Path
from kompakt_device import Device

_device = Device()

ROOT = Path(__file__).resolve().parent.parent
APP = "dev.dkarski.chessclock.test"  # never .debug: that one may hold the developer's own data
ACTIVITY = "dev.dkarski.chessclock.MainActivity"
SHOTS = ROOT / "screenshots/uitest"


def adb(*args, raw=False):
    out = _device.run(*args, raw=True)
    return out if raw else out.decode(errors="replace")


def wake():
    _device.ready()


def start():
    adb("shell", "am", "start", "-W", "-n", f"{APP}/{ACTIVITY}"); time.sleep(2)


def kill():
    adb("shell", "am", "force-stop", APP)


def nodes():
    _device.ready(package=APP)
    xml = ""
    for _ in range(4):
        adb("shell", "rm", "-f", "/sdcard/u.xml"); adb("shell", "uiautomator", "dump", "/sdcard/u.xml")
        xml = adb("shell", "cat", "/sdcard/u.xml")
        if "Swipe Up" in xml:
            wake()
        elif "<node" in xml:
            break
    result = []
    for node in re.findall(r"<node [^>]*>", xml):
        get = lambda key: (re.search(rf' {key}="([^"]*)"', node) or ["", ""])[1]
        result.append(dict(t=get("text"), d=get("content-desc"), c=get("checked"), e=get("enabled"), cls=get("class"), pkg=get("package"),
                           b=list(map(int, re.findall(r"\d+", get("bounds"))))))
    return result


def find(text):
    prefix = text[:-1] if text.endswith("*") else None
    for n in nodes():
        if text in (n["t"], n["d"]) or prefix and (n["t"].startswith(prefix) or n["d"].startswith(prefix)):
            return n


def _center(text):
    n = find(text)
    assert n, ("not found", text, [x["t"] or x["d"] for x in nodes() if x["t"] or x["d"]])
    x1, y1, x2, y2 = n["b"]
    return str((x1 + x2) // 2), str((y1 + y2) // 2)


def tap(text):
    adb("shell", "input", "tap", *_center(text)); time.sleep(0.9)


def hold(text):
    x, y = _center(text)
    adb("shell", "input", "swipe", x, y, x, y, "900"); time.sleep(1)


def scroll_to(text, swipes=6):
    """Swipe the list up until [text] is on the screen (MMD lists jump a page per swipe)."""
    for _ in range(swipes):
        if find(text):
            return True
        adb("shell", "input", "swipe", "240", "650", "240", "250", "300"); time.sleep(1.2)
    return bool(find(text))


def back():
    adb("shell", "input", "keyevent", "4"); time.sleep(0.9)


def typ(text):
    adb("shell", "input", "text", text.replace(" ", "%s")); time.sleep(0.9)


def title():
    return [n["t"] for n in nodes() if n["t"] and n["b"][1] < 150 and n["pkg"] == APP]


def keyboard():
    return "mInputShown=true" in adb("shell", "dumpsys", "input_method")


RESULTS = []


def ok(condition, message):
    RESULTS.append(bool(condition))
    print("PASS" if condition else "FAIL", message)


def shot(name):
    path = Path(name) if "/" in name else SHOTS / name
    path.parent.mkdir(parents=True, exist_ok=True)
    _device.ready(package=APP, screenshot=path.with_suffix(".png"))


def sheet(out, *names, columns=5):
    from PIL import Image
    image = Image.new("L", (columns * 330, -(-len(names) // columns) * 550), 128)
    for i, name in enumerate(names):
        image.paste(Image.open(SHOTS / (name + ".png")).convert("L").resize((324, 540)), (i % columns * 330, i // columns * 550))
    image.save(out)


def _put(local, remote):
    adb("push", str(local), "/data/local/tmp/x"); adb("shell", "chmod", "644", "/data/local/tmp/x")
    adb("shell", f"run-as {APP} sh -c 'mkdir -p shared_prefs; cat /data/local/tmp/x > {remote}'")
    adb("shell", "rm", "/data/local/tmp/x")


def reset(language=None, vibration=None):
    """Clears the .test app and writes its settings (data/SettingsStore.kt): language tag, vibration."""
    adb("shell", "pm", "clear", APP)
    entries = []
    if language is not None:
        entries.append(f'    <string name="language">{language}</string>')
    if vibration is not None:
        entries.append(f'    <boolean name="vibration" value="{str(vibration).lower()}" />')
    if entries:
        with tempfile.TemporaryDirectory() as tmp:
            prefs = Path(tmp) / "settings.xml"
            prefs.write_text("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n" + "\n".join(entries) + "\n</map>\n")
            _put(prefs, "shared_prefs/settings.xml")


# behavior: navigation.settings
def smoke():
    """The shared shell in English: every screen opens, and the arrow and system Back return to the right place."""
    if "package:" not in adb("shell", "pm", "path", APP):
        sys.exit(f"{APP} is not installed: ./gradlew :app:installDebug -PtestInstall")
    wake(); reset(language="en"); start()
    ok(find("Settings"), "home shows the Settings action"); shot("home")
    tap("Settings"); ok(find("Vibration"), "settings"); shot("settings")
    tap("Language"); ok(find("System default"), "language"); shot("language")
    back(); ok(find("Vibration"), "system Back from language returns to settings")
    tap("About"); ok(find("Privacy"), "about"); shot("about")
    for page, name in (("Privacy", "privacy"), ("Terms of use", "terms"), ("Open source licenses", "licenses")):
        tap(page); ok(page in title(), f"{name} page"); shot(name)
        if name != "licenses":
            back(); ok(find("Privacy"), f"system Back from {name} returns to about")
    ok(scroll_to("License text: Runtime libraries"), "licenses list the runtime libraries")
    tap("License text: Runtime libraries"); ok("Runtime libraries" in title(), "licence document"); shot("license-document")
    back(); ok("Open source licenses" in title(), "system Back closes the document")
    tap("Back"); ok(find("Privacy"), "the arrow returns from licenses to about")
    back(); back(); ok(find("Settings") and not find("Vibration"), "back to home")
    kill()
    print(f"{sum(RESULTS)}/{len(RESULTS)} passed; screenshots in {SHOTS.relative_to(ROOT)}")
    sys.exit(0 if all(RESULTS) else 1)


# behavior: language.search
def search():
    """Cancel a filter without leaving Language. A completed choice starts a fresh list."""
    wake(); reset(language="en"); start()
    tap("Settings"); tap("Language"); tap("Search"); typ("zzzz")
    ok(find("No languages found"), "empty search result")
    tap("Clear search")
    ok(find("System default"), "clearing restores all languages")
    if keyboard():
        back()
    back()
    ok(find("Search"), "Back leaves search on the language list")
    tap("Search"); typ("engl"); shot("search")
    row = find("English")
    ok(row and row["cls"] == "android.widget.RadioButton" and row["c"] == "true",
       "the result exposes the selected language as a radio button")
    tap("English")
    ok(find("Vibration"), "selection returns to settings")
    tap("Language")
    ok(find("Search") and find("System default"), "reopening starts with the full list")
    kill()
    sys.exit(0 if all(RESULTS) else 1)


# behavior: session.upgrade
def upgrade():
    """Update of a compatible earlier build over the .test app (UPGRADE_BASE = commit or tag). Reinstalls .test."""
    base = os.environ.get("UPGRADE_BASE")
    if not base:
        sys.exit("Set UPGRADE_BASE to a reachable commit or tag of the earlier build")
    sys.exit(subprocess.run([sys.executable, str(ROOT / "scripts/upgrade_test.py"), base]).returncode)


if __name__ == "__main__":
    flows = {"smoke": smoke, "search": search, "upgrade": upgrade}
    if len(sys.argv) != 2 or sys.argv[1] not in flows:
        sys.exit(__doc__)
    flows[sys.argv[1]]()
