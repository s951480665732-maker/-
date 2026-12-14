package com.shahta.client;

import com.shahta.Casino;
import com.shahta.Catalog;
import com.shahta.Shop;
import com.shahta.Week;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayDeque;
import java.util.Deque;

/** Игровой "браузер": сайты, кнопки Назад и Домой, загрузка страниц. */
public class BrowserScreen extends DeviceScreen {

    public static final int HOME = 0, MARKET = 1, FORGE = 2, MINE = 3, CASINO = 4, MAGIC = 5, HERO = 6,
            FOOD = 7, STORE = 8, BUSINESS = 9;

    private record Site(String title, String address, Item icon, int color) {}

    private static final Site[] SITES = {
            new Site("Главная", "shahta.ua", Items.COMPASS, 0xFF4A90D9),
            new Site("Маркет", "market.shahta.ua", Items.EMERALD, 0xFF2E9E5B),
            new Site("Кузница", "kuznya.shahta.ua", Items.IRON_PICKAXE, 0xFF7A7F8C),
            new Site("Шахта", "mine.shahta.ua", Items.MINECART, 0xFF8C6239),
            new Site("Казино", "kazino.shahta.ua", Items.GOLD_INGOT, 0xFFB33A3A),
            new Site("Чары", "magic.shahta.ua", Items.ENCHANTED_BOOK, 0xFF7B4FC0),
            new Site("Прокачка", "hero.shahta.ua", Items.GOLDEN_BOOTS, 0xFFD9822B),
            new Site("Еда", "eda.shahta.ua", Items.COOKED_BEEF, 0xFFC0567A),
            new Site("Магазин", "shop.shahta.ua", Items.CHEST, 0xFF2D8C99),
            new Site("Бизнес", "biznes.shahta.ua", Items.GOLD_BLOCK, 0xFF9A8420)
    };
    private static final Item[] SYMBOLS = {
            Items.COAL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.EMERALD, Items.DIAMOND
    };
    private static final long SPIN_MS = 1200;
    private static final long LOAD_MS = 450;

    private final Screen parent;
    private final Deque<Integer> history = new ArrayDeque<>();
    private int page;
    private long loadStart = Util.getMillis();
    private boolean loading = true;
    private int shownSpin = ShahtaClient.state.getInt("spin");
    private long spinStart;
    private int betIndex;

    public BrowserScreen(boolean laptop, int startPage, Screen parent) {
        super("Браузер", laptop);
        this.page = startPage;
        this.parent = parent;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void refresh() {
        int spin = ShahtaClient.state.getInt("spin");
        if (spin != shownSpin) {
            shownSpin = spin;
            spinStart = Util.getMillis();
        }
        rebuildWidgets();
    }

    private void open(int next) {
        if (next == page) return;
        history.push(page);
        load(next);
    }

    private void load(int next) {
        page = next;
        loading = true;
        loadStart = Util.getMillis();
        rebuildWidgets();
    }

    @Override
    public void tick() {
        if (loading && Util.getMillis() - loadStart >= LOAD_MS) {
            loading = false;
            rebuildWidgets();
        }
    }

    private ItemStack pickaxe() {
        int slot = Shop.bestPickaxe(minecraft.player);
        return slot < 0 ? ItemStack.EMPTY : minecraft.player.getInventory().getItem(slot);
    }

    /** Сайты на главной: на планшете нет чар, прокачки и бизнеса. */
    private int[] visibleSites() {
        return laptop ? new int[]{MARKET, FORGE, MINE, CASINO, MAGIC, HERO, FOOD, STORE, BUSINESS}
                : new int[]{MARKET, FORGE, MINE, CASINO, FOOD, STORE};
    }

    private int tileX(int index) { return left + 8 + (index % 4) * 77; }
    private int tileY(int index) { return top + 58 + (index / 4) * 48; }

    /** Кнопка покупки с учётом скидки. */
    private void buy(String text, int basePrice, int x, int y, int w, String action) {
        int price = Week.price(basePrice, ShahtaClient.state.getBoolean("black"));
        button(text + " " + price + "$", x, y, w, ShahtaClient.state.getLong("money") >= price,
                () -> send(action));
    }

    /** Кнопка улучшения: "название уровень/максимум цена". */
    private void upgrade(Catalog.Upgrade up, int level, String extra, int x, int y, int w,
                         boolean usable, String prefix) {
        String text = up.name() + " " + level + "/" + up.max() + extra;
        if (level >= up.max()) {
            button(text + " МАКС", x, y, w, false, () -> { });
            return;
        }
        int price = Week.price(up.price(level + 1), ShahtaClient.state.getBoolean("black"));
        button(text + " - " + price + "$", x, y, w,
                usable && ShahtaClient.state.getLong("money") >= price, () -> send(prefix + up.key()));
    }

    @Override
    protected void init() {
        super.init();
        long money = ShahtaClient.state.getLong("money");

        button("<", left + 2, top + 1, 18, !history.isEmpty(), () -> load(history.pop()));
        button("Домой", left + 22, top + 1, 42, page != HOME, () -> open(HOME));
        button("X", left + W - 20, top + 1, 18, true, this::onClose);
        if (loading) return;

        switch (page) {
            case HOME -> {
                int[] sites = visibleSites();
                for (int i = 0; i < sites.length; i++) {
                    final int site = sites[i];
                    button(SITES[site].title(), tileX(i), tileY(i) + 27, 74, true, () -> open(site));
                }
            }
            case MARKET -> {
                for (int i = 0; i < Catalog.SALES.length; i++) {
                    Catalog.Sale sale = Catalog.SALES[i];
                    int x = left + 5 + (i % 3) * 105;
                    int y = top + 40 + (i / 3) * 20;
                    String id = BuiltInRegistries.ITEM.getKey(sale.item()).toString();
                    int n = minecraft.player.getInventory().countItem(sale.item());
                    button(sale.price() + "$ x" + n, x + 18, y, 84, n > 0, () -> send("sell:" + id));
                }
                button("Продать всё", left + W - 108, top + H - 24, 100, true, () -> send("sell:all"));
            }
            case FORGE -> {
                int tier = Shop.tierOf(pickaxe().getItem());
                if (tier >= 0 && tier + 1 < Catalog.PICKAXES.length) {
                    buy("Улучшить кирку:", Catalog.PICKAXE_PRICES[tier + 1], left + 60, top + 130, 200, "pickaxe");
                } else {
                    button("Максимальная кирка", left + 60, top + 130, 200, false, () -> { });
                }
            }
            case MINE -> {
                button("В шахту", left + 8, top + 40, 98, true, () -> send("mine"));
                button("В городок", left + 111, top + 40, 98, true, () -> send("town"));
                button("Обновить", left + 214, top + 40, 98, true, () -> send("refill"));
                for (int i = 0; i < Catalog.MINE_UPGRADES.length; i++) {
                    Catalog.Upgrade up = Catalog.MINE_UPGRADES[i];
                    int level = ShahtaClient.state.getInt(up.key());
                    upgrade(up, level, "", left + 30, top + 68 + i * 23, 260, true, "mineup:");
                }
            }
            case CASINO -> {
                int bet = Casino.BETS[betIndex];
                button("<", left + 70, top + 150, 24, betIndex > 0, () -> {
                    betIndex--;
                    rebuildWidgets();
                });
                button("Ставка: " + bet + "$", left + 97, top + 150, 126, false, () -> { });
                button(">", left + 226, top + 150, 24, betIndex < Casino.BETS.length - 1, () -> {
                    betIndex++;
                    rebuildWidgets();
                });
                button("Слоты → до " + bet * 25 + "$", left + 40, top + 172, 118, money >= bet,
                        () -> send("casino:slots:" + bet));
                button("Монетка → " + bet * 2 + "$", left + 162, top + 172, 118, money >= bet,
                        () -> send("casino:coin:" + bet));
            }
            case MAGIC -> {
                ItemStack tool = pickaxe();
                for (int i = 0; i < Catalog.ENCHANTS.length; i++) {
                    Catalog.Upgrade up = Catalog.ENCHANTS[i];
                    Holder<Enchantment> holder = minecraft.player.registryAccess()
                            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Shop.enchantKey(up.key()));
                    int level = tool.isEmpty() ? 0 : EnchantmentHelper.getItemEnchantmentLevel(holder, tool);
                    upgrade(up, level, "", left + 30, top + 40 + i * 19, 260, !tool.isEmpty(), "ench:");
                }
            }
            case HERO -> {
                for (int i = 0; i < Catalog.PERKS.length; i++) {
                    Catalog.Upgrade up = Catalog.PERKS[i];
                    int level = ShahtaClient.state.getCompound("perks").getInt(up.key());
                    upgrade(up, level, "", left + 6 + (i % 2) * 156, top + 42 + (i / 2) * 24, 152, true, "perk:");
                }
            }
            case FOOD -> {
                for (int i = 0; i < Catalog.FOODS.length; i++) {
                    Catalog.Food food = Catalog.FOODS[i];
                    buy(food.name() + " x" + food.count() + " -", food.price(),
                            left + 40, top + 42 + i * 23, 250, "food:" + i);
                }
            }
            case STORE -> {
                for (int i = 0; i < Catalog.GOODS.length; i++) {
                    Catalog.Goods goods = Catalog.GOODS[i];
                    buy(goods.name(), goods.price(),
                            left + 24 + (i % 2) * 156, top + 40 + (i / 2) * 22, 134, "buy:" + i);
                }
            }
            case BUSINESS -> {
                for (int i = 0; i < Catalog.BUSINESSES.length; i++) {
                    Catalog.Business business = Catalog.BUSINESSES[i];
                    Catalog.Upgrade up = business.upgrade();
                    int level = ShahtaClient.state.getCompound("business").getInt(up.key());
                    upgrade(up, level, " (+" + business.income() + "$/мин)",
                            left + 15, top + 40 + i * 22, 290, true, "biz:");
                }
                int next = ShahtaClient.state.getInt("title") + 1;
                if (next < Catalog.TITLES.length) {
                    buy("Титул \"" + Catalog.TITLES[next] + "\":", Catalog.TITLE_PRICES[next],
                            left + 40, top + 172, 240, "title");
                }
            }
            default -> { }
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        g.fill(left, top, left + W, top + 20, 0xFF3A4050);
        g.fill(left + 68, top + 3, left + W - 24, top + 17, 0xFF12141A);       // адресная строка
        g.fill(left, top + 20, left + W, top + 36, SITES[page].color());        // шапка сайта
        if (!loading && page == HOME) {
            int[] sites = visibleSites();
            for (int i = 0; i < sites.length; i++) {
                g.fill(tileX(i), tileY(i) - 2, tileX(i) + 74, tileY(i) + 25, SITES[sites[i]].color());
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawString(font, "§ahttps://§f" + SITES[page].address(), left + 72, top + 6, 0xFFFFFF);
        g.drawString(font, SITES[page].title(), left + 8, top + 24, 0xFFFFFF);
        g.drawString(font, "§6Баланс: " + ShahtaClient.state.getLong("money") + " $", left + 8, top + H - 19, 0xFFFFFF);

        if (loading) {
            float progress = Math.min(1f, (Util.getMillis() - loadStart) / (float) LOAD_MS);
            g.fill(left, top + 36, left + (int) (W * progress), top + 39, 0xFF5AD1FF);
            g.drawCenteredString(font, "Загрузка...", left + W / 2, top + 108, 0xA0A0A0);
            return;
        }

        if (page == HOME) {
            g.drawCenteredString(font, "Поиск ШахтаНет: выбери сайт", left + W / 2, top + 43, 0xFFFFFF);
            int[] sites = visibleSites();
            for (int i = 0; i < sites.length; i++) {
                g.renderItem(new ItemStack(SITES[sites[i]].icon()), tileX(i) + 29, tileY(i) + 4);
            }
        } else if (page == MARKET) {
            for (int i = 0; i < Catalog.SALES.length; i++) {
                g.renderItem(new ItemStack(Catalog.SALES[i].item()), left + 5 + (i % 3) * 105, top + 41 + (i / 3) * 20);
            }
            g.drawString(font, "§b+" + ShahtaClient.state.getInt("bonus") + "%", left + 140, top + H - 19, 0xFFFFFF);
        } else if (page == FOOD) {
            for (int i = 0; i < Catalog.FOODS.length; i++) {
                g.renderItem(new ItemStack(Catalog.FOODS[i].item()), left + 18, top + 43 + i * 23);
            }
        } else if (page == STORE) {
            for (int i = 0; i < Catalog.GOODS.length; i++) {
                g.renderItem(new ItemStack(Catalog.GOODS[i].icon()),
                        left + 6 + (i % 2) * 156, top + 41 + (i / 2) * 22);
            }
        } else if (page == BUSINESS) {
            long income = 0;
            for (Catalog.Business business : Catalog.BUSINESSES) {
                income += (long) business.income()
                        * ShahtaClient.state.getCompound("business").getInt(business.upgrade().key());
            }
            g.drawCenteredString(font, "§aДоход: " + income + " $ в минуту", left + W / 2, top + 156, 0xFFFFFF);
        } else if (page == FORGE) {
            ItemStack tool = pickaxe();
            if (tool.isEmpty()) {
                g.drawCenteredString(font, "Нет кирки", left + W / 2, top + 76, 0xFF8080);
            } else {
                g.renderItem(tool, left + W / 2 - 8, top + 72);
                g.drawCenteredString(font, tool.getHoverName(), left + W / 2, top + 98, 0xFFFFFF);
            }
        } else if (page == CASINO) {
            renderCasino(g);
        }
    }

    private void renderCasino(GuiGraphics g) {
        boolean spinning = Util.getMillis() - spinStart < SPIN_MS;
        int[] reels = ShahtaClient.state.getIntArray("reels");
        long frame = Util.getMillis() / 80;
        if (reels.length == 1) {
            // монетка: одна ячейка, золото = орёл, железо = решка
            int x = left + W / 2 - 16;
            g.fill(x, top + 40, x + 32, top + 72, 0xFF12141A);
            boolean heads = spinning ? frame % 2 == 0 : reels[0] == 1;
            g.renderItem(new ItemStack(heads ? Items.GOLD_NUGGET : Items.IRON_NUGGET), x + 8, top + 48);
        } else {
            for (int i = 0; i < 3; i++) {
                int x = left + W / 2 - 58 + i * 42;
                g.fill(x, top + 40, x + 32, top + 72, 0xFF12141A);
                if (reels.length != 3) {
                    g.drawCenteredString(font, "?", x + 16, top + 52, 0xFFFFFF);
                    continue;
                }
                int symbol = spinning ? (int) ((frame + i * 2) % SYMBOLS.length) : reels[i];
                g.renderItem(new ItemStack(SYMBOLS[symbol]), x + 8, top + 48);
            }
        }
        int x = left + W / 2;
        String result = spinning ? "Крутим..." : ShahtaClient.state.getString("casinoText");
        g.drawCenteredString(font, result, x, top + 82, 0xFFFFFF);
        g.drawCenteredString(font, "3 алмаза: 0.8% = x25 | другие 3: 3.2% = x8", x, top + 98, 0xC0C0C0);
        g.drawCenteredString(font, "Пара: 48% = ставка назад | мимо: 48%", x, top + 110, 0xC0C0C0);
        g.drawCenteredString(font, "Орёл: 47% = x2 | решка: 53% = 0", x, top + 122, 0xC0C0C0);
        g.drawCenteredString(font, "В среднем возвращается 94% ставки", x, top + 136, 0xFF9090);
    }
}
