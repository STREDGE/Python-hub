"""Render the original, looping instrumental score at build time, offline."""
from array import array
from functools import lru_cache
import math
import sys
import wave
from pathlib import Path

RATE = 24000
BEAT = 1.08

# One breath per bar. Bass, upper strings, and (offset, pitch, velocity)
# for the felt keys. Keep some empty beats between the four phrases.
SCORE = [
    (43, (55, 62, 69), [(0, 71, .8), (1.5, 69, .53), (2, 67, .7)]),
    (40, (55, 59, 66), [(.5, 62, .60), (2, 64, .62)]),
    (36, (52, 59, 62), [(0, 67, .74), (2.5, 64, .5), (3, 62, .48)]),
    (38, (50, 57, 64), [(0, 62, .47)]),
    (43, (55, 59, 62), [(0, 59, .66), (1, 62, .6), (2.5, 67, .67)]),
    (40, (52, 59, 66), [(.5, 69, .59), (1.5, 71, .63), (3, 67, .51)]),
    (36, (55, 59, 64), [(0, 64, .66), (2, 62, .50)]),
    (38, (54, 57, 62), [(.5, 57, .51), (2, 62, .50)]),
    (40, (55, 59, 62), [(0, 67, .62), (1.5, 71, .62), (2.5, 74, .49)]),
    (35, (54, 59, 62), [(0, 71, .55), (2, 69, .53)]),
    (36, (52, 55, 62), [(0, 67, .67), (1, 64, .48), (2.5, 62, .46)]),
    (43, (55, 59, 62), [(0, 59, .52)]),
    (33, (52, 55, 60), [(.5, 60, .51), (2, 64, .59), (3, 67, .54)]),
    (38, (50, 57, 64), [(0, 69, .61), (1.5, 67, .51), (2.5, 62, .59)]),
    (36, (55, 59, 64), [(0, 64, .58), (2, 62, .51)]),
    (43, (55, 62, 69), [(0, 59, .51), (2, 62, .42)]),
]
LENGTH = round(4 * len(SCORE) * BEAT * RATE)
left = array("f", [0]) * LENGTH
right = array("f", [0]) * LENGTH


@lru_cache(maxsize=64)
def note(midi, pad):
    steps = round((7 if pad else 5) * RATE)
    pitch = math.tau * 440 * 2 ** ((midi - 69) / 12)
    out = array("f")
    sin, exp, cos = math.sin, math.exp, math.cos
    for i in range(steps):
        t = i / RATE
        angle = pitch * t
        if pad:
            envelope = sin(math.pi * (i / steps) ** .76) ** 2
            value = .60*sin(angle) + .36*sin(angle*1.0025) + .04*sin(angle*2)
        else:
            envelope = .5 * (1 - cos(math.pi * min(t / .035, 1))) * exp(-1.04*t)
            value = (.72*sin(angle) + .28*sin(angle*1.0014)
                     + .21*exp(-t)*sin(angle*2.0007) + .055*exp(-2*t)*sin(angle*3.003))
        out.append(value * envelope * min(1, (steps-1-i)/4800))
    return out


def place(beat, pitch, volume, pan, pad=False):
    offset = round(beat * BEAT * RATE)
    data = note(pitch, pad)
    for i, value in enumerate(data):
        j = (offset + i) % LENGTH
        left[j] += value * volume * (1-pan)
        right[j] += value * volume * (1+pan)


for bar, (bass, strings, keys) in enumerate(SCORE):
    start = bar * 4
    place(start-.72, bass, .27, 0, True)
    for n, pitch in enumerate(strings):
        place(start-.94+n*.21, pitch, .123, (-.29,.24,-.11)[n], True)
    place(start+.07, strings[0], .18, -.21)
    place(start+1.12, strings[1], .14, .26)
    for offset, pitch, level in keys:
        place(start+offset, pitch, level, .09*math.sin(bar))

# Soft stereo reflections wrap into the next loop. No hard cut between bars 16 and 1.
for delay, gain in [(.073, .16), (.127, .12), (.287, .10), (.542, .11), (.82, .07)]:
    shift = round(delay * RATE)
    dry_l, dry_r = left[:], right[:]
    for i in range(LENGTH):
        left[i] += gain * dry_r[i-shift]
        right[i] += gain * dry_l[i-shift]

peak = max(max(map(abs, channel)) for channel in (left, right))
pcm = array("h", (round(5000*value/peak) for frame in zip(left,right) for value in frame))
assert max(abs(pcm[i]-pcm[i-2]) for i in (0, 1)) < 600
if sys.byteorder != "little":
    pcm.byteswap()
path = Path(sys.argv[1])
path.parent.mkdir(parents=True, exist_ok=True)
with wave.open(str(path), "wb") as stream:
    stream.setparams((2, 2, RATE, 0, "NONE", "not compressed"))
    stream.writeframes(pcm.tobytes())
print(f"Ryadom music {LENGTH/RATE:.2f} seconds, stereo {RATE} Hz")
