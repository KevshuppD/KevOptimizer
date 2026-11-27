#!/usr/bin/env python3
"""Genera el icono del launcher en pixel art: una K dentro de un medidor de rendimiento (arco abierto abajo).

Escribe res/drawable/ic_launcher_{bg,fg,mono}.xml. No editar los XML a mano: cambiar los colores aquí y ejecutar
    python3 tools/gen_logo.py
Colores = tema por defecto (Cyberpunk Rosa, ver themes.md).
"""
import math, os

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res", "drawable")
PINK, VIOLET, CYAN, BG = "#FF4081", "#B388FF", "#18FFFF", "#08090F"
N = 20           # cuadrícula N x N
SIZE = 52        # dp que ocupa el dibujo (zona segura del icono adaptativo: 66 dp)
CELL = SIZE / N
OFF = (108 - SIZE) / 2
OFF_Y = OFF + CELL  # baja un bloque: el arco abierto deja la masa visual arriba

# K de 6 x 7 bloques: P = trazo rosa, C = brazo inferior cian
K = ["PP..PP", "PP.PP.", "PPPP..", "PPP...", "PPCC..", "PP.CC.", "PP..CC"]


def mix(a, b, t):
    A = [int(a[i:i + 2], 16) for i in (1, 3, 5)]; B = [int(b[i:i + 2], 16) for i in (1, 3, 5)]
    return "#%02X%02X%02X" % tuple(round(A[i] * (1 - t) + B[i] * t) for i in range(3))


cells = {}
c = N / 2
for y in range(N):
    for x in range(N):
        d = math.hypot(x + .5 - c, y + .5 - c)
        ang = math.degrees(math.atan2(y + .5 - c, x + .5 - c))
        if 6.9 <= d <= 8.9 and not (40 <= ang <= 140):          # hueco abajo (270 grados de arco)
            t = min(1, max(0, ((x - y) / N + .5)))               # degradado rosa (abajo izq.) a violeta (arriba der.)
            cells[(x, y)] = mix(PINK, VIOLET, t)
for ry, row in enumerate(K):
    for rx, ch in enumerate(row):
        if ch != ".":
            cells[(7 + rx, 6 + ry)] = PINK if ch == "P" else CYAN


def paths(colour_of):
    by = {}
    for (x, y), col in cells.items():
        col = colour_of(col)
        by.setdefault(col, []).append(f"M{OFF + x * CELL:.2f},{OFF_Y + y * CELL:.2f}h{CELL:.2f}v{CELL:.2f}h-{CELL:.2f}z")
    return "".join(f'    <path android:fillColor="{k}" android:pathData="{"".join(v)}" />\n' for k, v in by.items())


HEAD = '<?xml version="1.0" encoding="utf-8"?>\n<!-- Generado por tools/gen_logo.py: no editar a mano -->\n'
VEC = '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n'


def write(name, body):
    with open(os.path.join(RES, name), "w") as f:
        f.write(HEAD + VEC + body + "</vector>\n")


write("ic_launcher_bg.xml", f'    <path android:fillColor="{BG}" android:pathData="M0,0h108v108h-108z" />\n')
write("ic_launcher_fg.xml", paths(lambda c: c))
write("ic_launcher_mono.xml", paths(lambda c: "#000000"))
