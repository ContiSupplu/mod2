package com.mobkebab.item;

import com.mobkebab.component.ModComponents;
import com.mobkebab.component.SkeweredMobData;
import com.mobkebab.component.SkeweredMobsComponent;
import com.mobkebab.effect.KebabEffectPool;
import com.mobkebab.util.KebabText;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.function.Consumer;

/**
 * The cooked product of a loaded netherite skewer surviving in lava.
 * Eating it restores hunger and applies a random status effect weighted
 * by which mobs were on the skewer (passive = beneficial, hostile = harmful).
 *
 * The reveal is a little show: sparkles and a level-up chime for a lucky
 * roll, smoke and a burp for an unlucky one.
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
            SkeweredMobsComponent comp = stack.get(ModComponents.SKEWERED_MOBS);
            if (comp != null && !comp.isEmpty()) {
                StatusEffectInstance effect = KebabEffectPool.rollEffect(comp, world.getRandom());
                if (effect != null) {
                    player.addStatusEffect(effect);

                    boolean lucky = effect.getEffectType().value().getCategory()
                            != StatusEffectCategory.HARMFUL;

                    if (world instanceof ServerWorld serverWorld) {
                        if (lucky) {
                            serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                                    player.getX(), player.getBodyY(0.7), player.getZ(),
                                    16, 0.5, 0.6, 0.5, 0.1);
                        } else {
                            serverWorld.spawnParticles(ParticleTypes.SMOKE,
                                    player.getX(), player.getBodyY(0.7), player.getZ(),
                                    14, 0.4, 0.5, 0.4, 0.02);
                        }
                    }

                    if (lucky) {
                        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP,
                                SoundCategory.PLAYERS, 0.6f, 1.2f);
                    } else {
                        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_BURP,
                                SoundCategory.PLAYERS, 1.0f, 0.6f);
                    }

                    Text effectName = Text.translatable(
                                    effect.getEffectType().value().getTranslationKey())
                            .formatted(lucky ? Formatting.GREEN : Formatting.RED);
                    player.sendMessage(
                            Text.translatable("message.mob_kebab.grants", effectName)
                                    .formatted(Formatting.GOLD),
                            true);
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
                textConsumer.accept(KebabText.mobLine(mob, true));
            }
        }

        textConsumer.accept(Text.empty());
        textConsumer.accept(Text.translatable("tooltip.mob_kebab.eat_gamble")
                .formatted(Formatting.GOLD));
        textConsumer.accept(Text.translatable("tooltip.mob_kebab.flavor")
                .formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
    }
}
