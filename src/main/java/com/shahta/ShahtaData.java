package com.shahta;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Сохраняется вместе с миром. */
public class ShahtaData extends SavedData {
    public static class Profile {
        public boolean started;
        public long money;
        public long earned;
        public CompoundTag perks = new CompoundTag();
        public CompoundTag enchants = new CompoundTag();
        public boolean autoSell;
        public boolean gotTv;
        public boolean gotBed;
        public int tier;
        public int title;
        public CompoundTag business = new CompoundTag();
        // последняя игра в казино (не сохраняется)
        public int spin;
        public int[] reels = new int[0];
        public String casinoText = "";

        public int level() { return 1 + (int) (earned / 2000); }
        public int reputation() { return (int) (earned / 500); }
        /** Бонус к продаже в процентах. */
        public int bonus() { return Math.min(25, reputation() / 4); }
    }

    public boolean mineBuilt;
    public int mineX, mineY, mineZ;
    public int luck;
    public boolean townBuilt;
    public int townY;
    public int size, trader, cooldown, rare;
    public boolean stallsBuilt;
    public int mineVersion, townVersion;
    public long lastRefill;
    private final Map<UUID, Profile> profiles = new HashMap<>();

    private static final Factory<ShahtaData> FACTORY =
            new Factory<>(ShahtaData::new, ShahtaData::load, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    public static ShahtaData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, ShahtaMod.MOD_ID);
    }

    public Profile profile(UUID uuid) {
        return profiles.computeIfAbsent(uuid, k -> new Profile());
    }

    private static ShahtaData load(CompoundTag tag, HolderLookup.Provider registries) {
        ShahtaData data = new ShahtaData();
        data.mineBuilt = tag.getBoolean("mineBuilt");
        data.mineX = tag.getInt("mineX");
        data.mineY = tag.getInt("mineY");
        data.mineZ = tag.getInt("mineZ");
        data.luck = tag.getInt("luck");
        data.townBuilt = tag.getBoolean("townBuilt");
        data.townY = tag.getInt("townY");
        data.size = tag.getInt("size");
        data.trader = tag.getInt("trader");
        data.cooldown = tag.getInt("cooldown");
        data.rare = tag.getInt("rare");
        data.stallsBuilt = tag.getBoolean("stallsBuilt");
        data.mineVersion = tag.getInt("mineVersion");
        data.townVersion = tag.getInt("townVersion");
        CompoundTag players = tag.getCompound("players");
        for (String key : players.getAllKeys()) {
            CompoundTag t = players.getCompound(key);
            Profile p = new Profile();
            p.started = t.getBoolean("started");
            p.money = t.getLong("money");
            p.earned = t.getLong("earned");
            p.perks = t.getCompound("perks");
            p.enchants = t.getCompound("enchants");
            p.autoSell = t.getBoolean("autoSell");
            p.gotTv = t.getBoolean("gotTv");
            p.gotBed = t.getBoolean("gotBed");
            p.tier = t.getInt("tier");
            p.title = t.getInt("title");
            p.business = t.getCompound("business");
            data.profiles.put(UUID.fromString(key), p);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("mineBuilt", mineBuilt);
        tag.putInt("mineX", mineX);
        tag.putInt("mineY", mineY);
        tag.putInt("mineZ", mineZ);
        tag.putInt("luck", luck);
        tag.putBoolean("townBuilt", townBuilt);
        tag.putInt("townY", townY);
        tag.putInt("size", size);
        tag.putInt("trader", trader);
        tag.putInt("cooldown", cooldown);
        tag.putInt("rare", rare);
        tag.putBoolean("stallsBuilt", stallsBuilt);
        tag.putInt("mineVersion", mineVersion);
        tag.putInt("townVersion", townVersion);
        CompoundTag players = new CompoundTag();
        profiles.forEach((uuid, p) -> {
            CompoundTag t = new CompoundTag();
            t.putBoolean("started", p.started);
            t.putLong("money", p.money);
            t.putLong("earned", p.earned);
            t.put("perks", p.perks.copy());
            t.put("enchants", p.enchants.copy());
            t.putBoolean("autoSell", p.autoSell);
            t.putBoolean("gotTv", p.gotTv);
            t.putBoolean("gotBed", p.gotBed);
            t.putInt("tier", p.tier);
            t.putInt("title", p.title);
            t.put("business", p.business.copy());
            players.put(uuid.toString(), t);
        });
        tag.put("players", players);
        return tag;
    }
}
