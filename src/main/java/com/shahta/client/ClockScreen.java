package com.shahta.client;

import com.shahta.Week;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Часы и календарь на неделю. */
public class ClockScreen extends DeviceScreen {
    private final Screen parent;

    public ClockScreen(boolean laptop, Screen parent) {
        super("Часы", laptop);
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        button("X", left + W - 20, top + 2, 18, true, this::onClose);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        long dayTime = minecraft.level.getDayTime();
        int today = Week.day(dayTime);
        int x = left + W / 2;
        g.drawString(font, "Часы", left + 8, top + 7, 0xFFFFFF);
        g.renderItem(new ItemStack(Items.CLOCK), x - 8, top + 28);
        g.drawCenteredString(font, "§e" + Week.time(dayTime), x, top + 50, 0xFFFFFF);
        g.drawCenteredString(font, "День " + (dayTime / 24000 + 1), x, top + 62, 0xA0A0A0);
        for (int i = 0; i < 7; i++) {
            int y = top + 80 + i * 14;
            if (i == today) g.fill(left + 80, y - 3, left + W - 80, y + 10, 0xFF3A6EA5);
            g.drawCenteredString(font, Week.DAYS[i], x, y, i == 4 ? 0xFF8080 : 0xFFFFFF);
        }
        boolean black = ShahtaClient.state.getBoolean("black");
        g.drawCenteredString(font, black ? "§cЧЁРНАЯ ПЯТНИЦА: -" + Week.DISCOUNT + "% на всё!"
                : "§7Чёрная пятница: шанс " + Week.BLACK_FRIDAY_CHANCE + "% по пятницам", x, top + 188, 0xFFFFFF);
    }
}
