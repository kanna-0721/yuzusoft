# -*- coding: utf-8 -*-
"""Generate placeholder vocal-ish SFX for Kurama Koharu / Genjuro.

Formant synthesis: saw source -> 3 time-varying resonators -> envelope.
Outputs mono OGG Vorbis under assets/yuzusoft/sounds/entity/<mob>/.
"""
import math
import os

import numpy as np
import soundfile as sf

SR = 44100
OUT = os.path.join("src", "main", "resources", "assets", "yuzusoft", "sounds", "entity")


def _reson_block(x, f, bw, state):
    """2-pole resonator, carries state across blocks."""
    r = math.exp(-math.pi * bw / SR)
    theta = 2.0 * math.pi * f / SR
    b1 = 2.0 * r * math.cos(theta)
    b2 = -r * r
    a0 = 1.0 - r
    z1, z2 = state
    y = np.empty_like(x)
    for i in range(len(x)):
        v = a0 * x[i] + b1 * z1 + b2 * z2
        z2 = z1
        z1 = v
        y[i] = v
    return y, (z1, z2)


def _formant(src, t, formants, bws):
    """formants: list of (times, freqs) per formant; bws: list of (times, freqs)."""
    block = 128
    out = np.empty_like(src)
    states = [(0.0, 0.0), (0.0, 0.0), (0.0, 0.0)]
    for start in range(0, len(src), block):
        end = min(start + block, len(src))
        tm = t[(start + end) // 2]
        x = src[start:end]
        for k in range(3):
            ft, ff = formants[k]
            bt, bf = bws[k]
            f = float(np.interp(tm, ft, ff))
            bw = float(np.interp(tm, bt, bf))
            x, states[k] = _reson_block(x, f, bw, states[k])
        out[start:end] = x
    return out


def _noise(n, amount, rng):
    raw = rng.standard_normal(n)
    # crude low-pass to make it breathy rather than hissy
    smooth = np.convolve(raw, np.ones(9) / 9.0, mode="same")
    return smooth * amount


def voice(dur, f0_pts, formants, bws, breath=0.0, growl=0.0, vib=0.0,
          attack=0.03, release=0.18, sustain_curve=1.0, gain=0.8, seed=0):
    rng = np.random.default_rng(seed)
    n = int(dur * SR)
    t = np.arange(n) / SR

    f0 = np.interp(t, [p[0] for p in f0_pts], [p[1] for p in f0_pts])
    if vib:
        f0 = f0 * (1.0 + vib * np.sin(2.0 * np.pi * 5.2 * t))
    phase = np.cumsum(f0 / SR)
    src = 2.0 * (phase % 1.0) - 1.0
    src -= src.mean()

    out = _formant(src, t, formants, bws)
    out /= max(1e-6, np.max(np.abs(out)))

    if breath > 0.0:
        out = out + _noise(n, breath, rng)

    if growl > 0.0:
        am = 1.0 - growl * 0.5 * (0.5 + 0.5 * np.sin(2.0 * np.pi * 28.0 * t))
        out = out * am

    env = np.ones(n)
    a = max(1, int(attack * SR))
    r = max(1, int(release * SR))
    env[:a] = np.linspace(0.0, 1.0, a) ** 1.5
    env[-r:] *= np.linspace(1.0, 0.0, r) ** 1.4
    # gentle body decay so it does not sound like a flat organ note
    env *= sustain_curve ** (t / max(dur, 1e-6))
    out *= env

    out -= out.mean()
    peak = np.max(np.abs(out))
    if peak > 0:
        out = out / peak * 0.85 * gain
    return out.astype(np.float32)


def save(name, data):
    folder = os.path.join(OUT, name.split("/")[0])
    os.makedirs(folder, exist_ok=True)
    path = os.path.join(OUT, name + ".ogg")
    sf.write(path, data, SR, format="OGG", subtype="VORBIS")
    info = sf.info(path)
    print(f"{name:34s} {info.duration:5.2f}s  {os.path.getsize(path):6d} B")


def V(*pts):
    return ([p[0] for p in pts], [p[1] for p in pts])


# --------------------------------------------------------------------------
# 鞍马小春：少女音色（F0 约 300Hz），柔和轻哼 / 短促痛呼 / 拖长气声
# --------------------------------------------------------------------------
save("kurama_koharu/ambient1", voice(
    0.75, [(0, 300), (0.25, 332), (0.5, 315), (0.75, 272)],
    [V((0, 280), (0.45, 520), (0.75, 330)),
     V((0, 1050), (0.45, 1180), (0.75, 1020)),
     V((0, 2350), (0.45, 2450), (0.75, 2300))],
    [V((0, 130), (0.75, 160)), V((0, 180), (0.75, 200)), V((0, 240), (0.75, 260))],
    breath=0.03, vib=0.006, attack=0.10, release=0.22, sustain_curve=0.75, gain=0.55, seed=11))

save("kurama_koharu/ambient2", voice(
    0.70, [(0, 302), (0.28, 352), (0.55, 380), (0.70, 316)],
    [V((0, 300), (0.7, 440)), V((0, 1080), (0.7, 1160)), V((0, 2320), (0.7, 2400))],
    [V((0, 140), (0.7, 170)), V((0, 190), (0.7, 210)), V((0, 250), (0.7, 270))],
    breath=0.035, vib=0.008, attack=0.09, release=0.20, sustain_curve=0.7, gain=0.55, seed=12))

save("kurama_koharu/hurt1", voice(
    0.30, [(0, 342), (0.10, 306), (0.30, 232)],
    [V((0, 850), (0.3, 800)), V((0, 1350), (0.3, 1280)), V((0, 2500), (0.3, 2400))],
    [V((0, 110), (0.3, 140)), V((0, 150), (0.3, 180)), V((0, 220), (0.3, 250))],
    breath=0.05, vib=0.004, attack=0.008, release=0.16, sustain_curve=0.45, gain=0.85, seed=13))

save("kurama_koharu/hurt2", voice(
    0.24, [(0, 402), (0.09, 372), (0.24, 300)],
    [V((0, 520), (0.24, 480)), V((0, 2100), (0.24, 2000)), V((0, 2900), (0.24, 2800))],
    [V((0, 100), (0.24, 130)), V((0, 150), (0.24, 180)), V((0, 250), (0.24, 280))],
    breath=0.045, vib=0.005, attack=0.006, release=0.13, sustain_curve=0.4, gain=0.8, seed=14))

save("kurama_koharu/death", voice(
    1.30, [(0, 332), (0.4, 292), (0.9, 232), (1.3, 172)],
    [V((0, 700), (0.55, 860), (1.3, 520)),
     V((0, 1250), (0.55, 1400), (1.3, 1020)),
     V((0, 2450), (0.55, 2500), (1.3, 2250))],
    [V((0, 120), (1.3, 170)), V((0, 160), (1.3, 210)), V((0, 240), (1.3, 280))],
    breath=0.07, vib=0.012, attack=0.02, release=0.34, sustain_curve=0.55, gain=0.9, seed=15))


# --------------------------------------------------------------------------
# 鞍马玄十郎：成年男性低音（F0 约 110Hz），低沉鼻音 / 短促闷哼 / 拖长低吼
# --------------------------------------------------------------------------
save("kurama_genjuro/ambient1", voice(
    0.55, [(0, 122), (0.20, 116), (0.55, 96)],
    [V((0, 265), (0.55, 300)), V((0, 900), (0.55, 980)), V((0, 2200), (0.55, 2250))],
    [V((0, 90), (0.55, 120)), V((0, 140), (0.55, 170)), V((0, 220), (0.55, 240))],
    breath=0.025, growl=0.14, vib=0.004, attack=0.06, release=0.18, sustain_curve=0.8, gain=0.65, seed=21))

save("kurama_genjuro/ambient2", voice(
    0.80, [(0, 106), (0.40, 100), (0.80, 84)],
    [V((0, 280), (0.8, 320)), V((0, 950), (0.8, 1000)), V((0, 2180), (0.8, 2240))],
    [V((0, 95), (0.8, 125)), V((0, 145), (0.8, 175)), V((0, 225), (0.8, 245))],
    breath=0.03, growl=0.2, vib=0.005, attack=0.07, release=0.24, sustain_curve=0.7, gain=0.6, seed=22))

save("kurama_genjuro/hurt1", voice(
    0.32, [(0, 132), (0.11, 114), (0.32, 84)],
    [V((0, 520), (0.32, 470)), V((0, 960), (0.32, 900)), V((0, 2300), (0.32, 2200))],
    [V((0, 90), (0.32, 120)), V((0, 140), (0.32, 170)), V((0, 220), (0.32, 240))],
    breath=0.06, growl=0.16, attack=0.008, release=0.17, sustain_curve=0.5, gain=0.85, seed=23))

save("kurama_genjuro/hurt2", voice(
    0.28, [(0, 146), (0.10, 130), (0.28, 94)],
    [V((0, 650), (0.28, 590)), V((0, 1100), (0.28, 1030)), V((0, 2350), (0.28, 2280))],
    [V((0, 95), (0.28, 125)), V((0, 145), (0.28, 175)), V((0, 225), (0.28, 245))],
    breath=0.075, growl=0.12, attack=0.007, release=0.15, sustain_curve=0.45, gain=0.8, seed=24))

save("kurama_genjuro/death", voice(
    1.40, [(0, 126), (0.5, 106), (1.0, 82), (1.4, 60)],
    [V((0, 560), (0.7, 500), (1.4, 430)),
     V((0, 960), (0.7, 900), (1.4, 780)),
     V((0, 2300), (0.7, 2220), (1.4, 2100))],
    [V((0, 100), (1.4, 140)), V((0, 150), (1.4, 190)), V((0, 230), (1.4, 260))],
    breath=0.06, growl=0.26, vib=0.010, attack=0.02, release=0.4, sustain_curve=0.5, gain=0.95, seed=25))
