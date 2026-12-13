package com.shahta;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

public final class Shop {
    private Shop() {}

    public static final ResourceKey<Enchantment> DRILL =
            ResourceKey.create(Registries.ENCHANTMENT, ShahtaMod.id("drill"));

    public static ResourceKey<Enchantment> enchantKey(String key) {
        return switch (key) {
            case "drill" -> DRILL;
            case "efficiency" -> Enchantments.EFFICIENCY;
            case "fortune" -> Enchantments.FORTUNE;
            case "unbreaking" -> Enchantments.UNBREAKING;
            case "mending" -> Enchantments.MENDING;
            default -> null;
        };
    }

    public static void handle(ServerPlayer player, String action) {
        boolean laptop = has(player, ShahtaMod.LAPTOP);
        if (!laptop && !has(player, ShahtaMod.TABLET)) return;

        ShahtaData data = ShahtaData.get(player.server);
        ShahtaData.Profile profile = data.profile(player.getUUID());
        String[] parts = action.split(":", 2);
        String arg = parts.length > 1 ? parts[1] : "";

        switch (parts[0]) {
            case "sell" -> sell(player, profile, arg);
            case "pickaxe" -> upgradePickaxe(player, profile);
            case "ench" -> { if (laptop) enchant(player, profile, arg); }
            case "perk" -> { if (laptop) buyPerk(player, profile, arg); }
            case "luck" -> {
                if (data.luck < Catalog.LUCK.max() && pay(player, profile, Catalog.LUCK.price(data.luck + 1))) {
                    data.luck++;
                    say(player, "Богатство шахты: " + data.luck + ". Обнови шахту!");
                }
            }
            case "refill" -> Mine.refillByPlayer(player);
            case "casino" -> Casino.play(player, profile, arg);
            case "mine" -> Mine.teleportToMine(player);
            case "town" -> Town.teleport(player);
            default -> { }
        }
        data.setDirty();
        sync(player, 0);
    }

    private static void sell(ServerPlayer player, ShahtaData.Profile profile, String what) {
        Inventory inv = player.getInventory();
        long total = 0;
        for (Catalog.Sale sale : Catalog.SALES) {
            String itemId = BuiltInRegistries.ITEM.getKey(sale.item()).toString();
            if (!what.equals("all") && !what.equals(itemId)) continue;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack stack = inv.getItem(i);
                if (stack.is(sale.item())) {
                    total += (long) sale.price() * stack.getCount();
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
        }
        if (total == 0) {
            say(player, "Нечего продавать");
            return;
        }
        total += total * profile.bonus() / 100;
        profile.money += total;
        profile.earned += total;
        say(player, "Продано на " + total + " $");
    }

    private static void upgradePickaxe(ServerPlayer player, ShahtaData.Profile profile) {
        int slot = findPickaxe(player);
        if (slot < 0) {
            say(player, "Нет кирки! Напиши /shahta kit");
            return;
        }
        ItemStack old = player.getInventory().getItem(slot);
        int tier = tierOf(old.getItem());
        if (tier < 0 || tier + 1 >= Catalog.PICKAXES.length) {
            say(player, "Эту кирку улучшить нельзя");
            return;
        }
        if (!pay(player, profile, Catalog.PICKAXE_PRICES[tier + 1])) return;
        ItemStack better = new ItemStack(Catalog.PICKAXES[tier + 1]);
        better.set(DataComponents.ENCHANTMENTS, old.getEnchantments());
        player.getInventory().setItem(slot, better);
        say(player, "Кирка улучшена!");
    }

    private static void enchant(ServerPlayer player, ShahtaData.Profile profile, String key) {
        for (Catalog.Upgrade up : Catalog.ENCHANTS) {
            if (!up.key().equals(key)) continue;
            int slot = findPickaxe(player);
            if (slot < 0) {
                say(player, "Нет кирки!");
                return;
            }
            ItemStack stack = player.getInventory().getItem(slot);
            Holder<Enchantment> holder = player.registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantKey(key));
            int next = EnchantmentHelper.getItemEnchantmentLevel(holder, stack) + 1;
            if (next > up.max()) {
                say(player, "Уже максимум");
                return;
            }
            if (!pay(player, profile, up.price(next))) return;
            stack.enchant(holder, next);
            say(player, up.name() + " " + next);
        }
    }

    private static void buyPerk(ServerPlayer player, ShahtaData.Profile profile, String key) {
        for (Catalog.Upgrade up : Catalog.PERKS) {
            if (!up.key().equals(key)) continue;
            int next = profile.perks.getInt(key) + 1;
            if (next > up.max()) {
                say(player, "Уже максимум");
                return;
            }
            if (!pay(player, profile, up.price(next))) return;
            profile.perks.putInt(key, next);
            applyPerks(player);
            say(player, up.name() + " " + next);
        }
    }

    public static void applyPerks(ServerPlayer player) {
        CompoundTag perks = ShahtaData.get(player.server).profile(player.getUUID()).perks;
        effect(player, MobEffects.MOVEMENT_SPEED, perks.getInt("speed"));
        effect(player, MobEffects.DIG_SPEED, perks.getInt("haste"));
        effect(player, MobEffects.JUMP, perks.getInt("jump"));
        effect(player, MobEffects.NIGHT_VISION, perks.getInt("night"));
        effect(player, MobEffects.HEALTH_BOOST, perks.getInt("health"));
        effect(player, MobEffects.FIRE_RESISTANCE, perks.getInt("fire"));
        effect(player, MobEffects.DAMAGE_RESISTANCE, perks.getInt("resist"));
    }

    private static void effect(ServerPlayer player, Holder<MobEffect> effect, int level) {
        if (level > 0) {
            player.addEffect(new MobEffectInstance(effect, 400, level - 1, true, false, true));
        }
    }

    private static boolean pay(ServerPlayer player, ShahtaData.Profile profile, int price) {
        if (profile.money < price) {
            say(player, "Не хватает денег: нужно " + price + " $");
            return false;
        }
        profile.money -= price;
        return true;
    }

    public static int tierOf(Item item) {
        for (int i = 0; i < Catalog.PICKAXES.length; i++) {
            if (Catalog.PICKAXES[i] == item) return i;
        }
        return -1;
    }

    /** Кирка в руке, иначе первая в инвентаре. */
    public static int findPickaxe(net.minecraft.world.entity.player.Player player) {
        Inventory inv = player.getInventory();
        if (inv.getItem(inv.selected).is(ItemTags.PICKAXES)) return inv.selected;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ItemTags.PICKAXES)) return i;
        }
        return -1;
    }

    private static boolean has(ServerPlayer player, Item item) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item)) return true;
        }
        return false;
    }

    public static void giveKit(ServerPlayer player) {
        if (findPickaxe(player) < 0) give(player, new ItemStack(Items.WOODEN_PICKAXE));
        if (!has(player, ShahtaMod.TABLET)) give(player, new ItemStack(ShahtaMod.TABLET));
        if (!has(player, ShahtaMod.LAPTOP)) give(player, new ItemStack(ShahtaMod.LAPTOP));
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    public static void say(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal("[Шахта] " + text));
    }

    /** open: 0 — только обновить, 1 — планшет, 2 — ноутбук */
    public static void sync(ServerPlayer player, int open) {
        sync(player, open, 0);
    }

    /** site: какой сайт открыть в браузере (0 — главная). */
    public static void sync(ServerPlayer player, int open, int site) {
        ShahtaData data = ShahtaData.get(player.server);
        ShahtaData.Profile p = data.profile(player.getUUID());
        CompoundTag tag = new CompoundTag();
        tag.putInt("open", open);
        tag.putInt("site", site);
        tag.putLong("money", p.money);
        tag.putInt("level", p.level());
        tag.putInt("reputation", p.reputation());
        tag.putInt("bonus", p.bonus());
        tag.putInt("luck", data.luck);
        tag.put("perks", p.perks.copy());
        tag.putInt("spin", p.spin);
        tag.putIntArray("reels", p.reels);
        tag.putString("casinoText", p.casinoText);
        ServerPlayNetworking.send(player, new Payloads.Sync(tag));
    }
}
