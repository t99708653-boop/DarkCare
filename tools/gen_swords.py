"""Генерирует встроенные ресурспаки с 3D-мечами (воксельные модели) для DarkCare.
Запуск из корня репозитория: python3 tools/gen_swords.py   (нужен Pillow)."""
import json
import os
import shutil
from PIL import Image

ROOT = "src/main/resources/resourcepacks"
MATS = {
    # blade, edge, glow
    "wooden": (0x8B6B3E, 0xB08A52, 0xFFA94D),
    "stone": (0x7D7D7D, 0xB4B4B4, 0xC0C0C0),
    "iron": (0xB8BEC6, 0xF0F3F8, 0xA5D8FF),
    "golden": (0xE8B923, 0xFFE680, 0xFFD43B),
    "diamond": (0x2FD6C4, 0xA8FFF4, 0x66FFE0),
    "netherite": (0x2B2530, 0x8A6A9E, 0xD91CE5),
}
ROLES = ["blade", "edge", "spine", "guard", "wrapA", "wrapB", "pommel", "glow", "dark"]


def role_colors(mat):
    blade, edge, glow = MATS[mat]
    return {
        "blade": blade, "edge": edge, "spine": int(blade * 0) or tuple_shade(blade, 0.6),
        "guard": 0xE0B040, "wrapA": 0xB3202E, "wrapB": 0x2A1418, "pommel": 0xE0B040, "glow": glow, "dark": 0x1B1520,
    }


def tuple_shade(c, k):
    r, g, b = (c >> 16) & 255, (c >> 8) & 255, c & 255
    return (int(r * k) << 16) | (int(g * k) << 8) | int(b * k)


# каждый воксель: (x, y, role, depth)  — x, y в клетках 16x16, y вверх; depth в единицах модели
def katana():
    v = []
    for i in range(1, 5):               # рукоять
        v.append((i, i, "wrapA" if i % 2 else "wrapB", 1.6))
    v.append((0, 0, "pommel", 2.0))
    v.append((0, 1, "wrapA", 1.0))
    for (x, y) in ((5, 5), (4, 5), (5, 4), (6, 5), (5, 6), (4, 6), (6, 4)):
        v.append((x, y, "guard", 2.2))
    for i in range(6, 16):              # клинок
        y = i + (1 if i >= 13 else 0)
        if y > 15:
            continue
        v.append((i, y, "blade", 1.0))
        if i + 1 <= 15:
            v.append((i + 1, y, "edge", 0.8))
        if i % 3 == 0 and i + 2 <= 15:
            v.append((i - 1, y, "spine", 0.8))
    return v


def neon():
    v = []
    for i in range(1, 5):
        v.append((i, i, "dark" if i % 2 else "spine", 1.6))
    v.append((0, 0, "glow", 2.0))
    for (x, y) in ((5, 5), (4, 6), (6, 4), (3, 7), (7, 3)):
        v.append((x, y, "guard", 2.2))
    v.append((4, 5, "glow", 2.0))
    v.append((5, 4, "glow", 2.0))
    for i in range(6, 16):
        v.append((i, i, "glow" if i % 2 == 0 else "edge", 1.2))
        v.append((i + 1, i, "dark", 1.6) if i + 1 <= 15 else (i, i, "dark", 1.6))
        v.append((i - 1, i, "blade", 1.6))
    return v


def rapier():
    v = []
    for i in range(1, 4):
        v.append((i, i, "wrapA" if i % 2 else "wrapB", 1.4))
    v.append((0, 0, "pommel", 1.8))
    for (x, y) in ((4, 4), (3, 5), (5, 3), (2, 6), (6, 2), (3, 6), (6, 3), (4, 6), (6, 4)):
        v.append((x, y, "guard", 1.6))
    for i in range(5, 16):
        v.append((i, i, "blade", 0.9))
        if i % 2 == 0:
            v.append((i + 1, i, "edge", 0.7)) if i + 1 <= 15 else None
    return v


STYLES = {"katana": katana, "neon": neon, "rapier": rapier}
NAMES = {"katana": "DarkCare: Катаны", "neon": "DarkCare: Неоновые клинки", "rapier": "DarkCare: Рапиры"}


def build():
    if os.path.isdir(ROOT):
        shutil.rmtree(ROOT)
    for style, fn in STYLES.items():
        pack = os.path.join(ROOT, "darkcare_" + style)
        os.makedirs(os.path.join(pack, "assets/minecraft/items"), exist_ok=True)
        os.makedirs(os.path.join(pack, "assets/darkcare/models/item"), exist_ok=True)
        os.makedirs(os.path.join(pack, "assets/darkcare/textures/item"), exist_ok=True)
        json.dump({"pack": {"description": NAMES[style] + " (3D-мечи)", "pack_format": 75,
                            "min_format": 69, "max_format": 75}},
                  open(os.path.join(pack, "pack.mcmeta"), "w"), ensure_ascii=False, indent=1)
        vox = fn()
        for mat in MATS:
            cols = role_colors(mat)
            img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
            px = img.load()
            for i, r in enumerate(ROLES):
                c = cols[r]
                px[i, 0] = ((c >> 16) & 255, (c >> 8) & 255, c & 255, 255)
            tex = "pal_%s_%s" % (style, mat)
            img.save(os.path.join(pack, "assets/darkcare/textures/item/%s.png" % tex))
            elements = []
            seen = set()
            for (x, y, role, d) in vox:
                if (x, y) in seen or not (0 <= x <= 15 and 0 <= y <= 15):
                    continue
                seen.add((x, y))
                i = ROLES.index(role)
                z0, z1 = 8 - d / 2, 8 + d / 2
                face = {"uv": [i, 0, i + 1, 1], "texture": "#p"}
                elements.append({"from": [x, y, z0], "to": [x + 1, y + 1, z1],
                                 "faces": {k: dict(face) for k in ("north", "south", "east", "west", "up", "down")}})
            model = {"parent": "minecraft:item/handheld", "textures": {"p": "darkcare:item/" + tex, "particle": "darkcare:item/" + tex},
                     "elements": elements}
            name = "%s_%s" % (style, mat)
            json.dump(model, open(os.path.join(pack, "assets/darkcare/models/item/%s.json" % name), "w"))
            json.dump({"model": {"type": "minecraft:model", "model": "darkcare:item/" + name}},
                      open(os.path.join(pack, "assets/minecraft/items/%s_sword.json" % mat), "w"))
    print("готово:", list(STYLES))


build()
