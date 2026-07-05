package com.mobkebab.component;

import com.mobkebab.MobKebab;
import net.minecraft.component.ComponentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * Registers all custom data component types for the Mob Kebab mod.
 */
public class ModComponents {

    /** Component storing the list of mobs skewered on a skewer item. */
    public static final ComponentType<SkeweredMobsComponent> SKEWERED_MOBS = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(MobKebab.MOD_ID, "skewered_mobs"),
            ComponentType.<SkeweredMobsComponent>builder()
                    .codec(SkeweredMobsComponent.CODEC)
                    .build()
    );

    /** Component tracking how many ticks a skewer has been cooking in lava/fire. */
    public static final ComponentType<CookProgressComponent> COOK_PROGRESS = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(MobKebab.MOD_ID, "cook_progress"),
            ComponentType.<CookProgressComponent>builder()
                    .codec(CookProgressComponent.CODEC)
                    .build()
    );

    /** Call from ModInitializer to ensure static fields are loaded. */
    public static void initialize() {
        // Static initializer triggers registration
    }
}
