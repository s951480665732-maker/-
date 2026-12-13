package com.shahta.client;

import com.shahta.Week;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Рабочий стол с программами. */
public class DesktopScreen extends DeviceScreen {
    private static final String[] NAMES = {"Браузер", "Статистика", "Автопродажа", "Змейка", "Часы"};
    private static final Item[] ICONS = {Items.COMPASS, Items.BOOK, Items.HOPPER, Items.SLIME_BALL, Items.CLOCK};

    public DesktopScreen(boolean laptop) {
        super("Рабочий стол", laptop);
    }

    private int appX(int i) { return left + 10 + (i % 4) * 77; }
    private int appY(int i) { return top + 36 + (i / 4) * 70; }

    @Override
    protected void init() {
        super.init();
        button("X", left + W - 20, top + 2, 18, true, this::onClose);
        for (int i = 0; i < NAMES.length; i++) {
            final int app = i;
            button(NAMES[i], appX(i), appY(i) + 36, 70, true, () -> openApp(app));
        }
    }

    private void openApp(int app) {
        minecraft.setScreen(switch (app) {
            case 0 -> new BrowserScreen(laptop, BrowserScreen.HOME, this);
            case 1 -> new AppScreen(laptop, false, this);
            case 2 -> new AppScreen(laptop, true, this);
            case 3 -> new SnakeScreen(laptop, this);
            default -> new ClockScreen(laptop, this);
        });
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        g.fillGradient(left, top, left + W, top + H, 0xFF1E5AA8, 0xFF0B1F3F);
        g.fill(left, top + H - 20, left + W, top + H, 0xFF12141A);
        for (int i = 0; i < NAMES.length; i++) {
            g.fill(appX(i) + 19, appY(i), appX(i) + 51, appY(i) + 32, 0x60FFFFFF);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawString(font, laptop ? "ШахтаОС — ноутбук" : "ШахтаОС — планшет", left + 8, top + 7, 0xFFFFFF);
        for (int i = 0; i < NAMES.length; i++) {
            g.renderItem(new ItemStack(ICONS[i]), appX(i) + 27, appY(i) + 8);
        }
        long dayTime = minecraft.level.getDayTime();
        String clock = Week.DAYS[Week.day(dayTime)] + " " + Week.time(dayTime);
        g.drawString(font, "§6" + ShahtaClient.state.getLong("money") + " $", left + 8, top + H - 14, 0xFFFFFF);
        g.drawString(font, clock, left + W - 8 - font.width(clock), top + H - 14, 0xFFFFFF);
    }
}
