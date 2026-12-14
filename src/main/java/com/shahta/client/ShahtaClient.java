package com.shahta.client;

import com.shahta.Blocks2;
import com.shahta.Catalog;
import com.shahta.Payloads;
import com.shahta.Week;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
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
                int site = state.getInt("site");
                mc.setScreen(site == 0 ? new DesktopScreen(open == 2) : new BrowserScreen(open == 2, site, null));
            } else if (mc.screen instanceof DeviceScreen screen) {
                screen.refresh();
            }
        });

        BlockEntityRendererRegistry.register(Blocks2.TV_ENTITY, TvRenderer::new);

        // строка "Ур | Баланс | Репутация" над хотбаром
        HudRenderCallback.EVENT.register((graphics, tickCounter) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui || mc.screen != null || state.isEmpty()) return;
            String text = "§9Ур: " + state.getInt("level")
                    + " §f| §6Баланс: " + state.getLong("money") + " $"
                    + " §f| §bРепутация: " + state.getInt("reputation");
            graphics.drawCenteredString(mc.font, text, graphics.guiWidth() / 2, graphics.guiHeight() - 62, 0xFFFFFF);

            if (mc.level == null) return;
            long dayTime = mc.level.getDayTime();
            String date = "§f" + Week.DAYS[Week.day(dayTime)] + " " + Week.time(dayTime);
            date = "§d[" + Catalog.TITLES[state.getInt("title")] + "] " + date;
            if (state.getBoolean("black")) date += " §c| ЧЁРНАЯ ПЯТНИЦА -" + Week.DISCOUNT + "%";
            graphics.drawCenteredString(mc.font, date, graphics.guiWidth() / 2, graphics.guiHeight() - 73, 0xFFFFFF);
        });
    }
}
