package com.shahta;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Карту нельзя случайно поломать (кроме забоя), и монстры на ней не живут. */
public final class Protection {
    private Protection() {}

    private static final List<Entity> OLD_NPCS = new ArrayList<>();

    public static boolean canBreak(ServerPlayer player, BlockPos pos, BlockState state) {
        if (player.isCreative() || player.level().dimension() != Level.OVERWORLD) return true;
        // свои вещи можно забрать
        if (state.is(Blocks2.LAPTOP) || state.is(Blocks2.TV) || state.is(BlockTags.BEDS)) return true;

        ShahtaData data = ShahtaData.get(player.server);
        boolean allowed = true;
        if (data.townBuilt) {
            BlockPos spawn = player.server.overworld().getSharedSpawnPos();
            if (Math.abs(pos.getX() - spawn.getX()) <= Town.R && Math.abs(pos.getZ() - spawn.getZ()) <= Town.R
                    && pos.getY() >= data.townY - 4 && pos.getY() <= data.townY + 30) {
                allowed = false;
            }
        }
        if (data.mineBuilt) {
            int x = pos.getX() - data.mineX;
            int y = pos.getY() - data.mineY;
            int z = pos.getZ() - data.mineZ;
            if (Mine.inZone(data.size, x, y, z)) return true;
            boolean hall = Math.abs(x) <= 8 && y >= 0 && y <= 8 && z >= -8 && z <= 7;
            boolean shell = Math.abs(x) <= Mine.halfWidth(data.size) + 1 && y >= 0 && y <= Mine.HEIGHT + 1
                    && z >= 7 && z <= 8 + Mine.length(data.size);
            if (hall || shell) allowed = false;
        }
        if (!allowed) player.displayClientMessage(Component.literal("§cЗдесь ломать нельзя, копай в забое"), true);
        return allowed;
    }

    /** NPC из старой версии карты убираются при загрузке. */
    public static void onEntityLoad(Entity entity) {
        if (entity.getTags().contains(Town.NPC_TAG) && !entity.getTags().contains(Town.VERSION_TAG)) {
            OLD_NPCS.add(entity);
        }
    }

    public static void tick(MinecraftServer server) {
        if (!OLD_NPCS.isEmpty()) {
            OLD_NPCS.forEach(Entity::discard);
            OLD_NPCS.clear();
        }
        if (server.getTickCount() % 20 != 0) return;
        ShahtaData data = ShahtaData.get(server);
        ServerLevel level = server.overworld();
        if (data.townBuilt) {
            BlockPos s = level.getSharedSpawnPos();
            removeMonsters(level, new AABB(s.getX() - Town.R, data.townY - 4, s.getZ() - Town.R,
                    s.getX() + Town.R + 1, data.townY + 30, s.getZ() + Town.R + 1));
        }
        if (data.mineBuilt) {
            int w = Mine.halfWidth(data.size) + 1;
            removeMonsters(level, new AABB(data.mineX - w, data.mineY, data.mineZ - 8,
                    data.mineX + w + 1, data.mineY + Mine.HEIGHT + 2, data.mineZ + 9 + Mine.length(data.size)));
        }
    }

    private static void removeMonsters(ServerLevel level, AABB area) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area, m -> m instanceof Enemy)) {
            mob.discard();
        }
    }
}
