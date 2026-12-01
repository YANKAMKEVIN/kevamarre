#!/usr/bin/env python3
"""Fabrique les sources SVG des icônes (deux propositions) : python3 outils/icones.py

Sortie dans outils/icones/ : icone-pince.svg (la mascotte, proposition retenue par défaut),
icone-noeud.svg (cordages noués sur une bitte), et leurs calques pour l'icône adaptative Android.
Les PNG sont ensuite rendus par outils/icones.mjs.
"""
import os

OUT = os.path.join(os.path.dirname(__file__), "icones")
SEA = ("#4BD3C7", "#1787A0")
CORAL, CORAL_DEEP, INK = "#FF6B4A", "#CF3F25", "#14212E"


def defs():
    return f"""<defs>
  <linearGradient id="mer" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{SEA[0]}"/><stop offset="1" stop-color="{SEA[1]}"/></linearGradient>
  <radialGradient id="halo" cx="0.5" cy="0.45" r="0.55"><stop offset="0" stop-color="#FFFFFF" stop-opacity="0.38"/><stop offset="1" stop-color="#FFFFFF" stop-opacity="0"/></radialGradient>
</defs>"""


def sea(size=1024):
    waves = ""
    rows = [(150, 120, 260), (640, 210, 220), (90, 420, 180), (760, 520, 170), (180, 800, 240), (600, 900, 300), (420, 690, 150)]
    for x, y, w in rows:
        d = f"M{x} {y} q{w / 6} -22 {w / 3} 0 t{w / 3} 0 t{w / 3} 0"
        waves += f'<path d="{d}" fill="none" stroke="#FFFFFF" stroke-opacity="0.3" stroke-width="13" stroke-linecap="round"/>'
    return f'<rect width="{size}" height="{size}" fill="url(#mer)"/>{waves}<rect width="{size}" height="{size}" fill="url(#halo)"/>'


def rope(d, color, shade, width=44):
    return (
        f'<path d="{d}" fill="none" stroke="{INK}" stroke-opacity="0.22" stroke-width="{width + 14}" stroke-linecap="round" transform="translate(6 12)"/>'
        f'<path d="{d}" fill="none" stroke="{shade}" stroke-width="{width + 14}" stroke-linecap="round"/>'
        f'<path d="{d}" fill="none" stroke="{color}" stroke-width="{width}" stroke-linecap="round"/>'
        f'<path d="{d}" fill="none" stroke="{shade}" stroke-opacity="0.5" stroke-width="{width}" stroke-dasharray="16 26"/>'
    )


def crab():
    """Pince, dans un repère de 100 x 90 (pinces levées, il tient un cordage)."""
    legs = ""
    for side in (-1, 1):
        for i in range(3):
            y = 60 + i * 7
            legs += f'<line x1="{50 + side * 24}" y1="{y}" x2="{50 + side * (39 + i * 2)}" y2="{y + 9}" stroke="{CORAL_DEEP}" stroke-width="4.6" stroke-linecap="round"/>'
    claws = ""
    for side in (-1, 1):
        cx, cy = 50 + side * 39, 27
        claws += f'<line x1="{50 + side * 27}" y1="54" x2="{cx}" y2="{cy + 7}" stroke="{CORAL_DEEP}" stroke-width="5" stroke-linecap="round"/>'
        claws += f'<circle cx="{cx}" cy="{cy}" r="12.5" fill="{CORAL_DEEP}"/><circle cx="{cx}" cy="{cy - 1}" r="11" fill="{CORAL}"/>'
        claws += f'<path d="M{cx} {cy + 1} L{cx - side * 5.5} {cy - 14} L{cx + side * 5} {cy - 13} Z" fill="{CORAL_DEEP}"/>'
    eyes = ""
    for side in (-1, 1):
        ex = 50 + side * 12
        eyes += f'<line x1="{ex}" y1="40" x2="{ex}" y2="29" stroke="{CORAL_DEEP}" stroke-width="4.6" stroke-linecap="round"/>'
        eyes += f'<circle cx="{ex}" cy="26" r="8.2" fill="#FFFFFF"/><circle cx="{ex + side * 0.6}" cy="26.8" r="3.9" fill="{INK}"/><circle cx="{ex + 1.6}" cy="25.2" r="1.3" fill="#FFFFFF"/>'
    return f"""<g>
  {legs}{claws}
  <ellipse cx="50" cy="61" rx="30" ry="21" fill="{CORAL_DEEP}"/>
  <ellipse cx="50" cy="57.5" rx="30" ry="20.5" fill="{CORAL}"/>
  <ellipse cx="42" cy="46" rx="15" ry="5.5" fill="#FFFFFF" opacity="0.2"/>
  {eyes}
  <path d="M41 59 q9 9 18 0" fill="none" stroke="{INK}" stroke-width="2.8" stroke-linecap="round"/>
  <path d="M36 17 a14 13 0 0 1 28 0 z" fill="#FFFFFF"/>
  <rect x="33" y="15" width="34" height="5.6" rx="2.6" fill="{INK}"/>
  <circle cx="50" cy="4.6" r="3" fill="{CORAL_DEEP}"/>
</g>"""


def pince_foreground(scale, cx=512, cy=512):
    """La mascotte et son cordage, centrés ; [scale] : pixels par unité du repère du crabe."""
    ox, oy = cx - 50 * scale, cy - 47 * scale
    line = f"M{cx - 44.5 * scale} {cy - 22 * scale} Q{cx} {cy - 52 * scale} {cx + 44.5 * scale} {cy - 22 * scale}"
    return rope(line, "#F7B500", "#99700A", 4.6 * scale) + f'<g transform="translate({ox} {oy}) scale({scale})">{crab()}</g>'


def bollard(cx, cy, r):
    return (
        f'<circle cx="{cx + 8}" cy="{cy + 18}" r="{r * 1.5}" fill="{INK}" opacity="0.2"/>'
        f'<circle cx="{cx}" cy="{cy}" r="{r * 1.5}" fill="#7A5130"/><circle cx="{cx}" cy="{cy}" r="{r * 1.36}" fill="#B98350"/>'
        f'<circle cx="{cx}" cy="{cy}" r="{r * 0.9}" fill="none" stroke="#DDAE78" stroke-width="{r * 0.1}"/>'
        f'<circle cx="{cx}" cy="{cy}" r="{r * 1.04}" fill="{INK}"/><circle cx="{cx}" cy="{cy}" r="{r}" fill="#2C4257"/>'
        f'<circle cx="{cx - r * 0.18}" cy="{cy - r * 0.2}" r="{r * 0.5}" fill="#6F8EA6"/>'
    )


def noeud_foreground(s=1.0, cx=512, cy=512):
    def p(x, y):
        return f"{cx + x * s} {cy + y * s}"

    red = f"M{p(-330, -250)} L{p(250, 260)}"
    blue = f"M{p(310, -270)} L{p(-270, 250)}"
    ends = ""
    for (x, y), color, shade in (((-330, -250), CORAL, CORAL_DEEP), ((250, 260), CORAL, CORAL_DEEP), ((310, -270), "#2F7BEB", "#1D4C92"), ((-270, 250), "#2F7BEB", "#1D4C92")):
        ends += bollard(cx + x * s, cy + y * s, 62 * s)
        ends += f'<circle cx="{cx + x * s}" cy="{cy + y * s}" r="{84 * s}" fill="none" stroke="{shade}" stroke-width="{46 * s}"/>'
        ends += f'<circle cx="{cx + x * s}" cy="{cy + y * s}" r="{84 * s}" fill="none" stroke="{color}" stroke-width="{34 * s}"/>'
    return rope(blue, "#2F7BEB", "#1D4C92", 64 * s) + rope(red, CORAL, CORAL_DEEP, 64 * s) + ends


def svg(body, size=1024, clip=""):
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 {size} {size}">{defs()}{clip}{body}</svg>'


def write(name, content):
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, name), "w", encoding="utf-8") as f:
        f.write(content)
    print(name)


if __name__ == "__main__":
    # Icônes pleines (boutique, iOS) : le sujet remplit le carré.
    write("icone-pince.svg", svg(sea() + pince_foreground(8.3, cy=540)))
    write("icone-noeud.svg", svg(sea() + noeud_foreground(1.0)))
    # Calques de l'icône adaptative Android : le sujet tient dans le cercle central (61 % du côté).
    write("fond.svg", svg(sea()))
    write("premier-plan-pince.svg", svg(pince_foreground(5.3, cy=530)))
    write("premier-plan-noeud.svg", svg(noeud_foreground(0.62)))
    # Écran de démarrage Android : le sujet tient dans les deux tiers centraux.
    write("demarrage.svg", svg(pince_foreground(5.6, cy=530)))
    # Écran de démarrage iOS : la mascotte sur la mer, centrée dans un grand carré.
    write("demarrage-ios.svg", svg(f'<rect width="2732" height="2732" fill="{SEA[1]}"/>' + pince_foreground(6.5, 1366, 1366), 2732))
