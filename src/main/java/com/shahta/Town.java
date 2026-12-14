package com.shahta;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Городок на поверхности вокруг спавна, x и z от -R до R. */
public final class Town {
    private Town() {}

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    public static final int R = 30;
    private static final int VERSION = 2;
    static final String NPC_TAG = "shahta_npc";
    static final String VERSION_TAG = "shahta_v2";
    private static final String SITE_TAG = "shahta_site_";
    /** Особые "сайты" NPC: не открывают браузер, а телепортируют. */
    private static final int TO_MINE = 100;
    private static final int TO_TOWN = 101;

    public static void teleport(ServerPlayer player) {
        BlockPos c = center(player);
        player.teleportTo(player.server.overworld(),
                c.getX() + 0.5, c.getY() + 1, c.getZ() - 4.5, 0f, 0f);
    }

    /** Строит городок, если его ещё нет. */
    public static BlockPos center(ServerPlayer player) {
        ShahtaData data = ShahtaData.get(player.server);
        ServerLevel level = player.server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        if (data.townVersion < VERSION) {
            if (!data.townBuilt) {
                level.getChunk(spawn);
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ()) - 1;
                data.townY = Math.max(ground, 40);        // выше шахты
            }
            BlockPos c = new BlockPos(spawn.getX(), data.townY, spawn.getZ());
            build(level, c);
            npc(level, Mine.origin(player).offset(-2, 1, -1), 180f, "Проводник в городок",
                    VillagerProfession.MASON, TO_TOWN);
            data.townBuilt = true;
            data.townVersion = VERSION;
            data.setDirty();
        }
        BlockPos center = new BlockPos(spawn.getX(), data.townY, spawn.getZ());
        if (!data.stallsBuilt) {
            stall(level, center, 9, 3, "Продавец", VillagerProfession.LEATHERWORKER, 8);
            stall(level, center, -9, 3, "Бизнесмен", VillagerProfession.CARTOGRAPHER, 9);
            data.stallsBuilt = true;
            data.setDirty();
        }
        return center;
    }

    /** Палатка с навесом у дороги. */
    private static void stall(ServerLevel level, BlockPos c, int x, int z, String name,
                              VillagerProfession profession, int site) {
        for (int dx : new int[]{-1, 1}) {
            for (int y = 1; y <= 2; y++) set(level, c, x + dx, y, z + 1, Blocks.OAK_FENCE);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, c, x + dx, 3, z + dz, dx == 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
            }
        }
        set(level, c, x + 1, 1, z, Blocks.BARREL);
        npc(level, c.offset(x, 1, z), 180f, name, profession, site);
    }

    /** true, если это наш NPC (тогда обычная торговля жителя не открывается). */
    public static boolean interact(ServerPlayer player, Entity entity) {
        if (!entity.getTags().contains(NPC_TAG)) return false;
        for (String tag : entity.getTags()) {
            if (!tag.startsWith(SITE_TAG)) continue;
            int site = Integer.parseInt(tag.substring(SITE_TAG.length()));
            if (site == TO_MINE) Mine.teleportToMine(player);
            else if (site == TO_TOWN) teleport(player);
            else Shop.sync(player, 2, site);
        }
        return true;
    }

    private static void npc(ServerLevel level, BlockPos pos, float yaw, String name,
                            VillagerProfession profession, int site) {
        level.getChunk(pos);
        Villager v = EntityType.VILLAGER.create(level);
        if (v == null) return;
        v.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0f);
        v.setYHeadRot(yaw);
        v.setYBodyRot(yaw);
        v.setVillagerData(v.getVillagerData().setProfession(profession));
        v.setNoAi(true);
        v.setInvulnerable(true);
        v.setSilent(true);
        v.setPersistenceRequired();
        v.setCustomName(Component.literal(name));
        v.setCustomNameVisible(true);
        v.addTag(NPC_TAG);
        v.addTag(VERSION_TAG);
        v.addTag(SITE_TAG + site);
        level.addFreshEntity(v);
    }

    private static void set(ServerLevel level, BlockPos c, int x, int y, int z, BlockState state) {
        level.setBlock(c.offset(x, y, z), state, FLAGS);
    }

    private static void set(ServerLevel level, BlockPos c, int x, int y, int z, Block block) {
        set(level, c, x, y, z, block.defaultBlockState());
    }

    private static void build(ServerLevel level, BlockPos c) {
        // ровная площадка, дороги, площадь, крепостная стена с воротами
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                for (int y = -4; y < 0; y++) set(level, c, x, y, z, Blocks.DIRT);
                for (int y = 1; y <= 18; y++) set(level, c, x, y, z, Blocks.AIR);
                boolean plaza = Math.abs(x) <= 6 && Math.abs(z) <= 6;
                boolean road = Math.abs(x) <= 1 || Math.abs(z) <= 1;
                Block ground = plaza ? ((x + z & 1) == 0 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE)
                        : road ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK;
                set(level, c, x, 0, z, ground);
                boolean edge = Math.abs(x) == R || Math.abs(z) == R;
                if (!edge || road) continue;
                for (int y = 1; y <= 3; y++) set(level, c, x, y, z, Blocks.STONE_BRICKS);
                if (((x + z) & 1) == 0) set(level, c, x, 4, z, Blocks.STONE_BRICKS);
                if (Math.floorMod(x + z, 8) == 0) set(level, c, x, 4, z, Blocks.LANTERN);
            }
        }
        // угловые башни
        for (int x : new int[]{-R + 1, R - 1}) {
            for (int z : new int[]{-R + 1, R - 1}) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int y = 1; y <= 7; y++) set(level, c, x + dx, y, z + dz, Blocks.COBBLESTONE);
                        set(level, c, x + dx, 8, z + dz, Blocks.DARK_OAK_PLANKS);
                    }
                }
                set(level, c, x, 9, z, Blocks.SEA_LANTERN);
            }
        }
        // скамейки у фонтана
        for (int i = -1; i <= 1; i++) {
            set(level, c, i, 1, 4, Blocks.SPRUCE_SLAB);
            set(level, c, 4, 1, i, Blocks.SPRUCE_SLAB);
            set(level, c, -4, 1, i, Blocks.SPRUCE_SLAB);
        }
        farm(level, c, 22, 10);
        pond(level, c, 22, -10);
        for (int x : new int[]{-23, 23}) {
            for (int z : new int[]{-21, 21}) tree(level, c, x, z);
        }
        for (int x : new int[]{-12, 12}) tree(level, c, x, -23);
        tree(level, c, -12, 23);
        tree(level, c, 12, 23);
        tree(level, c, -23, -10);
        house(level, c, -22, 9, Blocks.BIRCH_PLANKS, Blocks.STRIPPED_BIRCH_LOG, Blocks.ORANGE_TERRACOTTA,
                "Повар: доставка еды", VillagerProfession.BUTCHER, 7, Blocks.SMOKER);
        fountain(level, c);
        for (int x : new int[]{-5, 5}) {
            for (int z : new int[]{-5, 5}) lamp(level, c, x, z);
        }
        for (int d : new int[]{-12, 12, -24, 24}) {
            lamp(level, c, d, -3);
            lamp(level, c, d, 3);
            lamp(level, c, -3, d);
            lamp(level, c, 3, d);
        }
        // цветы вдоль дорог
        for (int i = 8; i <= 20; i += 2) {
            for (int s : new int[]{-1, 1}) {
                set(level, c, s * 2, 1, i, Blocks.POPPY);
                set(level, c, s * 2, 1, -i, Blocks.DANDELION);
            }
        }

        house(level, c, -11, 12, Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.BRICKS,
                "Торговец", VillagerProfession.FARMER, 1, Blocks.BARREL);
        house(level, c, 11, 12, Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES,
                "Кузнец", VillagerProfession.TOOLSMITH, 2, Blocks.ANVIL);
        house(level, c, -11, -12, Blocks.RED_CONCRETE, Blocks.GOLD_BLOCK, Blocks.BLACK_CONCRETE,
                "Крупье из казино", VillagerProfession.LIBRARIAN, 4, Blocks.JUKEBOX);
        house(level, c, 11, -12, Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR, Blocks.AMETHYST_BLOCK,
                "Маг", VillagerProfession.CLERIC, 5, Blocks.ENCHANTING_TABLE);

        // тренировочный навес
        for (int x : new int[]{-3, 3}) {
            for (int z : new int[]{14, 18}) {
                for (int y = 1; y <= 3; y++) set(level, c, x, y, z, Blocks.STRIPPED_OAK_LOG);
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = 14; z <= 18; z++) set(level, c, x, 4, z, Blocks.DARK_OAK_PLANKS);
        }
        set(level, c, -2, 1, 17, Blocks.TARGET);
        set(level, c, 2, 1, 17, Blocks.HAY_BLOCK);
        npc(level, c.offset(0, 1, 16), 180f, "Тренер", VillagerProfession.ARMORER, 6);

        // вход в шахту
        for (int x = -3; x <= 3; x++) {
            for (int y = 1; y <= 5; y++) {
                if (Math.abs(x) == 3 || y == 5) set(level, c, x, y, -17, Blocks.DEEPSLATE_BRICKS);
                if (Math.abs(x) <= 3 && y <= 5) set(level, c, x, y, -18, Blocks.COBBLED_DEEPSLATE);
            }
        }
        for (int z = -17; z <= -13; z++) set(level, c, 2, 1, z, Blocks.RAIL);
        set(level, c, -2, 1, -17, Blocks.RAW_IRON_BLOCK);
        npc(level, c.offset(0, 1, -15), 0f, "Шахтёр: в шахту", VillagerProfession.MASON, TO_MINE);
    }

    private static void farm(ServerLevel level, BlockPos c, int cx, int cz) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (Math.abs(x) == 4 || Math.abs(z) == 4) {
                    set(level, c, cx + x, 0, cz + z, Blocks.STRIPPED_OAK_LOG);
                } else if (x == 0) {
                    set(level, c, cx + x, 0, cz + z, Blocks.WATER);
                } else {
                    set(level, c, cx + x, 0, cz + z, Blocks.FARMLAND);
                    Block crop = x < 0 ? Blocks.WHEAT : Blocks.CARROTS;
                    set(level, c, cx + x, 1, cz + z, crop.defaultBlockState().setValue(CropBlock.AGE, 7));
                }
            }
        }
    }

    private static void pond(ServerLevel level, BlockPos c, int cx, int cz) {
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                int d = x * x + z * z;
                if (d <= 16) set(level, c, cx + x, 0, cz + z, Blocks.WATER);
                else if (d <= 27) set(level, c, cx + x, 0, cz + z, Blocks.SAND);
            }
        }
        set(level, c, cx - 1, 1, cz + 1, Blocks.LILY_PAD);
        set(level, c, cx + 2, 1, cz - 1, Blocks.LILY_PAD);
    }

    private static void tree(ServerLevel level, BlockPos c, int x, int z) {
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int y = 4; y <= 6; y++) {
                    if (Math.abs(dx) + Math.abs(dz) + (y - 4) <= 3) set(level, c, x + dx, y, z + dz, leaves);
                }
            }
        }
        for (int y = 1; y <= 5; y++) set(level, c, x, y, z, Blocks.OAK_LOG);
    }

    private static void fountain(ServerLevel level, BlockPos c) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean rim = Math.abs(x) == 2 || Math.abs(z) == 2;
                set(level, c, x, 1, z, rim ? Blocks.STONE_BRICKS : Blocks.WATER);
            }
        }
        for (int y = 1; y <= 3; y++) set(level, c, 0, y, 0, Blocks.CHISELED_STONE_BRICKS);
        set(level, c, 0, 4, 0, Blocks.SEA_LANTERN);
    }

    private static void lamp(ServerLevel level, BlockPos c, int x, int z) {
        for (int y = 1; y <= 3; y++) set(level, c, x, y, z, Blocks.DARK_OAK_FENCE);
        set(level, c, x, 4, z, Blocks.LANTERN);
    }

    /** Домик 9x7 с дверным проёмом в сторону центральной дороги. */
    private static void house(ServerLevel level, BlockPos c, int cx, int cz, Block wall, Block corner, Block roof,
                              String name, VillagerProfession profession, int site, Block decor) {
        int front = cz > 0 ? -3 : 3;
        for (int x = -4; x <= 4; x++) {
            for (int z = -3; z <= 3; z++) {
                set(level, c, cx + x, 0, cz + z, Blocks.SPRUCE_PLANKS);
                boolean side = Math.abs(x) == 4 || Math.abs(z) == 3;
                if (!side) continue;
                for (int y = 1; y <= 4; y++) {
                    boolean isCorner = Math.abs(x) == 4 && Math.abs(z) == 3;
                    boolean window = y == 2 && !isCorner && (Math.abs(x) == 2 || (Math.abs(x) == 4 && z == 0));
                    boolean door = z == front && Math.abs(x) <= 1 && y <= 3;
                    Block block = door ? Blocks.AIR : isCorner ? corner : window ? Blocks.GLASS : wall;
                    set(level, c, cx + x, y, cz + z, block);
                }
            }
        }
        // ступенчатая крыша
        for (int step = 0; step <= 4; step++) {
            for (int x = -5 + step; x <= 5 - step; x++) {
                for (int z = -4 + step; z <= 4 - step; z++) set(level, c, cx + x, 5 + step, cz + z, roof);
            }
        }
        set(level, c, cx, 4, cz, Blocks.SEA_LANTERN);
        set(level, c, cx - 3, 1, cz - front / 3 * 2, decor);
        set(level, c, cx + 3, 1, cz - front / 3 * 2, decor);
        // прилавок и NPC за ним, лицом к двери
        int back = front > 0 ? -1 : 1;
        for (int x = -1; x <= 1; x++) set(level, c, cx + x, 1, cz, Blocks.DARK_OAK_SLAB);
        npc(level, c.offset(cx, 1, cz + back), front > 0 ? 0f : 180f, name, profession, site);
    }
}
