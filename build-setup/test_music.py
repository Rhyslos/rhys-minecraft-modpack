"""Tests the music mod with real sound, using beeps that are made here. No music is ever part of this repo.

test_music.py make FOLDER    makes the beeps, and a setting that records the speakers to a file
test_music.py listen         tells which beeps were heard, second by second
"""
import array, math, os, struct, subprocess, sys, wave

RECORDING = '/tmp/rhys_music.wav'
BEEPS = {'Beep Plains': 440, 'Beep Night': 880, 'Beep Desert': 1320, 'Beep Menu': 660}

def beep(path, tone, seconds, left_only=False):
    samples = array.array('h', (int(12000 * math.sin(2 * math.pi * tone * i / 44100)) for i in range(44100 * seconds)))
    if left_only:
        samples = array.array('h', (s for sample in samples for s in (sample, 0)))
    with wave.open(path + '.wav', 'wb') as f:
        f.setnchannels(2 if left_only else 1); f.setsampwidth(2); f.setframerate(44100); f.writeframes(samples.tobytes())
    subprocess.run(['oggenc', '-Q', path + '.wav', '-o', path + '.ogg'], check=True)
    os.remove(path + '.wav')

def make(folder):
    songs = os.path.join(folder, 'config/rhys_music/songs')
    os.makedirs(songs, exist_ok=True)
    for name, tone in BEEPS.items():
        beep(os.path.join(songs, name), tone, 60, left_only=name == 'Beep Desert')
    for i in range(9):
        beep(os.path.join(songs, f'Other Beep {i + 1}'), 200 + i * 10, 70 + i * 11)
    open(os.path.join(songs, 'Wrong File.mp3'), 'w').write('not a song')
    with open('/tmp/alsoft.conf', 'w') as f:
        f.write(f'[general]\ndrivers=wave\n[wave]\nfile={RECORDING}\n')

def strength(samples, rate, tone):
    """How much of one tone there is, compared to everything."""
    a = b = 0.0
    for i, s in enumerate(samples):
        a += s * math.cos(2 * math.pi * tone * i / rate); b += s * math.sin(2 * math.pi * tone * i / rate)
    return math.hypot(a, b) / len(samples)

def listen():
    data = open(RECORDING, 'rb').read()
    at, fmt, start = 12, None, 0
    while at + 8 <= len(data):
        kind, size = data[at:at + 4], struct.unpack('<I', data[at + 4:at + 8])[0]
        if kind == b'fmt ': fmt = data[at + 8:at + 8 + size]
        if kind == b'data': start = at + 8; break
        at += 8 + size + size % 2
    code, channels, rate, _, _, bits = struct.unpack('<HHIIHH', fmt[:16])
    if code == 0xFFFE: code = struct.unpack('<H', fmt[24:26])[0]
    kind = {(3, 32): 'f', (1, 16): 'h', (1, 32): 'i'}[(code, bits)]
    size = bits // 8 * channels
    body = data[start:start + (len(data) - start) // size * size]
    samples = array.array(kind); samples.frombytes(body)
    left = samples[::channels]
    right = samples[1::channels]
    scale = {'f': 1, 'h': 32768, 'i': 2 ** 31}[kind]
    heard = []
    for second in range(len(left) // rate):
        part = [s / scale for s in left[second * rate:second * rate + rate // 5]]
        levels = {name: strength(part, rate, tone) for name, tone in BEEPS.items()}
        best = max(levels, key=levels.get)
        heard.append(best if levels[best] > 0.004 else 'silence')
    # The song that is only in the left ear has to be just as loud in the right one.
    for second in [i for i, name in enumerate(heard) if name == 'Beep Desert'][1:-1]:
        ears = [strength([s / scale for s in side[second * rate:second * rate + rate // 5]], rate, BEEPS['Beep Desert']) for side in (left, right)]
        print('EARS', second, [round(e, 4) for e in ears])
        assert min(ears) > max(ears) * .9, 'one ear hears more than the other'
    runs = []
    for name in heard:
        if runs and runs[-1][0] == name: runs[-1][1] += 1
        else: runs.append([name, 1])
    print('HEARD', ', '.join(f'{name} {length}s' for name, length in runs))
    order = [name for name, length in runs if name != 'silence' and length >= 3]
    wanted = ['Beep Plains', 'Beep Plains', 'Beep Night', 'Beep Plains', 'Beep Desert', 'Beep Menu']
    assert order == wanted, f'Expected {wanted}'

if sys.argv[1] == 'make': make(sys.argv[2])
else: listen()
