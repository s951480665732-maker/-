package com.shahta.client;

import com.shahta.Casino;
import com.shahta.Catalog;
import com.shahta.Payloads;
import com.shahta.Shop;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayDeque;
import java.util.Deque;

/** Игровой "браузер": сайты, кнопки Назад и Домой, загрузка страниц. */
public class BrowserScreen extends Screen {
    private static final int W = 320;
    private static final int H = 220;

    public static final int HOME = 0, MARKET = 1, FORGE = 2, MINE = 3, CASINO = 4, MAGIC = 5, HERO = 6;

    private record Site(String title, String address, Item icon, int color) {}

    private static final Site[] SITES = {
            new Site("Главная", "shahta.ua", Items.COMPASS, 0xFF4A90D9),
            new Site("ШахтаМаркет", "market.shahta.ua", Items.EMERALD, 0xFF2E9E5B),
            new Site("Кузница", "kuznya.shahta.ua", Items.IRON_PICKAXE, 0xFF7A7F8C),
            new Site("Шахта", "mine.shahta.ua", Items.MINECART, 0xFF8C6239),
            new Site("Казино", "kazino.shahta.ua", Items.GOLD_INGOT, 0xFFB33A3A),
            new Site("Чары", "magic.shahta.ua", Items.ENCHANTED_BOOK, 0xFF7B4FC0),
            new Site("Прокачка", "hero.shahta.ua", Items.GOLDEN_BOOTS, 0xFFD9822B)
    };
    private static final Item[] SYMBOLS = {
            Items.COAL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.EMERALD, Items.DIAMOND
    };
    private static final long SPIN_MS = 1200;
    private static final long LOAD_MS = 450;

    private final boolean laptop;
    private final Deque<Integer> history = new ArrayDeque<>();
    private int page;
    private int left, top;
    private long loadStart = Util.getMillis();
    private boolean loading = true;
    private int shownSpin = ShahtaClient.state.getInt("spin");
    private long spinStart;

    public BrowserScreen(boolean laptop, int startPage) {
        super(Component.literal(laptop ? "Ноутбук" : "Планшет"));
        this.laptop = laptop;
        this.page = startPage;
    }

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

    private void send(String action) {
        ClientPlayNetworking.send(new Payloads.Action(action));
    }

    private void button(String text, int x, int y, int w, boolean active, Runnable onClick) {
        Button b = Button.builder(Component.literal(text), btn -> onClick.run()).bounds(x, y, w, 18).build();
        b.active = active;
        addRenderableWidget(b);
    }

    private ItemStack pickaxe() {
        int slot = Shop.findPickaxe(minecraft.player);
        return slot < 0 ? ItemStack.EMPTY : minecraft.player.getInventory().getItem(slot);
    }

    /** Координаты плитки сайта на главной (по 3 в ряд). */
    private int tileX(int site) { return left + 14 + ((site - 1) % 3) * 100; }
    private int tileY(int site) { return top + 66 + ((site - 1) / 3) * 62; }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        long money = ShahtaClient.state.getLong("money");

        button("<", left + 2, top + 1, 18, !history.isEmpty(), () -> load(history.pop()));
        button("Домой", left + 22, top + 1, 42, page != HOME, () -> open(HOME));
        button("X", left + W - 20, top + 1, 18, true, this::onClose);
        if (loading) return;

        switch (page) {
            case HOME -> {
                int sites = laptop ? SITES.length - 1 : 4;
                for (int i = 1; i <= sites; i++) {
                    final int site = i;
                    button(SITES[i].title(), tileX(i), tileY(i) + 30, 92, true, () -> open(site));
                }
            }
            case MARKET -> {
                for (int i = 0; i < Catalog.SALES.length; i++) {
                    Catalog.Sale sale = Catalog.SALES[i];
                    int x = left + 8 + (i % 2) * 154;
                    int y = top + 42 + (i / 2) * 20;
                    String id = BuiltInRegistries.ITEM.getKey(sale.item()).toString();
                    int n = minecraft.player.getInventory().countItem(sale.item());
                    button(sale.price() + "$ x" + n, x + 20, y, 128, n > 0, () -> send("sell:" + id));
                }
                button("Продать всё", left + W - 108, top + H - 24, 100, true, () -> send("sell:all"));
            }
            case FORGE -> {
                int tier = Shop.tierOf(pickaxe().getItem());
                boolean can = tier >= 0 && tier + 1 < Catalog.PICKAXES.length;
                String text = can ? "Улучшить кирку: " + Catalog.PICKAXE_PRICES[tier + 1] + " $" : "Улучшить нельзя";
                button(text, left + 60, top + 120, 200, can && money >= Catalog.PICKAXE_PRICES[tier + 1],
                        () -> send("pickaxe"));
            }
            case MINE -> {
                int luck = ShahtaClient.state.getInt("luck");
                boolean max = luck >= Catalog.LUCK.max();
                button("В шахту", left + 60, top + 60, 200, true, () -> send("mine"));
                button("В городок", left + 60, top + 82, 200, true, () -> send("town"));
                button("Обновить шахту (бесплатно)", left + 60, top + 104, 200, true, () -> send("refill"));
                button(max ? "Богатство: МАКС" : "Богатство " + (luck + 1) + ": " + Catalog.LUCK.price(luck + 1) + " $",
                        left + 60, top + 126, 200, !max && money >= Catalog.LUCK.price(luck + 1), () -> send("luck"));
            }
            case CASINO -> {
                for (int i = 0; i < Casino.BETS.length; i++) {
                    int bet = Casino.BETS[i];
                    int x = left + 16 + i * 98;
                    button("Слоты " + bet + "$", x, top + 140, 92, money >= bet, () -> send("casino:slots:" + bet));
                    button("Монетка " + bet + "$", x, top + 162, 92, money >= bet, () -> send("casino:coin:" + bet));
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
                    upgradeRow(up, level, i, money, true, "perk:");
                }
            }
            default -> { }
        }
    }

    private void upgradeRow(Catalog.Upgrade up, int level, int row, long money, boolean usable, String prefix) {
        boolean max = level >= up.max();
        String text = up.name() + " " + level + "/" + up.max() + (max ? "  МАКС" : "  -  " + up.price(level + 1) + " $");
        button(text, left + 30, top + 42 + row * 21, 260,
                usable && !max && money >= up.price(level + 1), () -> send(prefix + up.key()));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        int frame = laptop ? 0xFF8A8F99 : 0xFF15171C;
        g.fill(left - 5, top - 5, left + W + 5, top + H + 5, frame);
        g.fill(left, top, left + W, top + H, 0xFF232733);
        g.fill(left, top, left + W, top + 20, 0xFF3A4050);
        g.fill(left + 68, top + 3, left + W - 24, top + 17, 0xFF12141A);       // адресная строка
        g.fill(left, top + 20, left + W, top + 36, SITES[page].color());        // шапка сайта
        if (laptop) g.fill(left - 22, top + H + 5, left + W + 22, top + H + 11, 0xFF6D727C);
        if (!loading && page == HOME) {
            int sites = laptop ? SITES.length - 1 : 4;
            for (int i = 1; i <= sites; i++) {
                g.fill(tileX(i), tileY(i) - 2, tileX(i) + 92, tileY(i) + 28, SITES[i].color());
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
            int sites = laptop ? SITES.length - 1 : 4;
            for (int i = 1; i <= sites; i++) {
                g.renderItem(new ItemStack(SITES[i].icon()), tileX(i) + 38, tileY(i) + 5);
            }
        } else if (page == MARKET) {
            for (int i = 0; i < Catalog.SALES.length; i++) {
                g.renderItem(new ItemStack(Catalog.SALES[i].item()), left + 9 + (i % 2) * 154, top + 43 + (i / 2) * 20);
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
            for (int i = 0; i < 3; i++) {
                int x = left + W / 2 - 58 + i * 42;
                g.fill(x, top + 46, x + 32, top + 78, 0xFF12141A);
                int symbol = spinning ? (int) ((Util.getMillis() / 80 + i * 2) % SYMBOLS.length)
                        : reels.length == 3 ? reels[i] : 4;
                g.renderItem(new ItemStack(SYMBOLS[symbol]), x + 8, top + 54);
            }
            String result = spinning ? "Крутим..." : ShahtaClient.state.getString("casinoText");
            g.drawCenteredString(font, result, left + W / 2, top + 90, 0xFFFFFF);
            g.drawCenteredString(font, "3 алмаза x25, другие 3 в ряд x8, пара — возврат", left + W / 2, top + 108, 0xA0A0A0);
            g.drawCenteredString(font, "Монетка: x2 с шансом 47%", left + W / 2, top + 122, 0xA0A0A0);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
