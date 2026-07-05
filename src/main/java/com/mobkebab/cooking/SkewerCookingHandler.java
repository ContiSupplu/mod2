package com.mobkebab.cooking;

import com.mobkebab.component.CookProgressComponent;
import com.mobkebab.component.ModComponents;
import com.mobkebab.component.SkeweredMobsComponent;
import com.mobkebab.item.ModItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

/**
 * Handles the cooking mechanic for netherite skewers in lava/fire.
 *
 * When a loaded netherite skewer's ItemEntity is in lava or on fire:
 * - A CookProgressComponent tracks ticks spent cooking
 * - After 100 ticks (5 seconds), the item transforms into a Cooked Mob Kebab
 * - The skewered mobs component is carried over to preserve ingredients
 * - Flame particles and sizzle sounds provide feedback during cooking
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
        // Iterate over all item entities in the world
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

        // Check if the item is in lava or on fire
        boolean inHeat = itemEntity.isOnFire() || itemEntity.isInFluid();

        if (!inHeat) {
            // Reset cooking progress if item leaves heat
            if (stack.get(ModComponents.COOK_PROGRESS) != null) {
                stack.remove(ModComponents.COOK_PROGRESS);
            }
            return;
        }

        // Get or create cook progress
        CookProgressComponent progress = stack.getOrDefault(ModComponents.COOK_PROGRESS,
                CookProgressComponent.ZERO);

        // Increment cooking
        progress = progress.withTick();
        stack.set(ModComponents.COOK_PROGRESS, progress);

        // Spawn particles every 10 ticks for visual feedback
        if (progress.ticksCooked() % 10 == 0) {
            world.spawnParticles(
                    ParticleTypes.FLAME,
                    itemEntity.getX(), itemEntity.getY() + 0.5, itemEntity.getZ(),
                    3,  // count
                    0.1, 0.2, 0.1,  // spread
                    0.01  // speed
            );
        }

        // Play sizzle sound periodically
        if (progress.ticksCooked() % 20 == 0) {
            world.playSound(
                    null,
                    itemEntity.getBlockPos(),
                    SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.BLOCKS,
                    0.3f,
                    1.5f + world.getRandom().nextFloat() * 0.5f
            );
        }

        // Check if fully cooked
        if (progress.isCooked()) {
            // Create the cooked kebab
            ItemStack kebab = new ItemStack(ModItems.COOKED_MOB_KEBAB, 1);

            // Transfer the mob data to the kebab
            kebab.set(ModComponents.SKEWERED_MOBS, mobs);

            // Replace the skewer with the kebab
            itemEntity.setStack(kebab);

            // Big sizzle burst
            world.spawnParticles(
                    ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    itemEntity.getX(), itemEntity.getY() + 0.5, itemEntity.getZ(),
                    15,
                    0.3, 0.3, 0.3,
                    0.05
            );

            world.playSound(
                    null,
                    itemEntity.getBlockPos(),
                    SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.BLOCKS,
                    1.0f,
                    0.8f
            );
        }
    }
}
