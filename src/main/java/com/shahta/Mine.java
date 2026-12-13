package com.shahta;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Красивая шахта под точкой спавна.
 * Холл: x -8..8, z -7..7. Забой (где копать): x -7..7, y 1..7, z 8..27.
 */
public final class Mine {
    private Mine() {}

    private static final int HEIGHT_Y = 20;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    static BlockPos origin(ServerPlayer player) {
        ShahtaData data = ShahtaData.get(player.server);
        ServerLevel level = player.server.overworld();
        if (!data.mineBuilt) {
            BlockPos spawn = level.getSharedSpawnPos();
            data.mineX = spawn.getX();
            data.mineY = HEIGHT_Y;
            data.mineZ = spawn.getZ();
            BlockPos o = new BlockPos(data.mineX, data.mineY, data.mineZ);
            buildHall(level, o);
            buildShell(level, o);
            refill(level, o, data.luck);
            data.mineBuilt = true;
            data.setDirty();
        }
        return new BlockPos(data.mineX, data.mineY, data.mineZ);
    }

    public static void teleportToMine(ServerPlayer player) {
        BlockPos o = origin(player);
        player.teleportTo(player.server.overworld(),
                o.getX() + 0.5, o.getY() + 1, o.getZ() - 3.5, 0f, 0f);
    }

    public static void refillByPlayer(ServerPlayer player) {
        BlockPos o = origin(player);
        ShahtaData data = ShahtaData.get(player.server);
        ServerLevel level = player.server.overworld();
        long now = level.getGameTime();
        if (now - data.lastRefill < 600 && now >= data.lastRefill) {
            Shop.say(player, "Шахту можно обновить через " + (600 - (now - data.lastRefill)) / 20 + " сек.");
            return;
        }
        // сначала выводим всех из забоя, чтобы не замуровать
        for (ServerPlayer other : level.players()) {
            BlockPos p = other.blockPosition();
            if (Math.abs(p.getX() - o.getX()) <= 8 && p.getY() >= o.getY() && p.getY() <= o.getY() + 8
                    && p.getZ() - o.getZ() >= 7 && p.getZ() - o.getZ() <= 28) {
                teleportToMine(other);
            }
        }
        data.lastRefill = now;
        refill(level, o, data.luck);
        Shop.say(player, "Шахта обновлена!");
    }

    private static void set(ServerLevel level, BlockPos o, int x, int y, int z, BlockState state) {
        level.setBlock(o.offset(x, y, z), state, FLAGS);
    }

    private static void set(ServerLevel level, BlockPos o, int x, int y, int z, Block block) {
        set(level, o, x, y, z, block.defaultBlockState());
    }

    private static Block wall(RandomSource random, int y) {
        if (y <= 2) return random.nextInt(4) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS;
        int r = random.nextInt(10);
        if (r == 0) return Blocks.MOSSY_STONE_BRICKS;
        if (r == 1) return Blocks.CRACKED_STONE_BRICKS;
        return Blocks.STONE_BRICKS;
    }

    private static void buildHall(ServerLevel level, BlockPos o) {
        RandomSource random = level.getRandom();
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 7; z++) {
                for (int y = 0; y <= 8; y++) {
                    boolean side = Math.abs(x) == 8 || z == -8 || z == 7;
                    if (y == 0) {
                        set(level, o, x, y, z, (Math.abs(x) >= 6 || z <= -6 || z >= 5)
                                ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_ANDESITE);
                    } else if (y == 8) {
                        set(level, o, x, y, z, Blocks.SPRUCE_PLANKS);
                    } else if (side) {
                        set(level, o, x, y, z, wall(random, y));
                    } else {
                        set(level, o, x, y, z, Blocks.AIR);
                    }
                }
            }
        }
        // деревянные опоры и балки
        for (int z = -7; z <= 6; z += 4) {
            for (int y = 1; y <= 7; y++) {
                set(level, o, -7, y, z, Blocks.STRIPPED_SPRUCE_LOG);
                set(level, o, 7, y, z, Blocks.STRIPPED_SPRUCE_LOG);
            }
            for (int x = -6; x <= 6; x++) set(level, o, x, 7, z, Blocks.DARK_OAK_PLANKS);
            for (int x : new int[]{-4, 4}) {
                set(level, o, x, 6, z, Blocks.CHAIN);
                set(level, o, x, 5, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }
        // вход в забой с аркой
        for (int x = -3; x <= 3; x++) {
            for (int y = 1; y <= 5; y++) {
                boolean frame = Math.abs(x) == 3 || y == 5;
                set(level, o, x, y, 7, frame ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.AIR);
            }
        }
        // рельсы и вагонетки-украшения
        for (int z = -5; z <= 7; z++) set(level, o, 2, 1, z, Blocks.RAIL);
        // мастерская
        set(level, o, -6, 1, -4, Blocks.CRAFTING_TABLE);
        set(level, o, -6, 1, -3, Blocks.FURNACE);
        set(level, o, -6, 1, -2, Blocks.BLAST_FURNACE);
        set(level, o, -6, 1, 0, Blocks.ANVIL);
        set(level, o, -6, 1, 1, Blocks.SMITHING_TABLE);
        set(level, o, -6, 1, 2, Blocks.ENCHANTING_TABLE);
        // склад
        for (int z = -4; z <= 0; z++) set(level, o, 6, 1, z, Blocks.BARREL);
        set(level, o, 6, 2, -3, Blocks.BARREL);
        set(level, o, 6, 1, 2, Blocks.RAW_IRON_BLOCK);
        set(level, o, 6, 1, 3, Blocks.RAW_GOLD_BLOCK);
        set(level, o, 6, 2, 2, Blocks.RAW_COPPER_BLOCK);
    }

    /** Каменная оболочка забоя со скрытыми светильниками. */
    private static void buildShell(ServerLevel level, BlockPos o) {
        for (int x = -8; x <= 8; x++) {
            for (int y = 0; y <= 8; y++) {
                for (int z = 8; z <= 28; z++) {
                    if (Math.abs(x) != 8 && y != 0 && y != 8 && z != 28) continue;
                    boolean light = Math.floorMod(x + z, 4) == 0 && Math.floorMod(y + z, 4) == 0;
                    set(level, o, x, y, z, light ? Blocks.SHROOMLIGHT : Blocks.DEEPSLATE_TILES);
                }
            }
        }
    }

    private static void refill(ServerLevel level, BlockPos o, int luck) {
        RandomSource random = level.getRandom();
        int oreChance = 22 + luck * 5;   // процент руды
        for (int x = -7; x <= 7; x++) {
            for (int y = 1; y <= 7; y++) {
                for (int z = 8; z <= 27; z++) {
                    Block block = random.nextInt(100) < oreChance ? randomOre(random, luck) : Blocks.STONE;
                    set(level, o, x, y, z, block);
                }
            }
        }
    }

    private static Block randomOre(RandomSource random, int luck) {
        int r = random.nextInt(100) + luck * 2;
        if (r < 30) return Blocks.COAL_ORE;
        if (r < 48) return Blocks.COPPER_ORE;
        if (r < 68) return Blocks.IRON_ORE;
        if (r < 78) return Blocks.GOLD_ORE;
        if (r < 85) return Blocks.REDSTONE_ORE;
        if (r < 91) return Blocks.LAPIS_ORE;
        if (r < 95) return Blocks.EMERALD_ORE;
        if (r < 107) return Blocks.DIAMOND_ORE;
        return Blocks.ANCIENT_DEBRIS;
    }
}
