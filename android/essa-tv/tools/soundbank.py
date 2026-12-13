"""Deterministic original arcade cues, mono PCM for the stereo game mixer."""
from pathlib import Path
from math import sin, exp, pi, tanh
import array, random, sys, wave

RATE = 32000
out = Path(sys.argv[1])
out.mkdir(parents=True, exist_ok=True)
rng = random.Random(1212)
mix = []

def voice(at, length, hz, tail, level, grit=0, decay=4, attack=.002):
    start, n = round(at*RATE), round(length*RATE)
    mix.extend([0.] * max(0, start+n-len(mix)))
    phase = low = 0
    for i in range(n):
        u = i/n
        phase += 2*pi*(tail + (hz-tail)*(1-u)**5)/RATE
        low += .4*(rng.uniform(-1,1)-low)
        env = min(1, i/(RATE*attack), (n-1-i)/160)*exp(-decay*u)
        mix[start+i] += level*env*(sin(phase)+.18*sin(phase*2.01)+grit*low)

def chime(notes, spacing=.068, level=.45):
    for i, hz in enumerate(notes):
        t = spacing*i
        voice(t,.28,hz*1.01,hz,level)
        voice(t,.14,hz*2,hz*2,level*.22)
        voice(t+.095,.2,hz,hz,level*.15)

def save(name):
    samples = [tanh(x) for x in mix]
    gain = 26300/max(map(abs,samples))
    pcm = array.array('h',(int(x*gain) for x in samples))
    if sys.byteorder != 'little': pcm.byteswap()
    with wave.open(str(out/(name+'.wav')),'wb') as dst:
        dst.setparams((1,2,RATE,len(pcm),'NONE','NONE'))
        dst.writeframes(pcm.tobytes())
    mix.clear()

for name, freqs in [('confirm',[659,988]), ('move',[740]), ('guard',[370,555]),
                    ('parry',[880,1319,1760]),('ready',[659,830,988,1319]),
                    ('gate',[392,494,587,784]),('alert',[440,330]),
                    ('victory',[392,494,587,784,988,1175,1568])]:
    chime(freqs,.102 if name=='victory' else .052)
    if name=='victory':
        for hz in [196,247,294,392]: voice(.6,.85,hz,hz,.19)
    save(name)
for name, bass, snap, weight in [('punch',91,1040,.18),('kick',68,720,.3),
        ('damage',47,312,.39),('quake',39,146,.78),('defeat',52,191,.55)]:
    voice(0,.065,snap,225,.55,2)
    voice(.006,weight,208,bass,1.15,.48)
    voice(.021,weight*.59,340,bass*1.48,.54,1.3)
    if name in ('defeat','quake'):
        for i in range(4):voice(.07+i*.061,.24,600-i*112,bass,.34,1.6)
    save(name)
for name, hz in [('titan',196),('smash',147),('blizzard',587),('sky',392)]:
    voice(0,.19,hz/3,hz*2,.44,.44,1,.055)
    voice(.185,.48,230,60,.92,.5)
    for i in range(4):
        voice(.19+.039*i,.5,hz*(1+i),hz*(i+.55),.26,.08)
    save(name)
voice(0,.16,720,144,.12,4,1.8,.044)
save('air')
