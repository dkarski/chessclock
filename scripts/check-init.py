#!/usr/bin/env python3
"""Smoke-test the template initializer on disposable copies. No device or Gradle needed."""
from pathlib import Path
import json
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent.parent
IGNORE = shutil.ignore_patterns('.git', '.gradle', '.kotlin', 'build', 'dist', 'local.properties', '__pycache__')

def run(root, *args):
    return subprocess.run(args, cwd=root, text=True, capture_output=True)

def main():
    subprocess.run(['python3', 'scripts/check-ink-tools.py'], cwd=ROOT, check=True)
    if not (ROOT / 'app/src/main/java/dev/kompakt/template').is_dir():
        print('Initialized app: template initialization checks skipped.')
        return
    with tempfile.TemporaryDirectory(prefix='kompakt-init-') as folder:
        for index, name in enumerate(['Calm Notes', 'Notes & <Ideas>', 'My "Notes" and Jo\'s']):
            root = Path(folder) / str(index)
            shutil.copytree(ROOT, root, ignore=IGNORE)
            result = run(root, 'bash', 'scripts/init-app.sh', name, 'dev.example.calmnotes', 'calm-notes')
            assert result.returncode == 0, result.stdout + result.stderr
            check = run(root, 'python3', '-B', 'scripts/test.py', 'check')
            assert check.returncode == 0, check.stdout + check.stderr
            lock = 'scripts/ink_tools.lock.json'
            for path in [lock, *json.loads((ROOT / lock).read_text())['files']]:
                assert (root / path).read_bytes() == (ROOT / path).read_bytes(), path
            catalog = 'gradle/libs.versions.toml'
            assert (root / catalog).read_bytes() == (ROOT / catalog).read_bytes()
            assert 'implementation(libs.ink.ui)' in (root / 'app/build.gradle.kts').read_text()
            for screen in ('About', 'Language', 'Settings'):
                file = root / f'app/src/main/java/dev/example/calmnotes/ui/{screen}Screen.kt'
                assert 'import dev.dkarski.ink.ui.DottedDivider' in file.read_text(), file
            plan = run(root, 'python3', '-B', 'scripts/store_shots.py', '--plan')
            assert plan.returncode == 0, plan.stderr
            assert [line.split()[0] for line in plan.stdout.splitlines()] == [
                'dev.example.calmnotes.test', '01-home', '02-settings']
            for source in ('main', 'debug', 'test'):
                assert (root / f'app/src/{source}/java/dev/example/calmnotes').is_dir(), source
                assert not (root / f'app/src/{source}/java/dev/kompakt/template').exists()
            xml = ET.parse(root / 'app/src/main/res/values/strings.xml')
            app_name = xml.find("string[@name='app_name']").text
            assert app_name.replace('\\"', '"').replace("\\'", "'") == name, app_name
            check = run(root, 'python3', 'scripts/i18n_check.py', '--quiet')
            assert check.returncode == 0, check.stdout + check.stderr
            assert run(root, 'bash', 'scripts/init-app.sh', name, 'dev.example.again').returncode != 0
            assert 'APP_SLUG="calm-notes"' in (root / 'scripts/env.sh').read_text()
            for doc in ('README.md', 'AGENTS.md'):
                assert 'template:start' not in (root / doc).read_text(), doc
            for source in (root / 'app/src').rglob('*.kt'):
                assert 'dev.dkarski.chessclock' not in source.read_text(), source
            # Scripts and workflows (UI tests, APK verification, artifact names) follow the new identity.
            for tool in [*(root / 'scripts').glob('*.py'), *(root / '.github').rglob('*.yml')]:
                text = tool.read_text()
                assert 'dev.dkarski.chessclock' not in text and 'chessclock-test' not in text, tool
            assert 'APP = "dev.example.calmnotes.test"' in (root / 'scripts/uitest.py').read_text()
            # Releases: changelog package, APK names and package checked by the signing job; the template-only guard stays.
            assert '"package-name": "calm-notes"' in (root / 'release-please-config.json').read_text()
            release = (root / '.github/workflows/release.yml').read_text()
            assert 'calm-notes-$VERSION.apk' in release and "name='dev.example.calmnotes'" in release, 'release.yml'
            assert "'/kompakt-app-template'" in release and 'chessclock-$' not in release, 'release.yml'
            assert '--clobber' not in release and '--draft=false' not in release
            assert 'calm-notes-$VERSION-release-unsigned.apk' in release
            assert 'sha256sum -c -' in release and 'inputs.commit' in release
            assert 'archivesName = "calm-notes-' in (root / 'app/build.gradle.kts').read_text()
            assert f'{name} version' in (root / '.github/ISSUE_TEMPLATE/bug_report.md').read_text()
        bad = Path(folder) / 'bad'
        shutil.copytree(ROOT, bad, ignore=IGNORE)
        assert run(bad, 'bash', 'scripts/init-app.sh', 'Notes', 'Bad package').returncode != 0
        assert run(bad, 'bash', 'scripts/init-app.sh', ' ', 'dev.example.notes').returncode != 0
        assert run(bad, 'bash', 'scripts/init-app.sh', 'Notes', 'dev.dkarski.chessclock').returncode != 0
        assert run(bad, 'bash', 'scripts/init-app.sh', 'Notes', 'dev.example.notes', '../bad').returncode != 0
    print('Initialization checks passed (Ink UI, Ink Tools, screenshot plan, 3 names, main/debug/test packages, scripts, workflows and release names, i18n, repeat run, invalid identity).')

if __name__ == '__main__':
    main()
