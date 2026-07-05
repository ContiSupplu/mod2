"""
Generates skewer texture variants showing 1, 2, and 3 meat chunks on the stick.
Each variant overlays small pixel-art meat pieces onto the base skewer texture.
Reads the existing skewer textures and adds colorful meat lumps.
"""

from PIL import Image, ImageDraw
import os

TEXTURE_DIR = os.path.join("src", "main", "resources", "assets", "mob_kebab", "textures", "item")

# Meat chunk colors — warm, appetizing tones that look like cooked meat
MEAT_COLORS = [
    {"outer": (139, 69, 19), "inner": (205, 133, 63), "highlight": (222, 184, 135)},   # Brown/tan
    {"outer": (178, 34, 34), "inner": (220, 80, 60), "highlight": (255, 160, 122)},     # Red/salmon  
    {"outer": (160, 82, 45), "inner": (210, 140, 80), "highlight": (244, 200, 140)},    # Sienna/golden
]

# Positions along the skewer shaft (the stick runs from ~(1,14) to ~(14,1) diagonally)
# These are pixel positions for meat chunks along that diagonal
CHUNK_POSITIONS_1 = [(7, 8)]           # Center of shaft
CHUNK_POSITIONS_2 = [(5, 10), (9, 6)]  # Two spots along shaft
CHUNK_POSITIONS_3 = [(4, 11), (7, 8), (10, 5)]  # Three evenly spaced

def draw_meat_chunk(img, cx, cy, color_set, size=3):
    """Draw a small meat chunk centered at (cx, cy)."""
    draw = ImageDraw.Draw(img)
    outer = color_set["outer"]
    inner = color_set["inner"]
    highlight = color_set["highlight"]
    
    if size >= 3:
        # 3x3 meat chunk with shading
        # Outer ring
        for dx in range(-1, 2):
            for dy in range(-1, 2):
                px, py = cx + dx, cy + dy
                if 0 <= px < 16 and 0 <= py < 16:
                    if abs(dx) + abs(dy) == 2:
                        # Corners — outer color
                        img.putpixel((px, py), outer + (255,))
                    elif abs(dx) + abs(dy) == 1:
                        # Edges — inner color
                        img.putpixel((px, py), inner + (255,))
                    else:
                        # Center — highlight
                        img.putpixel((px, py), highlight + (255,))
    else:
        # 2x2 small chunk
        for dx in range(2):
            for dy in range(2):
                px, py = cx + dx, cy + dy
                if 0 <= px < 16 and 0 <= py < 16:
                    c = highlight if (dx + dy) == 0 else inner if (dx + dy) == 1 else outer
                    img.putpixel((px, py), c + (255,))


def generate_variants(skewer_name):
    """Generate 1, 2, and 3 meat chunk variants for a skewer."""
    base_path = os.path.join(TEXTURE_DIR, f"{skewer_name}.png")
    if not os.path.exists(base_path):
        print(f"  WARNING: {base_path} not found, skipping")
        return
    
    base = Image.open(base_path).convert("RGBA")
    
    for count, positions in [(1, CHUNK_POSITIONS_1), (2, CHUNK_POSITIONS_2), (3, CHUNK_POSITIONS_3)]:
        variant = base.copy()
        for i, (cx, cy) in enumerate(positions):
            color_set = MEAT_COLORS[i % len(MEAT_COLORS)]
            draw_meat_chunk(variant, cx, cy, color_set, size=3)
        
        out_path = os.path.join(TEXTURE_DIR, f"{skewer_name}_{count}.png")
        variant.save(out_path)
        print(f"  Created {skewer_name}_{count}.png")


def main():
    print("Generating skewer kebab variants...")
    for name in ["wooden_skewer", "iron_skewer", "diamond_skewer", "netherite_skewer"]:
        print(f"Processing {name}:")
        generate_variants(name)
    print("Done!")


if __name__ == "__main__":
    main()
