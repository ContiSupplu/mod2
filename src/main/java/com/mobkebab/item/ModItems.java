package com.mobkebab.item;

import com.mobkebab.MobKebab;
import com.mobkebab.component.ModComponents;
import com.mobkebab.component.SkeweredMobsComponent;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DamageResistantComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.function.Function;

/**
 * Registers all items for the Mob Kebab mod.
 * Uses the 1.21.2+ RegistryKey pattern for item registration.
 * No SwordItem in 1.21.11 — uses ToolMaterial.applySwordSettings() instead.
 */
public class ModItems {

    // ─── Tiered Skewers ────────────────────────────────────────────────
    // ToolMaterial.applySwordSettings(settings, attackDamage, attackSpeed)

    public static final Item WOODEN_SKEWER = register("wooden_skewer",
            SkewerItem::new,
            ToolMaterial.WOOD.applySwordSettings(new Item.Settings(), 3.0f, -2.4f)
                    .component(ModComponents.SKEWERED_MOBS, SkeweredMobsComponent.EMPTY)
    );

    public static final Item IRON_SKEWER = register("iron_skewer",
            SkewerItem::new,
            ToolMaterial.IRON.applySwordSettings(new Item.Settings(), 4.0f, -2.3f)
                    .component(ModComponents.SKEWERED_MOBS, SkeweredMobsComponent.EMPTY)
    );

    public static final Item DIAMOND_SKEWER = register("diamond_skewer",
            SkewerItem::new,
            ToolMaterial.DIAMOND.applySwordSettings(new Item.Settings(), 5.0f, -2.2f)
                    .rarity(Rarity.UNCOMMON)
                    .component(ModComponents.SKEWERED_MOBS, SkeweredMobsComponent.EMPTY)
    );

    public static final Item NETHERITE_SKEWER = register("netherite_skewer",
            SkewerItem::new,
            ToolMaterial.NETHERITE.applySwordSettings(new Item.Settings(), 6.0f, -2.1f)
                    .rarity(Rarity.RARE)
                    .component(ModComponents.SKEWERED_MOBS, SkeweredMobsComponent.EMPTY)
                    // 1.21.2+: DAMAGE_RESISTANT replaces FIRE_RESISTANT
                    .component(DataComponentTypes.DAMAGE_RESISTANT,
                            new DamageResistantComponent(
                                    TagKey.of(RegistryKeys.DAMAGE_TYPE,
                                            Identifier.of("minecraft", "is_fire"))))
    );

    // ─── Cooked Mob Kebab ──────────────────────────────────────────────

    private static final FoodComponent KEBAB_FOOD = new FoodComponent.Builder()
            .nutrition(8)
            .saturationModifier(0.8f)
            .alwaysEdible() // Can eat even when full — it's a gamble, not a meal
            .build();

    private static final ConsumableComponent KEBAB_CONSUMABLE = ConsumableComponents.food()
            .consumeSeconds(2.4f)  // Slightly longer eat time for dramatic effect
            .build();

    public static final Item COOKED_MOB_KEBAB = register("cooked_mob_kebab",
            CookedMobKebabItem::new,
            new Item.Settings()
                    .food(KEBAB_FOOD, KEBAB_CONSUMABLE)
                    .rarity(Rarity.EPIC) // The prize — purple name to match the shimmer
                    .component(ModComponents.SKEWERED_MOBS, SkeweredMobsComponent.EMPTY)
                    .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                    .maxCount(1) // Each kebab is unique
    );

    // ─── Registration Helper ───────────────────────────────────────────

    /**
     * Registers an item using the 1.21.2+ RegistryKey pattern.
     * Item.Settings MUST have registryKey set before constructing the item.
     */
    public static Item register(String path, Function<Item.Settings, Item> factory, Item.Settings settings) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(MobKebab.MOD_ID, path));
        return Registry.register(Registries.ITEM, key, factory.apply(settings.registryKey(key)));
    }

    /** Call from ModInitializer to ensure static fields are loaded. */
    public static void initialize() {
        // ─── Creative Tab Registration ─────────────────────────────────
        // Add skewers to the Combat tab
        RegistryKey<ItemGroup> combat = RegistryKey.of(RegistryKeys.ITEM_GROUP,
                Identifier.of("minecraft", "combat"));
        ItemGroupEvents.modifyEntriesEvent(combat).register(entries -> {
            entries.add(WOODEN_SKEWER);
            entries.add(IRON_SKEWER);
            entries.add(DIAMOND_SKEWER);
            entries.add(NETHERITE_SKEWER);
        });

        // Add cooked kebab to the Food & Drinks tab
        RegistryKey<ItemGroup> food = RegistryKey.of(RegistryKeys.ITEM_GROUP,
                Identifier.of("minecraft", "food_and_drinks"));
        ItemGroupEvents.modifyEntriesEvent(food).register(entries -> {
            entries.add(COOKED_MOB_KEBAB);
        });
    }
}
