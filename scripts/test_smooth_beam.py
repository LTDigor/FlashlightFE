#!/usr/bin/env python3
"""One offline client run for the smooth beam without a shader pack. Reads the play instance only."""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import sys

import numpy as np
from PIL import Image

from test_shader_beam import PACK, ROOT, measure_spot

RUN = ROOT / 'run-smooth-smoke'
MODS = ('iris-neoforge-*.jar', 'sodium-neoforge-*.jar', 'veil-neoforge-*.jar', 'lambdynamiclights-*.jar')
SUBJECTS = ('zombie', 'item', 'water', 'glass', 'chest', 'toolbox')


def prepare(source):
    if source.resolve() == RUN.resolve():
        raise ValueError('Source must be the read-only play instance')
    for name in ('mods', 'config', 'shaderpacks'):
        (RUN / name).mkdir(parents=True, exist_ok=True)
    inputs = []
    for pattern in MODS:
        candidates = list((source / 'mods').glob(pattern))
        if len(candidates) != 1:
            raise ValueError(f'Expected one cached {pattern}, found {len(candidates)}')
        for old in (RUN / 'mods').glob(pattern):
            old.unlink()
        shutil.copy2(candidates[0], RUN / 'mods' / candidates[0].name)
        inputs.append(candidates[0])
    for name in (PACK, PACK + '.txt'):
        if (source / 'shaderpacks' / name).exists():
            shutil.copy2(source / 'shaderpacks' / name, RUN / 'shaderpacks' / name)
            inputs.append(source / 'shaderpacks' / name)
    for name in ('iris.properties', 'lambdynlights.toml'):
        shutil.copy2(source / 'config' / name, RUN / 'config' / name)
        inputs.append(source / 'config' / name)
    iris = RUN / 'config' / 'iris.properties'
    lines = [x for x in iris.read_text().splitlines() if not x.startswith(('enableShaders=', 'shaderPack='))]
    iris.write_text('\n'.join(lines + ['enableShaders=false', f'shaderPack={PACK}']) + '\n')
    (RUN / 'inputs.json').write_text(json.dumps(
        {str(p): hashlib.sha256(p.read_bytes()).hexdigest() for p in inputs}, indent=2))
    muted = [f'soundCategory_{x}:0' for x in (
        'master', 'music', 'record', 'weather', 'block', 'hostile', 'neutral', 'player', 'ambient', 'voice')]
    (RUN / 'options.txt').write_text('\n'.join([
        'onboardAccessibility:false', 'pauseOnLostFocus:false', 'renderDistance:6', 'simulationDistance:5',
        'maxFps:260', 'enableVsync:false', 'overrideWidth:960', 'overrideHeight:640', 'gamma:0.5', 'fov:0.0',
        'ao:true', 'showAutosaveIndicator:false'] + muted) + '\n')
    for world in (RUN / 'saves').glob('Smooth-beam-*'):
        shutil.rmtree(world)


def frame(output, name):
    return np.asarray(Image.open(output / 'screenshots' / f'{name}.png').convert('RGB'), dtype=float) / 255


def patch_light(image, half=12):
    h, w, _ = image.shape
    return float(image[h // 2 - half:h // 2 + half, w // 2 - half:w // 2 + half].mean())


def floor_light(image):
    """Lower middle of the view: the tunnel floor under the beam."""
    h, w, _ = image.shape
    return float(image[int(h * .55):int(h * .75), int(w * .4):int(w * .6)].mean())


def analyze(output):
    failures, report = [], {}
    for angle, distance in ((35, 1), (35, 2), (35, 4), (35, 8), (15, 4)):
        name = f'circle-{angle}-{distance}'
        try:
            metrics = measure_spot(*(frame(output, f'{name}-{p}') for p in ('off', 'on', 'reference')))
            report[name] = metrics
            if metrics['max_radial_error_px'] > 2:
                failures.append(f'{name}: contour error > 2 px')
            if metrics['center_error_px'] > 2:
                failures.append(f'{name}: centre error > 2 px')
        except (ValueError, FileNotFoundError) as error:
            failures.append(f'{name}: {error}')
    for name in SUBJECTS:
        try:
            off, on = (patch_light(frame(output, f'{name}-{p}')) for p in ('off', 'on'))
            report[name] = {'off': off, 'on': on}
            if on < off + .08:
                failures.append(f'{name}: stays dark in the beam ({off:.2f} -> {on:.2f})')
        except FileNotFoundError as error:
            failures.append(f'{name}: {error}')
    for mode in ('smooth', 'ldl'):
        values = [floor_light(frame(output, p.stem))
                  for p in sorted((output / 'screenshots').glob(f'tunnel-{mode}-*.png'))]
        if len(values) < 30:
            failures.append(f'tunnel {mode}: only {len(values)} frames')
            continue
        steps = np.abs(np.diff(values))
        report[f'tunnel-{mode}'] = {'mean': float(np.mean(values)), 'max_step': float(steps.max()),
                                    'mean_step': float(steps.mean())}
        if mode == 'smooth' and steps.max() > .03:
            failures.append(f'tunnel: floor brightness jumps by {steps.max():.3f} between steps')
    for name, header in (('fps.csv', 'fps'), ('clicks.csv', 'clicks')):
        if (output / name).exists():
            report[header] = dict(line.split(',') for line in (output / name).read_text().split())
        else:
            failures.append(f'{name} missing')
    report = {'passed': not failures, 'failures': failures, 'metrics': report}
    (output / 'metrics.json').write_text(json.dumps(report, indent=2) + '\n')
    print(json.dumps(report, indent=2))
    return not failures


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--minecraft-dir', type=Path)
    parser.add_argument('--analyze-only', action='store_true')
    args = parser.parse_args()
    output = RUN / 'smooth'
    result_file = output / 'result.txt'
    if not args.analyze_only:
        if not args.minecraft_dir:
            parser.error('--minecraft-dir is required for cached inputs')
        prepare(args.minecraft_dir)
        if output.exists():
            shutil.rmtree(output)
        with (RUN / 'launch.log').open('w') as log:
            subprocess.run(['./gradlew', '--offline', 'runSmoothBeamSmoke'],
                           cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, timeout=960)
    if not result_file.exists() or result_file.read_text() != 'CAPTURE_COMPLETE':
        print(result_file.read_text() if result_file.exists() else 'No result', file=sys.stderr)
        print(f'Client fixture failed; inspect {RUN / "launch.log"}', file=sys.stderr)
        return 2
    return 0 if analyze(output) else 1


if __name__ == '__main__':
    sys.exit(main())
