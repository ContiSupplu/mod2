package com.mobkebab.cooking;

import com.mobkebab.component.CookProgressComponent;
import com.mobkebab.component.ModComponents;
import com.mobkebab.component.SkeweredMobData;
import com.mobkebab.component.SkeweredMobsComponent;
import com.mobkebab.item.ModItems;
import com.mobkebab.util.MobColors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles the cooking mechanic for netherite skewers in lava/fire.
 *
 * When a loaded netherite skewer's ItemEntity is on fire or in lava:
 * - A CookProgressComponent tracks ticks spent cooking
 * - Smoke and flame rise from the item, ramping up as it gets close to done
 * - After 100 ticks (5 seconds), the item transforms into a Cooked Mob Kebab
 *   with a sizzle-burst finale; the skewered mobs (and their roasted chunk
 *   colors) carry over to the kebab
 */
public class SkewerCookingHandler {

    /** Register the tick handler. Call from ModInitializer. */
    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world instanceof ServerWorld serverWorld) {
                tickCooking(serverWorld);
            }
        });
    }

    private static void tickCooking(ServerWorld world) {
        for (var entity : world.getEntitiesByType(net.minecraft.entity.EntityType.ITEM, e -> true)) {
            if (entity instanceof ItemEntity itemEntity) {
                processItemEntity(world, itemEntity);
            }
        }
    }

    private static void processItemEntity(ServerWorld world, ItemEntity itemEntity) {
        ItemStack stack = itemEntity.getStack();

        // Only process netherite skewers
        if (!stack.isOf(ModItems.NETHERITE_SKEWER)) return;

        // Must have at least one mob on it
        SkeweredMobsComponent mobs = stack.get(ModComponents.SKEWERED_MOBS);
        if (mobs == null || mobs.isEmpty()) return;

        // Real heat only — water must not cook the kebab
        boolean inHeat = itemEntity.isOnFire() || itemEntity.isInLava();

        if (!inHeat) {
            // Reset cooking progress if item leaves heat
            if (stack.get(ModComponents.COOK_PROGRESS) != null) {
                stack.remove(ModComponents.COOK_PROGRESS);
            }
            return;
        }

        CookProgressComponent progress = stack.getOrDefault(ModComponents.COOK_PROGRESS,
                CookProgressComponent.ZERO);
        progress = progress.withTick();
        stack.set(ModComponents.COOK_PROGRESS, progress);

        double x = itemEntity.getX();
        double y = itemEntity.getY() + 0.4;
        double z = itemEntity.getZ();

        // Smoke plume, thickening as the kebab nears done
        int smokeEvery = progress.progress() > 0.7f ? 3 : 6;
        if (progress.ticksCooked() % smokeEvery == 0) {
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.3, z,
                    1, 0.08, 0.05, 0.08, 0.01);
        }
        if (progress.ticksCooked() % 10 == 0) {
            world.spawnParticles(ParticleTypes.FLAME, x, y, z,
                    3, 0.12, 0.15, 0.12, 0.01);
        }
        if (progress.progress() > 0.7f && progress.ticksCooked() % 8 == 0) {
            world.spawnParticles(ParticleTypes.SMALL_FLAME, x, y + 0.1, z,
                    2, 0.1, 0.1, 0.1, 0.02);
        }

        // Sizzle, rising in pitch as it cooks
        if (progress.ticksCooked() % 20 == 0) {
            world.playSound(null, itemEntity.getBlockPos(),
                    SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS,
                    0.3f, 1.2f + progress.progress() * 0.8f);
        }

        if (progress.isCooked()) {
            finishCooking(world, itemEntity, mobs, x, y, z);
        }
    }

    private static void finishCooking(ServerWorld world, ItemEntity itemEntity,
                                      SkeweredMobsComponent mobs,
                                      double x, double y, double z) {
        ItemStack kebab = new ItemStack(ModItems.COOKED_MOB_KEBAB, 1);
        kebab.set(ModComponents.SKEWERED_MOBS, mobs);

        // Roasted chunk colors + count drive the kebab's model
        List<Integer> colors = new ArrayList<>(mobs.count());
        for (SkeweredMobData mob : mobs.mobs()) {
            colors.add(MobColors.cookedColorFor(mob.entityType()));
        }
        kebab.set(DataComponentTypes.CUSTOM_MODEL_DATA,
                new CustomModelDataComponent(
                        List.of((float) mobs.count()),
                        List.of(),
                        List.of(),
                        colors));

        itemEntity.setStack(kebab);

        // Finale: lava pops, a smoke puff, and a triumphant chime
        world.spawnParticles(ParticleTypes.LAVA, x, y, z, 6, 0.2, 0.2, 0.2, 0.0);
        world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.3, z,
                12, 0.25, 0.3, 0.25, 0.03);
        world.spawnParticles(ParticleTypes.FLAME, x, y, z, 10, 0.3, 0.2, 0.3, 0.05);

        world.playSound(null, itemEntity.getBlockPos(),
                SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 1.0f, 0.8f);
        world.playSound(null, itemEntity.getBlockPos(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.BLOCKS, 0.7f, 1.3f);
    }
}
