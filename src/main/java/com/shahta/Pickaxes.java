package com.shahta;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/** Свои кирки: изумрудная, рубиновая и космическая. */
public final class Pickaxes {
    private Pickaxes() {}

    public static Item EMERALD;
    public static Item RUBY;
    public static Item COSMIC;

    public static void register() {
        EMERALD = add("emerald_pickaxe", new ModTier(2500, 11f, 4f, 20, Items.EMERALD), new Item.Properties());
        RUBY = add("ruby_pickaxe", new ModTier(4500, 15f, 5f, 22, Items.REDSTONE_BLOCK), new Item.Properties());
        COSMIC = add("cosmic_pickaxe", new ModTier(10000, 24f, 6f, 30, Items.AMETHYST_SHARD),
                new Item.Properties().fireResistant());
    }

    private static Item add(String name, Tier tier, Item.Properties properties) {
        return Registry.register(BuiltInRegistries.ITEM, ShahtaMod.id(name),
                new PickaxeItem(tier, properties.attributes(PickaxeItem.createAttributes(tier, 1.0f, -2.8f))));
    }

    private record ModTier(int uses, float speed, float damage, int enchantability, Item repair) implements Tier {
        @Override public int getUses() { return uses; }
        @Override public float getSpeed() { return speed; }
        @Override public float getAttackDamageBonus() { return damage; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_NETHERITE_TOOL; }
        @Override public int getEnchantmentValue() { return enchantability; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(repair); }
    }
}
