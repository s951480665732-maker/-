package com.shahta.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/** Змейка. Стрелки на экране или на клавиатуре. */
public class SnakeScreen extends DeviceScreen {
    private static final int COLS = 20, ROWS = 17, CELL = 10;

    private final Screen parent;
    private final Random random = new Random();
    private final Deque<Integer> snake = new ArrayDeque<>();
    private int dx, dy, lastDx, lastDy, food, ticks;
    private boolean dead;

    public SnakeScreen(boolean laptop, Screen parent) {
        super("Змейка", laptop);
        this.parent = parent;
        restart();
    }

    private void restart() {
        snake.clear();
        snake.add(8 * COLS + 5);
        dx = 1;
        dy = 0;
        lastDx = 1;
        lastDy = 0;
        dead = false;
        placeFood();
    }

    private void placeFood() {
        do {
            food = random.nextInt(COLS * ROWS);
        } while (snake.contains(food) && snake.size() < COLS * ROWS);
    }

    private void turn(int x, int y) {
        if (x == -lastDx && y == -lastDy) return;     // назад нельзя
        dx = x;
        dy = y;
    }

    @Override
    protected void init() {
        super.init();
        button("X", left + W - 20, top + 2, 18, true, this::onClose);
        button("▲", left + 250, top + 80, 28, true, () -> turn(0, -1));
        button("◀", left + 220, top + 101, 28, true, () -> turn(-1, 0));
        button("▶", left + 280, top + 101, 28, true, () -> turn(1, 0));
        button("▼", left + 250, top + 122, 28, true, () -> turn(0, 1));
        button("Заново", left + 232, top + 170, 64, true, this::restart);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        switch (key) {
            case 262 -> turn(1, 0);
            case 263 -> turn(-1, 0);
            case 264 -> turn(0, 1);
            case 265 -> turn(0, -1);
            default -> { return super.keyPressed(key, scanCode, modifiers); }
        }
        return true;
    }

    @Override
    public void tick() {
        if (dead || ++ticks % 5 != 0) return;
        int head = snake.peekFirst();
        int x = head % COLS + dx;
        int y = head / COLS + dy;
        lastDx = dx;
        lastDy = dy;
        int next = y * COLS + x;
        if (x < 0 || y < 0 || x >= COLS || y >= ROWS || snake.contains(next)) {
            dead = true;
            return;
        }
        snake.addFirst(next);
        if (next == food) placeFood();
        else snake.removeLast();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private void cell(GuiGraphics g, int index, int color) {
        int x = left + 10 + (index % COLS) * CELL;
        int y = top + 30 + (index / COLS) * CELL;
        g.fill(x, y, x + CELL - 1, y + CELL - 1, color);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawString(font, "Змейка", left + 8, top + 7, 0xFFFFFF);
        g.fill(left + 10, top + 30, left + 10 + COLS * CELL, top + 30 + ROWS * CELL, 0xFF12141A);
        cell(g, food, 0xFFFF5555);
        for (int part : snake) cell(g, part, 0xFF55DD55);
        g.drawString(font, "Счёт: " + (snake.size() - 1), left + 232, top + 40, 0xFFFFFF);
        if (dead) g.drawCenteredString(font, "§cИгра окончена", left + 110, top + 110, 0xFFFFFF);
    }
}
