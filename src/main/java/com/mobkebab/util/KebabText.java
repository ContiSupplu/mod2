package com.mobkebab.util;

import com.mobkebab.component.SkeweredMobData;
import com.mobkebab.component.SkeweredMobsComponent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/**
 * Shared text helpers for skewer/kebab tooltips and messages.
 */
public final class KebabText {

    private KebabText() {}

    /** "minecraft:cave_spider" → "Cave Spider" */
    public static String prettyName(Identifier id) {
        String[] words = id.getPath().split("_");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(word.charAt(0)));
            sb.append(word.substring(1));
        }
        return sb.toString();
    }

    /** Tooltip line for one skewered mob: a chunk-colored pip + the mob's name. */
    public static Text mobLine(SkeweredMobData mob, boolean cooked) {
        int color = cooked
                ? MobColors.cookedColorFor(mob.entityType())
                : MobColors.colorFor(mob.entityType());
        String name = mob.customName().orElse(prettyName(mob.entityType()));
        return Text.literal(" ● ").withColor(color)
                .append(Text.literal(name).formatted(Formatting.WHITE));
    }

    /** Slot indicator row: one colored pip per mob, hollow pips for free slots. */
    public static Text slotPips(SkeweredMobsComponent comp, boolean cooked) {
        MutableText line = Text.literal("");
        for (int i = 0; i < SkeweredMobsComponent.MAX_MOBS; i++) {
            if (i < comp.count()) {
                Identifier type = comp.mobs().get(i).entityType();
                int color = cooked
                        ? MobColors.cookedColorFor(type)
                        : MobColors.colorFor(type);
                line.append(Text.literal("● ").withColor(color));
            } else {
                line.append(Text.literal("○ ").formatted(Formatting.DARK_GRAY));
            }
        }
        line.append(Text.literal(comp.count() + "/" + SkeweredMobsComponent.MAX_MOBS)
                .formatted(Formatting.DARK_GRAY));
        return line;
    }
}
