package com.mobkebab.item;

import com.mobkebab.component.ModComponents;
import com.mobkebab.component.SkeweredMobData;
import com.mobkebab.component.SkeweredMobsComponent;
import com.mobkebab.effect.KebabEffectPool;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.function.Consumer;

/**
 * The cooked product of a loaded netherite skewer surviving in lava.
 * Eating it restores hunger and applies a random status effect weighted
 * by which mobs were on the skewer (passive = beneficial, hostile = harmful).
 */
public class CookedMobKebabItem extends Item {

    public CookedMobKebabItem(Settings settings) {
        super(settings);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        // Let the food component handle hunger/saturation
        ItemStack result = super.finishUsing(stack, world, user);

        if (!world.isClient() && user instanceof PlayerEntity player) {
            // Read which mobs were on the skewer
            SkeweredMobsComponent comp = stack.get(ModComponents.SKEWERED_MOBS);
            if (comp != null && !comp.isEmpty()) {
                // Roll a weighted random effect based on the mob composition
                StatusEffectInstance effect = KebabEffectPool.rollEffect(comp, world.getRandom());
                if (effect != null) {
                    player.addStatusEffect(effect);

                    // Dramatic announcement
                    player.sendMessage(
                            Text.literal("The kebab grants you: ")
                                    .formatted(Formatting.GOLD)
                                    .append(Text.translatable(effect.getEffectType().value().getTranslationKey())
                                            .formatted(Formatting.YELLOW)),
                            true // action bar
                    );
                }
            }
        }

        return result;
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context,
                               TooltipDisplayComponent displayComponent,
                               Consumer<Text> textConsumer, TooltipType type) {
        super.appendTooltip(stack, context, displayComponent, textConsumer, type);

        SkeweredMobsComponent comp = stack.get(ModComponents.SKEWERED_MOBS);
        if (comp != null && !comp.isEmpty()) {
            textConsumer.accept(Text.translatable("tooltip.mob_kebab.made_from")
                    .formatted(Formatting.GRAY));
            for (SkeweredMobData mob : comp.mobs()) {
                String name = mob.customName().orElse(formatEntityTypeName(mob.entityType()));
                textConsumer.accept(Text.literal("  " + name).formatted(Formatting.WHITE));
            }
        }

        textConsumer.accept(Text.empty());
        textConsumer.accept(Text.translatable("tooltip.mob_kebab.eat_gamble")
                .formatted(Formatting.GOLD));
        textConsumer.accept(Text.translatable("tooltip.mob_kebab.flavor")
                .formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
    }

    private String formatEntityTypeName(Identifier id) {
        String path = id.getPath();
        String[] words = path.split("_");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(Character.toUpperCase(word.charAt(0)));
                sb.append(word.substring(1));
            }
        }
        return sb.toString();
    }
}
