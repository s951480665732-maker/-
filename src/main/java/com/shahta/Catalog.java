package com.shahta;

import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Все цены в одном месте — меняй как хочешь. */
public final class Catalog {
    private Catalog() {}

    public record Sale(Item item, int price) {}
    public record Food(String name, Item item, int count, int price) {}

    /** key, название, максимальный уровень, цена за уровень */
    public record Upgrade(String key, String name, int max, int basePrice) {
        public int price(int nextLevel) { return basePrice * nextLevel; }
    }

    public static final Sale[] SALES = {
            new Sale(Items.COBBLESTONE, 1), new Sale(Items.COBBLED_DEEPSLATE, 1),
            new Sale(Items.COAL, 5), new Sale(Items.RAW_COPPER, 3),
            new Sale(Items.COPPER_INGOT, 4), new Sale(Items.RAW_IRON, 12),
            new Sale(Items.IRON_INGOT, 16), new Sale(Items.RAW_GOLD, 20),
            new Sale(Items.GOLD_INGOT, 26), new Sale(Items.REDSTONE, 3),
            new Sale(Items.LAPIS_LAZULI, 4), new Sale(Items.EMERALD, 80),
            new Sale(Items.DIAMOND, 100), new Sale(Items.ANCIENT_DEBRIS, 300),
            new Sale(Items.NETHERITE_SCRAP, 400)
    };

    public static final Food[] FOODS = {
            new Food("Хлеб", Items.BREAD, 8, 20),
            new Food("Стейк", Items.COOKED_BEEF, 8, 60),
            new Food("Пирог", Items.PUMPKIN_PIE, 4, 40),
            new Food("Золотая морковь", Items.GOLDEN_CARROT, 8, 150),
            new Food("Торт", Items.CAKE, 1, 80),
            new Food("Золотое яблоко", Items.GOLDEN_APPLE, 1, 250)
    };

    /** Порядок кирок от слабой к сильной. Последние три — свои. */
    public static final Item[] PICKAXES = {
            Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE,
            Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE,
            Pickaxes.EMERALD, Pickaxes.RUBY, Pickaxes.COSMIC
    };
    public static final int[] PICKAXE_PRICES = {0, 100, 500, 2500, 8000, 20000, 50000, 120000};

    public static final Upgrade[] ENCHANTS = {
            new Upgrade("drill", "Бур (2x2 ... 6x6)", 5, 800),
            new Upgrade("smelter", "Автоплавка", 1, 2000),
            new Upgrade("magnet", "Магнит", 1, 1500),
            new Upgrade("efficiency", "Эффективность", 5, 200),
            new Upgrade("fortune", "Удача", 3, 800),
            new Upgrade("unbreaking", "Прочность", 3, 300),
            new Upgrade("mending", "Починка", 1, 3000)
    };

    public static final Upgrade[] PERKS = {
            new Upgrade("speed", "Скорость", 3, 400),
            new Upgrade("haste", "Спешка", 3, 600),
            new Upgrade("jump", "Прыжок", 2, 300),
            new Upgrade("night", "Ночное зрение", 1, 500),
            new Upgrade("health", "Здоровье", 5, 500),
            new Upgrade("fire", "Огнестойкость", 1, 1500),
            new Upgrade("resist", "Защита", 2, 1500),
            new Upgrade("strength", "Сила", 3, 700),
            new Upgrade("regen", "Регенерация", 2, 2000),
            new Upgrade("water", "Дыхание", 1, 800)
    };

    public static final Upgrade LUCK = new Upgrade("luck", "Богатство руды", 5, 1000);

    public static final Upgrade[] MINE_UPGRADES = {
            new Upgrade("size", "Размер шахты", 4, 1500),
            LUCK,
            new Upgrade("trader", "Торговец +5%", 5, 1200),
            new Upgrade("cooldown", "Быстрое обновление", 3, 800)
    };

    /** Сколько дадут за всё, что можно продать. */
    public static long value(Container inventory, int bonus) {
        long total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            for (Sale sale : SALES) {
                if (stack.is(sale.item())) total += (long) sale.price() * stack.getCount();
            }
        }
        return total + total * bonus / 100;
    }
}
