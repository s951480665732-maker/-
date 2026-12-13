package com.shahta;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TvBlockEntity extends BlockEntity {
    public TvBlockEntity(BlockPos pos, BlockState state) {
        super(Blocks2.TV_ENTITY, pos, state);
    }
}
