"""Render the two approved eight-bar v7 rhythm stems once, ahead of playback."""
import array
import math
from pathlib import Path
import sys

def layer(bpm, roots):
    rate = 24000
    beat = rate * 60 / bpm
    samples = [0.] * round(32 * beat)
    seed = 309
    for i in range(128):
        j = i % 16
        start = round(i * beat / 4)
        pitch = roots[i // 16] + (19 if j == 14 else 24 if j == 10 else 12)
        hz = 440 * 2 ** ((pitch - 69) / 12)
        for s in range(round(rate * .167)):
            t = s / rate
            a = math.tau * t * hz
            seed = (seed * 16807) % 2147483647
            v = (seed / 1073741824 - 1) * math.exp(-68*t) * (.15 if j%4 == 2 else .048)
            if j in (0, 3, 6, 10, 12, 14):
                v += .26 * math.sin(a + .73*math.sin(2*a)) * math.exp(-t*23) * min(1, t*800)
            if j%4 == 0:
                v += .34 * math.sin(math.tau*(59*t + 1.7*(1-math.exp(-68*t)))) * math.exp(-21*t)
            samples[(start+s) % len(samples)] += v * min(1, (.167-t)*340)
    pcm = array.array('h', (round(v*32767) for v in samples))
    if sys.byteorder != 'little':
        pcm.byteswap()
    return pcm.tobytes()

out = Path(sys.argv[1])
(out/'pulse.pcm').write_bytes(layer(128, [40,36,43,38,40,36,45,35]))
(out/'duet.pcm').write_bytes(layer(144, [40,40,36,35,40,38,36,35]))
