"""Makes the ambient sounds of the regions from scratch: wind and surf from shaped noise, animals from sliding tones.

python3 tools/sounds.py      (needs numpy and ffmpeg)
"""
import json
import pathlib
import subprocess

import numpy as np

RATE = 32000
ASSETS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/bigfatmod"


def noise(seconds, shape, rng):
    """Noise whose end runs into its beginning. The shape gives the strength of each frequency."""
    n = int(seconds * RATE)
    f = np.fft.rfftfreq(n, 1 / RATE)
    strength = shape(np.maximum(f, 1.0))
    spectrum = strength * np.exp(2j * np.pi * rng.random(len(f)))
    spectrum[0] = 0
    wave = np.fft.irfft(spectrum, n)
    return wave / np.std(wave)


def swell(seconds, slowest, deepest, rng, waves=5):
    """A slow rise and fall that also repeats without a seam."""
    t = np.arange(int(seconds * RATE)) / (seconds * RATE)
    value = sum(np.sin(2 * np.pi * (k * t + rng.random())) / k**0.5 for k in range(1, waves + 1))
    value = (value - value.min()) / (value.max() - value.min())
    return deepest + (1 - deepest) * value**slowest


def band(low, high, slope=0.0):
    return lambda f: (f / low) ** slope / (1 + (low / f) ** 4) / (1 + (f / high) ** 4)


def wind(seconds, layers, seed):
    """Left and right are different noise, so that it sounds wide."""
    sides = []
    gusts = np.random.default_rng(seed)
    swells = [swell(seconds, power, deepest, gusts) for _, _, power, deepest in layers]
    for side in (1, 2):
        rng = np.random.default_rng(seed * 10 + side)
        sides.append(sum(amount * noise(seconds, shape, rng) * s for (shape, amount, _, _), s in zip(layers, swells)))
    return np.stack(sides, 1)


def tone(seconds, pitch, loud, harmonics=(1.0, 0.12)):
    """A tone that slides. Pitch and loudness are functions of a time that runs from 0 to 1."""
    t = np.linspace(0, 1, int(seconds * RATE))
    phase = 2 * np.pi * np.cumsum(pitch(t)) / RATE
    return loud(t) * sum(a * np.sin((i + 1) * phase) for i, a in enumerate(harmonics))


def hump(t):
    return np.clip(np.sin(np.pi * t), 0, 1) ** 1.3


def row(parts):
    return np.concatenate([p if isinstance(p, np.ndarray) else np.zeros(int(p * RATE)) for p in parts])


def songbird(seed):
    rng, parts = np.random.default_rng(seed), []
    for _ in range(rng.integers(2, 4)):
        start, slide, wobble = rng.uniform(2400, 4200), rng.uniform(-900, 1100), rng.uniform(0, 260)
        for _ in range(rng.integers(2, 6)):
            parts += [tone(rng.uniform(0.05, 0.14), lambda t: start + slide * t + wobble * np.sin(25 * t), hump), rng.uniform(0.03, 0.09)]
        parts.append(rng.uniform(0.12, 0.3))
    return row(parts)


def cricket(seed):
    rng, pitch, parts = np.random.default_rng(seed), np.random.default_rng(seed).uniform(3900, 4700), []
    for _ in range(rng.integers(4, 8)):
        for _ in range(3):
            parts += [tone(0.022, lambda t: pitch + 0 * t, hump), 0.012]
        parts.append(0.22)
    return 0.6 * row(parts)


def gull(seed):
    rng, parts = np.random.default_rng(seed), []
    for i in range(rng.integers(2, 5)):
        high = rng.uniform(1000, 1300)
        parts += [tone(rng.uniform(0.22, 0.4), lambda t: high * (0.72 + 0.4 * np.sin(np.pi * t**0.6)), hump, (1.0, 0.7, 0.45, 0.2)), rng.uniform(0.08, 0.2)]
    return row(parts)


def frog(seed):
    rng, low, parts = np.random.default_rng(seed), np.random.default_rng(seed).uniform(300, 480), []
    for _ in range(rng.integers(2, 4)):
        croak = tone(0.26, lambda t: low * (1 + 0.25 * t), hump, (1.0, 0.6, 0.5, 0.3))
        t = np.arange(len(croak)) / RATE
        parts += [croak * (0.55 + 0.45 * np.sin(2 * np.pi * 38 * t)), 0.18]
    return row(parts)


def owl(seed):
    rng = np.random.default_rng(seed)
    low = rng.uniform(330, 400)
    hoot = lambda s: tone(s, lambda t: low * (1 + 0.05 * np.sin(np.pi * t)), hump, (1.0, 0.1))
    return row([hoot(0.22), 0.25, hoot(0.16), 0.1, hoot(0.5)])


def chime(seed):
    """Glass that answers itself, for the places where things came down."""
    rng, out = np.random.default_rng(seed), np.zeros(int(4.5 * RATE))
    for i, step in enumerate(rng.choice([0, 3, 5, 7, 10, 12, 15], 3, replace=False)):
        pitch = 392 * 2 ** (step / 12)
        t = np.arange(len(out) - int(i * 0.45 * RATE)) / RATE
        bell = sum(a * np.sin(2 * np.pi * pitch * m * t) * np.exp(-t * d) for m, a, d in ((1, 1.0, 1.4), (2.76, 0.4, 2.4), (5.4, 0.15, 4.0)))
        out[len(out) - len(t):] += bell * np.minimum(1, t * 60)
    return out * np.linspace(1, 0, len(out)) ** 0.5


def save(name, wave, level):
    """The level is the loudness of a loop, or the highest point of a single sound."""
    wave = wave * (level / (np.sqrt(np.mean(wave**2)) if wave.ndim == 2 else np.max(np.abs(wave))))
    wave = np.tanh(wave)
    path = ASSETS / f"sounds/ambient/{name}.ogg"
    path.parent.mkdir(parents=True, exist_ok=True)
    channels = wave.shape[1] if wave.ndim == 2 else 1
    subprocess.run(
        ["ffmpeg", "-y", "-loglevel", "error", "-f", "f32le", "-ar", str(RATE), "-ac", str(channels), "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "2", str(path)],
        input=wave.astype("<f4").tobytes(), check=True,
    )


LOOPS = {
    "breeze": wind(16, [(band(120, 500, -0.4), 1.0, 1.5, 0.25), (band(1800, 5000), 0.18, 2.0, 0.1)], 1),
    "leaves": wind(16, [(band(150, 500, -0.3), 0.5, 1.5, 0.3), (band(2500, 7000), 0.55, 2.2, 0.15)], 2),
    "cold_wind": wind(18, [(band(90, 350, -0.3), 1.0, 1.3, 0.3), (band(520, 640), 0.35, 3.0, 0.02), (band(880, 1000), 0.16, 4.0, 0.0)], 3),
    "dry_wind": wind(16, [(band(100, 420, -0.3), 1.0, 1.6, 0.2), (band(4500, 9000), 0.16, 2.5, 0.05)], 4),
    "jungle": wind(16, [(band(150, 500, -0.3), 0.5, 1.5, 0.3), (band(5200, 6200), 0.3, 1.2, 0.35), (band(7600, 8400), 0.16, 1.5, 0.2)], 5),
    "surf": wind(18, [(band(80, 500, -0.5), 0.9, 1.4, 0.35), (band(700, 4000, -0.4), 0.8, 2.6, 0.08)], 6),
    "alien": wind(16, [(band(70, 130), 0.9, 1.2, 0.4), (band(293, 297), 0.5, 2.0, 0.1), (band(439, 443), 0.35, 2.4, 0.05), (band(3000, 6000), 0.04, 2.0, 0.1)], 7),
}
CALLS = {"songbird": (songbird, 5), "cricket": (cricket, 3), "gull": (gull, 3), "frog": (frog, 3), "owl": (owl, 2), "chime": (chime, 4)}

if __name__ == "__main__":
    sounds = {}
    for name, wave in LOOPS.items():
        save(name, wave, 0.12)
        sounds[f"ambient.{name}"] = {"sounds": [{"name": f"bigfatmod:ambient/{name}", "stream": True}]}
    for name, (make, amount) in CALLS.items():
        for i in range(amount):
            save(f"{name}_{i + 1}", make(100 + i), 0.5)
        sounds[f"ambient.{name}"] = {"sounds": [f"bigfatmod:ambient/{name}_{i + 1}" for i in range(amount)]}
    (ASSETS / "sounds.json").write_text(json.dumps(sounds, indent=2) + "\n")
