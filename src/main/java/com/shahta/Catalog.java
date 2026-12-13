package com.shahta;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Все цены в одном месте — меняй как хочешь. */
public final class Catalog {
    private Catalog() {}

    public record Sale(Item item, int price) {}

    /** key, название, максимальный уровень, цена за уровень */
    public record Upgrade(String key, String name, int max, int basePrice) {
        public int price(int nextLevel) { return basePrice * nextLevel; }
    }

    public static final Sale[] SALES = {
            new Sale(Items.COBBLESTONE, 1), new Sale(Items.COBBLED_DEEPSLATE, 1),
            new Sale(Items.COAL, 5), new Sale(Items.RAW_COPPER, 3),
            new Sale(Items.RAW_IRON, 12), new Sale(Items.IRON_INGOT, 16),
            new Sale(Items.RAW_GOLD, 20), new Sale(Items.GOLD_INGOT, 26),
            new Sale(Items.REDSTONE, 3), new Sale(Items.LAPIS_LAZULI, 4),
            new Sale(Items.EMERALD, 80), new Sale(Items.DIAMOND, 100),
            new Sale(Items.ANCIENT_DEBRIS, 300)
    };

    public static final Item[] PICKAXES = {
            Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE,
            Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE
    };
    public static final int[] PICKAXE_PRICES = {0, 100, 500, 2500, 8000};

    public static final Upgrade[] ENCHANTS = {
            new Upgrade("drill", "Бур (2x2 ... 6x6)", 5, 800),
            new Upgrade("efficiency", "Эффективность", 5, 200),
            new Upgrade("fortune", "Удача", 3, 800),
            new Upgrade("unbreaking", "Прочность", 3, 300),
            new Upgrade("mending", "Починка", 1, 3000)
    };

    public static final Upgrade[] PERKS = {
            new Upgrade("speed", "Скорость", 3, 400),
            new Upgrade("haste", "Спешка", 3, 600),
            new Upgrade("jump", "Прыгучесть", 2, 300),
            new Upgrade("night", "Ночное зрение", 1, 500),
            new Upgrade("health", "Здоровье +2 сердца", 5, 500),
            new Upgrade("fire", "Огнестойкость", 1, 1500),
            new Upgrade("resist", "Защита", 2, 1500)
    };

    public static final Upgrade LUCK = new Upgrade("luck", "Богатство шахты", 5, 1000);
}
