#!/usr/bin/env python3
"""
Generate all item textures for the Mob Kebab Minecraft mod.

Creates 16x16 pixel PNG textures with vanilla Minecraft pixel-art style:
  - Limited color palettes (2-3 tones per material)
  - No anti-aliasing — hard pixel edges only
  - Diagonal orientation (bottom-left to top-right) like vanilla tools
  - Shading consistent with Minecraft's upper-left light source

Run from project root:
    python tools/generate_textures.py

Generated files:
    src/main/resources/assets/mob_kebab/textures/item/wooden_skewer.png
    src/main/resources/assets/mob_kebab/textures/item/iron_skewer.png
    src/main/resources/assets/mob_kebab/textures/item/diamond_skewer.png
    src/main/resources/assets/mob_kebab/textures/item/netherite_skewer.png
    src/main/resources/assets/mob_kebab/textures/item/cooked_mob_kebab.png
    src/main/resources/assets/mob_kebab/icon.png
"""

import os
from PIL import Image


# ---------------------------------------------------------------------------
# Path configuration
# ---------------------------------------------------------------------------
PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

TEXTURE_DIR = os.path.join(
    PROJECT_ROOT, "src", "main", "resources", "assets",
    "mob_kebab", "textures", "item",
)

ASSET_DIR = os.path.join(
    PROJECT_ROOT, "src", "main", "resources", "assets", "mob_kebab",
)


# ---------------------------------------------------------------------------
# Color palettes — (R, G, B, A)
# Each material uses three tones: dark (shadow), mid (base), light (highlight)
# ---------------------------------------------------------------------------
WOOD = {
    "dark":  (107,  66,  38, 255),   # #6B4226
    "mid":   (139, 107,  61, 255),   # #8B6B3D
    "light": (168, 134,  84, 255),   # #A88654
}

IRON = {
    "dark":  (114, 114, 114, 255),   # #727272
    "mid":   (160, 160, 160, 255),   # #A0A0A0
    "light": (200, 200, 200, 255),   # #C8C8C8
}

DIAMOND = {
    "dark":  ( 31, 175, 151, 255),   # #1FAF97
    "mid":   ( 51, 197, 169, 255),   # #33C5A9
    "light": (106, 228, 209, 255),   # #6AE4D1
}

NETHERITE = {
    "dark":  ( 51,  38,  38, 255),   # #332626
    "mid":   ( 68,  51,  51, 255),   # #443333
    "light": ( 88,  76,  76, 255),   # #584C4C
}

MEAT = {
    "dark":  (139,  69,  19, 255),   # #8B4513
    "mid":   (160,  82,  45, 255),   # #A0522D
    "light": (205, 133,  63, 255),   # #CD853F
}

# Darker char marks on the cooked meat
CHAR = (89, 45, 12, 255)            # #592D0C


# ---------------------------------------------------------------------------
# Shaft geometry
# ---------------------------------------------------------------------------
# The skewer runs diagonally from bottom-left to top-right across the 16×16
# canvas, similar to how vanilla swords and tools are oriented.
# 14 pixels long: (1,14) → (14,1)
SHAFT = [
    ( 1, 14), ( 2, 13), ( 3, 12), ( 4, 11), ( 5, 10),
    ( 6,  9), ( 7,  8), ( 8,  7), ( 9,  6), (10,  5),
    (11,  4), (12,  3), (13,  2), (14,  1),
]

# Where the material tip begins on tipped skewers (indices 10-13 = 4 pixels)
TIP_START = 10


# ---------------------------------------------------------------------------
# Drawing helpers
# ---------------------------------------------------------------------------
def new_texture():
    """Create a blank 16×16 RGBA image (fully transparent background)."""
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def px(img, x, y, color):
    """Set a single pixel, with bounds checking."""
    if 0 <= x < 16 and 0 <= y < 16:
        img.putpixel((x, y), color)


def shade_for_position(frac):
    """Return the shade key for a normalized position along a section."""
    if frac < 0.25:
        return "dark"
    elif frac < 0.75:
        return "mid"
    else:
        return "light"


def draw_shaft_line(img, colors, start, end):
    """
    Draw the core 1-pixel-wide shaft line from SHAFT[start] to SHAFT[end-1].
    Colors transition dark → mid → light along the length.
    """
    length = end - start
    for i in range(start, end):
        x, y = SHAFT[i]
        frac = (i - start) / max(length - 1, 1)
        px(img, x, y, colors[shade_for_position(frac)])


def draw_shaft_depth(img, colors, start, end):
    """
    Add subtle depth to the shaft with shadow/highlight pixels.

    Minecraft uses an upper-left light source, so:
      - Highlight pixels sit above the shaft line (y - 1)
      - Shadow pixels sit below the shaft line (y + 1)

    Only placed at every 3rd pixel to keep the skewer thin (1-2 px wide).
    """
    # Shadow pixels — below the shaft (every 3rd, starting at 'start')
    for i in range(start, end, 3):
        x, y = SHAFT[i]
        px(img, x, y + 1, colors["dark"])

    # Highlight pixels — above the shaft (every 3rd, offset by 1, skip ends)
    for i in range(start + 1, end - 1, 3):
        x, y = SHAFT[i]
        px(img, x, y - 1, colors["light"])


def draw_handle_base(img):
    """
    Add a slightly wider base at the handle end (bottom-left corner)
    to suggest a grip / blunt end. Two extra dark-wood pixels.
    """
    px(img, 0, 15, WOOD["dark"])
    px(img, 0, 14, WOOD["dark"])


def draw_skewer_section(img, colors, start, end):
    """Draw a complete shaft section with gradient + depth shading."""
    draw_shaft_line(img, colors, start, end)
    draw_shaft_depth(img, colors, start, end)


# ---------------------------------------------------------------------------
# Texture generators
# ---------------------------------------------------------------------------
def generate_wooden_skewer():
    """
    Wooden skewer — a long pointed wooden stick.
    Full shaft in wood tones, with a blunt handle base and pointed tip.
    """
    img = new_texture()

    # Full wooden shaft with depth shading
    draw_skewer_section(img, WOOD, 0, len(SHAFT))

    # Handle base (extra pixels at bottom-left for grip)
    draw_handle_base(img)

    # Emphasize the pointed tip — ensure the final pixel is bright
    px(img, 14, 1, WOOD["light"])

    return img


def generate_iron_skewer():
    """
    Iron skewer — wooden handle with a metallic iron tip.
    """
    img = new_texture()

    # Wooden handle section
    draw_skewer_section(img, WOOD, 0, TIP_START)
    draw_handle_base(img)

    # Iron tip section
    draw_skewer_section(img, IRON, TIP_START, len(SHAFT))

    # Bright tip point
    px(img, 14, 1, IRON["light"])

    # Transition pixel — slightly darkened where wood meets iron
    tx, ty = SHAFT[TIP_START]
    px(img, tx, ty, IRON["dark"])

    return img


def generate_diamond_skewer():
    """
    Diamond skewer — wooden handle with a sparkling diamond tip.
    """
    img = new_texture()

    # Wooden handle section
    draw_skewer_section(img, WOOD, 0, TIP_START)
    draw_handle_base(img)

    # Diamond tip section
    draw_skewer_section(img, DIAMOND, TIP_START, len(SHAFT))

    # Bright tip point
    px(img, 14, 1, DIAMOND["light"])

    # Transition pixel
    tx, ty = SHAFT[TIP_START]
    px(img, tx, ty, DIAMOND["dark"])

    # Small sparkle highlight — single pixel offset from the tip
    px(img, 13, 1, DIAMOND["light"])

    return img


def generate_netherite_skewer():
    """
    Netherite skewer — wooden handle with a dark, menacing netherite tip.
    Extra shadow pixels make the tip feel heavier and more ominous.
    """
    img = new_texture()

    # Wooden handle section
    draw_skewer_section(img, WOOD, 0, TIP_START)
    draw_handle_base(img)

    # Netherite tip — main line
    draw_shaft_line(img, NETHERITE, TIP_START, len(SHAFT))

    # Heavier shading for netherite — add shadow pixels on BOTH sides
    for i in range(TIP_START, len(SHAFT)):
        x, y = SHAFT[i]
        px(img, x, y + 1, NETHERITE["dark"])   # below
    for i in range(TIP_START, len(SHAFT) - 1):
        x, y = SHAFT[i]
        px(img, x, y - 1, NETHERITE["mid"])    # above (mid, not light)

    # Transition pixel
    tx, ty = SHAFT[TIP_START]
    px(img, tx, ty, NETHERITE["dark"])

    # Dark tip point
    px(img, 14, 1, NETHERITE["light"])

    # Extra menacing shadow at the tip
    px(img, 14, 2, NETHERITE["dark"])
    px(img, 15, 1, NETHERITE["dark"])

    return img


def generate_cooked_kebab():
    """
    Cooked mob kebab — a wooden skewer with 3 charred meat chunks.
    The meat chunks are small 5-6 pixel clusters that bulge from the shaft,
    colored in brownish-red to suggest cooked/charred meat.
    """
    img = new_texture()

    # Draw the wooden shaft (gradient only — no depth shading, since
    # the meat chunks provide all the visual interest)
    draw_shaft_line(img, WOOD, 0, len(SHAFT))

    # Handle base
    draw_handle_base(img)

    # --- Meat chunk 1: lower shaft (around SHAFT[3] = (4, 11)) ---
    cx, cy = SHAFT[3]
    px(img, cx - 1, cy - 1, MEAT["light"])   # top-left highlight
    px(img, cx,     cy - 1, MEAT["mid"])      # above
    px(img, cx - 1, cy,     MEAT["mid"])      # left
    px(img, cx,     cy,     MEAT["dark"])      # center (on shaft)
    px(img, cx + 1, cy,     CHAR)             # right char mark
    px(img, cx,     cy + 1, MEAT["dark"])      # below

    # --- Meat chunk 2: middle shaft (around SHAFT[6] = (7, 8)) ---
    cx, cy = SHAFT[6]
    px(img, cx,     cy - 1, MEAT["light"])    # above highlight
    px(img, cx + 1, cy - 1, MEAT["mid"])      # above-right
    px(img, cx - 1, cy,     MEAT["mid"])      # left
    px(img, cx,     cy,     MEAT["dark"])      # center (on shaft)
    px(img, cx + 1, cy,     MEAT["dark"])      # right
    px(img, cx,     cy + 1, CHAR)             # below char mark
    px(img, cx - 1, cy + 1, MEAT["dark"])     # below-left

    # --- Meat chunk 3: upper shaft (around SHAFT[9] = (10, 5)) ---
    cx, cy = SHAFT[9]
    px(img, cx - 1, cy - 1, MEAT["light"])   # top-left highlight
    px(img, cx,     cy - 1, MEAT["mid"])      # above
    px(img, cx - 1, cy,     MEAT["mid"])      # left
    px(img, cx,     cy,     MEAT["dark"])      # center (on shaft)
    px(img, cx + 1, cy,     MEAT["dark"])      # right
    px(img, cx + 1, cy + 1, CHAR)            # below-right char mark

    return img


def generate_icon(skewer_img):
    """
    Generate a 128×128 mod icon by scaling up the wooden skewer texture.
    Uses nearest-neighbor interpolation to preserve pixel art.
    """
    return skewer_img.resize((128, 128), Image.NEAREST)


# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------
def main():
    # Ensure output directories exist
    os.makedirs(TEXTURE_DIR, exist_ok=True)
    os.makedirs(ASSET_DIR, exist_ok=True)

    print("=" * 56)
    print("  Mob Kebab — Item Texture Generator")
    print("=" * 56)
    print(f"  Output: {TEXTURE_DIR}")
    print()

    # Generate all item textures
    textures = [
        ("wooden_skewer.png",   generate_wooden_skewer()),
        ("iron_skewer.png",     generate_iron_skewer()),
        ("diamond_skewer.png",  generate_diamond_skewer()),
        ("netherite_skewer.png", generate_netherite_skewer()),
        ("cooked_mob_kebab.png", generate_cooked_kebab()),
    ]

    for filename, img in textures:
        path = os.path.join(TEXTURE_DIR, filename)
        img.save(path)
        print(f"  [OK] {filename:30s} (16x16)")

    # Generate mod icon (scaled wooden skewer)
    icon = generate_icon(textures[0][1])
    icon_path = os.path.join(ASSET_DIR, "icon.png")
    icon.save(icon_path)
    print(f"  [OK] {'icon.png':30s} (128x128)")

    print()
    print(f"  Done! {len(textures) + 1} textures generated successfully.")
    print("=" * 56)


if __name__ == "__main__":
    main()
