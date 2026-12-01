#!/usr/bin/env python3
"""Banque de sons de Rouages, synthétisée hors ligne (déterministe).

    python3 outils/sons.py      # régénère composeApp/src/commonMain/composeResources/files/sons/*.wav

Le jeu lit ces fichiers avec les lecteurs du système (SoundPool, AVAudioEngine) : aucune synthèse en
direct, donc aucun coût processeur pendant la partie. Tout est en gamme pentatonique de do : les sons
du plateau tombent juste sur la musique.
"""
import pathlib
import wave

import numpy as np

RATE = 44100
MUSIC_RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "composeApp/src/commonMain/composeResources/files/sons"
RNG = np.random.default_rng(2026)


def hz(midi: float) -> float:
    return 440.0 * 2 ** ((midi - 69) / 12)


def t(seconds: float, rate: int = RATE) -> np.ndarray:
    return np.arange(int(seconds * rate)) / rate


def lamelle(midi: float, seconds: float = 0.5, rate: int = RATE) -> np.ndarray:
    """Lamelle de sanza : attaque nette, fondamentale ronde, un harmonique qui s'éteint vite."""
    x = t(seconds, rate)
    f = hz(midi)
    body = np.sin(2 * np.pi * f * x) * np.exp(-x * 7)
    ring = 0.35 * np.sin(2 * np.pi * f * 3.01 * x) * np.exp(-x * 22)
    click = 0.25 * np.sin(2 * np.pi * f * 6.3 * x) * np.exp(-x * 90)
    return (body + ring + click) * np.minimum(1, x * 400)


def bruit(seconds: float, rate: int = RATE) -> np.ndarray:
    return RNG.uniform(-1, 1, int(seconds * rate))


def passe_bas(x: np.ndarray, alpha: float) -> np.ndarray:
    y = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc += alpha * (v - acc)
        y[i] = acc
    return y


def pose(mix: np.ndarray, sound: np.ndarray, at: float, gain: float = 1.0, rate: int = RATE, boucle: bool = False) -> None:
    start = int(at * rate)
    end = start + len(sound)
    if end <= len(mix):
        mix[start:end] += sound * gain
    elif boucle:
        head = len(mix) - start
        mix[start:] += sound[:head] * gain
        mix[: len(sound) - head] += sound[head:] * gain
    else:
        mix[start:] += sound[: len(mix) - start] * gain


def ecrire(name: str, samples: np.ndarray, peak: float = 0.85, rate: int = RATE) -> None:
    samples = samples / max(1e-9, np.max(np.abs(samples))) * peak
    fade = min(len(samples) // 4, int(0.004 * rate))
    if name != "musique":
        samples[-fade:] *= np.linspace(1, 0, fade)
    data = (samples * 32767).astype("<i2")
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(rate)
        w.writeframes(data.tobytes())


def metal(f: float, seconds: float, decay: float) -> np.ndarray:
    """Choc de métal : partiels inharmoniques (comme une plaque) qui s'éteignent vite."""
    x = t(seconds)
    out = np.zeros_like(x)
    for k, (ratio, gain) in enumerate(((1.0, 1.0), (2.76, 0.5), (5.4, 0.3), (8.93, 0.15))):
        out += gain * np.sin(2 * np.pi * f * ratio * x) * np.exp(-x * decay * (1 + k * 0.8))
    return out * np.minimum(1, x * 800)


def roue_posee() -> None:
    """Une roue se pose sur son axe : un « clac » de laiton net, puis un petit cliquet."""
    mix = np.zeros(int(0.25 * RATE))
    pose(mix, metal(880, 0.2, 30), 0.0)
    pose(mix, metal(1320, 0.08, 60), 0.05, 0.4)
    ecrire("pose", mix, 0.65)


def retire() -> None:
    """Une roue revient dans la boîte : le même métal, plus grave et plus doux."""
    mix = np.zeros(int(0.22 * RATE))
    pose(mix, metal(520, 0.2, 34), 0.0)
    ecrire("retire", mix, 0.5)


def cliquetis() -> None:
    """La manivelle donne un élan : un rochet qui cliquette et ralentit."""
    mix = np.zeros(int(0.9 * RATE))
    at = 0.0
    gap = 0.05
    while at < 0.8:
        pose(mix, metal(2100, 0.03, 140) + 0.4 * passe_bas(bruit(0.03), 0.5) * np.exp(-t(0.03) * 200), at, 0.7)
        at += gap
        gap *= 1.12
    ecrire("cliquetis", mix, 0.5)


def cloche_son(f: float, seconds: float, fausse: bool) -> np.ndarray:
    """Cloche : partiels de cloche (hum, prime, tierce, quinte, octave) ; fausse, ils sont désaccordés et battent."""
    x = t(seconds)
    partiels = ((0.5, 0.4), (1.0, 1.0), (1.2, 0.5), (1.5, 0.35), (2.0, 0.45), (2.6, 0.2))
    out = np.zeros_like(x)
    for ratio, gain in partiels:
        r = ratio * (1.0 + (0.035 if fausse and ratio > 1 else 0.0))
        out += gain * np.sin(2 * np.pi * f * r * x) * np.exp(-x * (2.2 + ratio * 1.4))
        if fausse:
            out += 0.6 * gain * np.sin(2 * np.pi * f * r * 1.02 * x) * np.exp(-x * (3 + ratio))
    return out * np.minimum(1, x * 600)


def cloches() -> None:
    """La cloche sonne juste (do aigu, clair) ou à l'envers (désaccordée, qui grince un peu)."""
    ecrire("cloche", cloche_son(hz(84), 1.4, False), 0.75)
    ecrire("cloche_fausse", cloche_son(hz(78), 0.9, True), 0.6)


def coince() -> None:
    """Le mécanisme se bloque : un « clonc » sourd, puis un frottement bref. Pas agressif."""
    x = t(0.4)
    f = 140 * np.exp(-x * 9) + 60
    phase = 2 * np.pi * np.cumsum(f) / RATE
    frottement = passe_bas(bruit(0.4), 0.15) * np.exp(-x * 9) * (0.6 + 0.4 * np.sin(2 * np.pi * 34 * x))
    ecrire("coince", np.sin(phase) * np.exp(-x * 12) + 0.5 * frottement, 0.7)


def refus() -> None:
    """Geste refusé : un « toc » sourd et court."""
    x = t(0.18)
    f = 220 * np.exp(-x * 12) + 120
    phase = 2 * np.pi * np.cumsum(f) / RATE
    ecrire("refus", np.sin(phase) * np.exp(-x * 22), 0.55)


def annuler() -> None:
    """Retour en arrière : deux notes qui redescendent."""
    mix = np.zeros(int(0.34 * RATE))
    pose(mix, lamelle(76, 0.2), 0.0)
    pose(mix, lamelle(72, 0.26), 0.08)
    ecrire("annuler", mix, 0.6)


def indice() -> None:
    """Indice : trois notes claires qui scintillent."""
    mix = np.zeros(int(0.55 * RATE))
    for i, midi in enumerate((84, 88, 91)):
        pose(mix, lamelle(midi, 0.4), i * 0.07, 0.8)
    ecrire("indice", mix, 0.55)


def interface() -> None:
    """Bouton : un « toc » de bois, discret."""
    x = t(0.07)
    ecrire("interface", np.sin(2 * np.pi * 620 * x) * np.exp(-x * 70) + 0.3 * np.sin(2 * np.pi * 1500 * x) * np.exp(-x * 120), 0.45)


def victoire() -> None:
    """Victoire : un arpège qui grimpe et se pose sur un accord."""
    mix = np.zeros(int(1.5 * RATE))
    for i, midi in enumerate((72, 76, 79, 84)):
        pose(mix, lamelle(midi, 0.6), i * 0.1)
    for midi in (72, 76, 79, 84, 88):
        pose(mix, lamelle(midi, 1.0), 0.46, 0.6)
    ecrire("victoire", mix, 0.8)


def echec() -> None:
    """Échec : deux notes douces qui descendent. Pas de son punitif."""
    mix = np.zeros(int(0.8 * RATE))
    pose(mix, lamelle(67, 0.5), 0.0)
    pose(mix, lamelle(63, 0.6), 0.18)
    ecrire("echec", mix, 0.6)


def coffre() -> None:
    """Coffre : une pluie de notes vers l'aigu."""
    mix = np.zeros(int(1.4 * RATE))
    for i, midi in enumerate((72, 76, 79, 84, 88, 91, 96)):
        pose(mix, lamelle(midi, 0.7), i * 0.06, 0.9 - i * 0.05)
    pose(mix, lamelle(84, 0.8), 0.5, 0.5)
    pose(mix, lamelle(96, 0.8), 0.5, 0.4)
    ecrire("coffre", mix, 0.8)


def etoiles() -> None:
    """Étoiles : trois carillons de plus en plus hauts."""
    for i, midi in enumerate((79, 84, 88)):
        mix = np.zeros(int(0.6 * RATE))
        pose(mix, lamelle(midi, 0.55), 0.0)
        pose(mix, lamelle(midi + 12, 0.5), 0.03, 0.4)
        ecrire(f"etoile_{i}", mix, 0.7)


def musique() -> None:
    """Musique d'ambiance : huit mesures qui bouclent sans couture, sanza, basse ronde et shaker léger."""
    tempo = 100
    beat = 60 / tempo
    bars = 8
    total = bars * 4 * beat
    mix = np.zeros(int(total * MUSIC_RATE))
    chords = [(48, (60, 64, 67)), (45, (60, 64, 69)), (41, (60, 65, 69)), (43, (62, 67, 71))] * 2
    motif = [(0, 2), (0.75, 1), (1.5, 2), (2, 0), (2.75, 1), (3.5, 2)]
    melody = [
        [(0, 76), (1, 79), (1.5, 81), (3, 79)],
        [(0, 76), (1.5, 72), (2.5, 74), (3, 76)],
        [(0, 77), (1, 81), (1.5, 84), (3, 81)],
        [(0, 79), (1.5, 74), (2.5, 79), (3.5, 74)],
        [(0, 84), (0.75, 81), (1.5, 79), (3, 76)],
        [(0, 76), (1, 72), (2, 69), (3, 72)],
        [(0, 77), (1, 81), (2, 77), (3, 72)],
        [(0, 74), (1, 79), (2, 74), (3, 67)],
    ]
    for bar, (bass, chord) in enumerate(chords):
        start = bar * 4 * beat
        for at in (0, 1.5, 2.5):
            x = t(beat * 1.2, MUSIC_RATE)
            note = np.sin(2 * np.pi * hz(bass) * x) * np.exp(-x * 4) * np.minimum(1, x * 200)
            pose(mix, note, start + at * beat, 0.55, MUSIC_RATE, True)
        for at, k in motif:
            pose(mix, lamelle(chord[k], 0.5, MUSIC_RATE), start + at * beat, 0.3, MUSIC_RATE, True)
        for at, midi in melody[bar]:
            pose(mix, lamelle(midi, 0.7, MUSIC_RATE), start + at * beat, 0.42, MUSIC_RATE, True)
        for eighth in range(8):
            x = t(0.05, MUSIC_RATE)
            sh = (bruit(0.05, MUSIC_RATE) - passe_bas(bruit(0.05, MUSIC_RATE), 0.3)) * np.exp(-x * 70)
            pose(mix, sh, start + eighth * beat / 2, 0.1 if eighth % 2 else 0.05, MUSIC_RATE, True)
    ecrire("musique", mix, 0.6, MUSIC_RATE)


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob("*.wav"):
        old.unlink()
    for build in (roue_posee, retire, cliquetis, cloches, coince, refus, annuler, indice, interface, victoire, echec, coffre, etoiles, musique):
        build()
    print(f"{len(list(OUT.glob('*.wav')))} sons écrits dans {OUT}")
