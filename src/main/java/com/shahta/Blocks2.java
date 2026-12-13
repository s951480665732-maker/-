package com.shahta;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Блоки мода: ноутбук и телевизор. */
public final class Blocks2 {
    private Blocks2() {}

    public static Block LAPTOP;
    public static Block TV;
    public static BlockEntityType<TvBlockEntity> TV_ENTITY;

    public static void register() {
        LAPTOP = Registry.register(BuiltInRegistries.BLOCK, ShahtaMod.id("laptop"),
                new LaptopBlock(BlockBehaviour.Properties.of().strength(1.0f).noOcclusion()));
        TV = Registry.register(BuiltInRegistries.BLOCK, ShahtaMod.id("tv"),
                new TvBlock(BlockBehaviour.Properties.of().strength(1.0f).noOcclusion()));
        TV_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ShahtaMod.id("tv"),
                BlockEntityType.Builder.of(TvBlockEntity::new, TV).build(null));
    }
}
