package com.shahta;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;

/** Зачарование "Бур": уровень 1 = 2x2, уровень 2 = 3x3 и т.д. Присядь, чтобы копать по одному. */
public final class Drill {
    private Drill() {}

    private static boolean working;

    public static void onBreak(ServerPlayer player, BlockPos origin) {
        if (working || player.isShiftKeyDown()) return;
        ItemStack tool = player.getMainHandItem();
        Holder<Enchantment> drill = player.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Shop.DRILL);
        int level = EnchantmentHelper.getItemEnchantmentLevel(drill, tool);
        if (level <= 0) return;

        int size = level + 1;
        int from = -((size - 1) / 2);
        float pitch = player.getXRot();
        boolean flat = Math.abs(pitch) > 50;          // смотрим в пол или потолок
        Direction right = player.getDirection().getClockWise();

        working = true;
        try {
            for (int a = 0; a < size; a++) {
                for (int b = 0; b < size; b++) {
                    int side = from + a;
                    BlockPos pos = flat
                            ? origin.relative(right, side).relative(player.getDirection(), from + b)
                            : origin.relative(right, side).above(b - 1);
                    if (pos.equals(origin)) continue;
                    if (player.getMainHandItem().isEmpty()) return;   // кирка сломалась
                    if (canDrill(player, pos)) player.gameMode.destroyBlock(pos);
                }
            }
        } finally {
            working = false;
        }
    }

    private static boolean canDrill(ServerPlayer player, BlockPos pos) {
        BlockState state = player.serverLevel().getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity()) return false;
        if (state.getDestroySpeed(player.serverLevel(), pos) < 0) return false;
        if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.is(BlockTags.MINEABLE_WITH_SHOVEL)) return false;
        return !state.requiresCorrectToolForDrops() || player.getMainHandItem().isCorrectToolForDrops(state);
    }
}
