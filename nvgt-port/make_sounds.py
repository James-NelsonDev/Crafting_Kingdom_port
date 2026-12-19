#!/usr/bin/env python3
"""Make every sound in this game from sine and noise, so nothing is borrowed from anyone.

    python3 make_sounds.py sounds

Each sound is a short 22050 Hz mono 16 bit WAV. The tones are chosen to be easy to tell apart by
ear: the movement tick is very short and quiet, the error is a low buzz, and the good news sounds
(finished goods, a claim, the chest) are bright and rising.
"""
import math
import os
import random
import struct
import sys
import wave

RATE = 22050


def tone(freq, ms, vol=0.4, shape="sine", decay=True):
    n = int(RATE * ms / 1000)
    out = []
    for i in range(n):
        t = i / RATE
        env = 1.0
        if decay:
            env = max(0.0, 1.0 - i / n)
            env = env ** 1.5
        if shape == "sine":
            v = math.sin(2 * math.pi * freq * t)
        elif shape == "square":
            v = 1.0 if math.sin(2 * math.pi * freq * t) >= 0 else -1.0
        elif shape == "tri":
            v = 2 * abs(2 * (t * freq - math.floor(t * freq + 0.5))) - 1
        else:
            v = math.sin(2 * math.pi * freq * t)
        out.append(v * env * vol)
    return out


def noise(ms, vol=0.2):
    n = int(RATE * ms / 1000)
    out = []
    for i in range(n):
        env = max(0.0, 1.0 - i / n) ** 2
        out.append(random.uniform(-1.0, 1.0) * env * vol)
    return out


def mix(*parts):
    n = max(len(p) for p in parts)
    out = [0.0] * n
    for p in parts:
        for i, v in enumerate(p):
            out[i] += v
    return out


def seq(*parts):
    out = []
    for p in parts:
        out.extend(p)
    return out


def silence(ms):
    return [0.0] * int(RATE * ms / 1000)


def write(name, samples, folder):
    path = os.path.join(folder, name + ".wav")
    with wave.open(path, "w") as f:
        f.setnchannels(1)
        f.setsampwidth(2)
        f.setframerate(RATE)
        frames = bytearray()
        for v in samples:
            v = max(-1.0, min(1.0, v))
            frames += struct.pack("<h", int(v * 32000))
        f.writeframes(bytes(frames))
    print("wrote", path, len(samples) / RATE, "seconds")


def music(folder):
    """A slow, quiet loop for the background: four chords, a soft arpeggio over them, no drums.

    It is written out as one WAV that loops cleanly, because the last note fades back into the
    first one. Amplitude is low on purpose: it has to sit under the speech.
    """
    rate = RATE
    bar = 2.4                      # seconds per chord
    chords = [
        [220.00, 261.63, 329.63],  # A minor
        [174.61, 220.00, 261.63],  # F major
        [196.00, 246.94, 293.66],  # G major
        [164.81, 207.65, 246.94],  # E minor
    ]
    out = []
    for ci in range(len(chords) * 2):          # two passes round, so it is not too short
        chord = chords[ci % len(chords)]
        n = int(rate * bar)
        for i in range(n):
            t = i / rate
            env = min(1.0, i / (rate * 0.15)) * min(1.0, (n - i) / (rate * 0.25))
            v = 0.0
            for f in chord:
                v += math.sin(2 * math.pi * f * t) * 0.035
                v += math.sin(2 * math.pi * f * 2 * t) * 0.008
            # a slow arpeggio over the chord, one note every 0.6 seconds
            step = int(t / 0.6) % 3
            f = chord[step] * 2
            phase = t % 0.6
            if phase < 0.35:
                v += math.sin(2 * math.pi * f * t) * 0.03 * (1 - phase / 0.35)
            out.append(v * env)
    write("music", out, folder)


def main():
    folder = sys.argv[1] if len(sys.argv) > 1 else "sounds"
    os.makedirs(folder, exist_ok=True)
    random.seed(7)

    # A very short, quiet tick for moving between rows.
    write("move", mix(tone(1400, 18, 0.18, "sine"), noise(8, 0.05)), folder)
    # Enter: two rising notes.
    write("select", seq(tone(700, 45, 0.25), tone(1050, 55, 0.25)), folder)
    # Something is not allowed: a low buzz.
    write("error", mix(tone(160, 180, 0.3, "square"), tone(120, 180, 0.2, "sine")), folder)
    # A slot starts producing: three rising notes.
    write("production", seq(tone(500, 60, 0.22), tone(650, 60, 0.22), tone(800, 80, 0.22)), folder)
    # Goods are ready: a bright two note chime.
    write("finished", mix(seq(tone(1046, 90, 0.25), tone(1568, 140, 0.25)), seq(silence(60), tone(2093, 120, 0.1))), folder)
    # Money in: a coin sound.
    write("selling", mix(seq(tone(1200, 40, 0.22), tone(1800, 60, 0.22)), seq(silence(20), noise(30, 0.06))), folder)
    # Something is built: a thud and a clink.
    write("building", mix(seq(tone(180, 90, 0.3), tone(900, 70, 0.18)), noise(40, 0.12)), folder)
    # A boost starts: a rising sweep.
    sweep = []
    for i in range(int(RATE * 0.28)):
        f = 300 + 900 * (i / (RATE * 0.28))
        sweep.append(math.sin(2 * math.pi * f * i / RATE) * 0.22 * (1 - i / (RATE * 0.28)))
    write("boost", sweep, folder)
    # Storage grows: two low notes.
    write("storage", seq(tone(300, 70, 0.28), tone(400, 110, 0.28)), folder)
    # A chest appears: a small sparkle.
    write("chest", seq(tone(1200, 50, 0.18), tone(1600, 50, 0.18), tone(2000, 80, 0.18)), folder)
    # The princess: a bright ding.
    write("gem", mix(tone(1568, 220, 0.28), seq(silence(30), tone(2093, 180, 0.14))), folder)
    # Automation bought: two mechanical ticks.
    write("automate", seq(tone(700, 30, 0.2, "square"), silence(40), tone(700, 30, 0.2, "square")), folder)

    # The background music, generated the same way as everything else.
    music(folder)


if __name__ == "__main__":
    main()
