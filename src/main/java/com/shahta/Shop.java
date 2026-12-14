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
import net.minecraft.world.entity.TamableAnimal;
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

    public static final ResourceKey<Enchantment> SMELTER =
            ResourceKey.create(Registries.ENCHANTMENT, ShahtaMod.id("smelter"));
    public static final ResourceKey<Enchantment> GREED =
            ResourceKey.create(Registries.ENCHANTMENT, ShahtaMod.id("greed"));
    public static final ResourceKey<Enchantment> MAGNET =
            ResourceKey.create(Registries.ENCHANTMENT, ShahtaMod.id("magnet"));

    public static int enchantLevel(ServerPlayer player, ItemStack stack, String key) {
        Holder<Enchantment> holder = player.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantKey(key));
        return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
    }

    /** Бонус к продаже: репутация + улучшение "Торговец". */
    public static int bonus(ShahtaData data, ShahtaData.Profile profile) {
        return profile.bonus() + data.trader * 5;
    }

    public static ResourceKey<Enchantment> enchantKey(String key) {
        return switch (key) {
            case "drill" -> DRILL;
            case "efficiency" -> Enchantments.EFFICIENCY;
            case "fortune" -> Enchantments.FORTUNE;
            case "unbreaking" -> Enchantments.UNBREAKING;
            case "mending" -> Enchantments.MENDING;
            case "smelter" -> SMELTER;
            case "magnet" -> MAGNET;
            case "greed" -> GREED;
            default -> null;
        };
    }

    public static void handle(ServerPlayer player, String action) {
        boolean laptop = has(player, ShahtaMod.LAPTOP) || nearLaptop(player);
        if (!laptop && !has(player, ShahtaMod.TABLET)) return;

        ShahtaData data = ShahtaData.get(player.server);
        ShahtaData.Profile profile = data.profile(player.getUUID());
        String[] parts = action.split(":", 2);
        String arg = parts.length > 1 ? parts[1] : "";

        switch (parts[0]) {
            case "sell" -> sell(player, profile, arg, false);
            case "autosell" -> toggleAutoSell(player);
            case "pickaxe" -> upgradePickaxe(player, profile);
            case "ench" -> { if (laptop) enchant(player, profile, arg); }
            case "perk" -> { if (laptop) buyPerk(player, profile, arg); }
            case "mineup" -> buyMineUpgrade(player, data, profile, arg);
            case "food" -> buyFood(player, profile, arg);
            case "buy" -> buyGoods(player, profile, arg);
            case "biz" -> { if (laptop) buyBusiness(player, profile, arg); }
            case "title" -> { if (laptop) buyTitle(player, profile); }
            case "refill" -> Mine.refillByPlayer(player);
            case "casino" -> Casino.play(player, profile, arg);
            case "mine" -> Mine.teleportToMine(player);
            case "town" -> Town.teleport(player);
            default -> { }
        }
        data.setDirty();
        sync(player, 0);
    }

    private static void sell(ServerPlayer player, ShahtaData.Profile profile, String what, boolean quiet) {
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
            if (!quiet) say(player, "Нечего продавать");
            return;
        }
        total += total * bonus(ShahtaData.get(player.server), profile) / 100;
        profile.money += total;
        profile.earned += total;
        if (!quiet) say(player, "Продано на " + total + " $");
    }

    private static void buyMineUpgrade(ServerPlayer player, ShahtaData data, ShahtaData.Profile profile, String key) {
        for (Catalog.Upgrade up : Catalog.MINE_UPGRADES) {
            if (!up.key().equals(key)) continue;
            int level = switch (key) {
                case "size" -> data.size;
                case "luck" -> data.luck;
                case "rare" -> data.rare;
                case "trader" -> data.trader;
                default -> data.cooldown;
            };
            if (level >= up.max()) {
                say(player, "Уже максимум");
                return;
            }
            if (!pay(player, profile, up.price(level + 1))) return;
            switch (key) {
                case "size" -> {
                    data.size++;
                    Mine.expand(player);
                }
                case "luck" -> data.luck++;
                case "rare" -> data.rare++;
                case "trader" -> data.trader++;
                default -> data.cooldown++;
            }
            say(player, up.name() + ": " + (level + 1));
        }
    }

    private static void buyGoods(ServerPlayer player, ShahtaData.Profile profile, String index) {
        for (int i = 0; i < Catalog.GOODS.length; i++) {
            if (!index.equals(String.valueOf(i))) continue;
            Catalog.Goods goods = Catalog.GOODS[i];
            if (!pay(player, profile, goods.price())) return;
            if (goods.pet() == null) {
                give(player, new ItemStack(goods.icon(), goods.count()));
            } else {
                TamableAnimal pet = goods.pet().create(player.serverLevel());
                if (pet == null) return;
                pet.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0f);
                pet.tame(player);
                pet.setPersistenceRequired();
                player.serverLevel().addFreshEntity(pet);
            }
            say(player, "Куплено: " + goods.name());
        }
    }

    private static void buyBusiness(ServerPlayer player, ShahtaData.Profile profile, String key) {
        for (Catalog.Business business : Catalog.BUSINESSES) {
            Catalog.Upgrade up = business.upgrade();
            if (!up.key().equals(key)) continue;
            int next = profile.business.getInt(key) + 1;
            if (next > up.max()) {
                say(player, "Уже максимум");
                return;
            }
            if (!pay(player, profile, up.price(next))) return;
            profile.business.putInt(key, next);
            say(player, up.name() + ": уровень " + next);
        }
    }

    private static void buyTitle(ServerPlayer player, ShahtaData.Profile profile) {
        int next = profile.title + 1;
        if (next >= Catalog.TITLES.length) return;
        if (!pay(player, profile, Catalog.TITLE_PRICES[next])) return;
        profile.title = next;
        say(player, "Новый титул: " + Catalog.TITLES[next]);
    }

    /** Раз в минуту бизнесы приносят деньги. */
    public static void payIncome(ServerPlayer player) {
        ShahtaData data = ShahtaData.get(player.server);
        ShahtaData.Profile profile = data.profile(player.getUUID());
        long income = 0;
        for (Catalog.Business business : Catalog.BUSINESSES) {
            income += (long) business.income() * profile.business.getInt(business.upgrade().key());
        }
        if (income == 0) return;
        profile.money += income;
        profile.earned += income;
        data.setDirty();
        say(player, "Бизнес принёс +" + income + " $");
        sync(player, 0);
    }

    private static void buyFood(ServerPlayer player, ShahtaData.Profile profile, String index) {
        for (int i = 0; i < Catalog.FOODS.length; i++) {
            if (!index.equals(String.valueOf(i))) continue;
            Catalog.Food food = Catalog.FOODS[i];
            if (!pay(player, profile, food.price())) return;
            give(player, new ItemStack(food.item(), food.count()));
            say(player, "Курьер доставил: " + food.name());
        }
    }

    /** Самая сильная кирка в инвентаре. */
    public static int bestPickaxe(net.minecraft.world.entity.player.Player player) {
        Inventory inv = player.getInventory();
        int best = -1, bestTier = -1;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            int tier = tierOf(inv.getItem(i).getItem());
            if (tier > bestTier) {
                bestTier = tier;
                best = i;
            }
        }
        return best;
    }

    private static void upgradePickaxe(ServerPlayer player, ShahtaData.Profile profile) {
        int slot = bestPickaxe(player);
        if (slot < 0) {
            say(player, "Нет кирки! Перезайди в мир");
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
        profile.tier = Math.max(profile.tier, tier + 1);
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
            profile.enchants.putInt(key, next);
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

    public static void toggleAutoSell(ServerPlayer player) {
        ShahtaData data = ShahtaData.get(player.server);
        ShahtaData.Profile profile = data.profile(player.getUUID());
        profile.autoSell = !profile.autoSell;
        data.setDirty();
        say(player, profile.autoSell ? "Автопродажа включена" : "Автопродажа выключена");
        sync(player, 0);
    }

    public static void autoSell(ServerPlayer player) {
        ShahtaData data = ShahtaData.get(player.server);
        ShahtaData.Profile profile = data.profile(player.getUUID());
        if (!profile.autoSell || Catalog.value(player.getInventory(), 0) == 0) return;
        sell(player, profile, "all", true);
        data.setDirty();
        sync(player, 0);
    }

    /** Купленные чары запоминаются и возвращаются на любую новую кирку. */
    public static void restoreEnchants(ServerPlayer player) {
        ShahtaData data = ShahtaData.get(player.server);
        ShahtaData.Profile profile = data.profile(player.getUUID());
        Inventory inv = player.getInventory();
        int slot = bestPickaxe(player);
        if (slot >= 0 && tierOf(inv.getItem(slot).getItem()) > profile.tier) {
            profile.tier = tierOf(inv.getItem(slot).getItem());
            data.setDirty();
        }
        for (Catalog.Upgrade up : Catalog.ENCHANTS) {
            Holder<Enchantment> holder = player.registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantKey(up.key()));
            int best = profile.enchants.getInt(up.key());
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack stack = inv.getItem(i);
                if (stack.is(ItemTags.PICKAXES)) {
                    best = Math.max(best, EnchantmentHelper.getItemEnchantmentLevel(holder, stack));
                }
            }
            if (best == 0) continue;
            if (best != profile.enchants.getInt(up.key())) {
                profile.enchants.putInt(up.key(), best);
                data.setDirty();
            }
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack stack = inv.getItem(i);
                if (stack.is(ItemTags.PICKAXES) && EnchantmentHelper.getItemEnchantmentLevel(holder, stack) < best) {
                    stack.enchant(holder, best);
                }
            }
        }
    }

    private static boolean nearLaptop(ServerPlayer player) {
        net.minecraft.core.BlockPos center = player.blockPosition();
        for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(
                center.offset(-6, -4, -6), center.offset(6, 4, 6))) {
            if (player.level().getBlockState(pos).is(Blocks2.LAPTOP)) return true;
        }
        return false;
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
        effect(player, MobEffects.DAMAGE_BOOST, perks.getInt("strength"));
        effect(player, MobEffects.REGENERATION, perks.getInt("regen"));
        effect(player, MobEffects.WATER_BREATHING, perks.getInt("water"));
    }

    private static void effect(ServerPlayer player, Holder<MobEffect> effect, int level) {
        MobEffectInstance current = player.getEffect(effect);
        boolean fresh = current != null && current.getAmplifier() >= level - 1 && current.getDuration() > 240;
        if (level > 0 && !fresh) {
            player.addEffect(new MobEffectInstance(effect, 400, level - 1, true, false, true));
        }
    }

    private static boolean pay(ServerPlayer player, ShahtaData.Profile profile, int basePrice) {
        int price = Week.price(basePrice, blackFriday(player));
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

    public static boolean blackFriday(ServerPlayer player) {
        var world = player.server.overworld();
        return Week.isBlackFriday(world.getSeed(), world.getDayTime());
    }

    public static void giveKit(ServerPlayer player) {
        if (findPickaxe(player) < 0) {
            int tier = ShahtaData.get(player.server).profile(player.getUUID()).tier;
            give(player, new ItemStack(Catalog.PICKAXES[tier]));      // купленная кирка не пропадает
        }
        if (!has(player, ShahtaMod.TABLET)) give(player, new ItemStack(ShahtaMod.TABLET));
        if (!has(player, ShahtaMod.LAPTOP)) give(player, new ItemStack(ShahtaMod.LAPTOP));
        if (!has(player, ShahtaMod.REMOTE)) give(player, new ItemStack(ShahtaMod.REMOTE));
        ShahtaData data = ShahtaData.get(player.server);
        ShahtaData.Profile profile = data.profile(player.getUUID());
        if (!profile.gotTv) {
            give(player, new ItemStack(ShahtaMod.TV));
            profile.gotTv = true;
            data.setDirty();
        }
        if (!profile.gotBed) {
            give(player, new ItemStack(Items.RED_BED));
            give(player, new ItemStack(Items.CLOCK));
            profile.gotBed = true;
            data.setDirty();
        }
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
        tag.putInt("bonus", bonus(data, p));
        tag.putInt("luck", data.luck);
        tag.putInt("size", data.size);
        tag.putInt("trader", data.trader);
        tag.putInt("cooldown", data.cooldown);
        tag.putInt("rare", data.rare);
        tag.putInt("title", p.title);
        tag.put("business", p.business.copy());
        tag.put("perks", p.perks.copy());
        tag.putBoolean("auto", p.autoSell);
        tag.putBoolean("black", blackFriday(player));
        tag.putLong("earned", p.earned);
        tag.putInt("spin", p.spin);
        tag.putIntArray("reels", p.reels);
        tag.putString("casinoText", p.casinoText);
        ServerPlayNetworking.send(player, new Payloads.Sync(tag));
    }
}
