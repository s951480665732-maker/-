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

    public static final int HOME = 0, MARKET = 1, FORGE = 2, MINE = 3, CASINO = 4, MAGIC = 5, HERO = 6, FOOD = 7;

    private record Site(String title, String address, Item icon, int color) {}

    private static final Site[] SITES = {
            new Site("Главная", "shahta.ua", Items.COMPASS, 0xFF4A90D9),
            new Site("ШахтаМаркет", "market.shahta.ua", Items.EMERALD, 0xFF2E9E5B),
            new Site("Кузница", "kuznya.shahta.ua", Items.IRON_PICKAXE, 0xFF7A7F8C),
            new Site("Шахта", "mine.shahta.ua", Items.MINECART, 0xFF8C6239),
            new Site("Казино", "kazino.shahta.ua", Items.GOLD_INGOT, 0xFFB33A3A),
            new Site("Чары", "magic.shahta.ua", Items.ENCHANTED_BOOK, 0xFF7B4FC0),
            new Site("Прокачка", "hero.shahta.ua", Items.GOLDEN_BOOTS, 0xFFD9822B),
            new Site("Еда", "eda.shahta.ua", Items.COOKED_BEEF, 0xFFC0567A)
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

    /** Сайты на главной: на планшете нет чар и прокачки. */
    private int[] visibleSites() {
        return laptop ? new int[]{MARKET, FORGE, MINE, CASINO, MAGIC, HERO, FOOD}
                : new int[]{MARKET, FORGE, MINE, CASINO, FOOD};
    }

    private int tileX(int index) { return left + 8 + (index % 4) * 77; }
    private int tileY(int index) { return top + 66 + (index / 4) * 62; }

    @Override
    protected void init() {
        super.init();
        long money = ShahtaClient.state.getLong("money");
        boolean black = ShahtaClient.state.getBoolean("black");

        button("<", left + 2, top + 1, 18, !history.isEmpty(), () -> load(history.pop()));
        button("Домой", left + 22, top + 1, 42, page != HOME, () -> open(HOME));
        button("X", left + W - 20, top + 1, 18, true, this::onClose);
        if (loading) return;

        switch (page) {
            case HOME -> {
                int[] sites = visibleSites();
                for (int i = 0; i < sites.length; i++) {
                    final int site = sites[i];
                    button(SITES[site].title(), tileX(i), tileY(i) + 30, 74, true, () -> open(site));
                }
            }
            case MARKET -> {
                for (int i = 0; i < Catalog.SALES.length; i++) {
                    Catalog.Sale sale = Catalog.SALES[i];
                    int x = left + 8 + (i % 2) * 154;
                    int y = top + 40 + (i / 2) * 19;
                    String id = BuiltInRegistries.ITEM.getKey(sale.item()).toString();
                    int n = minecraft.player.getInventory().countItem(sale.item());
                    button(sale.price() + "$ x" + n, x + 20, y, 128, n > 0, () -> send("sell:" + id));
                }
                button("Продать всё", left + W - 108, top + H - 24, 100, true, () -> send("sell:all"));
            }
            case FORGE -> {
                int tier = Shop.tierOf(pickaxe().getItem());
                boolean can = tier >= 0 && tier + 1 < Catalog.PICKAXES.length;
                int price = can ? Week.price(Catalog.PICKAXE_PRICES[tier + 1], black) : 0;
                String text = can ? "Улучшить кирку: " + price + " $" : "Улучшить нельзя";
                button(text, left + 60, top + 120, 200, can && money >= price,
                        () -> send("pickaxe"));
            }
            case MINE -> {
                button("В шахту", left + 8, top + 40, 98, true, () -> send("mine"));
                button("В городок", left + 111, top + 40, 98, true, () -> send("town"));
                button("Обновить", left + 214, top + 40, 98, true, () -> send("refill"));
                for (int i = 0; i < Catalog.MINE_UPGRADES.length; i++) {
                    Catalog.Upgrade up = Catalog.MINE_UPGRADES[i];
                    int level = ShahtaClient.state.getInt(up.key());
                    upgradeRow(up, level, i + 2, money, true, "mineup:");
                }
            }
            case CASINO -> {
                for (int i = 0; i < Casino.BETS.length; i++) {
                    int bet = Casino.BETS[i];
                    int x = left + 10 + i * 101;
                    button("Слоты " + bet + "→" + bet * 25 + "$", x, top + 148, 98, money >= bet, () -> send("casino:slots:" + bet));
                    button("Монета " + bet + "→" + bet * 2 + "$", x, top + 170, 98, money >= bet, () -> send("casino:coin:" + bet));
                }
            }
            case MAGIC -> {
                ItemStack tool = pickaxe();
                for (int i = 0; i < Catalog.ENCHANTS.length; i++) {
                    Catalog.Upgrade up = Catalog.ENCHANTS[i];
                    Holder<Enchantment> holder = minecraft.player.registryAccess()
                            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Shop.enchantKey(up.key()));
                    int level = tool.isEmpty() ? 0 : EnchantmentHelper.getItemEnchantmentLevel(holder, tool);
                    upgradeRow(up, level, i, money, !tool.isEmpty(), "ench:");
                }
            }
            case HERO -> {
                for (int i = 0; i < Catalog.PERKS.length; i++) {
                    Catalog.Upgrade up = Catalog.PERKS[i];
                    int level = ShahtaClient.state.getCompound("perks").getInt(up.key());
                    boolean max = level >= up.max();
                    int price = Week.price(up.price(level + 1), black);
                    String text = up.name() + " " + level + "/" + up.max() + (max ? "" : " " + price + "$");
                    button(text, left + 6 + (i % 2) * 156, top + 42 + (i / 2) * 24, 152,
                            !max && money >= price, () -> send("perk:" + up.key()));
                }
            }
            case FOOD -> {
                for (int i = 0; i < Catalog.FOODS.length; i++) {
                    Catalog.Food food = Catalog.FOODS[i];
                    int index = i;
                    int price = Week.price(food.price(), black);
                    button(food.name() + " x" + food.count() + " - " + price + "$", left + 40, top + 42 + i * 23, 250,
                            money >= price, () -> send("food:" + index));
                }
            }
            default -> { }
        }
    }

    private void upgradeRow(Catalog.Upgrade up, int level, int row, long money, boolean usable, String prefix) {
        boolean max = level >= up.max();
        int price = Week.price(up.price(level + 1), ShahtaClient.state.getBoolean("black"));
        String text = up.name() + " " + level + "/" + up.max() + (max ? "  МАКС" : "  -  " + price + " $");
        button(text, left + 30, top + 42 + row * 21, 260,
                usable && !max && money >= price, () -> send(prefix + up.key()));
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
                g.fill(tileX(i), tileY(i) - 2, tileX(i) + 74, tileY(i) + 28, SITES[sites[i]].color());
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
            g.drawCenteredString(font, "Поиск ШахтаНет: выбери сайт", left + W / 2, top + 46, 0xFFFFFF);
            int[] sites = visibleSites();
            for (int i = 0; i < sites.length; i++) {
                g.renderItem(new ItemStack(SITES[sites[i]].icon()), tileX(i) + 29, tileY(i) + 5);
            }
        } else if (page == FOOD) {
            for (int i = 0; i < Catalog.FOODS.length; i++) {
                g.renderItem(new ItemStack(Catalog.FOODS[i].item()), left + 18, top + 43 + i * 23);
            }
        } else if (page == MARKET) {
            for (int i = 0; i < Catalog.SALES.length; i++) {
                g.renderItem(new ItemStack(Catalog.SALES[i].item()), left + 9 + (i % 2) * 154, top + 41 + (i / 2) * 19);
            }
            g.drawString(font, "§b+" + ShahtaClient.state.getInt("bonus") + "%", left + 140, top + H - 19, 0xFFFFFF);
        } else if (page == FORGE) {
            ItemStack tool = pickaxe();
            if (tool.isEmpty()) {
                g.drawCenteredString(font, "Нет кирки", left + W / 2, top + 76, 0xFF8080);
            } else {
                g.renderItem(tool, left + W / 2 - 8, top + 68);
                g.drawCenteredString(font, tool.getHoverName(), left + W / 2, top + 94, 0xFFFFFF);
            }
        } else if (page == CASINO) {
            boolean spinning = Util.getMillis() - spinStart < SPIN_MS;
            int[] reels = ShahtaClient.state.getIntArray("reels");
            long frame = Util.getMillis() / 80;
            if (reels.length == 1) {
                // монетка: одна ячейка, золото = орёл, железо = решка
                int x = left + W / 2 - 16;
                g.fill(x, top + 46, x + 32, top + 78, 0xFF12141A);
                boolean heads = spinning ? frame % 2 == 0 : reels[0] == 1;
                g.renderItem(new ItemStack(heads ? Items.GOLD_NUGGET : Items.IRON_NUGGET), x + 8, top + 54);
            } else {
                for (int i = 0; i < 3; i++) {
                    int x = left + W / 2 - 58 + i * 42;
                    g.fill(x, top + 46, x + 32, top + 78, 0xFF12141A);
                    if (reels.length != 3) {
                        g.drawCenteredString(font, "?", x + 16, top + 58, 0xFFFFFF);
                        continue;
                    }
                    int symbol = spinning ? (int) ((frame + i * 2) % SYMBOLS.length) : reels[i];
                    g.renderItem(new ItemStack(SYMBOLS[symbol]), x + 8, top + 54);
                }
            }
            String result = spinning ? "Крутим..." : ShahtaClient.state.getString("casinoText");
            g.drawCenteredString(font, result, left + W / 2, top + 90, 0xFFFFFF);
            g.drawCenteredString(font, "3 алмаза: 0.8% = x25 | другие 3: 3.2% = x8", left + W / 2, top + 102, 0xC0C0C0);
            g.drawCenteredString(font, "Пара: 48% = ставка назад | мимо: 48%", left + W / 2, top + 113, 0xC0C0C0);
            g.drawCenteredString(font, "Орёл: 47% = x2 | решка: 53% = 0", left + W / 2, top + 124, 0xC0C0C0);
            g.drawCenteredString(font, "В среднем возвращается 94% ставки", left + W / 2, top + 136, 0xFF9090);
        }
    }
}
