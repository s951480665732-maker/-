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
 * Холл: x -8..8, z -7..7. Забой растёт вместе с уровнем "Размер шахты".
 */
public final class Mine {
    private Mine() {}

    public static final int HEIGHT = 9;
    private static final int VERSION = 2;
    private static final int HEIGHT_Y = 20;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public static int halfWidth(int size) { return 9 + size * 2; }
    public static int length(int size) { return 24 + size * 8; }

    /** Внутри ли забоя (координаты относительно центра холла). */
    public static boolean inZone(int size, int x, int y, int z) {
        return Math.abs(x) <= halfWidth(size) && y >= 1 && y <= HEIGHT && z >= 8 && z <= 7 + length(size);
    }

    static BlockPos origin(ServerPlayer player) {
        ShahtaData data = ShahtaData.get(player.server);
        ServerLevel level = player.server.overworld();
        if (data.mineVersion < VERSION) {
            if (!data.mineBuilt) {
                BlockPos spawn = level.getSharedSpawnPos();
                data.mineX = spawn.getX();
                data.mineY = HEIGHT_Y;
                data.mineZ = spawn.getZ();
            }
            BlockPos o = new BlockPos(data.mineX, data.mineY, data.mineZ);
            buildHall(level, o);
            buildShell(level, o, data.size);
            refill(level, o, data);
            data.mineBuilt = true;
            data.mineVersion = VERSION;
            data.setDirty();
        }
        return new BlockPos(data.mineX, data.mineY, data.mineZ);
    }

    public static void teleportToMine(ServerPlayer player) {
        BlockPos o = origin(player);
        player.teleportTo(player.server.overworld(),
                o.getX() + 0.5, o.getY() + 1, o.getZ() - 3.5, 0f, 0f);
    }

    /** Выводим всех из забоя, чтобы не замуровать. */
    private static void evacuate(ServerLevel level, BlockPos o, int size) {
        for (ServerPlayer other : java.util.List.copyOf(level.players())) {
            BlockPos p = other.blockPosition().subtract(o);
            if (inZone(size, p.getX(), p.getY(), p.getZ())) teleportToMine(other);
        }
    }

    public static void refillByPlayer(ServerPlayer player) {
        BlockPos o = origin(player);
        ShahtaData data = ShahtaData.get(player.server);
        ServerLevel level = player.server.overworld();
        long now = level.getGameTime();
        long wait = 600 - data.cooldown * 160L;
        if (now - data.lastRefill < wait && now >= data.lastRefill) {
            Shop.say(player, "Шахту можно обновить через " + ((wait - (now - data.lastRefill)) / 20 + 1) + " сек.");
            return;
        }
        evacuate(level, o, data.size);
        data.lastRefill = now;
        refill(level, o, data);
        Shop.say(player, "Шахта обновлена!");
    }

    /** После покупки нового размера. */
    public static void expand(ServerPlayer player) {
        BlockPos o = origin(player);
        ShahtaData data = ShahtaData.get(player.server);
        ServerLevel level = player.server.overworld();
        evacuate(level, o, data.size);
        buildShell(level, o, data.size);
        refill(level, o, data);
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
                        boolean carpet = Math.abs(x) <= 1;
                        set(level, o, x, y, z, carpet ? Blocks.POLISHED_DEEPSLATE
                                : (Math.abs(x) >= 6 || z <= -6 || z >= 5)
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
        // светящиеся кристаллы на стенах
        for (int z = -5; z <= 3; z += 4) {
            set(level, o, -8, 3, z, Blocks.OCHRE_FROGLIGHT);
            set(level, o, 8, 3, z, Blocks.OCHRE_FROGLIGHT);
        }
        // вход в забой с аркой
        for (int x = -4; x <= 4; x++) {
            for (int y = 1; y <= 6; y++) {
                boolean frame = Math.abs(x) == 4 || y == 6;
                set(level, o, x, y, 7, frame ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.AIR);
            }
        }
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
        set(level, o, 6, 1, 4, Blocks.AMETHYST_BLOCK);
    }

    /** Оболочка забоя со скрытыми светильниками. */
    private static void buildShell(ServerLevel level, BlockPos o, int size) {
        int w = halfWidth(size) + 1;
        int end = 8 + length(size);
        for (int x = -w; x <= w; x++) {
            for (int y = 0; y <= HEIGHT + 1; y++) {
                for (int z = 7; z <= end; z++) {
                    boolean face = Math.abs(x) == w || y == 0 || y == HEIGHT + 1 || z == end || z == 7;
                    if (!face || (z == 7 && Math.abs(x) <= 8 && y <= 8)) continue;   // там стена холла
                    boolean light = Math.floorMod(x + z, 4) == 0 && Math.floorMod(y + z, 4) == 0;
                    set(level, o, x, y, z, light ? Blocks.SHROOMLIGHT : Blocks.DEEPSLATE_TILES);
                }
            }
        }
    }

    private static void refill(ServerLevel level, BlockPos o, ShahtaData data) {
        RandomSource random = level.getRandom();
        int size = data.size;
        int luck = data.luck;
        int w = halfWidth(size);
        for (int z = 8; z <= 7 + length(size); z++) {
            int oreChance = Math.min(90, 22 + luck * 5 + (z - 8) / 6);      // чем дальше, тем богаче
            for (int x = -w; x <= w; x++) {
                for (int y = 1; y <= HEIGHT; y++) {
                    Block block = random.nextInt(100) < oreChance ? randomOre(random, luck) : Blocks.STONE;
                    if (random.nextInt(1000) < data.rare * 5) block = rareBlock(random);
                    set(level, o, x, y, z, block);
                }
            }
        }
    }

    private static Block rareBlock(RandomSource random) {
        int r = random.nextInt(10);
        if (r < 4) return Blocks.IRON_BLOCK;
        if (r < 7) return Blocks.GOLD_BLOCK;
        if (r < 9) return Blocks.EMERALD_BLOCK;
        return Blocks.DIAMOND_BLOCK;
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
