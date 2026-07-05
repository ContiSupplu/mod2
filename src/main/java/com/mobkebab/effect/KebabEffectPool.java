package com.mobkebab.effect;

import com.mobkebab.component.SkeweredMobData;
import com.mobkebab.component.SkeweredMobsComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Determines the random status effect when eating a Cooked Mob Kebab.
 * The effect pool is weighted by which mobs were on the skewer:
 * - Passive/food mobs → beneficial effects
 * - Hostile/gross mobs → harmful effects
 * - Neutral mobs → mix of both
 *
 * A 10% minimum floor is always kept for cross-rolls (gamble element).
 */
public class KebabEffectPool {

    // ─── Mob Categories ────────────────────────────────────────────────

    /** Passive mobs that are food sources or friendly farm animals. */
    private static final Set<String> PASSIVE_MOBS = Set.of(
            "minecraft:cow", "minecraft:mooshroom", "minecraft:pig",
            "minecraft:chicken", "minecraft:sheep", "minecraft:rabbit",
            "minecraft:salmon", "minecraft:cod", "minecraft:tropical_fish",
            "minecraft:squid", "minecraft:glow_squid", "minecraft:turtle",
            "minecraft:frog", "minecraft:axolotl", "minecraft:sniffer",
            "minecraft:camel", "minecraft:donkey", "minecraft:horse",
            "minecraft:mule", "minecraft:cat", "minecraft:parrot",
            "minecraft:ocelot", "minecraft:villager", "minecraft:allay",
            "minecraft:armadillo", "minecraft:strider"
    );

    /** Neutral mobs — can go either way. */
    private static final Set<String> NEUTRAL_MOBS = Set.of(
            "minecraft:wolf", "minecraft:bee", "minecraft:dolphin",
            "minecraft:panda", "minecraft:goat", "minecraft:llama",
            "minecraft:trader_llama", "minecraft:polar_bear",
            "minecraft:iron_golem", "minecraft:snow_golem",
            "minecraft:fox", "minecraft:piglin"
    );

    /** Boss-tier mobs that give amplified effects. */
    private static final Set<String> BOSS_TIER_MOBS = Set.of(
            "minecraft:wither_skeleton", "minecraft:enderman",
            "minecraft:piglin_brute", "minecraft:warden",
            "minecraft:elder_guardian", "minecraft:evoker"
    );

    // ─── Effect Definitions ────────────────────────────────────────────

    private record WeightedEffect(StatusEffectInstance effect, int weight) {}

    private static final List<WeightedEffect> BENEFICIAL_POOL = List.of(
            new WeightedEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 1), 3),   // 10s Regen II
            new WeightedEffect(new StatusEffectInstance(StatusEffects.SPEED, 600, 1), 3),          // 30s Speed II
            new WeightedEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 600, 0), 2),       // 30s Strength I
            new WeightedEffect(new StatusEffectInstance(StatusEffects.SATURATION, 100, 0), 2),     // 5s Saturation I
            new WeightedEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 400, 0), 1),     // 20s Resistance I
            new WeightedEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 600, 1), 1)      // 30s Absorption II
    );

    private static final List<WeightedEffect> HARMFUL_POOL = List.of(
            new WeightedEffect(new StatusEffectInstance(StatusEffects.POISON, 200, 0), 3),         // 10s Poison I
            new WeightedEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 400, 0), 3),       // 20s Slowness I
            new WeightedEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 600, 0), 2),       // 30s Weakness I
            new WeightedEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 200, 0), 2),         // 10s Nausea
            new WeightedEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 400, 0), 1), // 20s Mining Fatigue I
            new WeightedEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0), 1)       // 5s Blindness
    );

    private static final List<WeightedEffect> NEUTRAL_POOL = List.of(
            new WeightedEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 600, 0), 1),   // 30s Night Vision
            new WeightedEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 400, 1), 1),     // 20s Jump Boost II
            new WeightedEffect(new StatusEffectInstance(StatusEffects.HASTE, 400, 0), 1),          // 20s Haste I
            new WeightedEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 400, 0), 1) // 20s Fire Resistance
    );

    // ─── Public API ────────────────────────────────────────────────────

    /**
     * Rolls a random effect based on the mob composition of the kebab.
     * Each mob contributes weight to the pool based on its category.
     * A 10% minimum floor ensures cross-rolls are always possible.
     */
    public static StatusEffectInstance rollEffect(SkeweredMobsComponent comp, Random random) {
        if (comp.isEmpty()) return null;

        // Calculate pool weights from mob categories
        int beneficialWeight = 0;
        int harmfulWeight = 0;
        int neutralWeight = 0;
        boolean hasBossTier = false;

        for (SkeweredMobData mob : comp.mobs()) {
            String typeStr = mob.entityType().toString();

            if (BOSS_TIER_MOBS.contains(typeStr)) {
                harmfulWeight += 2;
                neutralWeight += 1;
                hasBossTier = true;
            } else if (PASSIVE_MOBS.contains(typeStr)) {
                beneficialWeight += 2;
                neutralWeight += 1;
            } else if (NEUTRAL_MOBS.contains(typeStr)) {
                beneficialWeight += 1;
                harmfulWeight += 1;
                neutralWeight += 1;
            } else {
                // Default: treat as hostile
                harmfulWeight += 2;
                neutralWeight += 1;
            }
        }

        // Ensure minimum 10% floor for cross-rolls
        int total = beneficialWeight + harmfulWeight + neutralWeight;
        if (total == 0) total = 3; // fallback: equal weights
        int minFloor = Math.max(1, total / 10);

        beneficialWeight = Math.max(beneficialWeight, minFloor);
        harmfulWeight = Math.max(harmfulWeight, minFloor);
        neutralWeight = Math.max(neutralWeight, minFloor);
        total = beneficialWeight + harmfulWeight + neutralWeight;

        // Roll which pool to pick from
        int roll = random.nextInt(total);
        List<WeightedEffect> selectedPool;

        if (roll < beneficialWeight) {
            selectedPool = BENEFICIAL_POOL;
        } else if (roll < beneficialWeight + harmfulWeight) {
            selectedPool = HARMFUL_POOL;
        } else {
            selectedPool = NEUTRAL_POOL;
        }

        // Roll within the selected pool
        StatusEffectInstance effect = rollFromPool(selectedPool, random);

        // Boss-tier amplification: increase duration and level
        if (hasBossTier && effect != null) {
            effect = new StatusEffectInstance(
                    effect.getEffectType(),
                    effect.getDuration() * 2,    // Double duration
                    effect.getAmplifier() + 1,   // +1 level
                    effect.isAmbient(),
                    effect.shouldShowParticles(),
                    effect.shouldShowIcon()
            );
        }

        return effect;
    }

    private static StatusEffectInstance rollFromPool(List<WeightedEffect> pool, Random random) {
        int totalWeight = pool.stream().mapToInt(WeightedEffect::weight).sum();
        if (totalWeight <= 0) return null;

        int roll = random.nextInt(totalWeight);
        int cumulative = 0;
        for (WeightedEffect entry : pool) {
            cumulative += entry.weight;
            if (roll < cumulative) {
                // Return a copy so we don't mutate the template
                StatusEffectInstance e = entry.effect;
                return new StatusEffectInstance(
                        e.getEffectType(), e.getDuration(), e.getAmplifier(),
                        false, true, true
                );
            }
        }
        // Shouldn't reach here
        return null;
    }
}
