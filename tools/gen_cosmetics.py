"""Генерирует атлас текстур косметики (пиксельный стиль Minecraft) и CosmeticData.java.
Запуск: python3 tools/gen_cosmetics.py   (нужен Pillow)."""
import random
from PIL import Image

ATLAS = 256
HEAD, BODY, FREE = 0, 1, 2
sets = {}


def P(sid, attach, color, x, y, z, w, h, d, px=0, py=0, pz=0, yaw=0.0, flap=0.0):
    sets.setdefault(sid, []).append(dict(a=attach, c=color, x=x, y=y, z=z, w=w, h=h, d=d, px=px, py=py, pz=pz, yaw=yaw, flap=flap))


# ---------- шляпы (голова: x -4..4, y -8..0, z -4..4; перед = -z)
S, S2, S3 = 0xE2C26A, 0xD2B056, 0xC29F48
P("hat1", HEAD, S, -8, -9, -8, 16, 1, 16)
P("hat1", HEAD, S2, -6, -10, -6, 12, 1, 12)
P("hat1", HEAD, S3, -4, -11, -4, 8, 1, 8)
P("hat1", HEAD, S2, -2, -12, -2, 4, 1, 4)
P("hat1", HEAD, S, -1, -13, -1, 2, 1, 2)
P("hat1", HEAD, 0x8C2F2F, -5, -8, -5, 10, 1, 10)

K = 0x1A1A22
P("hat2", HEAD, K, -6, -9, -6, 12, 1, 12)
P("hat2", HEAD, K, -4, -15, -4, 8, 6, 8)
P("hat2", HEAD, 0xA855F7, -5, -11, -5, 10, 2, 10)

G = 0xFFC83D
P("hat3", HEAD, G, -5, -11, -5, 10, 3, 10)
for cx in (-5, 3):
    for cz in (-5, 3):
        P("hat3", HEAD, G, cx, -14, cz, 2, 3, 2)
P("hat3", HEAD, 0xFF3B6B, -1, -10, -6, 2, 2, 1)
P("hat3", HEAD, 0x3BA0FF, -6, -10, -1, 1, 2, 2)
P("hat3", HEAD, 0x3BFF8A, 5, -10, -1, 1, 2, 2)

W1, W2, W3 = 0x3B2A6B, 0x46327E, 0x553E9A
P("hat4", HEAD, W1, -7, -9, -7, 14, 1, 14)
P("hat4", HEAD, W1, -5, -11, -5, 10, 2, 10)
P("hat4", HEAD, W2, -4, -13, -4, 8, 2, 8)
P("hat4", HEAD, W2, -3, -15, -3, 6, 2, 6)
P("hat4", HEAD, W3, -2, -17, -2, 4, 2, 4)
P("hat4", HEAD, W3, -1, -19, -1, 2, 2, 2)
P("hat4", HEAD, G, -5, -10, -6, 10, 1, 1)

# ---------- очки
P("glasses1", HEAD, 0x6FD3FF, -4, -5, -5, 3, 2, 1)
P("glasses1", HEAD, 0x6FD3FF, 1, -5, -5, 3, 2, 1)
P("glasses1", HEAD, K, -1, -5, -5, 2, 1, 1)
P("glasses1", HEAD, K, -5, -5, -5, 1, 1, 5)
P("glasses1", HEAD, K, 4, -5, -5, 1, 1, 5)

# ---------- рюкзаки (тело: x -4..4, y 0..12, z -2..2; спина = +z)
L1, L2, L3 = 0x8B5A2B, 0x6B4423, 0x3A2A1A
P("backpack1", BODY, L1, -4, 1, 2, 8, 10, 4)
P("backpack1", BODY, L2, -3, 1, 6, 6, 4, 1)
P("backpack1", BODY, L3, -3, 0, -3, 1, 9, 1)
P("backpack1", BODY, L3, 2, 0, -3, 1, 9, 1)
P("backpack1", BODY, G, -1, 4, 7, 2, 1, 1)

P("backpack2", BODY, 0x3D6B4A, -5, -1, 2, 10, 14, 5)
P("backpack2", BODY, 0x2E5238, -4, 8, 7, 8, 5, 2)
P("backpack2", BODY, 0xA33B3B, -6, -4, 2, 12, 3, 4)
P("backpack2", BODY, 0x222222, -4, 0, -3, 1, 10, 1)
P("backpack2", BODY, 0x222222, 3, 0, -3, 1, 10, 1)

P("backpack3", BODY, 0xFF6E9C, -3, 2, 2, 6, 6, 3)
P("backpack3", BODY, 0xFF8FB3, -2, 4, 5, 4, 2, 1)
P("backpack3", BODY, 0x222222, -3, 1, -3, 1, 6, 1)
P("backpack3", BODY, 0x222222, 2, 1, -3, 1, 6, 1)


# ---------- крылья: ступенчатые перья, пивот у лопатки
def wings(sid, c1, c2, c3, widths, spike=False):
    for side in (-1, 1):
        px, yaw, flap = (-2 * 1 if side < 0 else 2), (0.5 if side < 0 else -0.5), (1.0 if side < 0 else -1.0)
        y = -4
        for i, wd in enumerate(widths):
            col = (c1, c2, c3)[i % 3]
            h = 4
            x = -wd if side < 0 else 0
            P(sid, BODY, col, x, y, 0, wd, h, 1, px=px, py=1, pz=3, yaw=yaw, flap=flap)
            y += h
        # костяная перекладина сверху
        x = -widths[0] if side < 0 else 0
        P(sid, BODY, c3, x, -5, 0, widths[0], 1, 1, px=px, py=1, pz=3, yaw=yaw, flap=flap)


wings("wings1", 0xF4F4FF, 0xDCD2FF, 0xC9B8FF, [12, 11, 9, 7, 5])
wings("wings2", 0x3A0F1A, 0xB3202E, 0x6E1520, [14, 10, 12, 6, 8])
wings("wings3", 0xFF8FD0, 0x6FD3FF, 0xFFD6EE, [10, 12, 9, 6])


# ---------- питомцы (свободная точка рядом с плечом)
def pet(sid, parts):
    for p in parts:
        P(sid, FREE, *p)


pet("pet1", [  # розовый кот
    (0xFF8FB3, -2, -1, -1, 4, 3, 6),     # тело
    (0xFF8FB3, -2, -4, -3, 4, 4, 4),     # голова
    (0xFF6E9C, -2, -5, -3, 1, 1, 1),     # ухо
    (0xFF6E9C, 1, -5, -3, 1, 1, 1),
    (K, -1, -3, -4, 1, 1, 1),            # глаза
    (K, 0, -3, -4, 1, 1, 1),
    (0xFFFFFF, -1, -2, -4, 2, 1, 1),     # нос
    (0xFF6E9C, -1, -1, 5, 1, 1, 3),      # хвост
])
pet("pet2", [  # белая сова
    (0xF4F4FF, -2, -2, -2, 4, 5, 4),
    (0xE0E0F0, -3, -1, -1, 1, 3, 2),
    (0xE0E0F0, 2, -1, -1, 1, 3, 2),
    (0xE0E0F0, -2, -4, -2, 1, 2, 1),
    (0xE0E0F0, 1, -4, -2, 1, 2, 1),
    (0xFFFFFF, -2, -2, -3, 2, 2, 1),
    (0xFFFFFF, 0, -2, -3, 2, 2, 1),
    (K, -1, -1, -4, 1, 1, 1),
    (K, 0, -1, -4, 1, 1, 1),
    (G, -1, 0, -3, 1, 1, 1),
])
pet("pet3", [  # зелёный слайм
    (0x5FD36B, -3, -3, -3, 6, 6, 6),
    (0x3FAF4B, -2, -2, -4, 4, 4, 1),
    (K, -2, -1, -5, 1, 1, 1),
    (K, 1, -1, -5, 1, 1, 1),
    (K, -1, 1, -5, 2, 1, 1),
])

# ---------- упаковка по полкам и рисование
random.seed(7)
img = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
px_ = img.load()
cx = cy = rowh = 0


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def face(u, v, fw, fh, base, k):
    for yy in range(fh):
        for xx in range(fw):
            edge = xx == 0 or yy == 0 or xx == fw - 1 or yy == fh - 1
            n = random.uniform(0.92, 1.06)
            kk = k * n * (0.82 if edge and fw > 2 and fh > 2 else 1.0)
            r, g, b = shade(base, kk)
            px_[u + xx, v + yy] = (r, g, b, 255)


rows = []
for sid, pieces in sets.items():
    for p in pieces:
        w, h, d = p["w"], p["h"], p["d"]
        tw, th = 2 * d + 2 * w, d + h
        if cx + tw > ATLAS:
            cx = 0
            cy += rowh + 1
            rowh = 0
        u, v = cx, cy
        cx += tw + 1
        rowh = max(rowh, th)
        assert cy + th <= ATLAS, "атлас переполнен"
        base = ((p["c"] >> 16) & 255, (p["c"] >> 8) & 255, p["c"] & 255)
        face(u + d, v, w, d, base, 1.12)            # верх
        face(u + d + w, v, w, d, base, 0.70)        # низ
        face(u, v + d, d, h, base, 0.88)            # левая
        face(u + d, v + d, w, h, base, 1.0)         # перёд
        face(u + d + w, v + d, d, h, base, 0.88)    # правая
        face(u + 2 * d + w, v + d, w, h, base, 0.95)  # зад
        p["u"], p["v"] = u, v

img.save("src/main/resources/assets/darkcare/textures/cosmetic/atlas.png")

out = ["package dev.darkcare.cosmetic;", "", "/** Сгенерировано tools/gen_cosmetics.py. Строка: attach,x,y,z,w,h,d,u,v,px,py,pz,yaw,flap. */",
       "final class CosmeticData {", "    static final int ATLAS = %d;" % ATLAS,
       "    static final String[] IDS = {" + ", ".join('"%s"' % s for s in sets) + "};",
       "    static final float[][][] SETS = {"]
for sid, pieces in sets.items():
    out.append("        {")
    for p in pieces:
        vals = [p["a"], p["x"], p["y"], p["z"], p["w"], p["h"], p["d"], p["u"], p["v"], p["px"], p["py"], p["pz"], p["yaw"], p["flap"]]
        out.append("            {" + ", ".join("%sf" % v for v in vals) + "},")
    out.append("        },")
out.append("    };")
out.append("")
out.append("    private CosmeticData() {")
out.append("    }")
out.append("}")
open("src/main/java/dev/darkcare/cosmetic/CosmeticData.java", "w").write("\n".join(out) + "\n")
print(sum(len(v) for v in sets.values()), "pieces; atlas rows end at", cy + rowh)
