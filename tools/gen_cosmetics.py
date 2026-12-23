"""Генерирует атлас текстур косметики (пиксельный стиль Minecraft) и CosmeticData.java.
Запуск из корня репозитория: python3 tools/gen_cosmetics.py   (нужен Pillow).

Модель набора: группы (шарнир с анимацией) и кубы-детали внутри групп.
Деталь: цвет, размеры w,h,d, смещение шарнира внутри группы (ox,oy,oz), поворот roll вокруг Z, анимация, glow (свечение)."""
import math
import random
from PIL import Image

ATLAS = 512
HEAD, BODY, FREE = 0, 1, 2
# виды анимации
NONE, YAW, ROLL, BOB, ORBIT, PITCH, SPIN, SQUISH = 0, 1, 2, 3, 4, 5, 6, 7

sets = {}      # id -> {"groups": [...], "pieces": [...]}


def new_set(sid):
    sets[sid] = {"groups": [dict(a=0, px=0, py=0, pz=0, yaw=0.0, anim=NONE, amp=0.0, spd=0.0, ph=0.0)], "pieces": []}


def group(sid, attach, px=0, py=0, pz=0, yaw=0.0, anim=NONE, amp=0.0, spd=0.0, ph=0.0):
    g = sets[sid]["groups"]
    g.append(dict(a=attach, px=px, py=py, pz=pz, yaw=yaw, anim=anim, amp=amp, spd=spd, ph=ph))
    return len(g) - 1


def P(sid, gi, color, x, y, z, w, h, d, ox=0, oy=0, oz=0, roll=0.0, anim=NONE, amp=0.0, spd=0.0, ph=0.0, glow=0, acc=None):
    sets[sid]["pieces"].append(dict(g=gi, c=color, x=x, y=y, z=z, w=w, h=h, d=d, ox=ox, oy=oy, oz=oz, roll=roll,
                                    anim=anim, amp=amp, spd=spd, ph=ph, glow=glow, acc=acc))


K = 0x15101C
G = 0xFFC83D
RAD = math.radians


def attach_group(sid, attach, **kw):
    """Группа с точкой крепления."""
    return group(sid, attach, **kw)


# ---------------- шляпы (голова: x -4..4, y -8..0, z -4..4; перёд = -z)
def hat1():
    s = "hat1"; new_set(s)
    g = group(s, HEAD, anim=ROLL, amp=0.02, spd=0.07)
    S, S2, S3 = 0xE2C26A, 0xD2B056, 0xC29F48
    P(s, g, S, -8, -9, -8, 16, 1, 16)
    P(s, g, S2, -6, -10, -6, 12, 1, 12)
    P(s, g, S3, -4, -11, -4, 8, 1, 8)
    P(s, g, S2, -2, -12, -2, 4, 1, 4)
    P(s, g, S, -1, -13, -1, 2, 1, 2)
    P(s, g, 0x8C2F2F, -5, -8, -5, 10, 1, 10)
    P(s, g, 0xFF4D4D, -4, -8, -6, 8, 1, 1, glow=1)  # лента


def hat2():
    s = "hat2"; new_set(s)
    g = group(s, HEAD)
    P(s, g, K, -6, -9, -6, 12, 1, 12)
    P(s, g, K, -4, -15, -4, 8, 6, 8)
    P(s, g, 0xA855F7, -5, -11, -5, 10, 2, 10, glow=1, acc=0xE9B8FF)


def hat3():
    s = "hat3"; new_set(s)
    g = group(s, HEAD)
    P(s, g, G, -5, -11, -5, 10, 3, 10)
    for cx in (-5, 3):
        for cz in (-5, 3):
            P(s, g, G, cx, -14, cz, 2, 3, 2)
    gem = group(s, HEAD, anim=SPIN, amp=0, spd=0.05)
    P(s, gem, 0xFF3B6B, -1, -10, -6, 2, 2, 1, glow=1)
    P(s, g, 0x3BA0FF, -6, -10, -1, 1, 2, 2, glow=1)
    P(s, g, 0x3BFF8A, 5, -10, -1, 1, 2, 2, glow=1)
    star = group(s, HEAD, py=-17, anim=BOB, amp=0.8, spd=0.12)
    P(s, star, 0xFFF1A8, -1, -1, -1, 2, 2, 2, glow=1)


def hat4():
    s = "hat4"; new_set(s)
    g = group(s, HEAD, anim=ROLL, amp=0.03, spd=0.09)
    W1, W2, W3 = 0x3B2A6B, 0x46327E, 0x553E9A
    P(s, g, W1, -7, -9, -7, 14, 1, 14)
    P(s, g, W1, -5, -11, -5, 10, 2, 10)
    P(s, g, W2, -4, -13, -4, 8, 2, 8)
    P(s, g, W2, -3, -15, -3, 6, 2, 6)
    P(s, g, W3, -2, -17, -2, 4, 2, 4)
    P(s, g, W3, -1, -19, -1, 2, 2, 2)
    P(s, g, G, -5, -10, -6, 10, 1, 1, glow=1)
    st = group(s, HEAD, py=-21, anim=SPIN, spd=0.08)
    P(s, st, 0xFFF1A8, -1, -1, -1, 2, 2, 2, glow=1)


def hat5():
    s = "hat5"; new_set(s)  # нимб
    g = group(s, HEAD, py=-12, anim=BOB, amp=0.7, spd=0.1)
    P(s, g, 0xFFE9A0, -5, 0, -5, 10, 1, 1, glow=1)
    P(s, g, 0xFFE9A0, -5, 0, 4, 10, 1, 1, glow=1)
    P(s, g, 0xFFE9A0, -5, 0, -4, 1, 1, 8, glow=1)
    P(s, g, 0xFFE9A0, 4, 0, -4, 1, 1, 8, glow=1)


def glasses1():
    s = "glasses1"; new_set(s)
    g = group(s, HEAD)
    P(s, g, 0x6FD3FF, -4, -5, -5, 3, 2, 1, glow=1)
    P(s, g, 0x6FD3FF, 1, -5, -5, 3, 2, 1, glow=1)
    P(s, g, K, -1, -5, -5, 2, 1, 1)
    P(s, g, K, -5, -5, -5, 1, 1, 5)
    P(s, g, K, 4, -5, -5, 1, 1, 5)


# ---------------- рюкзаки (тело: x -4..4, y 0..12, z -2..2; спина = +z)
def backpacks():
    s = "backpack1"; new_set(s)
    g = group(s, BODY, py=0, pz=2, anim=PITCH, amp=0.05, spd=0.11)
    P(s, g, 0x8B5A2B, -4, 1, 0, 8, 10, 4)
    P(s, g, 0x6B4423, -3, 1, 4, 6, 4, 1)
    P(s, g, G, -1, 4, 5, 2, 1, 1, glow=1)
    g2 = group(s, BODY)
    P(s, g2, 0x3A2A1A, -3, 0, -3, 1, 9, 1)
    P(s, g2, 0x3A2A1A, 2, 0, -3, 1, 9, 1)

    s = "backpack2"; new_set(s)
    g = group(s, BODY, pz=2, anim=PITCH, amp=0.04, spd=0.1)
    P(s, g, 0x3D6B4A, -5, -1, 0, 10, 14, 5)
    P(s, g, 0x2E5238, -4, 8, 5, 8, 5, 2)
    P(s, g, 0xA33B3B, -6, -4, 0, 12, 3, 4)
    P(s, g, 0x6FFF9A, -3, 2, 5, 6, 1, 1, glow=1)
    g2 = group(s, BODY)
    P(s, g2, 0x222222, -4, 0, -3, 1, 10, 1)
    P(s, g2, 0x222222, 3, 0, -3, 1, 10, 1)

    s = "backpack3"; new_set(s)
    g = group(s, BODY, pz=2, anim=PITCH, amp=0.06, spd=0.13)
    P(s, g, 0xFF6E9C, -3, 2, 0, 6, 6, 3)
    P(s, g, 0xFF8FB3, -2, 4, 3, 4, 2, 1)
    P(s, g, 0xFFFFFF, -1, 3, 4, 2, 1, 1, glow=1)
    g2 = group(s, BODY)
    P(s, g2, 0x222222, -3, 1, -3, 1, 6, 1)
    P(s, g2, 0x222222, 2, 1, -3, 1, 6, 1)


# ---------------- крылья: веер перьев вдоль «руки» крыла, как на референсе
def lerp(a, b, t):
    return a + (b - a) * t


def fan(sid, side, base, accent, glow, n_long=11, long_len=(13, 22), rows=3, tilt=0.0, w=3, flap_amp=0.22, spread=(105, 25)):
    """side = +1 левое (x+), -1 правое. Перья растут из точек вдоль дуги крыла."""
    gi = group(sid, BODY, px=side * 3, py=1, pz=3.5, yaw=side * -0.4, anim=YAW, amp=side * -flap_amp, spd=0.16, ph=0.0)
    arm = [(1, 0), (7, -4), (14, -7), (21, -6), (27, -2)]  # опорные точки, x наружу, y вниз

    def pos(t):
        f = t * (len(arm) - 1)
        i = min(len(arm) - 2, int(f))
        k = f - i
        return lerp(arm[i][0], arm[i + 1][0], k), lerp(arm[i][1], arm[i + 1][1], k)

    # перекладина («кость» крыла) по верхнему краю
    for i in range(len(arm) - 1):
        ax, ay = arm[i]
        bx, by = arm[i + 1]
        ln = int(math.hypot(bx - ax, by - ay)) + 1
        ang = math.atan2(by - ay, bx - ax)  # направление, y вниз
        r = ang - math.pi / 2 if side > 0 else math.pi / 2 - ang
        px_, py_ = (ax * side, ay)
        P(sid, gi, base, -1, 0, 0, 2, ln, 1, ox=px_, oy=py_, oz=0, roll=r, glow=glow, acc=accent)
    for row in range(rows):
        cnt = n_long - row * 2
        for i in range(cnt):
            t = (i + 0.5) / cnt
            x, y = pos(t)
            phi = RAD(lerp(spread[0], spread[1], t)) + tilt
            ln = lerp(long_len[0], long_len[1], math.sin(math.pi * min(1.0, t * 0.9 + 0.1))) * (1 - row * 0.28)
            ln = max(4, int(round(ln)))
            r = phi - math.pi / 2 if side > 0 else math.pi / 2 - phi
            P(sid, gi, base, -1, 0, 0, w, ln, 1, ox=x * side, oy=y, oz=row, roll=r,
              anim=ROLL, amp=0.07, spd=0.2, ph=i * 0.55 + row, glow=glow, acc=accent)


def wings():
    for sid, base, acc, glow, kw in (
            ("wings1", 0xF2F0FF, 0x9DB4FF, 1, dict(flap_amp=0.2)),
            ("wings2", 0x241020, 0xFF2A4D, 1, dict(flap_amp=0.26, long_len=(14, 24))),
            ("wings3", 0xFF9AD5, 0x6FD3FF, 1, dict(n_long=7, long_len=(9, 15), w=5, flap_amp=0.34, spread=(95, 40))),
            ("wings4", 0x17101F, 0xD91CE5, 1, dict(flap_amp=0.24, long_len=(14, 24)))):
        new_set(sid)
        for side in (1, -1):
            fan(sid, side, base, acc, glow, **kw)


# ---------------- питомцы
def pets():
    s = "pet1"; new_set(s)  # розовый кот
    g = group(s, FREE, px=15, py=-2, pz=3, anim=ORBIT, amp=2.5, spd=0.05)
    gb = group(s, FREE, px=15, py=-2, pz=3, anim=BOB, amp=1.4, spd=0.13)
    P(s, gb, 0xFF8FB3, -2, -1, -1, 4, 3, 6)
    P(s, gb, 0xFF8FB3, -2, -4, -3, 4, 4, 4)
    P(s, gb, 0xFF6E9C, -2, -5, -3, 1, 1, 1)
    P(s, gb, 0xFF6E9C, 1, -5, -3, 1, 1, 1)
    P(s, gb, 0x6FFFE0, -1, -3, -4, 1, 1, 1, glow=1)
    P(s, gb, 0x6FFFE0, 0, -3, -4, 1, 1, 1, glow=1)
    P(s, gb, 0xFFFFFF, -1, -2, -4, 2, 1, 1)
    gt = group(s, FREE, px=15, py=-1, pz=8, yaw=0.0, anim=YAW, amp=0.5, spd=0.3)
    P(s, gt, 0xFF6E9C, -1, -1, 0, 1, 1, 3)
    P(s, gt, 0xFFFFFF, -1, -1, 3, 1, 1, 1)

    s = "pet2"; new_set(s)  # сова
    gb = group(s, FREE, px=15, py=-3, pz=2, anim=BOB, amp=1.6, spd=0.11)
    P(s, gb, 0xF4F4FF, -2, -2, -2, 4, 5, 4)
    P(s, gb, 0xE0E0F0, -2, -4, -2, 1, 2, 1)
    P(s, gb, 0xE0E0F0, 1, -4, -2, 1, 2, 1)
    P(s, gb, 0xFFFFFF, -2, -2, -3, 2, 2, 1)
    P(s, gb, 0xFFFFFF, 0, -2, -3, 2, 2, 1)
    P(s, gb, K, -1, -1, -4, 1, 1, 1, glow=1)
    P(s, gb, K, 0, -1, -4, 1, 1, 1, glow=1)
    P(s, gb, G, -1, 0, -3, 1, 1, 1)
    for side in (1, -1):
        gw = group(s, FREE, px=15 + side * 2, py=-2, pz=2, anim=ROLL, amp=0.6 * side, spd=0.35)
        P(s, gw, 0xE0E0F0, 0 if side > 0 else -1, 0, -1, 1, 3, 3)

    s = "pet3"; new_set(s)  # слайм
    gb = group(s, FREE, px=15, py=-1, pz=2, anim=SQUISH, amp=0.12, spd=0.14)
    P(s, gb, 0x5FD36B, -3, -6, -3, 6, 6, 6)
    P(s, gb, 0x3FAF4B, -2, -5, -4, 4, 4, 1)
    P(s, gb, K, -2, -4, -5, 1, 1, 1)
    P(s, gb, K, 1, -4, -5, 1, 1, 1)
    P(s, gb, K, -1, -2, -5, 2, 1, 1)
    P(s, gb, 0xB8FFC0, -1, -6, -1, 2, 2, 2, glow=1)
    gp = group(s, FREE, px=15, py=-8, pz=2, anim=ORBIT, amp=1.2, spd=0.04)
    P(s, gp, 0xB8FFC0, 0, 0, 0, 1, 1, 1, glow=1)


hat1(); hat2(); hat3(); hat4(); hat5(); glasses1(); backpacks(); wings(); pets()

# ---------------- упаковка и рисование
random.seed(11)
img = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
pxl = img.load()
cx = cy = rowh = 0


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def rgb(c):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255)


def face(u, v, fw, fh, base, k, acc=None, front=False):
    for yy in range(fh):
        for xx in range(fw):
            edge = xx == 0 or yy == 0 or xx == fw - 1 or yy == fh - 1
            n = random.uniform(0.9, 1.08)
            if acc is not None and front and fw >= 2 and fh >= 3:
                col = shade(base, k * n)
                side_edge = xx == 0 or xx == fw - 1
                tip = yy >= fh - 2
                spine = fw >= 3 and xx == fw // 2 and yy % 3 != 2
                if tip:
                    col = shade(acc, 1.0)
                elif side_edge:
                    col = shade(acc, 0.85 * n)
                elif spine:
                    col = shade(acc, 0.45 * n)
            elif acc is not None:
                col = shade(acc, 0.7 * n)
            else:
                kk = k * n * (0.82 if edge and fw > 2 and fh > 2 else 1.0)
                col = shade(base, kk)
            pxl[u + xx, v + yy] = (col[0], col[1], col[2], 255)


regions = {}
for sid, st in sets.items():
    for p in st["pieces"]:
        w, h, d = p["w"], p["h"], p["d"]
        key = (w, h, d, p["c"], p["acc"])
        if key in regions:
            p["u"], p["v"] = regions[key]
            continue
        tw, th = 2 * d + 2 * w, d + h
        if cx + tw > ATLAS:
            cx = 0
            cy += rowh + 1
            rowh = 0
        u, v = cx, cy
        cx += tw + 1
        rowh = max(rowh, th)
        assert cy + th <= ATLAS, "атлас переполнен: " + sid
        base, acc = rgb(p["c"]), (rgb(p["acc"]) if p["acc"] is not None else None)
        # перья крыльев (w>=2, длинные) — неоновые края автоматически: акцент задаётся в p['acc']
        face(u + d, v, w, d, base, 1.12, acc)
        face(u + d + w, v, w, d, base, 0.70, acc)
        face(u, v + d, d, h, base, 0.88, acc)
        face(u + d, v + d, w, h, base, 1.0, acc, True)
        face(u + d + w, v + d, d, h, base, 0.88, acc)
        face(u + 2 * d + w, v + d, w, h, base, 0.95, acc, True)
        p["u"], p["v"] = u, v
        regions[key] = (u, v)

img.save("src/main/resources/assets/darkcare/textures/cosmetic/atlas.png")


def f(v):
    return "%sf" % round(float(v), 4)


out = ["package dev.darkcare.cosmetic;", "",
       "/** Сгенерировано tools/gen_cosmetics.py. */",
       "final class CosmeticData {", "    static final int ATLAS = %d;" % ATLAS,
       "    static final String[] IDS = {" + ", ".join('"%s"' % s for s in sets) + "};",
       "    /** Группа: attach, px, py, pz, yaw, anim, amp, spd, phase. */",
       "    static final float[][][] GROUPS = {"]
for sid, st in sets.items():
    out.append("        {")
    for g in st["groups"]:
        out.append("            {" + ", ".join(f(x) for x in (g["a"], g["px"], g["py"], g["pz"], g["yaw"], g["anim"], g["amp"], g["spd"], g["ph"])) + "},")
    out.append("        },")
out.append("    };")
out.append("    /** Деталь: group, x,y,z,w,h,d, u,v, ox,oy,oz, roll, anim, amp, spd, phase, glow. */")
out.append("    static final float[][][] PIECES = {")
for sid, st in sets.items():
    out.append("        {")
    for p in st["pieces"]:
        vals = (p["g"], p["x"], p["y"], p["z"], p["w"], p["h"], p["d"], p["u"], p["v"], p["ox"], p["oy"], p["oz"], p["roll"], p["anim"], p["amp"], p["spd"], p["ph"], p["glow"])
        out.append("            {" + ", ".join(f(x) for x in vals) + "},")
    out.append("        },")
out.append("    };")
out += ["", "    private CosmeticData() {", "    }", "}"]
open("src/main/java/dev/darkcare/cosmetic/CosmeticData.java", "w").write("\n".join(out) + "\n")
print(sum(len(s["pieces"]) for s in sets.values()), "pieces; atlas height", cy + rowh)
