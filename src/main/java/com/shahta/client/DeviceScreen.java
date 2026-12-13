package com.shahta.client;

import com.shahta.Payloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Общая рамка планшета и ноутбука. */
public abstract class DeviceScreen extends Screen {
    protected static final int W = 320;
    protected static final int H = 220;

    protected final boolean laptop;
    protected int left, top;

    protected DeviceScreen(String title, boolean laptop) {
        super(Component.literal(title));
        this.laptop = laptop;
    }

    /** Пришли новые данные с сервера. */
    public void refresh() {
        rebuildWidgets();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
    }

    protected void send(String action) {
        ClientPlayNetworking.send(new Payloads.Action(action));
    }

    protected void button(String text, int x, int y, int w, boolean active, Runnable onClick) {
        Button b = Button.builder(Component.literal(text), btn -> onClick.run()).bounds(x, y, w, 18).build();
        b.active = active;
        addRenderableWidget(b);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        g.fill(left - 5, top - 5, left + W + 5, top + H + 5, laptop ? 0xFF8A8F99 : 0xFF15171C);
        g.fill(left, top, left + W, top + H, 0xFF232733);
        if (laptop) g.fill(left - 22, top + H + 5, left + W + 22, top + H + 11, 0xFF6D727C);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
