package com.shahta.client;

import com.shahta.Catalog;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Программы "Статистика" и "Автопродажа". */
public class AppScreen extends DeviceScreen {
    private final boolean autoSellApp;
    private final Screen parent;

    public AppScreen(boolean laptop, boolean autoSellApp, Screen parent) {
        super(autoSellApp ? "Автопродажа" : "Статистика", laptop);
        this.autoSellApp = autoSellApp;
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        button("X", left + W - 20, top + 2, 18, true, this::onClose);
        if (autoSellApp) {
            boolean on = ShahtaClient.state.getBoolean("auto");
            button(on ? "Выключить автопродажу" : "Включить автопродажу", left + 60, top + 120, 200, true,
                    () -> send("autosell"));
            button("Продать всё сейчас", left + 60, top + 142, 200, true, () -> send("sell:all"));
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawString(font, title, left + 8, top + 7, 0xFFFFFF);
        int x = left + W / 2;
        if (autoSellApp) {
            long value = Catalog.value(minecraft.player.getInventory(), ShahtaClient.state.getInt("bonus"));
            boolean on = ShahtaClient.state.getBoolean("auto");
            g.drawCenteredString(font, on ? "§aАвтопродажа включена" : "§7Автопродажа выключена", x, top + 50, 0xFFFFFF);
            g.drawCenteredString(font, "Каждые 5 секунд продаёт всю руду и слитки", x, top + 68, 0xA0A0A0);
            g.drawCenteredString(font, "§6В инвентаре товара на " + value + " $", x, top + 92, 0xFFFFFF);
        } else {
            String[] lines = {
                    "Уровень: " + ShahtaClient.state.getInt("level"),
                    "Баланс: " + ShahtaClient.state.getLong("money") + " $",
                    "Всего заработано: " + ShahtaClient.state.getLong("earned") + " $",
                    "Репутация: " + ShahtaClient.state.getInt("reputation"),
                    "Бонус к продаже: +" + ShahtaClient.state.getInt("bonus") + "%",
                    "Богатство шахты: " + ShahtaClient.state.getInt("luck") + "/" + Catalog.LUCK.max()
            };
            for (int i = 0; i < lines.length; i++) {
                g.drawCenteredString(font, lines[i], x, top + 50 + i * 18, 0xFFFFFF);
            }
        }
    }
}
