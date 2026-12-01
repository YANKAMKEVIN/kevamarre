#!/usr/bin/env python3
"""Synthétise la banque de sons du jeu (aucun échantillon tiers) : python3 outils/sons.py

Tout est produit par calcul : notes de marimba, cloches, bois frappé, cliquets, et une boucle
de musique de port. Sortie : composeApp/src/commonMain/composeResources/files/sons/*.wav
(mono, 16 bits, 22 050 Hz).
"""
import os
import wave

import numpy as np

SR = 22050
OUT = os.path.join(os.path.dirname(__file__), "..", "composeApp", "src", "commonMain", "composeResources", "files", "sons")
rng = np.random.default_rng(7)


def t(seconds):
    return np.arange(int(SR * seconds)) / SR


def env(x, attack=0.004, decay=6.0):
    """Attaque courte puis extinction exponentielle."""
    n = len(x)
    time = np.arange(n) / SR
    a = np.minimum(1.0, time / attack)
    return x * a * np.exp(-decay * time)


def marimba(freq, seconds=0.5, decay=9.0):
    x = t(seconds)
    tone = np.sin(2 * np.pi * freq * x) + 0.35 * np.sin(2 * np.pi * freq * 4.0 * x) * np.exp(-30 * x)
    tone += 0.12 * np.sin(2 * np.pi * freq * 9.2 * x) * np.exp(-60 * x)
    return env(tone, 0.002, decay)


def bell(freq, seconds=0.6, decay=7.0):
    x = t(seconds)
    tone = sum(a * np.sin(2 * np.pi * freq * r * x) for r, a in ((1, 1.0), (2.76, 0.4), (5.4, 0.2), (8.9, 0.1)))
    return env(tone, 0.002, decay)


def noise(seconds, decay=40.0, lowpass=0.0):
    x = rng.uniform(-1, 1, int(SR * seconds))
    if lowpass > 0:
        k = np.exp(-2 * np.pi * lowpass / SR)
        y = np.zeros_like(x)
        acc = 0.0
        for i, v in enumerate(x):
            acc = (1 - k) * v + k * acc
            y[i] = acc
        x = y * 3
    return env(x, 0.001, decay)


def thud(freq, seconds=0.16, decay=28.0, drop=0.5):
    x = t(seconds)
    f = freq * (1 - drop * (1 - np.exp(-25 * x)))
    return env(np.sin(2 * np.pi * np.cumsum(f) / SR), 0.002, decay)


def mix(length, *parts):
    """parts : (début en secondes, signal, volume)."""
    out = np.zeros(int(SR * length))
    for start, sig, gain in parts:
        i = int(SR * start)
        n = min(len(sig), len(out) - i)
        if n > 0:
            out[i : i + n] += sig[:n] * gain
    return out


def save(name, x, peak=0.85, loop=False):
    x = x / max(1e-9, np.max(np.abs(x))) * peak
    if not loop:
        fade = min(len(x), int(SR * 0.004))
        x[-fade:] *= np.linspace(1, 0, fade)
    data = (x * 32767).astype("<i2")
    os.makedirs(OUT, exist_ok=True)
    with wave.open(os.path.join(OUT, name + ".wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(data.tobytes())
    print(f"{name}.wav  {len(x) / SR:.2f} s")


def note(semitones_from_a4):
    return 440.0 * 2 ** (semitones_from_a4 / 12)


# Do majeur pentatonique : do ré mi sol la (C5 = +3 demi-tons au-dessus de la4).
C5, D5, E5, G5, A5, C6, E6, G6, C7 = (note(n) for n in (3, 5, 7, 10, 12, 15, 19, 22, 27))


def effects():
    save("interface", mix(0.07, (0, marimba(G5 * 2, 0.07, 45), 1.0)), 0.5)
    save("prise", mix(0.12, (0, thud(260, 0.1, 35, 0.3), 1.0), (0, noise(0.05, 70, 1800), 0.5)), 0.6)
    save("amarrage", mix(0.2, (0, thud(170, 0.18, 24, 0.45), 1.0), (0, noise(0.04, 90, 2500), 0.6), (0.01, marimba(C5 / 2, 0.18, 22), 0.5)), 0.8)
    save("refus", mix(0.22, (0, thud(120, 0.1, 30, 0.2), 1.0), (0.09, thud(98, 0.12, 30, 0.2), 0.9)), 0.7)
    clicks = [(i * 0.055, noise(0.03, 110, 3200), 0.9 - i * 0.15) for i in range(4)]
    save("cabestan", mix(0.3, *clicks, (0, thud(140, 0.25, 12, 0.1), 0.35)), 0.7)
    links = [(i * 0.045, bell(2100 + 370 * ((i * 5) % 7), 0.25, 22), 0.6) for i in range(7)]
    save("chaine", mix(0.6, *links, (0.3, thud(150, 0.2, 22, 0.4), 0.8)), 0.7)
    for i, f in enumerate((C5, D5, E5, G5, A5)):
        save(f"libere_{i}", mix(0.5, (0, marimba(f, 0.5, 8), 1.0), (0.03, bell(f * 2, 0.45, 10), 0.35), (0, noise(0.05, 80, 3000), 0.15)), 0.8)
    for i, f in enumerate((E6, G6, C7)):
        save(f"etoile_{i}", mix(0.55, (0, bell(f, 0.55, 8), 1.0), (0, marimba(f / 2, 0.3, 14), 0.4)), 0.7)
    fanfare = [(i * 0.11, marimba(f, 0.6, 6), 1.0) for i, f in enumerate((C5, E5, G5, C6))]
    fanfare += [(0.44, bell(C6, 0.9, 4), 0.5), (0.44, marimba(E5, 0.8, 5), 0.6), (0.44, marimba(G5, 0.8, 5), 0.6)]
    save("victoire", mix(1.4, *fanfare), 0.85)
    sparkle = [(i * 0.05, bell(f, 0.5, 9), 0.7) for i, f in enumerate((C6, E6, G6, C7, E6 * 2, G6 * 2, C7 * 2))]
    save("coffre", mix(1.2, (0, thud(130, 0.2, 18, 0.4), 0.9), *[(0.12 + s, sig, g) for s, sig, g in sparkle], (0.5, bell(C6, 0.7, 5), 0.5)), 0.85)


def music():
    """Boucle de 8 mesures, calme : arpèges de marimba, basse ronde, nappe douce."""
    bpm = 84
    beat = 60 / bpm
    bars = 8
    length = bars * 4 * beat
    chords = [(-9, (C5, E5, G5, C6)), (-12, (A5 / 2, C5, E5, A5)), (-16, (C5, G5, A5, C6)), (-14, (D5, G5, G5 * 1.26, D5 * 2))]
    parts = []
    for bar in range(bars):
        root, tones = chords[bar % 4]
        start = bar * 4 * beat
        bass = note(root - 12)
        x = t(4 * beat)
        pad = (np.sin(2 * np.pi * bass * x) + 0.5 * np.sin(2 * np.pi * bass * 2 * x)) * np.sin(np.pi * x / (4 * beat)) ** 0.6
        parts.append((start, pad, 0.32))
        pattern = (0, 1, 2, 3, 2, 1, 2, 3) if bar % 2 == 0 else (0, 2, 1, 3, 2, 3, 1, 2)
        for i, k in enumerate(pattern):
            swing = 0.03 if i % 2 else 0.0
            parts.append((start + i * beat / 2 + swing, marimba(tones[k], 0.9, 4.5), 0.42 if i % 4 else 0.55))
        if bar % 2 == 1:
            parts.append((start + 3 * beat, bell(tones[3] * 2, 1.2, 3.5), 0.12))
    x = mix(length + 1.5, *parts)
    # La queue de la dernière mesure est repliée sur le début : la boucle se referme sans clic.
    n = int(SR * length)
    x[: len(x) - n] += x[n:]
    save("musique", x[:n], 0.6, loop=True)


if __name__ == "__main__":
    effects()
    music()
