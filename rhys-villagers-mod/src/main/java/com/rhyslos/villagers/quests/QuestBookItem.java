package com.rhyslos.villagers.quests;

import com.rhyslos.rhylib.network.Send;
import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.dialogue.Facts;
import com.rhyslos.villagers.village.Village;
import com.rhyslos.villagers.village.Villages;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Shows what you've promised to do, and how well the villages like you. */
public class QuestBookItem extends Item {
    /** @param title a village or a quest, and detail is what's written below it */
    public record Entry(boolean quest, Component title, Component detail, boolean ready) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Entry::quest, ComponentSerialization.STREAM_CODEC, Entry::title, ComponentSerialization.STREAM_CODEC, Entry::detail, ByteBufCodecs.BOOL, Entry::ready, Entry::new);
    }

    public record Payload(List<Entry> entries) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(Villagers.id("quest_book"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = Entry.CODEC.apply(ByteBufCodecs.list()).map(Payload::new, Payload::entries);
        /** Set by the player's own game, to open the screen. */
        public static Consumer<Payload> onReceived = payload -> {
        };

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    public QuestBookItem() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            Send.to(serverPlayer, new Payload(entries(serverPlayer)));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    public static List<Entry> entries(ServerPlayer player) {
        ServerLevel level = player.server.overworld();
        long day = Village.today(level);
        List<Entry> quests = new ArrayList<>();
        List<Entry> villages = new ArrayList<>();
        for (Village village : Villages.of(level).all()) {
            for (Quest quest : village.quests) {
                if (quest.isFor(player)) {
                    Component what = switch (quest.type) {
                        case HUNT -> Component.translatable("quest.rhys_villagers.hunt", quest.done, quest.amount);
                        case WORKER, THIEF -> Component.translatable("quest.rhys_villagers." + quest.type.id(), quest.aboutText());
                        case BUILD -> Component.translatable("quest.rhys_villagers.build", quest.aboutText(), quest.needsText(), Quests.price(quest));
                        case LETTER -> Component.translatable("quest.rhys_villagers.letter", quest.about, Math.round(Villages.flatDistance(player.blockPosition(), quest.target)), Component.translatable("direction.rhys_villagers." + Facts.direction(player.blockPosition(), quest.target)));
                        case MASTERPIECE -> quest.working ? Component.translatable("quest.rhys_villagers.masterpiece_working", quest.giverName) : Component.translatable("quest.rhys_villagers.masterpiece", quest.needsText());
                        default -> Component.translatable("quest.rhys_villagers." + quest.type.id(), quest.needsText());
                    };
                    quests.add(new Entry(true, Component.translatable("quest.rhys_villagers.title", quest.giverName, village.name(), Math.max(quest.lastDay - day, 0)), what, quest.isReady(player)));
                }
            }
            int reputation = village.reputation(player);
            villages.add(new Entry(false, village.title(), village.isAbandoned() ? Component.translatable("feeling.rhys_villagers.abandoned") : Component.translatable("feeling.rhys_villagers." + Village.feeling(reputation), reputation), false));
        }
        quests.addAll(villages);
        return quests;
    }
}
