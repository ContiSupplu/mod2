package com.mobkebab.client;

import net.fabricmc.api.ClientModInitializer;

/**
 * Client-side initialization for the Mob Kebab mod.
 *
 * All skewer visuals are data-driven: item definitions in assets/mob_kebab/items
 * select between flat GUI sprites and 3D in-hand element models, and per-mob
 * chunk colors arrive through custom_model_data tints — no custom renderers.
 */
public class MobKebabClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Nothing to register — visuals are fully data-driven.
    }
}
