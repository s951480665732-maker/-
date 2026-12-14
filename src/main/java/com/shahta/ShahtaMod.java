package com.shahta;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.GenerationStep;

public class ShahtaMod implements ModInitializer {
    public static final String MOD_ID = "shahta";

    public static Item TABLET;
    public static Item LAPTOP;
    public static Item TV;
    public static Item REMOTE;
    private static long lastDay = -1;

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static void sendToMine(ServerPlayer player) {
        Shop.giveKit(player);      // выдаёт только то, чего не хватает
        Town.center(player);       // строит городок при первом входе
        Mine.teleportToMine(player);
        Shop.sync(player, 0);
    }

    @Override
    public void onInitialize() {
        TABLET = Registry.register(BuiltInRegistries.ITEM, id("tablet"),
                new DeviceItem(new Item.Properties().stacksTo(1)));
        Pickaxes.register();
        Blocks2.register();
        LAPTOP = Registry.register(BuiltInRegistries.ITEM, id("laptop"),
                new LaptopItem(Blocks2.LAPTOP, new Item.Properties().stacksTo(1)));
        TV = Registry.register(BuiltInRegistries.ITEM, id("tv"),
                new BlockItem(Blocks2.TV, new Item.Properties()));
        REMOTE = Registry.register(BuiltInRegistries.ITEM, id("remote"),
                new RemoteItem(new Item.Properties().stacksTo(1)));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(TABLET);
            entries.accept(LAPTOP);
            entries.accept(TV);
            entries.accept(REMOTE);
            entries.accept(Pickaxes.EMERALD);
            entries.accept(Pickaxes.RUBY);
            entries.accept(Pickaxes.COSMIC);
            entries.accept(Pickaxes.INFERNAL);
            entries.accept(Pickaxes.DIVINE);
        });

        PayloadTypeRegistry.playS2C().register(Payloads.Sync.TYPE, Payloads.Sync.CODEC);
        PayloadTypeRegistry.playC2S().register(Payloads.Action.TYPE, Payloads.Action.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Action.TYPE,
                (payload, context) -> Shop.handle(context.player(), payload.action()));

        // при каждом входе в мир — сразу в шахту, без команд
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                server.execute(() -> sendToMine(handler.getPlayer())));

        // после смерти — тоже обратно в шахту
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (!alive) sendToMine(newPlayer);
        });

        // разговор с NPC
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (player instanceof ServerPlayer serverPlayer && entity.getTags().contains("shahta_npc")) {
                if (hand == InteractionHand.MAIN_HAND) Town.interact(serverPlayer, entity);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        // Чары на игрока: обновляем эффекты раз в 2 секунды
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            int tick = server.getTickCount();

            // новый день: обновляем данные и объявляем чёрную пятницу
            long day = server.overworld().getDayTime() / 24000;
            if (day != lastDay) {
                lastDay = day;
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    Shop.sync(player, 0);
                    if (Shop.blackFriday(player)) {
                        Shop.say(player, "§cЧЁРНАЯ ПЯТНИЦА! Скидка " + Week.DISCOUNT + "% на все улучшения!");
                    }
                }
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (tick % 10 == 0) Shop.restoreEnchants(player);
                if (tick % 40 == 0) Shop.applyPerks(player);
                if (tick % 100 == 0) Shop.autoSell(player);
                if (tick % 1200 == 0) Shop.payIncome(player);
            }
        });

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer serverPlayer) {
                Loot.onBreak(serverPlayer, pos, state);
                Drill.onBreak(serverPlayer, pos);
            }
        });

        // защита карты: ломать можно только в забое
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                !(player instanceof ServerPlayer serverPlayer) || Protection.canBreak(serverPlayer, pos, state));

        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> Protection.onEntityLoad(entity));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Loot.tick();
            Protection.tick(server);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("shahta")
                        .executes(ctx -> {
                            Mine.teleportToMine(ctx.getSource().getPlayerOrException());
                            return 1;
                        })
                        .then(Commands.literal("kit").executes(ctx -> {
                            Shop.giveKit(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))));

        // Больше руды в обычном мире
        for (String ore : new String[]{"coal", "iron", "gold", "diamond", "redstone", "lapis"}) {
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),
                    GenerationStep.Decoration.UNDERGROUND_ORES,
                    ResourceKey.create(Registries.PLACED_FEATURE, id("extra_" + ore)));
        }
    }
}
