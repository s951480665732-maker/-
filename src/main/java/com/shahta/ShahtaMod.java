package com.shahta;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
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
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.GenerationStep;

public class ShahtaMod implements ModInitializer {
    public static final String MOD_ID = "shahta";

    public static Item TABLET;
    public static Item LAPTOP;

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
                new DeviceItem(new Item.Properties().stacksTo(1), false));
        LAPTOP = Registry.register(BuiltInRegistries.ITEM, id("laptop"),
                new DeviceItem(new Item.Properties().stacksTo(1), true));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(TABLET);
            entries.accept(LAPTOP);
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
            if (server.getTickCount() % 40 != 0) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                Shop.applyPerks(player);
            }
        });

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer serverPlayer) Drill.onBreak(serverPlayer, pos);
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
