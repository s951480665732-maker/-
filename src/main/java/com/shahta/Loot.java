package com.shahta;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Чары "Автоплавка", "Магнит" и "Жадность". */
public final class Loot {
    private Loot() {}

    private record Broken(ServerPlayer player, BlockPos pos, boolean smelt, boolean magnet) {}

    private static final List<Broken> PENDING = new ArrayList<>();
    private static final Set<ServerPlayer> PAID = new HashSet<>();

    public static void onBreak(ServerPlayer player, BlockPos pos, BlockState state) {
        ItemStack tool = player.getMainHandItem();
        boolean smelt = Shop.enchantLevel(player, tool, "smelter") > 0;
        boolean magnet = Shop.enchantLevel(player, tool, "magnet") > 0;
        if (smelt || magnet) PENDING.add(new Broken(player, pos.immutable(), smelt, magnet));

        int greed = Shop.enchantLevel(player, tool, "greed");
        if (greed > 0 && isOre(state)) {
            ShahtaData data = ShahtaData.get(player.server);
            ShahtaData.Profile profile = data.profile(player.getUUID());
            profile.money += greed * 2L;
            profile.earned += greed * 2L;
            data.setDirty();
            PAID.add(player);
        }
    }

    private static boolean isOre(BlockState state) {
        return state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES) || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.COPPER_ORES) || state.is(BlockTags.REDSTONE_ORES)
                || state.is(BlockTags.LAPIS_ORES) || state.is(BlockTags.DIAMOND_ORES)
                || state.is(BlockTags.EMERALD_ORES) || state.is(Blocks.ANCIENT_DEBRIS);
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
        for (ServerPlayer player : PAID) Shop.sync(player, 0);
        PAID.clear();
    }

    private static Item smelted(Item item) {
        if (item == Items.RAW_IRON) return Items.IRON_INGOT;
        if (item == Items.RAW_GOLD) return Items.GOLD_INGOT;
        if (item == Items.RAW_COPPER) return Items.COPPER_INGOT;
        if (item == Items.ANCIENT_DEBRIS) return Items.NETHERITE_SCRAP;
        return null;
    }
}
