package com.rhyslos.atlas.party;

import com.rhyslos.rhylib.network.Send;
import com.rhyslos.atlas.AtlasConfig;
import com.rhyslos.atlas.map.MapSharing;
import com.rhyslos.atlas.party.Parties.Person;
import com.rhyslos.atlas.party.PartyMessages.Someone;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** The server's side of parties: who's told what, and where everyone is. */
public final class PartyServer {
    private PartyServer() {
    }

    private static Person person(ServerPlayer player) {
        return new Person(player.getUUID(), player.getGameProfile().getName());
    }

    // What everyone knows

    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        tellAll(event.getEntity().getServer(), null);
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        // They're still on the list while this happens.
        tellAll(event.getEntity().getServer(), event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        MapSharing.forget();
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 40 == 0) {
            Parties parties = Parties.of(server);
            for (List<UUID> party : parties.all()) {
                MapSharing.share(server, party.stream().map(server.getPlayerList()::getPlayer).filter(Objects::nonNull).toList(), AtlasConfig.PARTIES_SHARE.get() && parties.shares(party.getFirst()));
            }
        }
        // Invitations run out by themselves.
        if (server.getTickCount() % 600 == 0) {
            tellAll(server, null);
        }
    }

    private static void tellAll(MinecraftServer server, UUID leaving) {
        if (server == null) {
            return;
        }
        List<ServerPlayer> online = server.getPlayerList().getPlayers().stream().filter(player -> !player.getUUID().equals(leaving)).toList();
        Parties parties = Parties.of(server);
        online.forEach(player -> Send.to(player, overview(parties, player.getUUID(), online.stream().map(PartyServer::person).toList(), server.getTickCount())));
    }

    public static PartyMessages.Overview overview(Parties parties, UUID me, List<Person> online, long now) {
        List<Someone> party = parties.party(me).stream().map(person -> new Someone(person.id(), person.name(), online.stream().anyMatch(other -> other.id().equals(person.id())) ? 1 : 0)).toList();
        List<Someone> invitations = parties.invitationsTo(me, now).stream().map(person -> new Someone(person.id(), person.name(), 0)).toList();
        List<Someone> others = new ArrayList<>();
        for (Person person : online) {
            if (!person.id().equals(me) && !parties.areTogether(me, person.id())) {
                int status = !parties.party(person.id()).isEmpty() ? PartyMessages.TAKEN : parties.isInvited(me, person.id(), now) ? PartyMessages.INVITED : PartyMessages.FREE;
                others.add(new Someone(person.id(), person.name(), status));
            }
        }
        others.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        return new PartyMessages.Overview(party, invitations, others, parties.shares(me));
    }

    // What players do in the menu

    static void onAct(ServerPlayer player, PartyMessages.Act act) {
        MinecraftServer server = player.server;
        Parties parties = Parties.of(server);
        long now = server.getTickCount();
        ServerPlayer other = server.getPlayerList().getPlayer(act.who());
        List<Person> before = parties.party(player.getUUID());
        Component name = player.getDisplayName();
        switch (act.what()) {
            case PartyMessages.INVITE -> {
                if (other != null && parties.invite(person(player), person(other), now)) {
                    other.sendSystemMessage(Component.translatable("message.rhys_atlas.invited", name, Component.keybind("key.rhys_atlas.party").withStyle(ChatFormatting.BOLD)).withStyle(ChatFormatting.GOLD));
                }
            }
            case PartyMessages.ACCEPT -> {
                if (parties.accept(person(player), act.who(), now)) {
                    tell(server, parties.party(player.getUUID()), Component.translatable("message.rhys_atlas.joined", name));
                }
            }
            case PartyMessages.DECLINE -> parties.decline(player.getUUID(), act.who());
            case PartyMessages.LEAVE -> {
                if (parties.leave(player.getUUID())) {
                    tell(server, before, Component.translatable("message.rhys_atlas.left", name));
                    tellIfOver(server, parties, before, player.getUUID());
                }
            }
            case PartyMessages.REMOVE -> {
                if (parties.remove(player.getUUID(), act.who())) {
                    String removed = before.stream().filter(person -> person.id().equals(act.who())).map(Person::name).findFirst().orElse("?");
                    tell(server, before.stream().filter(person -> !person.id().equals(act.who())).toList(), Component.translatable("message.rhys_atlas.removed", removed));
                    if (other != null) {
                        other.sendSystemMessage(Component.translatable("message.rhys_atlas.you_were_removed").withStyle(ChatFormatting.GOLD));
                    }
                    tellIfOver(server, parties, before, act.who());
                }
            }
            case PartyMessages.SHARE, PartyMessages.STOP_SHARING -> {
                boolean shares = act.what() == PartyMessages.SHARE;
                if (AtlasConfig.PARTIES_SHARE.get() && parties.setShares(player.getUUID(), shares)) {
                    tell(server, before, Component.translatable(shares ? "message.rhys_atlas.shares" : "message.rhys_atlas.stopped_sharing", name));
                }
            }
            default -> {
            }
        }
        tellAll(server, null);
    }

    private static void tellIfOver(MinecraftServer server, Parties parties, List<Person> before, UUID gone) {
        List<Person> left = before.stream().filter(person -> !person.id().equals(gone)).toList();
        if (left.size() == 1 && parties.party(left.getFirst().id()).isEmpty()) {
            tell(server, left, Component.translatable("message.rhys_atlas.alone"));
        }
    }

    private static void tell(MinecraftServer server, List<Person> people, Component text) {
        people.stream().map(person -> server.getPlayerList().getPlayer(person.id())).filter(Objects::nonNull).forEach(player -> player.sendSystemMessage(text.copy().withStyle(ChatFormatting.GOLD)));
    }

    // On the map

    /** Tells someone with an open atlas where the others are. */
    public static void showMates(ServerPlayer player) {
        List<PartyMessages.Mate> mates = new ArrayList<>();
        for (Person person : Parties.of(player.server).party(player.getUUID())) {
            ServerPlayer mate = player.server.getPlayerList().getPlayer(person.id());
            if (mate != null && mate != player) {
                mates.add(new PartyMessages.Mate(mate.getUUID(), person.name(), mate.level().dimension().location(), mate.getBlockX(), mate.getBlockZ()));
            }
        }
        Send.to(player, new PartyMessages.Mates(mates));
    }
}
