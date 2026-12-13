package com.shahta;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Пульт: ПКМ — вкл/выкл ТВ рядом, Shift + ПКМ — автопродажа. */
public class RemoteItem extends Item {
    public RemoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            if (player.isShiftKeyDown()) {
                Shop.toggleAutoSell(player);
            } else if (context.getLevel().getBlockState(context.getClickedPos()).is(Blocks2.TV)) {
                toggle(context.getLevel(), context.getClickedPos());
            } else {
                toggleNearby(player);
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (serverPlayer.isShiftKeyDown()) Shop.toggleAutoSell(serverPlayer);
            else toggleNearby(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    private static void toggle(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        level.setBlock(pos, state.cycle(TvBlock.ON), 3);
    }

    private static void toggleNearby(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -4, -8), center.offset(8, 4, 8))) {
            if (player.level().getBlockState(pos).is(Blocks2.TV)) {
                toggle(player.level(), pos.immutable());
                found++;
            }
        }
        if (found == 0) Shop.say(player, "Рядом нет телевизора");
    }
}
