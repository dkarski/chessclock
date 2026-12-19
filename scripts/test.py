#!/usr/bin/env python3
"""Select a behavior, run a layer and save a separate report for every invocation."""
import argparse
from datetime import datetime, timezone
import hashlib
import shutil
import json
import os
from pathlib import Path
import platform
import subprocess as sp
import sys
import time
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'build/ink-results'


def git(*args):
    return sp.check_output(['git', *args], cwd=ROOT, text=True, stderr=sp.DEVNULL).strip()


def identity():
    if not shutil.which('git'):
        return {'commit': None, 'dirty': None}
    try:
        if Path(git('rev-parse', '--show-toplevel')).resolve() != ROOT:
            raise ValueError('Not a project checkout')
        commit = git('rev-parse', 'HEAD')
        dirty = bool(git('status', '--porcelain', '-uall'))
    except (sp.CalledProcessError, ValueError):
        return {'commit': None, 'dirty': None}
    result = dict(commit=commit, dirty=dirty)
    if dirty:
        # Include untracked source bytes, not just filenames. Never store their contents.
        h = hashlib.sha256(sp.check_output(['git', 'diff', '--binary', 'HEAD'], cwd=ROOT))
        for name in sp.check_output(['git','ls-files','--others','--exclude-standard','-z'],cwd=ROOT).split(b'\0'):
            if name:
                path = ROOT / os.fsdecode(name)
                h.update(name + b'\0')
                h.update(hashlib.sha256(os.readlink(path).encode() if path.is_symlink() else path.read_bytes()).digest())
        result['changes'] = h.hexdigest()
    return result


def run(*cmd):
    sp.run(cmd, check=True, cwd=ROOT)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('action', choices=['catalog','check','list','run','ci','report','manual'])
    parser.add_argument('id', nargs='?')
    parser.add_argument('--system', action='store_true', help='explicitly run the installed .test flow')
    parser.add_argument('--offline', action='store_true')
    parser.add_argument('--apk', type=Path)
    parser.add_argument('--note')
    parser.add_argument('--outcome', choices=['passed','failed'])
    args = parser.parse_args()
    if args.action == 'report':
        reports = sorted(OUT.glob('*.json'))
        if not reports:
            parser.error('No saved runs')
        print(reports[-1].read_text())
        return 0
    if args.id and args.action not in ('manual','run'):
        parser.error('Only run or manual accepts a behavior ID')
    if args.system and (args.action != 'run' or not args.id or not args.apk or not os.getenv('ANDROID_SERIAL')):
        parser.error('System runs require run ID --system --apk FILE and ANDROID_SERIAL')
    if args.action == 'manual' and not (args.id and args.note and args.note.strip() and args.outcome and args.apk):
        parser.error('Manual review requires ID, --outcome, --note and --apk')
    started = time.monotonic()
    stamp = datetime.now(timezone.utc).strftime('%Y%m%dT%H%M%S.%fZ')
    info = dict(identity(), scope=args.action, behavior=args.id, start=stamp,
                host=platform.system()+' '+platform.machine(), count=0, status='failed', artifacts={})
    try:
        run(sys.executable, '-B', 'scripts/check-ink-tools.py')
        from ink_tools import acceptance as ac
        specs = ac.discover(ROOT)
        catalog = ROOT / 'ACCEPTANCE.md'
        content = ac.render(specs)
        if args.action == 'catalog':
            catalog.write_text(content, encoding='utf8')
            info.update(identity())
        elif not catalog.exists() or catalog.read_text(encoding='utf8') != content:
            raise ValueError('Catalog out of date. Run python3 scripts/test.py catalog')
        if args.action == 'list':
            print(content)
        if args.id and args.id not in specs:
            raise ValueError('Unknown behavior: ' + args.id)
        keys = [args.id] if args.id else list(specs)
        report = ac.results(specs)
        info.update(results=report, catalog=ac.digest(catalog))
        if args.action in ('catalog','list','check'):
            info['count'] = len(specs)
        elif args.action == 'manual':
            ac.selected_checks(report, keys, 'manual')
            info.update(layer='manual', note=args.note, count=1)
            info['artifacts'][args.apk.name] = ac.digest(args.apk)
            ac.record(report, keys, 'manual', 'human review', args.outcome)
            if args.outcome == 'failed':
                raise ValueError('Human review failed')
        elif args.system:
            flows = ac.selected_checks(report, keys, 'system')
            info.update(layer='system', serial=os.environ['ANDROID_SERIAL'])
            import uitest
            if not uitest.APP.endswith('.test'):
                raise ValueError('Only a disposable .test package is allowed')
            paths = uitest.adb('shell','pm','path',uitest.APP).strip().splitlines()
            if len(paths) != 1 or not paths[0].startswith('package:'):
                raise ValueError('Expected one installed test APK')
            installed = uitest.adb('shell','sha256sum',paths[0][8:]).split()[0]
            if installed != ac.digest(args.apk):
                raise ValueError('Installed APK differs from --apk')
            info['artifacts'][args.apk.name] = installed
            for flow in flows:
                code = sp.run([sys.executable,'scripts/uitest.py',flow],cwd=ROOT).returncode
                info['count'] += 1
                ac.record(report, keys, 'system', flow, 'failed' if code else 'passed')
                if code:
                    raise ValueError('System flow failed: ' + flow)
        else:
            info['layer'] = 'jvm'
            methods = ac.selected_checks(report, keys, 'jvm')
            cmd = ['./gradlew','--console=plain','-PtestInstall']
            if args.offline:
                cmd.append('--offline')
            cmd += [':app:testDebugUnitTest','--rerun']
            if args.id:
                for method in methods:
                    cmd += ['--tests',method]
            if args.action == 'ci':
                cmd += [':app:lintDebug',':app:assembleRelease']
            info['command'] = cmd
            xml = ROOT / 'app/build/test-results/testDebugUnitTest'
            before = time.time_ns()
            code = sp.run(cmd, cwd=ROOT).returncode
            if any(p.stat().st_mtime_ns < before for p in xml.glob('TEST-*.xml')):
                raise ValueError('Stale JVM reports')
            info['count'] = sum(1 for path in xml.glob('TEST-*.xml')
                                for case in ET.parse(path).iter('testcase'))
            ac.junit(xml, report, keys)
            if code:
                raise ValueError('Gradle failed')
            if args.action == 'ci':
                apk, = (ROOT / 'app/build/outputs/apk/release').glob('*unsigned*.apk')
                info['artifacts'][apk.name] = ac.digest(apk)
        if args.action in ('run', 'ci', 'manual') and identity() != {
                k: info[k] for k in ('commit', 'dirty', 'changes') if k in info}:
            raise ValueError('Checkout changed during execution. Verify the inputs.')
        info['status'] = 'passed'
    except (OSError, ValueError, KeyError, TypeError, ImportError, SyntaxError, RuntimeError,
            sp.CalledProcessError, ET.ParseError) as error:
        info['error'] = str(error)
        print(error, file=sys.stderr)
    finally:
        info['seconds'] = round(time.monotonic()-started, 3)
        OUT.mkdir(parents=True, exist_ok=True)
        path = OUT / (stamp + '.json')
        path.write_text(json.dumps(info, indent=2)+'\n')
        summary = {k:v for k,v in info.items() if k not in ('results','command','note')}
        print(json.dumps(dict(summary, report=str(path.relative_to(ROOT)))))
    return int(info['status'] != 'passed')


if __name__ == '__main__':
    sys.exit(main())
