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
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Городок на поверхности вокруг спавна, x и z от -20 до 20. */
public final class Town {
    private Town() {}

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final String NPC_TAG = "shahta_npc";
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
        if (!data.townBuilt) {
            level.getChunk(spawn);
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ()) - 1;
            data.townY = Math.max(ground, 40);        // выше шахты
            BlockPos c = new BlockPos(spawn.getX(), data.townY, spawn.getZ());
            build(level, c);
            npc(level, Mine.origin(player).offset(-2, 1, -1), 180f, "Проводник в городок",
                    VillagerProfession.MASON, TO_TOWN);
            data.townBuilt = true;
            data.setDirty();
        }
        return new BlockPos(spawn.getX(), data.townY, spawn.getZ());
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
        BlockState hedge = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        // ровная площадка, дороги, площадь
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                for (int y = -4; y < 0; y++) set(level, c, x, y, z, Blocks.DIRT);
                for (int y = 1; y <= 16; y++) set(level, c, x, y, z, Blocks.AIR);
                boolean plaza = Math.abs(x) <= 5 && Math.abs(z) <= 5;
                boolean road = Math.abs(x) <= 1 || Math.abs(z) <= 1;
                set(level, c, x, 0, z, plaza ? Blocks.STONE_BRICKS : road ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK);
                boolean edge = Math.abs(x) == 20 || Math.abs(z) == 20;
                if (edge) set(level, c, x, 1, z, hedge);
            }
        }
        fountain(level, c);
        for (int x : new int[]{-5, 5}) {
            for (int z : new int[]{-5, 5}) lamp(level, c, x, z);
        }
        for (int d : new int[]{-13, 13}) {
            lamp(level, c, d, -3);
            lamp(level, c, d, 3);
            lamp(level, c, -3, d);
            lamp(level, c, 3, d);
        }
        // цветы вдоль дорог
        for (int i = 7; i <= 17; i += 2) {
            for (int s : new int[]{-1, 1}) {
                set(level, c, s * 2, 1, i, Blocks.POPPY);
                set(level, c, s * 2, 1, -i, Blocks.DANDELION);
            }
        }

        house(level, c, -11, 11, Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.BRICKS,
                "Торговец", VillagerProfession.FARMER, 1, Blocks.BARREL);
        house(level, c, 11, 11, Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES,
                "Кузнец", VillagerProfession.TOOLSMITH, 2, Blocks.ANVIL);
        house(level, c, -11, -11, Blocks.RED_CONCRETE, Blocks.GOLD_BLOCK, Blocks.BLACK_CONCRETE,
                "Крупье из казино", VillagerProfession.LIBRARIAN, 4, Blocks.JUKEBOX);
        house(level, c, 11, -11, Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR, Blocks.AMETHYST_BLOCK,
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
