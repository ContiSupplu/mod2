#!/usr/bin/env python3
"""
Renders a preview sheet of the Mob Kebab assets without launching Minecraft.

  * Composites the flat layered sprites with simulated custom_model_data
    tints (exactly how the game multiplies grayscale overlays by mob colors)
  * Software-renders the 3D in-hand element models (rotation, shading,
    textured faces) from an isometric camera

Output: tools/preview.png
"""

import json
import math
import os

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "mob_kebab", "textures", "item")
MODELS = os.path.join(ROOT, "src", "main", "resources", "assets", "mob_kebab", "models", "item")
OUT = os.path.join(ROOT, "tools", "preview.png")

# Sample mob tints (same values as MobColors.java)
PIG = (240, 168, 176)
CREEPER = (79, 187, 74)
COW = (122, 75, 43)
# Cooked = mix(raw, warm brown) — same formula as MobColors.cooked()
COOKED = [(221, 150, 115), (148, 158, 69), (168, 107, 56)]


def tex(name):
    return Image.open(os.path.join(TEX, name)).convert("RGBA")


def tint(img, rgb):
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            px[x, y] = (r * rgb[0] // 255, g * rgb[1] // 255, b * rgb[2] // 255, a)
    return out


def composite(layers):
    base = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for img in layers:
        base.alpha_composite(img)
    return base


# ───────────────────────── 3D renderer ─────────────────────────

def rot_z(p, origin, deg):
    a = math.radians(deg)
    x, y = p[0] - origin[0], p[1] - origin[1]
    return (x * math.cos(a) - y * math.sin(a) + origin[0],
            x * math.sin(a) + y * math.cos(a) + origin[1],
            p[2])


def view(p, yaw=35, pitch=25):
    ya, pa = math.radians(yaw), math.radians(pitch)
    x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
    x, z = x * math.cos(ya) + z * math.sin(ya), -x * math.sin(ya) + z * math.cos(ya)
    y, z = y * math.cos(pa) - z * math.sin(pa), y * math.sin(pa) + z * math.cos(pa)
    return (x, y, z)


FACE_CORNERS = {
    # (corner selectors for from/to box) in u-v order for uv mapping
    "north": lambda f, t: [(t[0], t[1], f[2]), (f[0], t[1], f[2]), (f[0], f[1], f[2]), (t[0], f[1], f[2])],
    "south": lambda f, t: [(f[0], t[1], t[2]), (t[0], t[1], t[2]), (t[0], f[1], t[2]), (f[0], f[1], t[2])],
    "west":  lambda f, t: [(f[0], t[1], f[2]), (f[0], t[1], t[2]), (f[0], f[1], t[2]), (f[0], f[1], f[2])],
    "east":  lambda f, t: [(t[0], t[1], t[2]), (t[0], t[1], f[2]), (t[0], f[1], f[2]), (t[0], f[1], t[2])],
    "up":    lambda f, t: [(f[0], t[1], f[2]), (t[0], t[1], f[2]), (t[0], t[1], t[2]), (f[0], t[1], t[2])],
    "down":  lambda f, t: [(f[0], f[1], t[2]), (t[0], f[1], t[2]), (t[0], f[1], f[2]), (f[0], f[1], f[2])],
}

SHADE = {"up": 1.0, "down": 0.55, "north": 0.85, "south": 0.85, "west": 0.7, "east": 0.7}


def render_model(model_path, textures, tints, size=320, scale=11.0):
    """Paint textured faces back-to-front. textures: dict var->Image."""
    model = json.load(open(model_path))
    if "parent" in model and model["parent"].startswith("mob_kebab:"):
        parent_name = model["parent"].split("/")[-1] + ".json"
        parent = json.load(open(os.path.join(MODELS, parent_name)))
        texmap = model.get("textures", {})
        model = parent
    else:
        texmap = model.get("textures", {})

    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))

    quads = []
    for el in model["elements"]:
        f, t = el["from"], el["to"]
        rot = el.get("rotation")
        for face, spec in el["faces"].items():
            corners = FACE_CORNERS[face](f, t)
            if rot:
                corners = [rot_z(c, rot["origin"], rot["angle"]) for c in corners]
            vcorners = [view(c) for c in corners]
            depth = sum(c[2] for c in vcorners) / 4
            quads.append((depth, face, vcorners, spec))

    quads.sort(key=lambda q: -q[0])  # far first

    def to_screen(p):
        return (size / 2 + p[0] * scale, size / 2 - p[1] * scale)

    draw = ImageDraw.Draw(canvas)
    for depth, face, vcorners, spec in quads:
        var = spec["texture"][1:]
        img = textures[texmap.get(var, "").split("/")[-1]]
        u1, v1, u2, v2 = spec["uv"]
        tint_rgb = None
        ti = spec.get("tintindex")
        if ti is not None and ti < len(tints):
            tint_rgb = tints[ti]
        shade = SHADE[face]
        # subdivide the quad and sample the texture
        N = 8
        for i in range(N):
            for j in range(N):
                # texture sample at cell center
                uu = u1 + (u2 - u1) * (i + 0.5) / N
                vv = v1 + (v2 - v1) * (j + 0.5) / N
                px = img.getpixel((min(15, max(0, int(uu))), min(15, max(0, int(vv)))))
                if px[3] == 0:
                    continue
                r, g, b = px[0], px[1], px[2]
                if tint_rgb:
                    r, g, b = r * tint_rgb[0] // 255, g * tint_rgb[1] // 255, b * tint_rgb[2] // 255
                r, g, b = int(r * shade), int(g * shade), int(b * shade)

                def lerp2(a, bpt, t):
                    return (a[0] + (bpt[0] - a[0]) * t, a[1] + (bpt[1] - a[1]) * t)

                c0, c1, c2, c3 = [to_screen(v) for v in vcorners]
                t0, t1s = i / N, (i + 1) / N
                s0, s1 = j / N, (j + 1) / N
                pa = lerp2(lerp2(c0, c1, t0), lerp2(c3, c2, t0), s0)
                pb = lerp2(lerp2(c0, c1, t1s), lerp2(c3, c2, t1s), s0)
                pc = lerp2(lerp2(c0, c1, t1s), lerp2(c3, c2, t1s), s1)
                pd = lerp2(lerp2(c0, c1, t0), lerp2(c3, c2, t0), s1)
                draw.polygon([pa, pb, pc, pd], fill=(r, g, b, 255))
    return canvas


# ───────────────────────── Sheet assembly ─────────────────────────

def upscale(img, k=10):
    return img.resize((img.width * k, img.height * k), Image.NEAREST)


def main():
    cells = []  # (label, image)

    # Empty tier sprites
    for tier in ("wooden", "iron", "diamond", "netherite"):
        cells.append((f"{tier} (gui)", upscale(tex(f"{tier}_skewer.png"))))

    # Wooden skewer loading up: pig -> +creeper -> +cow
    base = tex("wooden_skewer.png")
    s0, s1, s2 = tex("kebab_slot_0.png"), tex("kebab_slot_1.png"), tex("kebab_slot_2.png")
    cells.append(("1 mob (pig)", upscale(composite([base, tint(s0, PIG)]))))
    cells.append(("2 mobs (+creeper)", upscale(composite([base, tint(s0, PIG), tint(s1, CREEPER)]))))
    cells.append(("3 mobs (+cow)", upscale(composite([base, tint(s0, PIG), tint(s1, CREEPER), tint(s2, COW)]))))

    # Cooked kebab with steam frame 0
    ck = tex("cooked_kebab_base.png")
    c0, c1, c2 = tex("cooked_slot_0.png"), tex("cooked_slot_1.png"), tex("cooked_slot_2.png")
    steam = tex("kebab_steam.png").crop((0, 0, 16, 16))
    cells.append(("cooked kebab (gui)", upscale(composite(
        [ck, tint(c0, COOKED[0]), tint(c1, COOKED[1]), tint(c2, COOKED[2]), steam]))))

    # 3D renders
    tex3d = {
        "wooden_skewer_3d": tex("wooden_skewer_3d.png"),
        "netherite_skewer_3d": tex("netherite_skewer_3d.png"),
        "kebab_chunk_3d": tex("kebab_chunk_3d.png"),
        "kebab_chunk_3d_cooked": tex("kebab_chunk_3d_cooked.png"),
        "kebab_stick_3d": tex("kebab_stick_3d.png"),
    }
    tints3d = [None, PIG, CREEPER, COW]
    cells.append(("3D in-hand: wooden, 3 mobs",
                  render_model(os.path.join(MODELS, "wooden_skewer_3_in_hand.json"), tex3d, tints3d)))
    cells.append(("3D in-hand: netherite, empty",
                  render_model(os.path.join(MODELS, "netherite_skewer_in_hand.json"), tex3d, tints3d)))
    cells.append(("3D in-hand: cooked kebab",
                  render_model(os.path.join(MODELS, "cooked_mob_kebab_3_in_hand.json"), tex3d,
                               [None] + COOKED)))

    # Layout: grid of 4 columns
    cols = 4
    cw = max(c[1].width for c in cells) + 20
    ch = max(c[1].height for c in cells) + 36
    rows = (len(cells) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * cw, rows * ch), (36, 36, 42, 255))
    d = ImageDraw.Draw(sheet)
    for i, (label, img) in enumerate(cells):
        x, y = (i % cols) * cw, (i // cols) * ch
        sheet.paste(img, (x + (cw - img.width) // 2, y + 26), img)
        d.text((x + 10, y + 6), label, fill=(230, 230, 230, 255))
    sheet.save(OUT)
    print(f"saved {OUT}")


if __name__ == "__main__":
    main()
