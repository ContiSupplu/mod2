package com.mobkebab.util;

import net.minecraft.util.Identifier;

import java.util.Map;

/**
 * Maps mob types to the color their meat chunk takes on the skewer.
 *
 * The chunk textures are grayscale; the client multiplies them by these
 * colors via {@code minecraft:custom_model_data} tints, so a creeper kebab
 * is green, a pig kebab is pink, and so on. Unknown (e.g. modded) mobs get
 * a stable hash-derived pastel so every mob still has its own color.
 */
public final class MobColors {

    private MobColors() {}

    private static final Map<String, Integer> COLORS = Map.ofEntries(
            // ── Farm & friendly ─────────────────────────────
            Map.entry("minecraft:pig", 0xF0A8B0),
            Map.entry("minecraft:cow", 0x8A5432),
            Map.entry("minecraft:mooshroom", 0xA42D2D),
            Map.entry("minecraft:sheep", 0xE4E0DA),
            Map.entry("minecraft:chicken", 0xF2EBDD),
            Map.entry("minecraft:rabbit", 0xB08A66),
            Map.entry("minecraft:horse", 0x9A6B3F),
            Map.entry("minecraft:donkey", 0x8A7A6A),
            Map.entry("minecraft:mule", 0x7A5A4A),
            Map.entry("minecraft:camel", 0xD8A868),
            Map.entry("minecraft:llama", 0xD8C8A8),
            Map.entry("minecraft:trader_llama", 0xC8B898),
            Map.entry("minecraft:goat", 0xD8D0C4),
            Map.entry("minecraft:cat", 0xE8B88A),
            Map.entry("minecraft:ocelot", 0xE8C858),
            Map.entry("minecraft:wolf", 0xC8C4BD),
            Map.entry("minecraft:fox", 0xE37C21),
            Map.entry("minecraft:panda", 0xE6E2DD),
            Map.entry("minecraft:polar_bear", 0xE8E8E0),
            Map.entry("minecraft:parrot", 0xE83A3A),
            Map.entry("minecraft:bat", 0x6B5B4B),
            Map.entry("minecraft:bee", 0xE9C33A),
            Map.entry("minecraft:villager", 0xBD8B72),
            Map.entry("minecraft:wandering_trader", 0x4A6BD8),
            Map.entry("minecraft:sniffer", 0xB4534B),
            Map.entry("minecraft:armadillo", 0xB07A5A),
            Map.entry("minecraft:allay", 0x6BC8E8),
            Map.entry("minecraft:iron_golem", 0xC8B8A8),
            Map.entry("minecraft:snow_golem", 0xE8F0F0),
            Map.entry("minecraft:copper_golem", 0xC8703A),

            // ── Aquatic ─────────────────────────────────────
            Map.entry("minecraft:squid", 0x4A6B8A),
            Map.entry("minecraft:glow_squid", 0x3FD1C0),
            Map.entry("minecraft:dolphin", 0x8AA8C0),
            Map.entry("minecraft:turtle", 0x4E8A4B),
            Map.entry("minecraft:salmon", 0xC05A4E),
            Map.entry("minecraft:cod", 0xB09A72),
            Map.entry("minecraft:tropical_fish", 0xE86A3C),
            Map.entry("minecraft:pufferfish", 0xE8C33A),
            Map.entry("minecraft:axolotl", 0xF0A8C8),
            Map.entry("minecraft:frog", 0xB06E4F),
            Map.entry("minecraft:tadpole", 0x6D533D),
            Map.entry("minecraft:guardian", 0x6BA394),
            Map.entry("minecraft:elder_guardian", 0x8A9E96),

            // ── Hostile ─────────────────────────────────────
            Map.entry("minecraft:zombie", 0x52A03E),
            Map.entry("minecraft:zombie_villager", 0x6BA05A),
            Map.entry("minecraft:husk", 0xB8A16A),
            Map.entry("minecraft:drowned", 0x56B09C),
            Map.entry("minecraft:skeleton", 0xC7C7BC),
            Map.entry("minecraft:stray", 0xA8B8B8),
            Map.entry("minecraft:bogged", 0x7A8A5A),
            Map.entry("minecraft:wither_skeleton", 0x4A4A4A),
            Map.entry("minecraft:creeper", 0x4FBB4A),
            Map.entry("minecraft:spider", 0x54443B),
            Map.entry("minecraft:cave_spider", 0x2C6E52),
            Map.entry("minecraft:enderman", 0x7A3FB5),
            Map.entry("minecraft:endermite", 0x6B4A8A),
            Map.entry("minecraft:silverfish", 0x9AA3A8),
            Map.entry("minecraft:witch", 0x6B4E9E),
            Map.entry("minecraft:slime", 0x79C860),
            Map.entry("minecraft:phantom", 0x6D86C8),
            Map.entry("minecraft:pillager", 0x96A0A3),
            Map.entry("minecraft:vindicator", 0x8E9796),
            Map.entry("minecraft:evoker", 0x96A0A3),
            Map.entry("minecraft:ravager", 0x7A8A8A),
            Map.entry("minecraft:vex", 0x7E93B5),
            Map.entry("minecraft:warden", 0x2E5E60),
            Map.entry("minecraft:breeze", 0x8AA8D8),
            Map.entry("minecraft:creaking", 0x5A4A3A),

            // ── Nether ──────────────────────────────────────
            Map.entry("minecraft:blaze", 0xE8A33C),
            Map.entry("minecraft:magma_cube", 0xD3491D),
            Map.entry("minecraft:ghast", 0xE5E1E1),
            Map.entry("minecraft:happy_ghast", 0xE5E1EB),
            Map.entry("minecraft:piglin", 0xF0B487),
            Map.entry("minecraft:piglin_brute", 0xE0A477),
            Map.entry("minecraft:zombified_piglin", 0xD98C8C),
            Map.entry("minecraft:hoglin", 0xC57C57),
            Map.entry("minecraft:zoglin", 0xD88A8A),
            Map.entry("minecraft:strider", 0xB03A4B),

            // ── End ─────────────────────────────────────────
            Map.entry("minecraft:shulker", 0x916B91),
            Map.entry("minecraft:ender_dragon", 0x8A3AD8)
    );

    /** Chunk tint for a raw (just skewered) mob. */
    public static int colorFor(Identifier entityType) {
        Integer c = COLORS.get(entityType.toString());
        if (c != null) return c;
        return hashColor(entityType.toString());
    }

    /** Chunk tint after cooking — the raw color blended toward roasted brown. */
    public static int cookedColorFor(Identifier entityType) {
        int raw = colorFor(entityType);
        int r = (raw >> 16) & 0xFF;
        int g = (raw >> 8) & 0xFF;
        int b = raw & 0xFF;
        // 45% original color, 55% warm roast brown
        r = (int) (r * 0.45 + 205 * 0.55);
        g = (int) (g * 0.45 + 134 * 0.55);
        b = (int) (b * 0.45 + 66 * 0.55);
        return (r << 16) | (g << 8) | b;
    }

    /** Stable pastel for unmapped mobs, derived from the id hash. */
    private static int hashColor(String id) {
        int h = Math.floorMod(id.hashCode(), 360);
        return hsvToRgb(h / 360f, 0.55f, 0.82f);
    }

    private static int hsvToRgb(float h, float s, float v) {
        int i = (int) (h * 6) % 6;
        float f = h * 6 - (int) (h * 6);
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);
        float r, g, b;
        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }
}
