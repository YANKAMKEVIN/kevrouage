#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Rouages, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est le visage d'Adjo, la souris horlogère (le même dessin que dans le jeu, voir
ui/components/Mascot.kt), en gros plan : pas de texte, lisible à 48 px. La variante de fin d'année
(foulard rouge, étoile dorée) est rendue à côté, dans vitrine/.
"""
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets"
VITRINE = ROOT / "vitrine"

INK = "#43281A"
GLASS = "#23344A"
FUR = "#B09A88"
FUR_DARK = "#6B5446"
MUZZLE = "#E4D3C3"
EAR = "#E8A9A0"
NOSE = "#D9707A"
WAX = "#E9812F"
WAX_DEEP = "#9A4A12"
ACTION = "#3550A8"
ACTION_LIGHT = "#5B78D0"
SAND = "#F8EED9"


def adjo(saison: bool = False) -> str:
    """Visage d'Adjo dans un repère de 100 x 100 (mêmes cotes que Mascot.kt, humeur joyeuse, sans le corps)."""
    wax, wax_deep, dot, dot_in = (WAX, WAX_DEEP, ACTION, WAX)
    if saison:
        wax, wax_deep, dot, dot_in = ("#B8262E", "#6E1015", "#FFF3C4", "#1E9450")
    ears = "".join(
        f'<circle cx="{x}" cy="28" r="16" fill="{FUR_DARK}"/><circle cx="{x}" cy="28" r="14.5" fill="{FUR}"/>'
        f'<circle cx="{x}" cy="29" r="9" fill="{EAR}"/>'
        for x in (23, 77)
    )
    dots = "".join(
        f'<circle cx="{x}" cy="{y}" r="2.4" fill="{dot}"/><circle cx="{x}" cy="{y}" r="1.1" fill="{dot_in}"/>'
        for x, y in ((34, 38), (44, 31), (56, 31), (66, 38), (50, 38))
    )
    scarf = (
        f'<path d="M25 47C25 22 75 22 75 47Q50 38 25 47Z" fill="{wax}"/>{dots}'
        f'<path d="M25 47C25 22 75 22 75 47Q50 38 25 47Z" fill="none" stroke="{wax_deep}" stroke-width="1.4"/>'
        f'<ellipse cx="43.5" cy="21.5" rx="5.5" ry="4.5" fill="{wax}"/><ellipse cx="56.5" cy="21.5" rx="5.5" ry="4.5" fill="{wax}"/>'
        f'<circle cx="50" cy="23" r="3.2" fill="{wax_deep}"/>'
    )
    if saison:
        scarf += '<path d="M50 19l1.2 2.6 2.8.3-2.1 1.9.6 2.8-2.5-1.4-2.5 1.4.6-2.8-2.1-1.9 2.8-.3z" fill="#FFC53D"/>'
    whiskers = "".join(
        f'<path d="M{50 + s * 9} 61L{50 + s * 22} {59 + d * 2}" stroke="{FUR_DARK}" stroke-width=".9" stroke-linecap="round"/>'
        for s in (-1, 1)
        for d in (-1.5, 2)
    )
    face = (
        f'<circle cx="40" cy="52" r="3.6" fill="{INK}"/><circle cx="38.7" cy="50.7" r="1.26" fill="#fff"/>'
        f'<circle cx="61" cy="51" r="9.5" fill="{GLASS}" opacity=".28"/>'
        f'<circle cx="61" cy="51" r="5.2" fill="{INK}"/><circle cx="59.2" cy="49.2" r="1.8" fill="#fff"/>'
        f'<path d="M70 48L76 45" stroke="{INK}" stroke-width="2" stroke-linecap="round"/>'
        f'<circle cx="61" cy="51" r="9.5" fill="none" stroke="{INK}" stroke-width="2.6"/>'
        f'<ellipse cx="50" cy="60" rx="3.5" ry="2.5" fill="{NOSE}"/>'
        + whiskers
        + f'<path d="M44 64.5Q50 70.5 56 64.5" stroke="{INK}" stroke-width="2.2" fill="none" stroke-linecap="round"/>'
    )
    return (
        '<ellipse cx="50" cy="84" rx="26" ry="4" fill="#160A20" opacity=".22"/>'
        + ears
        + f'<circle cx="50" cy="52" r="27" fill="{FUR_DARK}"/><circle cx="50" cy="52" r="25.5" fill="{FUR}"/>'
        f'<circle cx="50" cy="63" r="12" fill="{MUZZLE}"/>'
        + scarf
        + face
    )


def fond(shape: str) -> str:
    """Fond indigo en dégradé, avec un halo clair derrière Adjo."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{ACTION_LIGHT}"/><stop offset="1" stop-color="{ACTION}"/></radialGradient></defs>'
        + shape
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Adjo centrée, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{adjo(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + pose(1.0, saison, -2))


def premier_plan() -> str:
    """Icône adaptative : Adjo dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(pose(0.66, dy=-1))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Adjo seule, dans le disque central du canevas."""
    return svg(pose(0.6, dy=-1))


def plein(inner_scale: float = 0.92) -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>') + pose(inner_scale, dy=-1))


def rendre(jobs: list[tuple[str, int, pathlib.Path]]) -> None:
    with tempfile.TemporaryDirectory() as tmp:
        plan = []
        for i, (markup, size, out) in enumerate(jobs):
            plan.append({"svg": markup, "taille": size, "sortie": f"{tmp}/{i}.png"})
        spec = pathlib.Path(tmp) / "travaux.json"
        spec.write_text(json.dumps(plan))
        subprocess.run(["node", str(ROOT / "outils/rendre.js"), str(spec)], check=True)
        for i, (_, _, out) in enumerate(jobs):
            out.parent.mkdir(parents=True, exist_ok=True)
            image = Image.open(f"{tmp}/{i}.png").convert("RGBA")
            if out.suffix == ".webp":
                image.save(out, "WEBP", quality=92, method=6)
            elif out.name.startswith("AppIcon"):
                flat = Image.new("RGB", image.size, ACTION)
                flat.paste(image, mask=image.split()[3])
                flat.save(out, "PNG", optimize=True)
            else:
                image.save(out, "PNG", optimize=True)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

LOGO = ROOT / "outils/icone-vitrine.webp"


def logo_vitrine() -> None:
    """L'icône du lanceur (Android, iOS, vitrine) : le logo peint choisi pour la vitrine, en pleine icône.

    Sur Android, il remplit tout le premier plan adaptatif (108 dp) : le lanceur n'en montre que le centre.
    """
    logo = Image.open(LOGO).convert("RGB")
    for name, k in DENSITIES.items():
        out = RES / f"mipmap-{name}/ic_launcher_foreground.webp"
        logo.resize((round(108 * k),) * 2, Image.LANCZOS).save(out, "WEBP", quality=92, method=6)
    logo.resize((1024, 1024), Image.LANCZOS).save(IOS / "AppIcon.appiconset/AppIcon-512@2x.png", "PNG", optimize=True)
    for size in (512, 48):
        logo.resize((size, size), Image.LANCZOS).save(VITRINE / f"icone-{size}.png", "PNG", optimize=True)


if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    rendre(jobs)
    logo_vitrine()
    print(f"{len(jobs)} images écrites")
