"""Store screenshots of this app: the only part of the generator that differs between apps.

APP is the .test application id (as in uitest.py). TIME (optional, default 2026-11-30 10:00) is the fixed date and
time of the device clock during a run, restored afterwards. Every entry of SHOTS becomes store/screenshots/<name>.png:
    name    NN-name, the number is the order in the store
    reset   keyword arguments of uitest.reset() (language, settings, your own data)
    prepare optional function(ui) run after reset and before the app starts, e.g. to write a database
    steps   functions(ui) run after the app starts, e.g. lambda ui: ui.tap("Settings")
The set of screens is fixed from the first release; a new screen is added only with a new feature.

The game screens start from a paused game written in the format of SessionStore.kt (a fixed position, so every run
shows the same digits) and settings written in the format of SettingsStore.kt.
"""
import struct
import tempfile
import zlib
from pathlib import Path

APP = 'dev.dkarski.chessclock.test'


def _utf(text):
    raw = text.encode()
    return struct.pack('>H', len(raw)) + raw


def _put(ui, name, data):
    with tempfile.TemporaryDirectory() as tmp:
        path = Path(tmp) / 'file'
        path.write_bytes(data)
        ui.adb('push', str(path), '/data/local/tmp/x')
    ui.adb('shell', 'chmod', '644', '/data/local/tmp/x')
    ui.adb('shell', f"run-as {ui.APP} sh -c 'mkdir -p {Path(name).parent}; cat /data/local/tmp/x > {name}'")
    ui.adb('shell', 'rm', '/data/local/tmp/x')


def _turn(side, top, bottom, moves):
    return struct.pack('>iq', side, 0) + b''.join(
        struct.pack('>qiib', t, 0, m, 0) for t, m in zip((top, bottom), moves))


def paused_game(ui):
    """A paused 3+2 game, 2:41 against 2:16 after 14 and 13 moves, with the move counter and undo switched on."""
    body = struct.pack('>i', 1) + _utf('Fischer') + _utf('Moves') + _utf('Off') + _utf('Paused')
    body += struct.pack('>i', 1) + struct.pack('>iiiii', 3, 2, 3, 2, 0)
    body += struct.pack('>i', 2) + _turn(0, 175000, 150000, (13, 13)) + _turn(1, 165000, 150000, (14, 13))
    body += _turn(0, 161000, 136000, (14, 13))
    _put(ui, 'no_backup/match.bin', body + struct.pack('>q', zlib.crc32(body)))
    _put(ui, 'shared_prefs/settings.xml', (
        "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n"
        '    <string name="language">en</string>\n    <string name="moveDisplay">Always</string>\n'
        '    <boolean name="undo" value="true" />\n</map>\n').encode())


def own_times(ui):
    """The library with two named controls of the player, the second one selected."""
    def entry(ident, name, minutes, seconds):
        return (_utf(ident) + _utf(name) + _utf('Moves') + bytes([1, minutes, seconds, minutes, seconds, 0]))
    body = struct.pack('>i', 2) + _utf('club') + struct.pack('>i', 2) + entry('club', 'Club night', 15, 10)
    body += entry('rapid', 'Sunday rapid', 25, 5)
    _put(ui, 'no_backup/controls.bin', body)


SHOTS = [
    dict(name='01-clock', reset=dict(language='en'), steps=[]),
    dict(name='02-paused', reset=dict(language='en'), prepare=paused_game, steps=[]),
    dict(name='03-times', reset=dict(language='en'), prepare=own_times, steps=[lambda ui: ui.tap('Time control*')]),
    dict(name='04-game-options', reset=dict(language='en'),
         steps=[lambda ui: ui.tap('Settings'), lambda ui: ui.tap('Game options')]),
    dict(name='05-sounds', reset=dict(language='en'),
         steps=[lambda ui: ui.tap('Settings'), lambda ui: ui.tap('Sounds')]),
]
