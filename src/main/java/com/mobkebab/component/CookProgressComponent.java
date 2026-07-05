package com.mobkebab.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Tracks how many ticks a netherite skewer has been cooking in lava/fire.
 * Stored as a data component on the item so it persists through chunk unloads.
 */
public record CookProgressComponent(int ticksCooked) {
    /** Ticks required for the skewer to fully cook (5 seconds = 100 ticks). */
    public static final int COOK_TICKS_REQUIRED = 100;

    public static final Codec<CookProgressComponent> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("ticks_cooked").forGetter(CookProgressComponent::ticksCooked)
            ).apply(instance, CookProgressComponent::new)
    );

    public static final CookProgressComponent ZERO = new CookProgressComponent(0);

    /** Returns a new component with one more tick of cooking. */
    public CookProgressComponent withTick() {
        return new CookProgressComponent(ticksCooked + 1);
    }

    /** Returns true if the skewer has cooked long enough. */
    public boolean isCooked() {
        return ticksCooked >= COOK_TICKS_REQUIRED;
    }

    /** Returns cooking progress as a float 0.0 to 1.0. */
    public float progress() {
        return Math.min(1.0f, (float) ticksCooked / COOK_TICKS_REQUIRED);
    }
}
