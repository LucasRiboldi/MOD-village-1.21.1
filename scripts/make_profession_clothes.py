"""Roupas das profissões do mod, no molde 64x64 do aldeão (Regra 537, ADR-086).

Uso:
  python scripts/make_profession_clothes.py <pasta de saída>

A prévia 3D sai de scripts/preview_profession_clothes.py. Cada peça do modelo é uma faixa que dá a volta no corpo: lado
direito, frente, lado esquerdo e costas. A camada é de recorte: o pixel é opaco ou não existe.
"""
import math
import os
import sys

from PIL import Image

# Cada material tem quatro tons: luz, meio, sombra e fundo.
MAT = {
    'leather': ('#c08a4e', '#a8703a', '#8a5a2c', '#6e4522'),
    'darkleather': ('#8e6236', '#76502a', '#5c3c1e', '#422a14'),
    'steel': ('#dfe4ea', '#b8bec6', '#8f969f', '#656c75'),
    'grey': ('#a4a4a2', '#8a8a8a', '#717173', '#58585c'),
    'brick': ('#d4704f', '#ba543a', '#98402b', '#74301f'),
    'mortar': ('#eee5cf', '#d6cab2', '#b8ab92', '#978b74'),
    'coal': ('#4c4642', '#3a3532', '#2e2a28', '#1f1c1b'),
    'ember': ('#ffd25a', '#ff9628', '#e2641a', '#a83c12'),
    'red': ('#c24636', '#a33228', '#82251d', '#5f1a15'),
    'black': ('#3c2e2b', '#2e2320', '#241a18', '#171110'),
    'straw': ('#eed26a', '#d9b848', '#bb9733', '#957423'),
    'denim': ('#6482a8', '#4a6488', '#3b5171', '#2c3d57'),
    'earth': ('#966a44', '#7a5230', '#604024', '#48301a'),
    'wool': ('#fffcf4', '#f4f0e6', '#dcd5c5', '#bdb5a3'),
    'moss': ('#869a5a', '#6a7a44', '#536135', '#3e4927'),
    'cord': ('#a87246', '#8a5a34', '#6c4527', '#50321b'),
    'yellow': ('#f6c84c', '#e0a82c', '#bd871d', '#8f6414'),
    'blue': ('#6696cc', '#3e6ea8', '#2f5688', '#213f66'),
    'iron': ('#bcc2ca', '#969ca6', '#747a84', '#555a63'),
    'slate': ('#5f646d', '#4a4e56', '#3b3f46', '#2b2e34'),
    'glow': ('#fff6b8', '#ffde50', '#f0b62c', '#b27f18'),
    'green': ('#669a50', '#4e7a3c', '#3c612e', '#2b4721'),
    'sand': ('#ddc892', '#c8b078', '#aa935e', '#877347'),
    'gold': ('#ffe482', '#f0bc3c', '#c48f22', '#8f6414'),
}

# Faixas do molde: u, v, largura da volta inteira e altura.
STRIPS = {
    'hat': (32, 8, 32, 10),
    'jacket': (0, 44, 28, 20),
    'arm': (44, 26, 16, 8),
    'forearm': (40, 42, 24, 4),
    'leg': (0, 26, 16, 12),
}

# Faces de cima e a aba do chapéu (embaixo da textura da aba fica a frente do rosto).
FLATS = {
    'hat_top': (40, 0, 8, 8),
    'jacket_top': (6, 38, 8, 6),
    'arm_top': (48, 22, 4, 4),
    'forearm_top': (44, 38, 8, 4),
    'rim': (31, 48, 16, 16),
    'rim_under': (48, 48, 16, 16),
}


def rgba(value):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def noise(x, y, seed):
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return ((n ^ (n >> 16)) & 0xff) / 255


class Cloth:
    """Uma textura de roupa, pintada por faixa do molde."""

    def __init__(self, seed):
        self.image = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
        self.seed = seed

    def _at(self, part, x, y):
        if part in FLATS:
            u, v, w, h = FLATS[part]
        else:
            u, v, w, h = STRIPS[part]
            x %= w
        return (u + x, v + y) if 0 <= x < w and 0 <= y < h else None

    def dot(self, part, x, y, material, tone=1):
        at = self._at(part, x, y)
        if at:
            self.image.putpixel(at, rgba(MAT[material][max(0, min(3, tone))]))

    def rub(self, part, x, y):
        at = self._at(part, x, y)
        if at:
            self.image.putpixel(at, (0, 0, 0, 0))

    def fill(self, part, x0, y0, x1, y1, material, rough=0.3, fold=False, dark=0):
        """Pinta de (x0, y0) a (x1, y1), inclusive, com trama, sombra na barra e dobras."""
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                tone = 1 + dark
                n = noise(x, y, self.seed)
                if n < rough / 2:
                    tone -= 1
                elif n > 1 - rough / 2:
                    tone += 1
                if y == y1 and y1 > y0:
                    tone += 1
                if fold and (x * 5 + self.seed) % 7 in (0, 1) and y > y0 + 1:
                    tone += 1
                self.dot(part, x, y, material, tone)

    def art(self, part, x, y, lines, key):
        """Desenho pequeno: cada letra de ``key`` é (material, tom); ponto é vazio."""
        for dy, line in enumerate(lines):
            for dx, char in enumerate(line):
                if char in key:
                    self.dot(part, x + dx, y + dy, *key[char])

    def belt(self, y, material, buckle='steel'):
        for x in range(28):
            self.dot('jacket', x, y, material, 1 if x % 5 else 2)
            self.dot('jacket', x, y + 1, material, 3)
        self.art('jacket', 9, y, ['ab', 'cc'], {'a': (buckle, 0), 'b': (buckle, 1), 'c': (buckle, 2)})

    def straps(self, material, until=3):
        for x in (7, 12):
            for y in range(until + 1):
                self.dot('jacket', x, y, material, 1 if y % 3 else 0)
            for z in range(6):
                self.dot('jacket_top', x - 6, z, material, 1)
        for x in (21, 26):
            for y in range(11):
                self.dot('jacket', x, y, material, 2 if y % 3 else 1)


# Posições na faixa do casaco: direita 0-5, frente 6-13, esquerda 14-19, costas 20-27.
# Na do chapéu: direita 0-7, frente 8-15, esquerda 16-23, costas 24-31. Os olhos ficam na linha 6.


def carpenter():
    c = Cloth(11)
    c.straps('darkleather')
    c.fill('jacket', 7, 3, 12, 9, 'leather', 0.35)
    c.fill('jacket', 4, 10, 15, 17, 'leather', 0.35, fold=True)
    for x in range(5, 15):
        c.dot('jacket', x, 18, 'leather', 3)
    for y in range(11, 18):
        c.dot('jacket', 4, y, 'darkleather', 2)
        c.dot('jacket', 15, y, 'darkleather', 2)
    c.belt(10, 'darkleather')
    # Bolso com o metro dobrado.
    c.art('jacket', 7, 13, ['dddddd', 'dllyyd', 'dllyyd', 'dddddd'],
          {'d': ('darkleather', 2), 'l': ('leather', 2), 'y': ('straw', 0)})
    # Serra do lado esquerdo: cabo em cima, lâmina com dentes.
    c.art('jacket', 15, 11, ['.hhh.', '.h.h.', '.hhh.', '.ssd.', '.ssd.', '.sst.', '..sd.', '..st.'],
          {'h': ('cord', 2), 's': ('steel', 0), 'd': ('steel', 2), 't': ('steel', 3)})
    # Esquadro do lado direito.
    c.art('jacket', 1, 12, ['s...', 's...', 's...', 'hhhh'], {'s': ('steel', 1), 'h': ('cord', 1)})
    c.fill('forearm', 4, 0, 5, 3, 'darkleather', 0.4)
    c.fill('forearm', 10, 0, 11, 3, 'darkleather', 0.4)
    # Lápis atrás da orelha direita, com a ponta para a frente.
    c.art('hat', 1, 3, ['....yyk', '.yyyy..', 'ry.....'],
          {'r': ('brick', 0), 'y': ('yellow', 0), 'k': ('black', 1)})
    return c


def mason():
    c = Cloth(23)
    c.fill('jacket', 0, 0, 27, 11, 'grey', 0.35, fold=True)
    c.fill('jacket_top', 0, 0, 7, 5, 'grey', 0.35)
    # Barra de tijolo com a junta de argamassa.
    for x in range(28):
        c.dot('jacket', x, 9, 'brick', 1 if x % 4 else 0)
        c.dot('jacket', x, 10, 'mortar' if x % 4 == 1 else 'brick', 1 if x % 4 == 1 else 2)
    # Colete aberto na frente.
    for y in range(12):
        c.rub('jacket', 9, y)
        c.rub('jacket', 10, y)
        c.dot('jacket', 8, y, 'grey', 3)
        c.dot('jacket', 11, y, 'grey', 3)
    # Respingos de argamassa.
    for x, y in ((7, 2), (12, 4), (13, 1), (2, 5), (3, 5), (17, 3), (22, 4), (25, 2), (26, 6), (24, 7), (6, 7)):
        c.dot('jacket', x, y, 'mortar', 0)
    c.belt(11, 'darkleather')
    # Colher de pedreiro à esquerda e talhadeira à direita.
    c.art('jacket', 15, 12, ['..h..', '..h..', '..d..', '.sss.', '.ssd.', '..s..'],
          {'h': ('cord', 1), 'd': ('steel', 3), 's': ('steel', 1)})
    c.art('jacket', 2, 12, ['bb', 's.', 's.', 's.', 'd.'], {'b': ('brick', 2), 's': ('steel', 1), 'd': ('steel', 3)})
    c.fill('arm', 0, 0, 15, 1, 'grey', 0.3)
    c.fill('arm_top', 0, 0, 3, 3, 'grey', 0.3)
    c.fill('forearm', 4, 0, 11, 3, 'grey', 0.4, dark=1)
    for x, y in ((5, 1), (9, 2), (10, 0)):
        c.dot('forearm', x, y, 'mortar', 1)
    # Faixa cor de tijolo, com o nó atrás.
    for x in range(32):
        c.dot('hat', x, 3, 'brick', 1 if x % 5 else 0)
        c.dot('hat', x, 4, 'brick', 2)
    c.art('hat', 26, 3, ['dbbd', 'dbbd', '.bb.', '.b.b', 'b..b'], {'d': ('brick', 3), 'b': ('brick', 1)})
    return c


def smelter():
    c = Cloth(37)
    c.straps('coal', until=2)
    c.fill('jacket', 6, 2, 13, 9, 'coal', 0.3)
    c.fill('jacket', 3, 10, 16, 18, 'coal', 0.3, fold=True)
    for y in range(3, 10):
        c.dot('jacket', 6, y, 'darkleather', 2)
        c.dot('jacket', 13, y, 'darkleather', 2)
    # Barra chamuscada: a brasa sobe desigual.
    for x in range(3, 17):
        for k in range(1 + int(noise(x, 3, 5) * 3)):
            c.dot('jacket', x, 18 - k, 'ember', (2, 1, 3, 3)[k])
        c.dot('jacket', x, 19, 'ember', 3 if x % 3 else 2)
    for x, y in ((8, 13), (11, 12), (5, 14), (14, 13)):
        c.dot('jacket', x, y, 'ember', 2)
    c.belt(10, 'darkleather', 'ember')
    c.art('jacket', 22, 10, ['dlld', 'l..l', 'l..l', '...l'], {'d': ('coal', 0), 'l': ('coal', 1)})
    # Tenaz do lado esquerdo.
    c.art('jacket', 15, 11, ['s..s', 's..s', '.ss.', '.ss.', 's..s', 's..s', '.s.s'], {'s': ('iron', 0)})
    # Luva grossa até o cotovelo.
    c.fill('arm', 0, 5, 15, 7, 'darkleather', 0.4, dark=1)
    for x in range(16):
        c.dot('arm', x, 4, 'ember', 3)
    c.fill('forearm', 0, 0, 23, 3, 'darkleather', 0.4, dark=1)
    c.fill('forearm_top', 0, 0, 7, 3, 'darkleather', 0.4, dark=1)
    c.fill('leg', 0, 8, 15, 11, 'coal', 0.3, dark=1)
    # Óculos de forja na testa.
    for x in range(32):
        c.dot('hat', x, 3, 'darkleather', 3 if x % 4 else 2)
    c.art('hat', 8, 1, ['.ii..ii.', 'ieoiieoi', 'iofiiofi', '.ii..ii.'],
          {'i': ('iron', 2), 'e': ('ember', 0), 'o': ('ember', 1), 'f': ('ember', 2)})
    return c


def plaid(c, part, x0, y0, x1, y1):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            across, down = x % 4 in (0, 1), y % 4 in (0, 1)
            if across and down:
                c.dot(part, x, y, 'black', 2)
            elif across or down:
                c.dot(part, x, y, 'red', 3 if noise(x, y, 3) > 0.5 else 2)
            else:
                c.dot(part, x, y, 'red', 0 if noise(x, y, 4) > 0.6 else 1)


def lumberjack():
    c = Cloth(41)
    plaid(c, 'jacket', 0, 0, 27, 12)
    plaid(c, 'jacket_top', 0, 0, 7, 5)
    plaid(c, 'arm', 0, 0, 15, 7)
    plaid(c, 'arm_top', 0, 0, 3, 3)
    plaid(c, 'forearm', 0, 0, 23, 3)
    plaid(c, 'forearm_top', 0, 0, 7, 3)
    # Suspensório: reto na frente, cruzado nas costas.
    for y in range(11):
        c.dot('jacket', 7, y, 'darkleather', 1 if y % 3 else 0)
        c.dot('jacket', 12, y, 'darkleather', 1 if y % 3 else 0)
        c.dot('jacket', 21 + y // 2, y, 'darkleather', 1)
        c.dot('jacket', 26 - y // 2, y, 'darkleather', 1)
    for z in range(6):
        c.dot('jacket_top', 1, z, 'darkleather', 1)
        c.dot('jacket_top', 6, z, 'darkleather', 1)
    c.belt(11, 'darkleather', 'gold')
    for x in range(28):
        c.dot('jacket', x, 13, 'red', 3 if x % 2 else 2)
    # Corda enrolada do lado direito.
    c.art('jacket', 0, 12, ['.sss..', 'sd..s.', 's.d.s.', 's..ds.', '.sss..', '..d...', '..s...'],
          {'s': ('sand', 0), 'd': ('sand', 2)})
    # Gorro de lã com a barra dobrada e pompom.
    for y in range(5):
        for x in range(32):
            if y < 3:
                c.dot('hat', x, y, 'slate', 1 if x % 2 else 2)
            else:
                c.dot('hat', x, y, 'red', (0 if x % 2 else 1) + (y - 3))
    for y in range(8):
        for x in range(8):
            ring = max(abs(x - 3.5), abs(y - 3.5))
            c.dot('hat_top', x, y, 'red' if ring < 1.6 else 'slate', 0 if ring < 1 else (1 if (x + y) % 2 else 2))
    return c


def farmer():
    c = Cloth(53)
    c.straps('denim')
    c.fill('jacket', 7, 3, 12, 9, 'denim', 0.35)
    c.fill('jacket', 0, 10, 27, 19, 'denim', 0.35, fold=True)
    for x in (9, 10):
        for y in range(14, 20):
            c.dot('jacket', x, y, 'denim', 3)
    for x in range(28):
        c.dot('jacket', x, 10, 'denim', 3)
    c.dot('jacket', 7, 3, 'gold', 0)
    c.dot('jacket', 12, 3, 'gold', 0)
    # Remendo no joelho, com a costura.
    c.art('jacket', 11, 15, ['sts', 'tte', 'stt'], {'t': ('earth', 0), 'e': ('earth', 2), 's': ('straw', 1)})
    # Alça do saco de sementes: do ombro esquerdo ao lado direito, na frente e nas costas.
    for k in range(9):
        c.dot('jacket', 13 - k, 1 + k, 'cord', 1 if k % 2 else 2)
        c.dot('jacket', 20 + k, 1 + k, 'cord', 2)
    c.art('jacket', 0, 10, ['.ccc..', 'cyyyc.', 'cssdc.', 'cssdc.', 'csddc.', '.ccc..'],
          {'c': ('cord', 2), 'y': ('straw', 0), 's': ('sand', 1), 'd': ('sand', 2)})
    c.fill('leg', 0, 8, 15, 11, 'earth', 0.35, dark=1)
    # Chapéu de palha de aba larga, com fita.
    for y in range(3):
        for x in range(32):
            c.dot('hat', x, y, 'straw', 1 + ((x + y) % 3 == 0) - (noise(x, y, 8) > 0.8))
    for x in range(32):
        c.dot('hat', x, 3, 'brick', 1 if x % 6 else 2)
    for y in range(8):
        for x in range(8):
            c.dot('hat_top', x, y, 'straw', 1 + ((x + y) % 3 == 0) - (max(abs(x - 3.5), abs(y - 3.5)) < 2))
    for part in ('rim', 'rim_under'):
        for y in range(16):
            for x in range(16):
                far = math.hypot(x - 7.5, y - 7.5)
                if far < 8.2:
                    c.dot(part, x, y, 'straw',
                          1 + (int(far * 2 + x * 0.5) % 3 == 0) + (far > 7.2) + (part == 'rim_under'))
    return c


def fleece(c, part, x0, y0, x1, y1):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            curl = (x + (y // 2) * 2) % 4
            c.dot(part, x, y, 'wool', 2 if curl == 0 and y % 2 else (0 if curl in (1, 2) and y % 2 == 0 else 1))


def shepherd():
    c = Cloth(67)
    # Túnica verde por baixo, colete de lã aberto por cima.
    c.fill('jacket', 0, 12, 27, 16, 'moss', 0.35, fold=True)
    fleece(c, 'jacket', 12, 0, 35, 11)
    c.fill('jacket', 8, 0, 11, 12, 'moss', 0.3, dark=1)
    for x in range(28):
        if x not in (8, 9, 10, 11) and x % 3:
            c.dot('jacket', x, 12, 'wool', 2)
    for y in range(12):
        c.dot('jacket', 7, y, 'wool', 3)
        c.dot('jacket', 12, y, 'wool', 3)
    fleece(c, 'jacket_top', 0, 0, 7, 5)
    fleece(c, 'arm', 0, 0, 15, 2)
    fleece(c, 'arm_top', 0, 0, 3, 3)
    # Cordão com o sino na frente e o novelo do lado.
    for x in range(28):
        c.dot('jacket', x, 13, 'cord', 1 if x % 2 else 2)
    c.art('jacket', 8, 13, ['.gg.', 'gGgg', 'gggd', '.kk.'],
          {'g': ('gold', 1), 'G': ('gold', 0), 'd': ('gold', 2), 'k': ('black', 1)})
    c.art('jacket', 15, 13, ['.bbb.', 'bBbdb', 'bdBbb', '.bbd.'], {'b': ('blue', 1), 'B': ('blue', 0), 'd': ('blue', 2)})
    # Capuz claro, com a beirada verde em volta do rosto.
    for y in range(10):
        for x in range(32):
            front = 8 <= x < 16
            if front and y > 2 and x not in (8, 15):
                continue
            edge = front and (y == 2 or x in (8, 15))
            c.dot('hat', x, y, 'moss' if edge else 'wool', 1 if edge else 1 + (noise(x, y, 9) > 0.6) + (y > 7))
    c.fill('hat_top', 0, 0, 7, 7, 'wool', 0.4)
    for y in range(8):
        c.dot('hat_top', 3, y, 'wool', 2)
    return c


def builder():
    c = Cloth(71)
    c.fill('jacket', 0, 0, 27, 10, 'yellow', 0.25, fold=True)
    c.fill('jacket_top', 0, 0, 7, 5, 'yellow', 0.25)
    for y in range(11):
        c.dot('jacket', 9, y, 'yellow', 3)
        c.dot('jacket', 10, y, 'yellow', 2)
        # Faixas claras do ombro à cintura.
        for x in (7, 12, 21, 26):
            c.dot('jacket', x, y, 'mortar', 0 if y % 3 else 1)
    for x in range(28):
        c.dot('jacket', x, 8, 'mortar', 0 if x % 4 else 1)
        c.dot('jacket', x, 9, 'mortar', 2)
    # Planta enrolada atravessada nas costas.
    for k in range(8):
        c.dot('jacket', 20 + k, 10 - k, 'blue', 3)
        c.dot('jacket', 20 + k, 9 - k, 'blue', 0)
        c.dot('jacket', 20 + k, 8 - k, 'blue', 1)
    c.dot('jacket', 20, 9, 'mortar', 0)
    c.dot('jacket', 27, 2, 'mortar', 0)
    # Cinto largo, com dois bolsos e o martelo do lado esquerdo.
    c.belt(11, 'darkleather')
    for x in range(28):
        c.dot('jacket', x, 13, 'darkleather', 2 if x % 2 else 3)
    c.art('jacket', 6, 12, ['ddd', 'dld', 'ddd'], {'d': ('darkleather', 3), 'l': ('leather', 0)})
    c.art('jacket', 11, 12, ['ddd', 'dsd', 'ddd'], {'d': ('darkleather', 3), 's': ('steel', 0)})
    c.art('jacket', 14, 11, ['ssssd.', 'ss.sd.', '..h...', '..h...', '..h...', '..h...', '..d...'],
          {'s': ('iron', 0), 'd': ('iron', 3), 'h': ('cord', 0)})
    c.fill('arm', 0, 0, 15, 1, 'yellow', 0.25)
    c.fill('arm_top', 0, 0, 3, 3, 'yellow', 0.25)
    c.fill('forearm', 4, 0, 5, 3, 'darkleather', 0.4)
    c.fill('forearm', 10, 0, 11, 3, 'darkleather', 0.4)
    # Capacete amarelo com a nervura no meio e a viseira curta.
    for y in range(4):
        for x in range(32):
            c.dot('hat', x, y, 'yellow', 0 if x in (11, 12, 27, 28) else 1 + (y == 3) - (y == 0))
    for y in range(8):
        for x in range(8):
            c.dot('hat_top', x, y, 'yellow', 0 if x in (3, 4) else 1)
    for part in ('rim', 'rim_under'):
        for y in range(11, 15):
            for x in range(3, 13):
                if not (y == 14 and x in (3, 12)):
                    c.dot(part, x, y, 'yellow', 2 if y == 14 or part == 'rim_under' else 1)
    return c


def miner():
    c = Cloth(83)
    c.fill('jacket', 0, 0, 27, 19, 'slate', 0.3, fold=True)
    c.fill('jacket_top', 0, 0, 7, 5, 'slate', 0.3)
    for y in range(11):
        c.dot('jacket', 9, y, 'slate', 3)
        if y % 3 == 1:
            c.dot('jacket', 10, y, 'iron', 0)
    for x in (9, 10):
        for y in range(14, 20):
            c.dot('jacket', x, y, 'slate', 3)
    # Pó de pedra, mais forte embaixo.
    for x in range(28):
        for y in range(1, 20):
            if noise(x, y, 17) > (0.82 if y > 13 else 0.93):
                c.dot('jacket', x, y, 'grey', 0 if noise(x, y, 18) > 0.5 else 1)
    c.belt(11, 'darkleather', 'iron')
    # Saco de minério na lateral esquerda, com ferro, cobre e ouro à vista.
    c.art('jacket', 14, 11, ['.cccc.', 'cicobc', 'clllmc', 'clllmc', 'cllmmc', '.cccc.'],
          {'c': ('cord', 3), 'l': ('cord', 0), 'm': ('cord', 2), 'i': ('iron', 0), 'o': ('brick', 0), 'b': ('glow', 1)})
    c.fill('arm', 0, 0, 15, 7, 'slate', 0.3)
    c.fill('forearm', 0, 0, 23, 3, 'slate', 0.3)
    c.fill('forearm_top', 0, 0, 7, 3, 'slate', 0.3)
    # Ombreira e luva de couro.
    c.fill('arm', 0, 0, 15, 2, 'leather', 0.4, dark=1)
    c.fill('arm_top', 0, 0, 3, 3, 'leather', 0.4)
    c.fill('forearm', 4, 0, 5, 3, 'leather', 0.4, dark=1)
    c.fill('forearm', 10, 0, 11, 3, 'leather', 0.4, dark=1)
    c.fill('leg', 0, 7, 15, 11, 'black', 0.3)
    # Capacete de ferro com aba de um pixel e o lampião aceso na frente.
    for y in range(4):
        for x in range(32):
            c.dot('hat', x, y, 'iron', 1 + (y == 3) + (x % 8 == 7) - (y == 0))
    c.fill('hat_top', 0, 0, 7, 7, 'iron', 0.2)
    for i in range(8):
        c.dot('hat_top', i, 3, 'iron', 0)
        c.dot('hat_top', 3, i, 'iron', 0)
    c.art('hat', 10, 0, ['kkkk', 'kyYk', 'kYyk', 'kkkk'], {'k': ('coal', 2), 'y': ('glow', 0), 'Y': ('glow', 1)})
    for part in ('rim', 'rim_under'):
        for y in range(2, 14):
            for x in range(2, 14):
                if (x, y) not in ((2, 2), (13, 2), (2, 13), (13, 13)):
                    c.dot(part, x, y, 'iron', 3 if part == 'rim_under' else 2)
    return c


def groundskeeper():
    c = Cloth(97)
    c.fill('jacket', 0, 0, 27, 15, 'green', 0.3, fold=True)
    c.fill('jacket_top', 0, 0, 7, 5, 'green', 0.3)
    for x in range(28):
        if x % 4 in (0, 1):
            c.dot('jacket', x, 16, 'green', 3)
    # Gola aberta, com a beirada de areia.
    for x, y in ((8, 0), (9, 0), (10, 0), (11, 0), (9, 1), (10, 1)):
        c.rub('jacket', x, y)
    for x, y in ((7, 0), (8, 1), (9, 2), (10, 2), (11, 1), (12, 0)):
        c.dot('jacket', x, y, 'sand', 0)
    # Avental curto de areia, sujo de terra.
    c.fill('jacket', 7, 11, 12, 16, 'sand', 0.35)
    for x, y in ((8, 14), (11, 15), (10, 13), (7, 16)):
        c.dot('jacket', x, y, 'earth', 1)
    c.belt(10, 'earth', 'gold')
    # Pazinha do lado esquerdo e molho de chaves do lado direito.
    c.art('jacket', 15, 10, ['.hh.', '.h..', '.h..', 'sss.', 'ssd.', 'ssd.', '.s..'],
          {'h': ('cord', 0), 's': ('steel', 1), 'd': ('steel', 3)})
    c.art('jacket', 1, 11, ['.gg.', 'g..g', '.gg.', 'g.g.', 'gdgd', 'g.g.'], {'g': ('gold', 0), 'd': ('gold', 2)})
    c.fill('arm', 0, 0, 15, 7, 'green', 0.3)
    c.fill('arm_top', 0, 0, 3, 3, 'green', 0.3)
    for x in range(16):
        c.dot('arm', x, 7, 'sand', 1)
    c.fill('forearm', 4, 0, 11, 3, 'earth', 0.4)
    # Boina caída para a direita, com o cabinho.
    for y in range(4):
        for x in range(32):
            last = 3 if x < 10 else 2
            if y <= last:
                c.dot('hat', x, y, 'green', 3 if y == last else 1 + (noise(x, y, 6) > 0.7))
    c.fill('hat_top', 0, 0, 7, 7, 'green', 0.3)
    c.dot('hat_top', 3, 3, 'earth', 3)
    c.dot('hat_top', 4, 3, 'earth', 2)
    for part in ('rim', 'rim_under'):
        for y in range(3, 13):
            for x in range(1, 5):
                if (x, y) not in ((1, 3), (1, 12), (1, 4), (1, 11)):
                    c.dot(part, x if part == 'rim' else 15 - x, y, 'green', 2 if part == 'rim' else 3)
    return c


CLOTHES = {
    'miner': miner, 'lumberjack': lumberjack, 'mason': mason, 'smelter': smelter, 'carpenter': carpenter,
    'farmer': farmer, 'shepherd': shepherd, 'builder': builder, 'groundskeeper': groundskeeper,
}


def main(argv):
    if len(argv) != 2:
        print(__doc__)
        return 2
    os.makedirs(argv[1], exist_ok=True)
    for name, paint in CLOTHES.items():
        paint().image.save(os.path.join(argv[1], name + '.png'), optimize=True)
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
