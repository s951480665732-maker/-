package com.shahta.client;

import com.shahta.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

public class ShahtaClient implements ClientModInitializer {
    public static CompoundTag state = new CompoundTag();

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Sync.TYPE, (payload, context) -> {
            state = payload.data();
            int open = state.getInt("open");
            Minecraft mc = context.client();
            if (open != 0) {
                mc.setScreen(new BrowserScreen(open == 2, state.getInt("site")));
            } else if (mc.screen instanceof BrowserScreen screen) {
                screen.refresh();
            }
        });

        // строка "Ур | Баланс | Репутация" над хотбаром
        HudRenderCallback.EVENT.register((graphics, tickCounter) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui || mc.screen != null || state.isEmpty()) return;
            String text = "§9Ур: " + state.getInt("level")
                    + " §f| §6Баланс: " + state.getLong("money") + " $"
                    + " §f| §bРепутация: " + state.getInt("reputation");
            graphics.drawCenteredString(mc.font, text, graphics.guiWidth() / 2, graphics.guiHeight() - 62, 0xFFFFFF);
        });
    }
}
