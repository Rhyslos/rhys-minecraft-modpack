package com.rhyslos.villagers.trade;

import com.rhyslos.villagers.Villagers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Consumer;

/** Everything the trade screen shows. The server sends it again after every trade. */
public record TradePayload(Component title, int coins, List<Row> buy, List<Row> sell, List<Row> order) implements CustomPacketPayload {
    public static final Type<TradePayload> TYPE = new Type<>(Villagers.id("trade"));

    /**
     * @param left  how many times it can still be traded, or the number of days for an order
     * @param ready whether this player can do it right now
     */
    public record Row(ItemStack item, int price, int left, boolean ready) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Row::item, ByteBufCodecs.VAR_INT, Row::price, ByteBufCodecs.VAR_INT, Row::left, ByteBufCodecs.BOOL, Row::ready, Row::new);
    }

    private static final StreamCodec<RegistryFriendlyByteBuf, List<Row>> ROWS = Row.CODEC.apply(ByteBufCodecs.list());
    public static final StreamCodec<RegistryFriendlyByteBuf, TradePayload> CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, TradePayload::title, ByteBufCodecs.VAR_INT, TradePayload::coins, ROWS, TradePayload::buy, ROWS, TradePayload::sell, ROWS, TradePayload::order, TradePayload::new);

    /** Set by the player's own game, to open the screen. */
    public static Consumer<TradePayload> onReceived = payload -> {
    };

    @Override
    public Type<TradePayload> type() {
        return TYPE;
    }
}
