package com.mobkebab.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;

import java.util.Optional;

/**
 * Holds a snapshot of a single skewered mob.
 * Stores the entity type, a compact NBT snapshot for faithful reconstruction,
 * and an optional custom name (for name-tagged mobs).
 */
public record SkeweredMobData(
        Identifier entityType,
        NbtCompound entityNbt,
        Optional<String> customName
) {
    public static final Codec<SkeweredMobData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Identifier.CODEC.fieldOf("entity_type").forGetter(SkeweredMobData::entityType),
                    NbtCompound.CODEC.fieldOf("entity_nbt").forGetter(SkeweredMobData::entityNbt),
                    Codec.STRING.optionalFieldOf("custom_name").forGetter(SkeweredMobData::customName)
            ).apply(instance, SkeweredMobData::new)
    );

    /**
     * Creates a SkeweredMobData from the given entity data.
     * The NBT compound should already be populated via the new WriteView system.
     */
    public static SkeweredMobData create(Identifier entityType, NbtCompound entityNbt, String customName) {
        return new SkeweredMobData(
                entityType,
                entityNbt.copy(),
                Optional.ofNullable(customName)
        );
    }
}
