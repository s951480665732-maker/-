package com.shahta;

import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Все цены в одном месте — меняй как хочешь. */
public final class Catalog {
    private Catalog() {}

    public record Sale(Item item, int price) {}
    public record Food(String name, Item item, int count, int price) {}
    /** Товар магазина. Если pet не null, появляется прирученный питомец. */
    public record Goods(String name, Item icon, int count, int price,
                        EntityType<? extends TamableAnimal> pet) {}

    /** key, название, максимальный уровень, базовая цена. Высокие уровни дорожают быстрее. */
    public record Upgrade(String key, String name, int max, int basePrice) {
        public int price(int nextLevel) { return basePrice * nextLevel * (1 + (nextLevel - 1) / 4); }
    }

    /** Бизнес приносит income $ в минуту за каждый уровень. */
    public record Business(Upgrade upgrade, int income) {}

    public static final Sale[] SALES = {
            new Sale(Items.COBBLESTONE, 1), new Sale(Items.COBBLED_DEEPSLATE, 1),
            new Sale(Items.COAL, 5), new Sale(Items.RAW_COPPER, 3),
            new Sale(Items.COPPER_INGOT, 4), new Sale(Items.RAW_IRON, 12),
            new Sale(Items.IRON_INGOT, 16), new Sale(Items.RAW_GOLD, 20),
            new Sale(Items.GOLD_INGOT, 26), new Sale(Items.REDSTONE, 3),
            new Sale(Items.LAPIS_LAZULI, 4), new Sale(Items.EMERALD, 80),
            new Sale(Items.DIAMOND, 100), new Sale(Items.ANCIENT_DEBRIS, 300),
            new Sale(Items.NETHERITE_SCRAP, 400), new Sale(Items.IRON_BLOCK, 144),
            new Sale(Items.GOLD_BLOCK, 234), new Sale(Items.EMERALD_BLOCK, 720),
            new Sale(Items.DIAMOND_BLOCK, 900)
    };

    public static final Food[] FOODS = {
            new Food("Хлеб", Items.BREAD, 8, 20),
            new Food("Стейк", Items.COOKED_BEEF, 8, 60),
            new Food("Пирог", Items.PUMPKIN_PIE, 4, 40),
            new Food("Золотая морковь", Items.GOLDEN_CARROT, 8, 150),
            new Food("Торт", Items.CAKE, 1, 80),
            new Food("Золотое яблоко", Items.GOLDEN_APPLE, 1, 250)
    };

    public static final Goods[] GOODS = {
            new Goods("Факелы", Items.TORCH, 32, 50, null),
            new Goods("Лук", Items.BOW, 1, 300, null),
            new Goods("Стрелы", Items.ARROW, 64, 100, null),
            new Goods("Алмаз. меч", Items.DIAMOND_SWORD, 1, 3000, null),
            new Goods("Незер. меч", Items.NETHERITE_SWORD, 1, 15000, null),
            new Goods("Жемчуг", Items.ENDER_PEARL, 16, 800, null),
            new Goods("Тотем", Items.TOTEM_OF_UNDYING, 1, 15000, null),
            new Goods("Элитры", Items.ELYTRA, 1, 40000, null),
            new Goods("Ракеты", Items.FIREWORK_ROCKET, 32, 600, null),
            new Goods("Маяк", Items.BEACON, 1, 100000, null),
            new Goods("Яйцо дракона", Items.DRAGON_EGG, 1, 500000, null),
            new Goods("Пёс", Items.BONE, 1, 5000, EntityType.WOLF),
            new Goods("Кот", Items.COD, 1, 4000, EntityType.CAT)
    };

    public static final Business[] BUSINESSES = {
            new Business(new Upgrade("kiosk", "Ларёк", 10, 1000), 25),
            new Business(new Upgrade("farm", "Ферма", 10, 3000), 90),
            new Business(new Upgrade("rig", "Буровая", 10, 10000), 330),
            new Business(new Upgrade("factory", "Завод", 10, 40000), 1400),
            new Business(new Upgrade("bank", "Банк", 10, 150000), 5500)
    };

    public static final String[] TITLES = {
            "Новичок", "Шахтёр", "Мастер", "Бизнесмен", "Магнат", "Миллионер", "Легенда"
    };
    public static final int[] TITLE_PRICES = {0, 1000, 5000, 25000, 100000, 500000, 2000000};

    /** Порядок кирок от слабой к сильной. Последние пять — свои. */
    public static final Item[] PICKAXES = {
            Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE,
            Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE,
            Pickaxes.EMERALD, Pickaxes.RUBY, Pickaxes.COSMIC, Pickaxes.INFERNAL, Pickaxes.DIVINE
    };
    public static final int[] PICKAXE_PRICES =
            {0, 100, 500, 2500, 8000, 20000, 50000, 120000, 300000, 800000};

    public static final Upgrade[] ENCHANTS = {
            new Upgrade("drill", "Бур (2x2 ... 9x9)", 8, 800),
            new Upgrade("greed", "Жадность ($ за руду)", 10, 500),
            new Upgrade("smelter", "Автоплавка", 1, 2000),
            new Upgrade("magnet", "Магнит", 1, 1500),
            new Upgrade("efficiency", "Эффективность", 10, 200),
            new Upgrade("fortune", "Удача", 10, 800),
            new Upgrade("unbreaking", "Прочность", 10, 300),
            new Upgrade("mending", "Починка", 1, 3000)
    };

    public static final Upgrade[] PERKS = {
            new Upgrade("speed", "Скорость", 5, 400),
            new Upgrade("haste", "Спешка", 5, 600),
            new Upgrade("jump", "Прыжок", 4, 300),
            new Upgrade("night", "Ночное зрение", 1, 500),
            new Upgrade("health", "Здоровье", 10, 500),
            new Upgrade("fire", "Огнестойкость", 1, 1500),
            new Upgrade("resist", "Защита", 3, 1500),
            new Upgrade("strength", "Сила", 5, 700),
            new Upgrade("regen", "Регенерация", 3, 2000),
            new Upgrade("water", "Дыхание", 1, 800)
    };

    public static final Upgrade[] MINE_UPGRADES = {
            new Upgrade("size", "Размер шахты", 8, 1500),
            new Upgrade("luck", "Богатство руды", 10, 1000),
            new Upgrade("rare", "Рудные блоки", 5, 5000),
            new Upgrade("trader", "Торговец +5%", 10, 1200),
            new Upgrade("cooldown", "Быстрое обновление", 3, 800)
    };
    public static final Upgrade LUCK = MINE_UPGRADES[1];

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
