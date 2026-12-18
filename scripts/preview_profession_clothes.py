"""Prévia 3D das roupas das profissões sobre o modelo do aldeão (Regra 537).

Uso:
  python scripts/preview_profession_clothes.py <roupas> <texturas vanilla de entity/villager> <prévia.png>

Uma coluna por ofício. Linhas: de frente na planície, de frente em outro bioma, de costas. A roupa do bioma sai sem a
cabeça, como no jogo. As texturas vanilla saem do jarro mapeado do loom-cache e não entram no repositório.
"""
import math
import os
import sys

from PIL import Image

SCALE = 5
CELL_W, CELL_H = 120, 215
PITCH = 0.28
BIOMES = ['desert', 'swamp', 'snow', 'taiga', 'savanna', 'jungle']


def faces(u, v, x, y, z, w, h, d, grow=0.0, mirror=False):
    """As seis faces de uma caixa do modelo: canto na textura, tamanho e ponto 3D de cada fração."""
    x0, y0, z0, x1, y1, z1 = x - grow, y - grow, z - grow, x + w + grow, y + h + grow, z + d + grow
    if mirror:
        x0, x1 = x1, x0
    return [
        (u, v + d, d, h, lambda a, b: (x0, y0 + b * (y1 - y0), z1 + a * (z0 - z1))),
        (u + d, v + d, w, h, lambda a, b: (x0 + a * (x1 - x0), y0 + b * (y1 - y0), z0)),
        (u + d + w, v + d, d, h, lambda a, b: (x1, y0 + b * (y1 - y0), z0 + a * (z1 - z0))),
        (u + 2 * d + w, v + d, w, h, lambda a, b: (x1 + a * (x0 - x1), y0 + b * (y1 - y0), z1)),
        (u + d, v, w, d, lambda a, b: (x0 + a * (x1 - x0), y0, z1 + b * (z0 - z1))),
        (u + d + w, v, w, d, lambda a, b: (x0 + a * (x1 - x0), y1, z1 + b * (z0 - z1))),
    ]


# VillagerResemblingModel.getModelData: (faces, giro em x, pivô, peça de cabeça?).
MODEL = [
    (faces(0, 0, -4, -10, -4, 8, 10, 8), 0, (0, 0, 0), True),
    (faces(32, 0, -4, -10, -4, 8, 10, 8, 0.51), 0, (0, 0, 0), True),
    (faces(30, 47, -8, -8, -6, 16, 16, 1), -math.pi / 2, (0, 0, 0), True),
    (faces(24, 0, -1, -1, -6, 2, 4, 2), 0, (0, -2, 0), True),
    (faces(16, 20, -4, 0, -3, 8, 12, 6), 0, (0, 0, 0), False),
    (faces(0, 38, -4, 0, -3, 8, 20, 6, 0.5), 0, (0, 0, 0), False),
    (faces(44, 22, -8, -2, -2, 4, 8, 4), -0.75, (0, 3, -1), False),
    (faces(44, 22, 4, -2, -2, 4, 8, 4, 0, True), -0.75, (0, 3, -1), False),
    (faces(40, 38, -4, 2, -2, 8, 4, 4), -0.75, (0, 3, -1), False),
    (faces(0, 22, -2, 0, -2, 4, 12, 4), 0, (-2, 12, 0), False),
    (faces(0, 22, -2, 0, -2, 4, 12, 4, 0, True), 0, (2, 12, 0), False),
]


def project(point, angle, pivot, yaw):
    x, y, z = point
    s, c = math.sin(angle), math.cos(angle)
    x, y, z = x + pivot[0], y * c - z * s + pivot[1], y * s + z * c + pivot[2]
    s, c = math.sin(yaw), math.cos(yaw)
    x, z = x * c - z * s, x * s + z * c
    s, c = math.sin(PITCH), math.cos(PITCH)
    return x, y * c - z * s, y * s + z * c


def draw(canvas, layers, cx, cy, yaw):
    """Desenha as camadas (imagem, sem a cabeça?) em projeção ortogonal; a de cima vence no empate."""
    depth = {}
    steps = int(SCALE * 1.5) + 1
    for image, headless in layers:
        pixels = image.load()
        for sides, angle, pivot, is_head in MODEL:
            if is_head and headless:
                continue
            for index, (u, v, w, h, place) in enumerate(sides):
                shade = (0.78, 0.96, 0.78, 0.9, 1.0, 0.6)[index]
                for tv in range(h):
                    for tu in range(w):
                        if u + tu > 63 or v + tv > 63:
                            continue
                        r, g, b, a = pixels[u + tu, v + tv]
                        if a < 26:
                            continue
                        color = (int(r * shade), int(g * shade), int(b * shade), 255)
                        for i in range(steps):
                            for j in range(steps):
                                x, y, z = project(place((tu + (i + 0.5) / steps) / w, (tv + (j + 0.5) / steps) / h),
                                                  angle, pivot, yaw)
                                at = (int(cx + x * SCALE), int(cy + y * SCALE))
                                if z <= depth.get(at, 1e9) + 0.05 and 0 <= at[0] < canvas.width and 0 <= at[1] < canvas.height:
                                    depth[at] = min(z, depth.get(at, 1e9))
                                    canvas.putpixel(at, color)


def main(argv):
    if len(argv) != 4:
        print(__doc__)
        return 2
    clothes, vanilla, out = argv[1:]
    names = sorted(name[:-4] for name in os.listdir(clothes) if name.endswith('.png'))
    canvas = Image.new('RGBA', (CELL_W * len(names), CELL_H * 3), (124, 152, 118, 255))
    body = Image.open(os.path.join(vanilla, 'villager.png')).convert('RGBA')
    for i, name in enumerate(names):
        cloth = Image.open(os.path.join(clothes, name + '.png')).convert('RGBA')
        for row, (yaw, biome) in enumerate(((0.5, 'plains'), (-0.6, BIOMES[i % 6]), (math.pi - 0.5, 'plains'))):
            kind = Image.open(os.path.join(vanilla, 'type', biome + '.png')).convert('RGBA')
            draw(canvas, [(body, False), (kind, True), (cloth, False)],
                 CELL_W * i + CELL_W // 2, CELL_H * row + 66, yaw)
    canvas.save(out)
    print(' '.join(names))
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
