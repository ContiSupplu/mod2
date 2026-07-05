package com.mobkebab.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Component storing the list of mobs currently impaled on a skewer.
 * Immutable — use withAdded() to create a new instance with an additional mob.
 * Maximum capacity: 3 mobs.
 */
public record SkeweredMobsComponent(List<SkeweredMobData> mobs) {
    public static final int MAX_MOBS = 3;

    public static final Codec<SkeweredMobsComponent> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    SkeweredMobData.CODEC.listOf().fieldOf("mobs").forGetter(SkeweredMobsComponent::mobs)
            ).apply(instance, SkeweredMobsComponent::new)
    );

    /** Empty component — no mobs skewered. */
    public static final SkeweredMobsComponent EMPTY = new SkeweredMobsComponent(List.of());

    public SkeweredMobsComponent {
        // Defensive copy, ensure immutability
        mobs = List.copyOf(mobs);
    }

    /** Returns true if the skewer has reached maximum capacity. */
    public boolean isFull() {
        return mobs.size() >= MAX_MOBS;
    }

    /** Returns true if the skewer has no mobs. */
    public boolean isEmpty() {
        return mobs.isEmpty();
    }

    /** Returns the number of mobs currently skewered. */
    public int count() {
        return mobs.size();
    }

    /**
     * Returns a new component with the given mob added.
     * If already full, returns this unchanged.
     */
    public SkeweredMobsComponent withAdded(SkeweredMobData mob) {
        if (isFull()) return this;
        List<SkeweredMobData> newList = new ArrayList<>(mobs);
        newList.add(mob);
        return new SkeweredMobsComponent(Collections.unmodifiableList(newList));
    }
}
