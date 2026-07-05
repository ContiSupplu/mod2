package com.mobkebab.item;

import com.mobkebab.MobKebab;
import com.mobkebab.component.ModComponents;
import com.mobkebab.component.SkeweredMobData;
import com.mobkebab.component.SkeweredMobsComponent;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.NbtWriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * A tiered skewer/spear weapon. When hitting a mob, if there's room on the skewer (max 3),
 * the mob is captured as a snapshot and removed from the world. If full, deals normal damage.
 *
 * In 1.21.11, SwordItem no longer exists. We extend Item and use
 * ToolMaterial.applySwordSettings() during registration to get sword-like attack stats.
 */
public class SkewerItem extends Item {

    public SkewerItem(Settings settings) {
        super(settings);
    }

    @Override
    public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        MobKebab.LOGGER.info("[MobKebab] postHit called! Target: {}, Attacker: {}",
                target.getType().getUntranslatedName(), attacker.getName().getString());

        // Only run impale logic on the server
        if (!attacker.getEntityWorld().isClient()) {
            SkeweredMobsComponent comp = stack.get(ModComponents.SKEWERED_MOBS);

            MobKebab.LOGGER.info("[MobKebab] Component: {}, Target alive: {}, Impaleable: {}",
                    comp != null ? "found (count=" + comp.count() + ")" : "NULL",
                    target.isAlive(),
                    isImpaleable(target));

            if (comp != null && !comp.isFull() && isImpaleable(target)) {
                try {
                    // Snapshot the mob's data using the new WriteView system
                    NbtWriteView writeView = NbtWriteView.create(ErrorReporter.EMPTY);
                    target.writeData(writeView);
                    NbtCompound nbt = writeView.getNbt();

                    // Get the entity type ID
                    Identifier typeId = Registries.ENTITY_TYPE.getId(target.getType());

                    // Get custom name if present
                    String customName = target.hasCustomName() ? target.getCustomName().getString() : null;

                    // Create the snapshot data
                    SkeweredMobData data = SkeweredMobData.create(typeId, nbt, customName);

                    // Update the component
                    SkeweredMobsComponent newComp = comp.withAdded(data);
                    stack.set(ModComponents.SKEWERED_MOBS, newComp);

                    // Update CustomModelData so the item texture swaps
                    stack.set(DataComponentTypes.CUSTOM_MODEL_DATA,
                            new CustomModelDataComponent(
                                    java.util.List.of((float) newComp.count()),
                                    java.util.List.of(),
                                    java.util.List.of(),
                                    java.util.List.of()));

                    // Remove the mob from the world
                    target.discard();

                    // Feedback: play impale sound
                    attacker.getEntityWorld().playSound(
                            null,
                            attacker.getBlockPos(),
                            SoundEvents.ITEM_TRIDENT_HIT,
                            SoundCategory.PLAYERS,
                            1.0f,
                            0.7f + attacker.getEntityWorld().getRandom().nextFloat() * 0.3f
                    );

                    // Send chat feedback to the player
                    if (attacker instanceof PlayerEntity player) {
                        player.sendMessage(
                                Text.literal("Skewered a " + typeId.getPath() + "!")
                                        .formatted(Formatting.GREEN),
                                true
                        );
                    }

                    MobKebab.LOGGER.info("[MobKebab] Successfully impaled {}!", typeId);
                    return;
                } catch (Exception e) {
                    MobKebab.LOGGER.error("[MobKebab] Failed to impale mob!", e);
                }
            }
        }

        // Slots full or target not impaleable — normal weapon hit
        super.postHit(stack, target, attacker);
    }

    /**
     * Determines whether a mob can be impaled on the skewer.
     * Excludes bosses, players, and armor stands.
     * Note: we do NOT check isAlive() because postHit fires after damage,
     * and the mob may already be dead from the hit — we still want to capture it.
     */
    private boolean isImpaleable(LivingEntity target) {
        if (target instanceof PlayerEntity) return false;
        if (target instanceof WitherEntity) return false;
        if (target instanceof ArmorStandEntity) return false;
        return true;
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context,
                               TooltipDisplayComponent displayComponent,
                               Consumer<Text> textConsumer, TooltipType type) {
        super.appendTooltip(stack, context, displayComponent, textConsumer, type);

        SkeweredMobsComponent comp = stack.get(ModComponents.SKEWERED_MOBS);
        if (comp == null || comp.isEmpty()) {
            textConsumer.accept(Text.translatable("tooltip.mob_kebab.empty")
                    .formatted(Formatting.GRAY, Formatting.ITALIC));
            return;
        }

        // Show "Skewered:" header
        textConsumer.accept(Text.translatable("tooltip.mob_kebab.skewered")
                .formatted(Formatting.GRAY));

        // List each mob
        for (SkeweredMobData mob : comp.mobs()) {
            String mobName = mob.customName().orElse(formatEntityTypeName(mob.entityType()));
            textConsumer.accept(Text.literal("  " + mobName).formatted(Formatting.WHITE));
        }

        // Slot count
        textConsumer.accept(Text.literal(comp.count() + "/3 slots")
                .formatted(Formatting.DARK_GRAY));
    }

    /**
     * Formats an entity type identifier into a human-readable name.
     * e.g., "minecraft:zombie" → "Zombie"
     */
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
