package com.shahta;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Payloads {
    private Payloads() {}

    /** Сервер -> клиент: баланс, уровни, и какое устройство открыть. */
    public record Sync(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ShahtaMod.id("sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC =
                ByteBufCodecs.COMPOUND_TAG.map(Sync::new, Sync::data);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Клиент -> сервер: нажатие кнопки в браузере. */
    public record Action(String action) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(ShahtaMod.id("action"));
        public static final StreamCodec<ByteBuf, Action> CODEC =
                ByteBufCodecs.STRING_UTF8.map(Action::new, Action::action);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
