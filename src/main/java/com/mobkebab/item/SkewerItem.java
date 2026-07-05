package com.mobkebab.item;

import com.mobkebab.MobKebab;
import com.mobkebab.component.ModComponents;
import com.mobkebab.component.SkeweredMobData;
import com.mobkebab.component.SkeweredMobsComponent;
import com.mobkebab.util.KebabText;
import com.mobkebab.util.MobColors;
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
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.NbtWriteView;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A tiered skewer/spear weapon. When hitting a mob, if there's room on the skewer (max 3),
 * the mob is captured as a snapshot and removed from the world. If full, deals normal damage.
 *
 * Visuals: each impale pushes the mob's signature color into the stack's
 * CustomModelData (float[0] = count, colors[i] = mob i's tint), which drives
 * both the flat GUI sprite overlays and the 3D in-hand chunk cubes.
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
        // Only run impale logic on the server
        if (!attacker.getEntityWorld().isClient()) {
            SkeweredMobsComponent comp = stack.get(ModComponents.SKEWERED_MOBS);
            if (comp != null && !comp.isFull() && isImpaleable(target)) {
                try {
                    impale(stack, target, attacker, comp);
                    return;
                } catch (Exception e) {
                    MobKebab.LOGGER.error("[MobKebab] Failed to impale mob!", e);
                }
            }
        }

        // Slots full or target not impaleable — normal weapon hit
        super.postHit(stack, target, attacker);
    }

    private void impale(ItemStack stack, LivingEntity target, LivingEntity attacker,
                        SkeweredMobsComponent comp) {
        // Snapshot the mob's data using the new WriteView system
        NbtWriteView writeView = NbtWriteView.create(ErrorReporter.EMPTY);
        target.writeData(writeView);
        NbtCompound nbt = writeView.getNbt();

        Identifier typeId = Registries.ENTITY_TYPE.getId(target.getType());
        String customName = target.hasCustomName() ? target.getCustomName().getString() : null;

        SkeweredMobsComponent newComp = comp.withAdded(SkeweredMobData.create(typeId, nbt, customName));
        stack.set(ModComponents.SKEWERED_MOBS, newComp);
        syncModelData(stack, newComp);
        if (newComp.isFull()) {
            // Full kebab shimmers like an enchanted item
            stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        }

        // Capture position before removing the mob so the burst spawns where it stood
        double x = target.getX();
        double y = target.getBodyY(0.5);
        double z = target.getZ();
        target.discard();

        World world = attacker.getEntityWorld();
        if (world instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ParticleTypes.CRIT, x, y, z, 12, 0.3, 0.3, 0.3, 0.25);
            serverWorld.spawnParticles(ParticleTypes.POOF, x, y, z, 6, 0.2, 0.2, 0.2, 0.02);
        }

        world.playSound(null, attacker.getBlockPos(), SoundEvents.ITEM_TRIDENT_HIT,
                SoundCategory.PLAYERS, 1.0f,
                0.7f + world.getRandom().nextFloat() * 0.3f);
        world.playSound(null, attacker.getBlockPos(), SoundEvents.ENTITY_ITEM_PICKUP,
                SoundCategory.PLAYERS, 0.7f, 1.4f);
        if (newComp.isFull()) {
            world.playSound(null, attacker.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP,
                    SoundCategory.PLAYERS, 0.5f, 1.6f);
        }

        if (attacker instanceof PlayerEntity player) {
            String mobName = customName != null ? customName : KebabText.prettyName(typeId);
            MutableText coloredName = Text.literal(mobName).withColor(MobColors.colorFor(typeId));
            MutableText message = newComp.isFull()
                    ? Text.translatable("message.mob_kebab.full", coloredName).formatted(Formatting.GOLD)
                    : Text.translatable("message.mob_kebab.skewered", coloredName,
                            newComp.count(), SkeweredMobsComponent.MAX_MOBS).formatted(Formatting.GREEN);
            player.sendMessage(message, true);
        }

        MobKebab.LOGGER.debug("[MobKebab] Impaled {} ({}/{})", typeId, newComp.count(),
                SkeweredMobsComponent.MAX_MOBS);
    }

    /**
     * Pushes the mob count and per-mob chunk colors into CustomModelData so the
     * client picks the right model variant and tints each chunk.
     */
    public static void syncModelData(ItemStack stack, SkeweredMobsComponent comp) {
        List<Integer> colors = new ArrayList<>(comp.count());
        for (SkeweredMobData mob : comp.mobs()) {
            colors.add(MobColors.colorFor(mob.entityType()));
        }
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA,
                new CustomModelDataComponent(
                        List.of((float) comp.count()),
                        List.of(),
                        List.of(),
                        colors));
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

        textConsumer.accept(Text.translatable("tooltip.mob_kebab.skewered")
                .formatted(Formatting.GRAY));

        for (SkeweredMobData mob : comp.mobs()) {
            textConsumer.accept(KebabText.mobLine(mob, false));
        }

        textConsumer.accept(KebabText.slotPips(comp, false));

        if (comp.isFull() && stack.isOf(ModItems.NETHERITE_SKEWER)) {
            textConsumer.accept(Text.translatable("tooltip.mob_kebab.cook_hint")
                    .formatted(Formatting.GOLD));
        }
    }
}
