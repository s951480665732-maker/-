package com.shahta;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Чары "Автоплавка" и "Магнит": обрабатываем выпавшие предметы в конце тика. */
public final class Loot {
    private Loot() {}

    private record Broken(ServerPlayer player, BlockPos pos, boolean smelt, boolean magnet) {}

    private static final List<Broken> PENDING = new ArrayList<>();

    public static void onBreak(ServerPlayer player, BlockPos pos) {
        ItemStack tool = player.getMainHandItem();
        boolean smelt = Shop.enchantLevel(player, tool, "smelter") > 0;
        boolean magnet = Shop.enchantLevel(player, tool, "magnet") > 0;
        if (smelt || magnet) PENDING.add(new Broken(player, pos.immutable(), smelt, magnet));
    }

    public static void tick() {
        for (Broken broken : PENDING) {
            List<ItemEntity> drops = broken.player().serverLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(broken.pos()).inflate(0.75), e -> e.isAlive() && e.getAge() <= 2);
            for (ItemEntity drop : drops) {
                ItemStack stack = drop.getItem().copy();
                if (broken.smelt()) {
                    Item result = smelted(stack.getItem());
                    if (result != null) stack = new ItemStack(result, stack.getCount());
                }
                if (broken.magnet()) broken.player().getInventory().add(stack);
                if (stack.isEmpty()) drop.discard();
                else drop.setItem(stack);
            }
        }
        PENDING.clear();
    }

    private static Item smelted(Item item) {
        if (item == Items.RAW_IRON) return Items.IRON_INGOT;
        if (item == Items.RAW_GOLD) return Items.GOLD_INGOT;
        if (item == Items.RAW_COPPER) return Items.COPPER_INGOT;
        if (item == Items.ANCIENT_DEBRIS) return Items.NETHERITE_SCRAP;
        return null;
    }
}
