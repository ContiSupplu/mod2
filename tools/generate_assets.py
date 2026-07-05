#!/usr/bin/env python3
"""
Mob Kebab asset generator.

Generates ALL visual assets for the mod from code, so the art is reproducible
and easy to tweak:

  * 16x16 flat item sprites per skewer tier (GUI / ground / frame contexts)
  * Grayscale meat-chunk overlay sprites (raw + cooked) that the game tints
    at runtime with per-mob colors via `minecraft:custom_model_data` tints
  * An animated steam overlay for the Cooked Mob Kebab
  * Texture atlases for the 3D in-hand models
  * 3D element models (skewer shaft + blade + up to 3 meat cubes) used in
    first/third person, with per-chunk tintindex for mob colors
  * The item definition JSONs (select on display context -> range_dispatch
    on custom_model_data float[0] = mob count, with color tints)

Run from anywhere:  python3 tools/generate_assets.py
"""

import json
import math
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "mob_kebab")
TEX = os.path.join(ASSETS, "textures", "item")
MODELS = os.path.join(ASSETS, "models", "item")
ITEMS = os.path.join(ASSETS, "items")

try:
    from PIL import Image
except ImportError:
    raise SystemExit("Pillow is required:  pip install pillow")

WHITE = 16777215  # 0xFFFFFF packed
RAW_DEFAULT = (204, 144, 105)     # neutral raw-meat tint fallback
COOKED_DEFAULT = (166, 110, 62)   # neutral cooked tint fallback


def rgb_int(rgb):
    r, g, b = rgb
    return (r << 16) | (g << 8) | b


# ────────────────────────────────────────────────────────────────────────────
# Tier palettes
# ────────────────────────────────────────────────────────────────────────────
# Shaft wood darkens with tier; blade + collar band are the tier material.

TIERS = {
    "wooden": {
        "shaft": {"L": (203, 158, 100), "W": (166, 120, 66), "D": (116, 78, 38)},
        "grip":  {"G": (94, 60, 28), "g": (128, 86, 42), "P": (62, 38, 16)},
        "blade_palette": {
            "t": (224, 189, 134), "w": (186, 140, 82),
            "h": (245, 224, 180), "d": (140, 100, 52),
        },
        "blade": [
            "......",
            "....h.",
            "...tw.",
            "..tw..",
            ".tw...",
            "......",
        ],
        "band": None,
        "blade_main": "t",
    },
    "iron": {
        "shaft": {"L": (182, 133, 74), "W": (144, 96, 48), "D": (98, 62, 28)},
        "grip":  {"G": (84, 54, 26), "g": (116, 78, 38), "P": (56, 34, 14)},
        "blade_palette": {
            "i": (210, 210, 220), "d": (140, 140, 154),
            "h": (255, 255, 255), "b": (104, 104, 118),
        },
        "blade": [
            "....ih",
            "...iid",
            "..iid.",
            ".bid..",
            ".bd...",
            "......",
        ],
        "band": (170, 170, 182),
        "blade_main": "i",
    },
    "diamond": {
        "shaft": {"L": (152, 106, 56), "W": (118, 78, 38), "D": (80, 50, 22)},
        "grip":  {"G": (76, 48, 22), "g": (106, 70, 34), "P": (50, 30, 12)},
        "blade_palette": {
            "l": (178, 255, 243), "c": (64, 224, 205),
            "x": (32, 148, 134), "h": (235, 255, 251), "b": (22, 106, 96),
        },
        "blade": [
            "....lh",
            "...lcx",
            "..lcx.",
            ".bcx..",
            ".bx...",
            "......",
        ],
        "band": (64, 224, 205),
        "blade_main": "c",
    },
    "netherite": {
        "shaft": {"L": (104, 72, 56), "W": (74, 50, 40), "D": (46, 30, 24)},
        "grip":  {"G": (54, 34, 24), "g": (80, 52, 36), "P": (34, 20, 14)},
        "blade_palette": {
            "n": (86, 72, 82), "h": (128, 110, 122),
            "x": (52, 42, 50), "g": (240, 205, 88), "b": (60, 50, 58),
        },
        "blade": [
            "....nh",
            "...nnx",
            "..nnx.",
            ".gnx..",
            ".gx...",
            "......",
        ],
        "band": (240, 205, 88),
        "blade_main": "n",
    },
}

# Charred stick for the finished kebab (food item — no metal blade).
COOKED_STICK = {
    "shaft": {"L": (122, 88, 58), "W": (90, 62, 40), "D": (58, 38, 24)},
    "grip":  {"G": (70, 46, 28), "g": (96, 66, 40), "P": (46, 28, 16)},
    "blade_palette": {
        "t": (72, 50, 32), "w": (52, 34, 22),
        "h": (238, 130, 44), "d": (40, 26, 16),   # 'h' = glowing ember tip
    },
    "blade": [
        "......",
        "....h.",
        "...tw.",
        "..tw..",
        ".tw...",
        "......",
    ],
    "band": None,
    "blade_main": "t",
}


def blank(size=16):
    return Image.new("RGBA", (size, size), (0, 0, 0, 0))


def put(img, x, y, rgb, a=255):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), (rgb[0], rgb[1], rgb[2], a))


def stamp(img, grid, palette, ox, oy):
    for ry, row in enumerate(grid):
        for rx, ch in enumerate(row):
            if ch != ".":
                put(img, ox + rx, oy + ry, palette[ch])


# ────────────────────────────────────────────────────────────────────────────
# Flat sprites (GUI / ground / item frame / shelf)
# ────────────────────────────────────────────────────────────────────────────
# The skewer runs diagonally: grip at bottom-left, blade at top-right.
# Shaft body:   W strand (3,12)..(10,5)
# Highlight:    L strand (3,11)..(10,4)   (upper-left edge)
# Shadow:       D strand (4,12)..(11,5)   (lower-right edge)

def draw_skewer_sprite(tier_cfg):
    img = blank()
    sh = tier_cfg["shaft"]
    for i in range(8):
        x, y = 3 + i, 12 - i
        put(img, x, y - 1, sh["L"])
        put(img, x, y, sh["W"])
        put(img, x + 1, y, sh["D"])
    # Tier collar band where blade meets shaft
    if tier_cfg["band"]:
        put(img, 10, 4, tier_cfg["band"])
        put(img, 11, 5, tier_cfg["band"])
    # Blade stamp occupies (10..15, 0..5)
    stamp(img, tier_cfg["blade"], tier_cfg["blade_palette"], 10, 0)
    # Leather grip: three wrapped steps + pommel
    gp = tier_cfg["grip"]
    for i, (x, y) in enumerate([(2, 13), (1, 14), (0, 15)]):
        band = gp["g"] if i == 1 else gp["G"]
        put(img, x, y - 1, gp["g"] if i != 1 else gp["G"])
        put(img, x, y, band)
        put(img, x + 1, y, gp["G"] if i == 1 else gp["g"])
    put(img, 0, 15, gp["P"])  # pommel
    put(img, 0, 14, gp["G"])
    return img


# ────────────────────────────────────────────────────────────────────────────
# Meat chunk overlays (grayscale -> tinted in game)
# ────────────────────────────────────────────────────────────────────────────
# Values are luminance; the game multiplies by the mob's color.
# o outline, s shadow, b body, h highlight, m marbling, d drip
RAW_CHUNK = {
    "o": 74, "s": 118, "b": 168, "h": 224, "m": 140, "d": 152,
}
COOKED_CHUNK = {
    "o": 66, "s": 122, "b": 172, "h": 226, "m": 138, "d": 132,
    "G": 38,   # grill mark
    "Z": 248,  # glaze sparkle
}

# Three slightly different silhouettes so the kebab looks organic.
RAW_SHAPES = [
    [
        ".ooo.",
        "ohbbo",
        "obbmo",
        "obsso",
        ".ooo.",
        "..d..",
    ],
    [
        "..oo.",
        ".ohbo",
        "obbbo",
        "obmso",
        "oosso",
        ".oo..",
    ],
    [
        ".ooo.",
        "ohhbo",
        "obmbo",
        ".obso",
        ".ooo.",
        "...d.",
    ],
]

COOKED_SHAPES = [
    [
        ".ooo.",
        "ohZbo",
        "oGbmo",
        "obsGo",
        ".ooo.",
        ".....",
    ],
    [
        "..oo.",
        ".ohbo",
        "oGbbo",
        "obmGo",
        "ooZso",
        ".oo..",
    ],
    [
        ".ooo.",
        "ohZbo",
        "obGbo",
        ".obso",
        ".ooo.",
        ".....",
    ],
]

# Slot centers hug the shaft between grip and blade.
SLOT_ANCHORS = [(2, 10), (5, 7), (8, 4)]  # top-left corner for the 5-wide stamps


def draw_chunk_overlay(shape, palette):
    img = blank()
    # anchor set per-slot by caller
    return img


def draw_slot(shape, palette, anchor):
    img = blank()
    ox, oy = anchor
    for ry, row in enumerate(shape):
        for rx, ch in enumerate(row):
            if ch == ".":
                continue
            v = palette[ch]
            a = 255
            if ch == "d":
                a = 220
            put(img, ox + rx, oy + ry, (v, v, v), a)
    return img


# ────────────────────────────────────────────────────────────────────────────
# Steam animation (overlay layer on the cooked kebab sprite)
# ────────────────────────────────────────────────────────────────────────────

def draw_steam_frames(frames=6):
    """Vertical strip: 16 x (16*frames). Two wisps rising near the chunks."""
    strip = Image.new("RGBA", (16, 16 * frames), (0, 0, 0, 0))
    for f in range(frames):
        frame = blank()
        for wisp, (bx, by, phase) in enumerate([(9, 6, 0.0), (12, 4, math.pi)]):
            for k in range(5):
                t = f / frames * 2 * math.pi
                wig = round(math.sin(t + phase + k * 0.9))
                x = bx + wig
                y = by - k
                a = max(0, 96 - k * 18 - (f % 2) * 8)
                if a > 0:
                    put(frame, x, y, (255, 255, 255), a)
        strip.paste(frame, (0, 16 * f))
    return strip


# ────────────────────────────────────────────────────────────────────────────
# 3D model atlases
# ────────────────────────────────────────────────────────────────────────────
# Layout (16x16):
#   cols 0..3, rows 0..15  -> shaft side strips (L, W, D, W), grip rows 12..15
#   cols 5..8, rows 0..7   -> blade front face
#   col 10,   rows 0..7    -> blade edge strip
#   (12,0)                 -> blade tip cap pixel
#   (0..1,   row 15 area used by grip already; caps sampled from strips)

def draw_3d_atlas(tier_cfg):
    img = blank()
    sh, gp = tier_cfg["shaft"], tier_cfg["grip"]
    for y in range(16):
        if y >= 12:  # grip wrap
            band = gp["g"] if y % 2 == 0 else gp["G"]
            for x in range(4):
                put(img, x, y, band)
        else:
            put(img, 0, y, sh["L"])
            put(img, 1, y, sh["W"])
            put(img, 2, y, sh["D"])
            put(img, 3, y, sh["W"])
    # collar band just under the blade
    if tier_cfg["band"]:
        for x in range(4):
            put(img, x, 1, tier_cfg["band"])
    # blade front: leaf shape in a 4x8 box
    bp = tier_cfg["blade_palette"]
    main = bp[tier_cfg["blade_main"]]
    hi = bp.get("h", main)
    dk = bp.get("d") or bp.get("x") or main
    blade_rows = [
        ".hh.",
        ".mm.",
        "hmmd",
        "hmmd",
        "hmmd",
        ".mmd",
        ".mm.",
        ".mm.",
    ]
    pal = {"h": hi, "m": main, "d": dk}
    for ry, row in enumerate(blade_rows):
        for rx, ch in enumerate(row):
            if ch != ".":
                put(img, 5 + rx, ry, pal[ch])
    # blade edge strip
    for y in range(8):
        put(img, 10, y, dk)
    # tip cap
    put(img, 12, 0, hi)
    return img


# Chunk cube atlas: 5x5 face regions.
#   (0,0)-(4,4)  side face
#   (8,0)-(12,4) pierced face (skewer hole in the middle)
def draw_chunk_3d_atlas(palette, cooked=False):
    img = blank()
    side = [
        "sbbhh",
        "bbhhh",
        "bmbbh",
        "sbmbb",
        "ssbbb",
    ]
    pierced = [
        "sbbbh",
        "bbhbh",
        "bhObb",
        "sbbbb",
        "ssbbb",
    ]
    if cooked:
        side = [
            "sGbhh",
            "bbhhZ",
            "bmbGh",
            "sGmbb",
            "ssbbb",
        ]
        pierced = [
            "sbbGh",
            "bGhbh",
            "bhObb",
            "sbbGb",
            "ssbbb",
        ]
    hole = 40
    for region, ox in ((side, 0), (pierced, 8)):
        for ry, row in enumerate(region):
            for rx, ch in enumerate(row):
                if ch == "O":
                    put(img, ox + rx, ry, (hole, hole, hole))
                else:
                    v = palette[ch] if ch in palette else palette["b"]
                    put(img, ox + rx, ry, (v, v, v))
    return img


# ────────────────────────────────────────────────────────────────────────────
# 3D model JSON (elements rotated -45° so the spear lies along the same
# diagonal a flat sprite would — the proven display transforms just work)
# ────────────────────────────────────────────────────────────────────────────

ROT = {"origin": [8, 8, 8], "axis": "z", "angle": -45}

DISPLAY = {
    "firstperson_righthand": {
        "rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.9, 0.9, 0.9],
    },
    "firstperson_lefthand": {
        "rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.9, 0.9, 0.9],
    },
    "thirdperson_righthand": {
        "rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85],
    },
    "thirdperson_lefthand": {
        "rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85],
    },
    "head": {
        "rotation": [0, 180, 0], "translation": [0, 12, 0], "scale": [1, 1, 1],
    },
}

# Chunk cubes: (center_y, size) along the unrotated vertical shaft.
CHUNK_SLOTS = [(5.4, 3.6), (9.0, 3.1), (12.4, 3.4)]


def shaft_elements():
    els = []
    els.append({
        "from": [7.55, -3, 7.55], "to": [8.45, 17, 8.45],
        "rotation": ROT,
        "faces": {
            "west":  {"uv": [0, 0, 1, 16], "texture": "#skewer"},
            "north": {"uv": [1, 0, 2, 16], "texture": "#skewer"},
            "east":  {"uv": [2, 0, 3, 16], "texture": "#skewer"},
            "south": {"uv": [3, 0, 4, 16], "texture": "#skewer"},
            "down":  {"uv": [1, 15, 2, 16], "texture": "#skewer"},
            "up":    {"uv": [1, 0, 2, 1], "texture": "#skewer"},
        },
    })
    els.append({
        "from": [7.1, 16.8, 7.7], "to": [8.9, 20.8, 8.3],
        "rotation": ROT,
        "faces": {
            "north": {"uv": [5, 0, 9, 8], "texture": "#skewer"},
            "south": {"uv": [9, 0, 5, 8], "texture": "#skewer"},
            "west":  {"uv": [10, 0, 11, 8], "texture": "#skewer"},
            "east":  {"uv": [10, 0, 11, 8], "texture": "#skewer"},
            "up":    {"uv": [12, 0, 13, 1], "texture": "#skewer"},
            "down":  {"uv": [10, 7, 11, 8], "texture": "#skewer"},
        },
    })
    return els


def chunk_element(slot_idx):
    cy, s = CHUNK_SLOTS[slot_idx]
    half = s / 2.0
    tint = slot_idx + 1
    side = {"uv": [0, 0, 5, 5], "texture": "#chunk", "tintindex": tint}
    pierced = {"uv": [8, 0, 13, 5], "texture": "#chunk", "tintindex": tint}
    return {
        "from": [round(8 - half, 3), round(cy - half, 3), round(8 - half, 3)],
        "to": [round(8 + half, 3), round(cy + half, 3), round(8 + half, 3)],
        "rotation": ROT,
        "faces": {
            "north": dict(side), "south": dict(side),
            "west": dict(side), "east": dict(side),
            "up": dict(pierced), "down": dict(pierced),
        },
    }


def parent_3d_model(n_chunks):
    els = shaft_elements()
    for k in range(n_chunks):
        els.append(chunk_element(k))
    return {
        "texture_size": [16, 16],
        "display": DISPLAY,
        "elements": els,
    }


# ────────────────────────────────────────────────────────────────────────────
# Model + item definition JSON emitters
# ────────────────────────────────────────────────────────────────────────────

def flat_model(base_texture, n_chunks, slot_prefix="kebab_slot", steam=False):
    m = {"parent": "minecraft:item/generated", "textures": {"layer0": f"mob_kebab:item/{base_texture}"}}
    layer = 1
    for k in range(n_chunks):
        m["textures"][f"layer{layer}"] = f"mob_kebab:item/{slot_prefix}_{k}"
        layer += 1
    if steam:
        m["textures"][f"layer{layer}"] = "mob_kebab:item/kebab_steam"
    return m


def hand_model(n_chunks, skewer_atlas, chunk_atlas):
    return {
        "parent": f"mob_kebab:item/skewer_3d_{n_chunks}",
        "textures": {
            "skewer": f"mob_kebab:item/{skewer_atlas}",
            "chunk": f"mob_kebab:item/{chunk_atlas}",
        },
    }


def cmd_tint(index, default_rgb):
    return {"type": "minecraft:custom_model_data", "index": index, "default": rgb_int(default_rgb)}


def const_tint():
    return {"type": "minecraft:constant", "value": WHITE}


def tint_list(n_chunks, default_rgb, trailing_const=0):
    tints = [const_tint()]
    for k in range(n_chunks):
        tints.append(cmd_tint(k, default_rgb))
    for _ in range(trailing_const):
        tints.append(const_tint())
    return tints


def model_entry(model_id, tints=None):
    entry = {"type": "minecraft:model", "model": f"mob_kebab:item/{model_id}"}
    if tints:
        entry["tints"] = tints
    return entry


def range_dispatch(entries, fallback):
    return {
        "type": "minecraft:range_dispatch",
        "property": "minecraft:custom_model_data",
        "index": 0,
        "entries": entries,
        "fallback": fallback,
    }


def skewer_item_def(tier):
    flat_entries = []
    hand_entries = []
    for n in (1, 2, 3):
        flat_entries.append({
            "threshold": n,
            "model": model_entry(f"{tier}_skewer_{n}_base", tint_list(n, RAW_DEFAULT)),
        })
        hand_entries.append({
            "threshold": n,
            "model": model_entry(f"{tier}_skewer_{n}_in_hand", tint_list(n, RAW_DEFAULT)),
        })
    return {
        "model": {
            "type": "minecraft:select",
            "property": "minecraft:display_context",
            "cases": [
                {
                    "when": ["gui", "ground", "fixed", "on_shelf"],
                    "model": range_dispatch(flat_entries, model_entry(f"{tier}_skewer_base")),
                }
            ],
            "fallback": range_dispatch(hand_entries, model_entry(f"{tier}_skewer_in_hand")),
        }
    }


def cooked_item_def():
    flat_entries = []
    hand_entries = []
    for n in (1, 2, 3):
        flat_entries.append({
            "threshold": n,
            "model": model_entry(f"cooked_mob_kebab_{n}_base",
                                 tint_list(n, COOKED_DEFAULT, trailing_const=1)),
        })
        hand_entries.append({
            "threshold": n,
            "model": model_entry(f"cooked_mob_kebab_{n}_in_hand", tint_list(n, COOKED_DEFAULT)),
        })
    # Fallback (no component data, e.g. /give): full 3-chunk kebab with default tints
    flat_fb = model_entry("cooked_mob_kebab_3_base", tint_list(3, COOKED_DEFAULT, trailing_const=1))
    hand_fb = model_entry("cooked_mob_kebab_3_in_hand", tint_list(3, COOKED_DEFAULT))
    return {
        "model": {
            "type": "minecraft:select",
            "property": "minecraft:display_context",
            "cases": [
                {
                    "when": ["gui", "ground", "fixed", "on_shelf"],
                    "model": range_dispatch(flat_entries, flat_fb),
                }
            ],
            "fallback": range_dispatch(hand_entries, hand_fb),
        }
    }


# ────────────────────────────────────────────────────────────────────────────
# Main
# ────────────────────────────────────────────────────────────────────────────

def save_png(img, name):
    path = os.path.join(TEX, name)
    img.save(path)
    print(f"  tex    {name}")


def save_json(obj, folder, name):
    path = os.path.join(folder, name)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")
    kind = "model" if folder == MODELS else "itemdef"
    print(f"  {kind}  {name}")


def main():
    os.makedirs(TEX, exist_ok=True)
    os.makedirs(MODELS, exist_ok=True)
    os.makedirs(ITEMS, exist_ok=True)

    print("Textures:")
    # Flat tier sprites + 3D atlases
    for tier, cfg in TIERS.items():
        save_png(draw_skewer_sprite(cfg), f"{tier}_skewer.png")
        save_png(draw_3d_atlas(cfg), f"{tier}_skewer_3d.png")

    # Cooked kebab stick (flat + 3D atlas)
    save_png(draw_skewer_sprite(COOKED_STICK), "cooked_kebab_base.png")
    save_png(draw_3d_atlas(COOKED_STICK), "kebab_stick_3d.png")

    # Chunk overlays (flat)
    for k in range(3):
        save_png(draw_slot(RAW_SHAPES[k], RAW_CHUNK, SLOT_ANCHORS[k]), f"kebab_slot_{k}.png")
        save_png(draw_slot(COOKED_SHAPES[k], COOKED_CHUNK, SLOT_ANCHORS[k]), f"cooked_slot_{k}.png")

    # Chunk cube atlases (3D)
    save_png(draw_chunk_3d_atlas(RAW_CHUNK), "kebab_chunk_3d.png")
    save_png(draw_chunk_3d_atlas(COOKED_CHUNK, cooked=True), "kebab_chunk_3d_cooked.png")

    # Steam animation
    save_png(draw_steam_frames(), "kebab_steam.png")
    with open(os.path.join(TEX, "kebab_steam.png.mcmeta"), "w") as f:
        json.dump({"animation": {"frametime": 4, "interpolate": False}}, f, indent=2)
        f.write("\n")
    print("  tex    kebab_steam.png.mcmeta")

    print("Models:")
    # 3D parents
    for n in range(4):
        save_json(parent_3d_model(n), MODELS, f"skewer_3d_{n}.json")

    # Per-tier models
    for tier in TIERS:
        save_json(flat_model(f"{tier}_skewer", 0), MODELS, f"{tier}_skewer_base.json")
        save_json(hand_model(0, f"{tier}_skewer_3d", "kebab_chunk_3d"),
                  MODELS, f"{tier}_skewer_in_hand.json")
        for n in (1, 2, 3):
            save_json(flat_model(f"{tier}_skewer", n), MODELS, f"{tier}_skewer_{n}_base.json")
            save_json(hand_model(n, f"{tier}_skewer_3d", "kebab_chunk_3d"),
                      MODELS, f"{tier}_skewer_{n}_in_hand.json")

    # Cooked kebab models
    for n in (1, 2, 3):
        save_json(flat_model("cooked_kebab_base", n, slot_prefix="cooked_slot", steam=True),
                  MODELS, f"cooked_mob_kebab_{n}_base.json")
        save_json(hand_model(n, "kebab_stick_3d", "kebab_chunk_3d_cooked"),
                  MODELS, f"cooked_mob_kebab_{n}_in_hand.json")

    print("Item definitions:")
    for tier in TIERS:
        save_json(skewer_item_def(tier), ITEMS, f"{tier}_skewer.json")
    save_json(cooked_item_def(), ITEMS, "cooked_mob_kebab.json")

    print("Done.")


if __name__ == "__main__":
    main()
