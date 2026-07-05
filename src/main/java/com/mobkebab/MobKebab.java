package com.mobkebab;

import com.mobkebab.component.ModComponents;
import com.mobkebab.cooking.SkewerCookingHandler;
import com.mobkebab.item.ModItems;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mob Kebab — A skewer weapon mod for Minecraft.
 *
 * Skewer mobs on a tiered spear (up to 3), cook the netherite variant in lava
 * to produce a Cooked Mob Kebab, then eat it for a weighted random status effect.
 */
public class MobKebab implements ModInitializer {
    public static final String MOD_ID = "mob_kebab";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Mob Kebab initializing — time to skewer some mobs!");

        // Register custom data components
        ModComponents.initialize();

        // Register items
        ModItems.initialize();

        // Register the lava/fire cooking tick handler
        SkewerCookingHandler.register();
    }
}
