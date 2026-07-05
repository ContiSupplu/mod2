package com.mobkebab.client.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.storage.NbtReadView;
import net.minecraft.storage.ReadView;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Client-side cache for reconstructed dummy entities used in skewer rendering.
 *
 * Entities are "frozen" — their animations, hurt time, death time, and AI
 * are all disabled so they appear as static dolls on the skewer.
 *
 * The render state is baked once on creation and reused every frame,
 * preventing animation updates from making the mobs "freak out".
 */
public class SkeweredMobCache {

    private static final int MAX_CACHE_SIZE = 32;

    /**
     * Cached data for a single reconstructed mob.
     * The renderState is baked once and never updated again.
     */
    public record CachedMob(
            Entity entity,
            EntityRenderer<?, ?> renderer,
            EntityRenderState renderState
    ) {}

    private static final Map<String, CachedMob> cache = new HashMap<>();

    /**
     * Gets or creates a frozen cached mob for rendering.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static CachedMob getOrCreate(Identifier entityTypeId, NbtCompound entityNbt) {
        String cacheKey = entityTypeId.toString() + "#" + entityNbt.hashCode();

        CachedMob existing = cache.get(cacheKey);
        if (existing != null) {
            return existing;
        }

        // Evict oldest entries if cache is full
        if (cache.size() >= MAX_CACHE_SIZE) {
            cache.clear();
        }

        ClientWorld world = MinecraftClient.getInstance().world;
        if (world == null) return null;

        Optional<EntityType<?>> typeOpt = Registries.ENTITY_TYPE.getOptionalValue(entityTypeId);
        if (typeOpt.isEmpty()) return null;

        EntityType<?> entityType = typeOpt.get();
        Entity entity;
        try {
            entity = entityType.create(world, SpawnReason.LOAD);
            if (entity == null) return null;

            // Apply the stored NBT for visual variant data (color, size, etc.)
            if (!entityNbt.isEmpty()) {
                ReadView readView = NbtReadView.create(
                        ErrorReporter.EMPTY,
                        world.getRegistryManager(),
                        entityNbt
                );
                entity.readData(readView);
            }

            // ── Freeze the entity ──────────────────────────────────────
            // This prevents animations, hurt flashes, death sequences, and AI
            freezeEntity(entity);

        } catch (Exception e) {
            return null;
        }

        // Get renderer
        EntityRenderer renderer = MinecraftClient.getInstance()
                .getEntityRenderDispatcher()
                .getRenderer(entity);
        if (renderer == null) return null;

        // Create render state and bake it ONCE with tickDelta=0
        EntityRenderState renderState;
        try {
            renderState = renderer.createRenderState();
            renderer.updateRenderState(entity, renderState, 0.0f);
        } catch (Exception e) {
            return null;
        }

        CachedMob cached = new CachedMob(entity, renderer, renderState);
        cache.put(cacheKey, cached);
        return cached;
    }

    /**
     * Freezes an entity so it renders as a static doll.
     * Clears all animation state, damage indicators, and movement.
     */
    private static void freezeEntity(Entity entity) {
        // Stop all velocity
        entity.setVelocity(0, 0, 0);

        // Zero out rotation on the base entity
        entity.setYaw(0);
        entity.setPitch(0);

        if (entity instanceof LivingEntity living) {
            // Clear damage/death animations
            living.hurtTime = 0;
            living.maxHurtTime = 0;
            living.deathTime = 0;

            // Zero out head/body rotation so the mob faces forward consistently
            living.setHeadYaw(0);
            living.setBodyYaw(0);
            living.headYaw = 0;
            living.bodyYaw = 0;
            living.lastHeadYaw = 0;
            living.lastBodyYaw = 0;

            // Freeze the limb animator so legs/arms don't move
            living.limbAnimator.setSpeed(0);
        }

        // Disable AI (only on MobEntity subclasses)
        if (entity instanceof net.minecraft.entity.mob.MobEntity mob) {
            mob.setAiDisabled(true);
        }
    }


    /**
     * Updates the render state for a cached mob.
     * For frozen mobs, this is a no-op — the state was baked at creation.
     * Only call this if you want to refresh the state (e.g., for animated effects).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void updateRenderState(CachedMob mob, float tickDelta) {
        // No-op for frozen dolls — render state was baked once at creation
    }

    /** Clears the entire cache. Call on world change or resource reload. */
    public static void clear() {
        cache.clear();
    }
}
