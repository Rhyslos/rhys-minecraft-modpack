package com.rhyslos.combat.fight;

import com.rhyslos.combat.Combat;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Tells everyone nearby what somebody started on, or that their swing hit something. */
public record FightMessage(int entity, int what, float speed, int age) implements CustomPacketPayload {
    public static final Type<FightMessage> TYPE = new Type<>(Combat.id("fight"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FightMessage> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FightMessage::entity, ByteBufCodecs.VAR_INT, FightMessage::what, ByteBufCodecs.FLOAT, FightMessage::speed, ByteBufCodecs.VAR_INT, FightMessage::age, FightMessage::new);
    /** Instead of a move: the sword hit something. */
    static final int HIT = 100;

    @Override
    public Type<FightMessage> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (message, context) -> {
            if (!(context.player().level().getEntity(message.entity) instanceof LivingEntity entity)) {
                return;
            }
            Fighter fighter = Fighter.of(entity);
            if (message.what == HIT) {
                fighter.landed = true;
                fighter.freeze = fighter.style() == Style.AXE ? 2 : 1;
                fighter.shake = 5;
            } else if (message.what >= 0 && message.what < Move.values().length) {
                fighter.set(Move.values()[message.what], message.speed, message.age);
            }
        });
    }
}
