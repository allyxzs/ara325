#!/usr/bin/env python3
"""Gera os assets do ARA 325 com PIL (replica os esquemas em Python).

- assets/demo.gif: 6 quadros da difusão do calor 2D (placa 60x40,
  ponto quente no centro, r = 0.2), 480x320.
- assets/print.png: campo de Laplace 82x56 (topo sin(pi*x), SOR),
  820x560.

Uso: python3 tools/make_gifs.py
"""

import math
import os

from PIL import Image

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(BASE, "assets")

# Azul escuro -> azul claro -> amarelo -> laranja -> vermelho.
STOPS = [(31, 58, 147), (46, 134, 193), (241, 196, 15), (230, 126, 34), (192, 57, 43)]


def color_map(t):
    """t em [0, 1] -> (r, g, b)."""
    t = max(0.0, min(1.0, t))
    pos = t * (len(STOPS) - 1)
    k = min(len(STOPS) - 2, int(pos))
    f = pos - k
    return tuple(
        round(STOPS[k][c] + f * (STOPS[k + 1][c] - STOPS[k][c])) for c in range(3)
    )


def render_heatmap(grid, w_px, h_px):
    """grade[n][n] de floats -> imagem RGB com o mapa de cores."""
    n = len(grid)
    lo = min(min(linha) for linha in grid)
    hi = max(max(linha) for linha in grid)
    img = Image.new("RGB", (w_px, h_px))
    px = img.load()
    cw = w_px / n
    ch = h_px / n
    for i in range(n):
        for j in range(n):
            f = 0.0 if hi - lo < 1e-12 else (grid[i][j] - lo) / (hi - lo)
            cor = color_map(f)
            x0 = int(i * cw)
            x1 = int((i + 1) * cw)
            # j = 0 é y = 0 (embaixo); na imagem o y cresce para baixo.
            y0 = int((n - 1 - j) * ch)
            y1 = int((n - j) * ch)
            for xx in range(x0, x1):
                for yy in range(y0, y1):
                    px[xx, yy] = cor
    return img


def calor2d_frames():
    """Difusão do calor 2D: grade 60x40, ponto quente no centro, r = 0.2."""
    n = 60
    r = 0.2
    u = [[0.0] * n for _ in range(n)]
    u[n // 2][n // 2] = 1.0
    passos = [0, 25, 60, 120, 250, 400]
    quadros = []
    passo_atual = 0
    for alvo in passos:
        while passo_atual < alvo:
            novo = [[0.0] * n for _ in range(n)]
            for i in range(1, n - 1):
                for j in range(1, n - 1):
                    novo[i][j] = u[i][j] + r * (
                        u[i + 1][j] + u[i - 1][j] + u[i][j + 1] + u[i][j - 1]
                        - 4 * u[i][j]
                    )
            u = novo
            passo_atual += 1
        quadros.append(render_heatmap(u, 480, 320))
    return quadros


def laplace_field():
    """Laplace 82x56 com topo sin(pi*x), resolvido por SOR."""
    n = 82
    dx = 1.0 / (n - 1)
    u = [[0.0] * n for _ in range(n)]
    for i in range(n):
        u[i][n - 1] = math.sin(math.pi * i * dx)
    omega = 2.0 / (1.0 + math.sin(math.pi / (n - 1)))
    for _ in range(2000):
        maior = 0.0
        for i in range(1, n - 1):
            for j in range(1, n - 1):
                alvo = (u[i - 1][j] + u[i + 1][j] + u[i][j - 1] + u[i][j + 1]) / 4.0
                delta = omega * (alvo - u[i][j])
                u[i][j] += delta
                maior = max(maior, abs(delta))
        if maior < 1e-4:
            break
    return u


def main():
    os.makedirs(ASSETS, exist_ok=True)

    quadros = calor2d_frames()
    gif_path = os.path.join(ASSETS, "demo.gif")
    quadros[0].save(
        gif_path, save_all=True, append_images=quadros[1:], duration=400, loop=0
    )
    print("demo.gif:", os.path.getsize(gif_path), "bytes")

    campo = laplace_field()
    img = render_heatmap(campo, 820, 560)
    png_path = os.path.join(ASSETS, "print.png")
    img.save(png_path)
    print("print.png:", os.path.getsize(png_path), "bytes")


if __name__ == "__main__":
    main()
