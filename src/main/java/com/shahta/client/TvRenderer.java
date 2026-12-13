package com.shahta.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.shahta.Catalog;
import com.shahta.TvBlock;
import com.shahta.TvBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** Текст на экране телевизора. */
public class TvRenderer implements BlockEntityRenderer<TvBlockEntity> {
    private final Font font;

    public TvRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public void render(TvBlockEntity tv, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        BlockState state = tv.getBlockState();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !state.getValue(TvBlock.ON)) return;

        long value = Catalog.value(mc.player.getInventory(), ShahtaClient.state.getInt("bonus"));
        boolean auto = ShahtaClient.state.getBoolean("auto");

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.getValue(TvBlock.FACING).toYRot()));
        pose.translate(0, 0, 0.127);          // чуть перед экраном
        pose.scale(0.011f, -0.011f, 0.011f);
        line(pose, buffers, "При продаже:", -20, 0xFFFFFF);
        line(pose, buffers, value + " $", -6, 0xFFD24A);
        line(pose, buffers, auto ? "Авто: ВКЛ" : "Авто: ВЫКЛ", 12, auto ? 0x66FF66 : 0xAAAAAA);
        pose.popPose();
    }

    private void line(PoseStack pose, MultiBufferSource buffers, String text, int y, int color) {
        font.drawInBatch(text, -font.width(text) / 2f, y, color, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }
}
