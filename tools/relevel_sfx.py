#!/usr/bin/env python3
"""One limiter pass over the three looping effects.

The original game's production and chest loops were mixed for a music bed that sat further down
than this port's, so at his default volumes a loop plays several dB under the music and he cannot
hear it running. Two of the three also peak a long way below full scale, which is why the fix is a
re-level rather than a gain in the app: SoundPool cannot amplify past 1.0.

This script rewrites the files in place:

    production.wav                 peak -11.1 -> -1.0 dBFS
    production_lumberyard.wav      peak  -8.4 -> -1.0 dBFS
    treasurechest_accessible.wav   peak -13.8 -> -1.0 dBFS

Each file is brought up so its loudest sample sits on a -1.0 dBFS ceiling and then held there by a
peak limiter (5 ms attack, 50 ms release). Mono stays mono, the sample rate is untouched and the
length is untouched: only the sample values change. The result is 16-bit PCM like the original.

Run from the repository root:

    python3 tools/relevel_sfx.py app/src/main/res/raw/production.wav ...

Needs numpy.
"""

import sys
import wave

import numpy as np

CEILING_DBFS = -1.0
ATTACK_MS = 5.0
RELEASE_MS = 50.0


def read_pcm(path):
    with wave.open(path, "rb") as w:
        channels = w.getnchannels()
        width = w.getsampwidth()
        rate = w.getframerate()
        frames = w.getnframes()
        raw = w.readframes(frames)
    if width != 2:
        raise SystemExit(f"{path}: expected 16-bit PCM, found {width * 8}-bit")
    x = np.frombuffer(raw, dtype="<i2").astype(np.float64) / 32768.0
    if channels > 1:
        x = x.reshape(-1, channels)
    return x, channels, rate, frames


def peak_db(x):
    peak = float(np.max(np.abs(x)))
    return 20.0 * np.log10(peak) if peak > 0 else float("-inf")


def rms_db(x):
    rms = float(np.sqrt(np.mean(np.square(x))))
    return 20.0 * np.log10(rms) if rms > 0 else float("-inf")


def limit(x, rate, ceiling_db=CEILING_DBFS, attack_ms=ATTACK_MS, release_ms=RELEASE_MS):
    """Bring the loudest sample to the ceiling, then hold that ceiling with a peak limiter.

    The gain envelope falls with the attack time constant when a peak needs more reduction than the
    envelope allows, and rises with the release time constant afterwards, so a peak bends the level
    down and the level comes back smoothly instead of pumping.
    """
    ceiling = 10.0 ** (ceiling_db / 20.0)
    loudest = float(np.max(np.abs(x)))
    if loudest <= 0:
        return x
    y = x * (ceiling / loudest)

    attack = np.exp(-1.0 / (attack_ms / 1000.0 * rate))
    release = np.exp(-1.0 / (release_ms / 1000.0 * rate))
    flat = y if y.ndim == 1 else np.max(np.abs(y), axis=1)
    gain = np.ones(flat.shape[0])
    current = 1.0
    for i, level in enumerate(flat):
        wanted = 1.0 if level <= ceiling else ceiling / level
        coeff = attack if wanted < current else release
        current = coeff * current + (1.0 - coeff) * wanted
        gain[i] = min(current, wanted)
    if y.ndim > 1:
        gain = gain[:, None]
    return y * gain


def write_pcm(path, y, channels, rate, ceiling_db=CEILING_DBFS):
    # land the loudest sample at or under the ceiling: 16-bit rounding can push it a hundredth of a
    # dB over, and the point of the pass is that nothing is over
    target = int(10.0 ** (ceiling_db / 20.0) * 32768.0)
    pcm = np.clip(np.round(y * 32768.0), -32768, 32767).astype(np.int64)
    loudest = int(np.max(np.abs(pcm)))
    if loudest > target:
        pcm = np.round(pcm.astype(np.float64) * (target / loudest)).astype(np.int64)
    pcm = np.clip(pcm, -32768, 32767).astype("<i2")
    with wave.open(path, "wb") as w:
        w.setnchannels(channels)
        w.setsampwidth(2)
        w.setframerate(rate)
        w.writeframes(pcm.tobytes())


def main(paths):
    for path in paths:
        x, channels, rate, frames = read_pcm(path)
        before_peak, before_rms = peak_db(x), rms_db(x)
        y = limit(x, rate)
        y = np.clip(y, -1.0, 1.0)
        write_pcm(path, y, channels, rate)
        back, channels_after, rate_after, frames_after = read_pcm(path)
        if (channels_after, rate_after, frames_after) != (channels, rate, frames):
            raise SystemExit(f"{path}: the pass changed the format, which it must not")
        print(
            f"{path}: peak {before_peak:6.2f} -> {peak_db(back):6.2f} dBFS, "
            f"rms {before_rms:6.2f} -> {rms_db(back):6.2f} dBFS, "
            f"{channels_after} ch, {rate_after} Hz, {frames_after} frames"
        )


if __name__ == "__main__":
    if len(sys.argv) < 2:
        raise SystemExit(__doc__)
    main(sys.argv[1:])
