#!/usr/bin/env python3
"""Gera os modelos 3D e as paletas das armas a partir de silhuetas desenhadas aqui (arte original).
Uso: python3 tools/gerar_armas.py [preview.png]"""
import json, math, random, sys, pathlib
from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parents[1] / "src/main/resources/assets/aldoria"
CELL = 0.5  # tamanho de um "pixel" da arte, em unidades do modelo

def inside(x, y, pts):
    hit = False
    for (ax, ay), (bx, by) in zip(pts, pts[1:] + pts[:1]):
        if (ay > y) != (by > y) and x < ax + (y - ay) * (bx - ax) / (by - ay):
            hit = not hit
    return hit

class Art:
    def __init__(self):
        self.cells = {}  # (i, j) -> (cor, espessura, brilha)
    def poly(self, pts, color, depth=1.0, glow=False):
        xs, ys = [p[0] for p in pts], [p[1] for p in pts]
        for i in range(math.floor(min(xs) / CELL), math.ceil(max(xs) / CELL)):
            for j in range(math.floor(min(ys) / CELL), math.ceil(max(ys) / CELL)):
                if inside((i + .5) * CELL, (j + .5) * CELL, pts):
                    self.cells[(i, j)] = (color, depth, glow)
    def rect(self, x0, y0, x1, y1, color, depth=1.0, glow=False):
        self.poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)], color, depth, glow)
    def gem(self, cx, cy, rx, ry, color, depth=2.0, glow=True):
        self.poly([(cx, cy + ry), (cx + rx, cy), (cx, cy - ry), (cx - rx, cy)], color, depth, glow)
    def mirror(self, pts, color, depth=1.0, glow=False):
        self.poly(pts, color, depth, glow)
        self.poly([(16 - x, y) for x, y in pts], color, depth, glow)
    def curve(self, pts, widths, color, depth=1.0, glow=False):
        """Faixa de largura variável seguindo uma sequência de pontos."""
        left, right = [], []
        for k, ((x, y), w) in enumerate(zip(pts, widths)):
            ax, ay = pts[max(0, k - 1)]; bx, by = pts[min(len(pts) - 1, k + 1)]
            n = math.hypot(bx - ax, by - ay); nx, ny = -(by - ay) / n, (bx - ax) / n
            left.append((x + nx * w / 2, y + ny * w / 2)); right.append((x - nx * w / 2, y - ny * w / 2))
        self.poly(left + right[::-1], color, depth, glow)

    def shaded(self):
        """Contorno escuro, luz à esquerda e sombra à direita."""
        def tone(c, f):
            return tuple(int(max(0, min(255, v * f if f <= 1 else v + (255 - v) * (f - 1)))) for v in c)
        out, edge = {}, set()
        for (i, j), (c, d, g) in self.cells.items():
            if not g and any(n not in self.cells for n in ((i-1, j), (i+1, j), (i, j-1), (i, j+1))):
                edge.add((i, j))
        for (i, j), (c, d, g) in self.cells.items():
            if (i, j) in edge: out[(i, j)] = (tone(c, .42), round(d * .7, 2), g)
            elif not g and ((i-1, j) in edge or (i, j+1) in edge): out[(i, j)] = (tone(c, 1.35), d, g)
            elif not g and ((i+1, j) in edge or (i, j-1) in edge): out[(i, j)] = (tone(c, .72), d, g)
            else: out[(i, j)] = (c, d, g)
        return out

def rectangles(cells):
    left = dict(cells)
    for key in sorted(cells, key=lambda k: (k[1], k[0])):
        if key not in left: continue
        value = left[key]; i, j = key; w = 1
        while left.get((i + w, j)) == value: w += 1
        h = 1
        while all(left.get((i + k, j + h)) == value for k in range(w)): h += 1
        for a in range(w):
            for b in range(h): del left[(i + a, j + b)]
        yield i, j, w, h, value

def export(model, palette_name, art, held):
    cells = art.shaded()
    colors = sorted({c for c, _, _ in cells.values()})
    assert len(colors) <= 64, (model, len(colors))
    tex = Image.new("RGBA", (64, 64)); rnd = random.Random(model)
    for n, c in enumerate(colors):
        for x in range(8):
            for y in range(8):
                f = 1 + (rnd.random() - .5) * .14 + (3.5 - y) * .012
                tex.putpixel((n % 8 * 8 + x, n // 8 * 8 + y), tuple(min(255, int(v * f)) for v in c) + (255,))
    tex.save(ROOT / f"textures/item/{palette_name}.png")
    elements = []
    for i, j, w, h, (c, depth, glow) in rectangles(cells):
        n = colors.index(c); u, v = n % 8 * 2 + .25, n // 8 * 2 + .25
        e = {"from": [i * CELL, j * CELL, round(8 - depth / 2, 3)],
             "to": [(i + w) * CELL, (j + h) * CELL, round(8 + depth / 2, 3)],
             "faces": {f: {"uv": [u, v, u + 1.5, v + 1.5], "texture": "#p"}
                       for f in ("north", "south", "east", "west", "up", "down")}}
        if glow: e["forge_data"] = {"block_light": 15, "sky_light": 15}
        assert all(-16 <= a <= 32 for a in e["from"] + e["to"]), (model, e["from"], e["to"])
        elements.append(e)
    # no inventário: na diagonal, centralizado e cabendo no quadrado
    xs = [i for i, _ in cells]; ys = [j for _, j in cells]
    cx = (min(xs) + max(xs) + 1) * CELL / 2; cy = (min(ys) + max(ys) + 1) * CELL / 2
    r = math.radians(-45)
    spread = max(max(abs(((i + .5) * CELL - cx) * math.cos(r) - ((j + .5) * CELL - cy) * math.sin(r)),
                     abs(((i + .5) * CELL - cx) * math.sin(r) + ((j + .5) * CELL - cy) * math.cos(r))) for i, j in cells)
    s = round(min(1.0, 7.8 / spread), 3)
    dx, dy = (cx - 8) * s, (cy - 8) * s
    t = [round(-(dx * math.cos(r) - dy * math.sin(r)), 2), round(-(dx * math.sin(r) + dy * math.cos(r)), 2), 0]
    display = {"gui": {"rotation": [0, 0, -45], "translation": t, "scale": [s] * 3},
               "fixed": {"rotation": [0, 0, -45], "translation": t, "scale": [s] * 3},
               "ground": {"translation": [0, 3, 0], "scale": [.5] * 3}}
    display.update(held)
    json.dump({"gui_light": "front", "textures": {"p": f"aldoria:item/{palette_name}", "particle": f"aldoria:item/{palette_name}"},
               "elements": elements, "display": display}, open(ROOT / f"models/item/{model}.json", "w"), separators=(",", ":"))
    return cells

def hands(third, first):
    def side(d, sign):
        return {"rotation": [d[0][0], d[0][1] * sign, d[0][2] * sign], "translation": d[1], "scale": [d[2]] * 3}
    return {"thirdperson_righthand": side(third, 1), "thirdperson_lefthand": side(third, -1),
            "firstperson_righthand": side(first, 1), "firstperson_lefthand": side(first, -1)}

SWORD = hands(((0, -90, 0), [0, 3, 1], .85), ((0, -90, 20), [1, 3, 0], .6))
GOLD, GOLD2, SILVER, WHITE = (226, 176, 66), (255, 214, 110), (188, 196, 222), (245, 248, 255)

def vesper():
    a = Art(); indigo, violet, star = (58, 46, 110), (126, 96, 220), (150, 205, 255)
    a.rect(7, -13, 9, 19, indigo, 1.3)
    for y in (-11, -7, 9, 13, 16.5): a.rect(6.5, y, 9.5, y + 1, SILVER, 1.8)
    for y in range(-4, 6, 2): a.rect(7, y, 9, y + 1, (84, 66, 150), 1.5)
    a.poly([(8, -16), (10, -13), (8, -12), (6, -13)], violet, 1.4)
    a.mirror([(7, 17), (2.5, 19), (0, 23), (-0.5, 28.5), (1.5, 24.5), (3.5, 22.5), (6, 21.5), (7.5, 20)], violet, 1.2)
    a.mirror([(6.5, 19), (3, 17), (2, 13), (4, 16), (7, 17)], SILVER, 1.0)
    a.poly([(8, 32), (11.5, 25), (10, 20), (8, 18), (6, 20), (4.5, 25)], SILVER, 1.1)
    a.poly([(8, 30.5), (9.8, 25), (8, 20.5), (6.2, 25)], violet, 1.3)
    a.poly([(8, 29), (8.8, 25), (8, 22), (7.2, 25)], star, 1.5, True)
    a.gem(8, 18.5, 1.6, 2, star, 2.4)
    for x, y in ((2, 29), (14, 29), (13.5, 17), (2.5, 9)): a.gem(x, y, 0.8, 1.4, star, .8)
    return a

def blade():
    a = Art(); steel, dusk, ember, leather = (116, 88, 170), (190, 82, 150), (255, 150, 70), (70, 42, 52)
    a.rect(7, -3, 9, 4, leather, 1.4)
    for y in (-2, 0, 2): a.rect(7, y, 9, y + .5, GOLD, 1.6)
    a.gem(8, -4.5, 1.7, 2, ember)
    a.poly([(6, 6), (6.5, 14), (6, 22), (8, 27), (13, 30), (11, 26), (10.5, 20), (10, 6)], steel, 1.0)
    a.poly([(8, 7), (8.2, 20), (9.5, 25), (13, 30), (11, 26), (10.5, 20), (10, 7)], dusk, 1.05)
    a.curve([(8, 8), (8, 16), (8.6, 22), (10.5, 26)], [1, 1, .9, .6], ember, 1.3, True)
    a.mirror([(8, 4), (3.5, 4.5), (1, 8.5), (3.8, 6.8), (6, 7.5), (8, 6.5)], GOLD, 1.8)
    a.rect(6.5, 3.5, 9.5, 7, GOLD2, 2.0)
    a.gem(8, 5.3, 1.2, 1.6, ember, 2.6)
    return a

def hammer():
    a = Art(); stone, bronze, fire, leather = (112, 106, 118), (168, 108, 56), (255, 156, 48), (84, 54, 38)
    a.rect(7, -10, 9, 16, leather, 1.6)
    for y in range(-7, 5, 2): a.rect(7, y, 9, y + .5, (132, 90, 56), 1.8)
    a.rect(6.5, -12, 9.5, -10, GOLD, 2.2); a.gem(8, -13.5, 1.5, 1.8, fire)
    a.poly([(0, 15), (3, 13.5), (13, 13.5), (16, 15), (16, 24), (13, 25.5), (3, 25.5), (0, 24)], stone, 6.0)
    a.mirror([(-1.5, 14), (2.5, 13), (2.5, 26), (-1.5, 25)], bronze, 6.6)
    a.rect(5.5, 12.5, 10.5, 26.5, bronze, 6.4)
    a.mirror([(3, 25.5), (4.5, 29.5), (6, 25.5)], SILVER, 2.0)
    a.poly([(6, 26.5), (8, 32), (10, 26.5)], GOLD2, 2.0)
    a.gem(8, 19.5, 2, 3.5, fire, 7.0)
    a.mirror([(3, 17), (4.5, 19.5), (3, 22), (3.6, 19.5)], fire, 6.3, True)
    a.rect(6, 14, 10, 15, GOLD2, 6.8); a.rect(6, 24, 10, 25, GOLD2, 6.8)
    return a

def bow():
    a = Art(); wood, light, string = (236, 224, 196), (255, 226, 130), (255, 244, 190)
    limb = [(1, -13), (4, -12), (8, -8), (10, -2), (11, 3)]
    a.curve(limb + [(10, 8), (8, 14), (4, 18), (1, 19)], [1.2, 2, 2.4, 2.8, 3.4, 2.8, 2.4, 2, 1.2], wood, 1.6)
    a.curve([(3, -12), (8, -7), (10, 0), (10.6, 3), (10, 6), (8, 13), (3, 18)], [.7] * 7, GOLD, 1.9)
    a.rect(.5, -13, 1.5, 19, string, .5, True)
    for y, d in ((-13, -1), (19, 1)):
        a.poly([(1, y), (4.5, y + d * 3), (2.5, y - d * .5)], GOLD2, 1.4)
    a.poly([(11, 8), (15, 13), (12, 10.5), (13.5, 16), (9.5, 10)], GOLD, 1.0)
    a.poly([(11, -2), (15, -7), (12, -4.5), (13.5, -10), (9.5, -4)], GOLD, 1.0)
    a.rect(9, .5, 12.5, 5.5, (120, 74, 60), 2.4)
    a.gem(10.8, 3, 1.4, 2, light, 3.0)
    return a

def daggers():
    a = Art(); steel, red, grip = (206, 210, 226), (176, 38, 70), (48, 34, 46)
    a.rect(7, -1, 9, 6, grip, 1.5)
    for y in (0, 2, 4): a.rect(7, y, 9, y + .5, red, 1.7)
    a.poly([(6.5, 7), (6, 15), (8, 20), (13, 24), (11, 18), (10.5, 13), (9.5, 7)], steel, 1.0)
    a.curve([(8, 8), (7.8, 15), (9.5, 19), (11.5, 22)], [1.4, 1.2, 1, .6], red, 1.15)
    a.curve([(8, 9), (8, 15), (9.6, 19)], [.5, .5, .4], (255, 110, 140), 1.3, True)
    a.poly([(9.5, -2), (10, -7), (8, -10), (4, -12), (5.5, -8), (6, -5), (6.5, -2)], steel, 1.0)
    a.curve([(8, -3), (8, -7), (5.5, -10)], [1, .9, .5], red, 1.15)
    a.mirror([(8, 5.5), (4, 5), (3, 9), (5.5, 7.5), (8, 8)], (110, 40, 66), 1.8)
    a.mirror([(8, -.5), (5, 0), (4, -3), (6, -1.8), (8, -2.5)], (110, 40, 66), 1.8)
    a.gem(8, 6.6, 1.1, 1.4, (255, 74, 110), 2.4)
    return a

def scythe():
    a = Art(); wood, iron, violet, edge = (46, 32, 62), (92, 80, 128), (150, 80, 220), (220, 160, 255)
    a.curve([(8.6, -15), (7.4, -6), (8, 6), (8.6, 16), (8, 26)], [1.8] * 5, wood, 1.6)
    for y in (-9, -1, 5, 18): a.rect(6.5, y, 9.8, y + 1, GOLD, 2.1)
    a.poly([(8, -16), (10, -14), (7, -13)], violet, 1.4)
    outer = [(6, 28), (10, 31.5), (15, 31), (20, 27), (22.5, 21), (22, 13)]
    a.poly(outer + [(19.5, 19), (16, 23.5), (12, 24.5), (7, 23.5)], iron, 1.1)
    a.curve([(9, 29), (14, 29), (18.5, 25.5), (20.8, 20.5), (21.5, 15)], [2, 2.4, 2.2, 1.6, .6], violet, 1.25)
    a.curve([(8.5, 24.6), (13, 25.2), (17, 23), (20, 19), (21.8, 13.5)], [.8, .8, .8, .7, .5], edge, 1.35, True)
    a.poly([(7, 24), (1, 27), (-2, 32), (3, 29.5), (8, 29)], iron, 1.1)
    a.gem(8, 26.5, 2, 2.6, edge, 2.8)
    return a

def staff():
    a = Art(); wood, coral, water, foam = (52, 92, 108), (80, 176, 180), (70, 190, 255), (206, 248, 255)
    a.rect(7, -14, 9, 19, wood, 1.6)
    for k, y in enumerate(range(-10, 16, 4)):
        a.poly([(7, y), (9, y + 2), (9, y + 3), (7, y + 1)], coral, 1.9)
    a.gem(8, -14.5, 1.5, 1.5, water)
    a.rect(5.5, 16.5, 10.5, 18.5, GOLD, 2.4)
    a.mirror([(7, 18), (3, 19.5), (1, 24), (2, 29), (5.5, 32), (3.8, 28), (3.6, 24.5), (5, 21.5), (8, 20)], coral, 1.6)
    a.mirror([(2, 22), (-1.5, 24), (-1, 28), (.3, 25.5), (2, 24.5)], coral, 1.0)
    orb = [(8 + 3.3 * math.cos(k * math.pi / 8), 25 + 3.3 * math.sin(k * math.pi / 8)) for k in range(16)]
    a.poly(orb, water, 4.0, True)
    a.gem(7, 26, 1.3, 1.6, foam, 4.6)
    for x, y in ((8, 31), (13.8, 30), (2.2, 17)): a.gem(x, y, .7, 1, foam, .8)
    return a

WEAPONS = [
    ("vesper", "vesper_paleta", vesper, hands(((80, 0, 0), [0, 2, 5], 1.0), ((0, -70, 12), [2, 2, -1], .42))),
    ("lamina_crepusculo", "lamina_paleta", blade, SWORD),
    ("martelo_abalo", "martelo_paleta", hammer, hands(((0, -90, 0), [0, 4, 1], .85), ((0, -90, 20), [1, 2, 0], .5))),
    ("arco_alvorada", "arco_paleta", bow, hands(((0, -90, 0), [0, 2, 1], .8), ((0, -90, 8), [1, 3, 0], .5))),
    ("adagas_nevoa", "adagas_paleta", daggers, SWORD),
    ("foice_eclipse", "foice_paleta", scythe, hands(((0, -90, 0), [0, 5, 2], .85), ((0, -90, 18), [1, 1, -2], .45))),
    ("cajado_mares", "cajado_paleta", staff, hands(((0, -90, 0), [0, 5, 1], .85), ((0, -90, 14), [1, 2, -1], .45))),
]

if __name__ == "__main__":
    sheet = Image.new("RGB", (len(WEAPONS) * 260, 520), (30, 26, 42))
    for n, (model, palette, draw, held) in enumerate(WEAPONS):
        cells = export(model, palette, draw(), held)
        d = ImageDraw.Draw(sheet)
        for (i, j), (c, _, _) in cells.items():
            x, y = n * 260 + 130 + (i * CELL - 8) * 10, 340 - j * CELL * 10
            d.rectangle([x, y - 5, x + 4, y - 1], fill=c)
        d.text((n * 260 + 80, 505), model, fill=(255, 255, 255))
        print(model, len(cells), "pixels")
    if len(sys.argv) > 1: sheet.save(sys.argv[1])
