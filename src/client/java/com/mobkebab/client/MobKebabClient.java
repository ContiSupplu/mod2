package com.mobkebab.client;

import com.mobkebab.client.render.SkeweredMobCache;
import net.fabricmc.api.ClientModInitializer;

/**
 * Client-side initialization for the Mob Kebab mod.
 *
 * The SpecialModelRenderer for 3D mob display on skewer items is registered
 * via the SpecialModelTypesMixin, which injects into SpecialModelTypes.bootstrap().
 * No explicit registration is needed here.
 */
public class MobKebabClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Clear the mob cache when the client initializes
        SkeweredMobCache.clear();
    }
}
