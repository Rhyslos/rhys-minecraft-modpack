package com.rhyslos.atlas.party;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Who's in a party with whom. Parties are remembered, but invitations are only for right now. */
public class Parties extends SavedData {
    private static final Factory<Parties> FACTORY = new Factory<>(Parties::new, Parties::load, null);
    /** How long an invitation lasts, in ticks. */
    public static final long INVITATION = 20 * 60 * 5;

    /** Names are kept too, for the ones who aren't online. */
    public record Person(UUID id, String name) {
    }

    private record Invitation(Person from, long until) {
    }

    /** The first one in each party is the leader. */
    private final List<LinkedHashMap<UUID, String>> parties = new ArrayList<>();
    private final Map<UUID, Map<UUID, Invitation>> invitations = new HashMap<>();

    public static Parties of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "rhys_parties");
    }

    private LinkedHashMap<UUID, String> find(UUID player) {
        return parties.stream().filter(party -> party.containsKey(player)).findFirst().orElse(null);
    }

    /** Everyone in the same party, with the leader first. Empty for someone who isn't in one. */
    public List<Person> party(UUID player) {
        LinkedHashMap<UUID, String> party = find(player);
        return party == null ? List.of() : party.entrySet().stream().map(entry -> new Person(entry.getKey(), entry.getValue())).toList();
    }

    public boolean areTogether(UUID a, UUID b) {
        LinkedHashMap<UUID, String> party = find(a);
        return party != null && party.containsKey(b);
    }

    /** Anyone can invite, but only people who aren't in a party already. */
    public boolean invite(Person from, Person to, long now) {
        if (from.id.equals(to.id) || find(to.id) != null || isInvited(from.id, to.id, now)) {
            return false;
        }
        invitations.computeIfAbsent(to.id, key -> new LinkedHashMap<>()).put(from.id, new Invitation(from, now + INVITATION));
        return true;
    }

    public boolean isInvited(UUID from, UUID to, long now) {
        return invitationsTo(to, now).stream().anyMatch(person -> person.id.equals(from));
    }

    public List<Person> invitationsTo(UUID player, long now) {
        Map<UUID, Invitation> mine = invitations.getOrDefault(player, new HashMap<>());
        mine.values().removeIf(invitation -> invitation.until <= now);
        return mine.values().stream().map(Invitation::from).toList();
    }

    public boolean accept(Person who, UUID from, long now) {
        Person host = invitationsTo(who.id, now).stream().filter(person -> person.id.equals(from)).findFirst().orElse(null);
        if (host == null || find(who.id) != null) {
            return false;
        }
        LinkedHashMap<UUID, String> party = find(from);
        if (party == null) {
            party = new LinkedHashMap<>();
            party.put(host.id, host.name);
            parties.add(party);
            // Someone with a party of their own can't join another one.
            invitations.remove(host.id);
        }
        party.put(who.id, who.name);
        invitations.remove(who.id);
        setDirty();
        return true;
    }

    public void decline(UUID who, UUID from) {
        invitations.getOrDefault(who, new HashMap<>()).remove(from);
    }

    public boolean leave(UUID who) {
        LinkedHashMap<UUID, String> party = find(who);
        if (party == null) {
            return false;
        }
        party.remove(who);
        if (party.size() < 2) {
            parties.remove(party);
        }
        setDirty();
        return true;
    }

    public boolean isLeader(UUID who) {
        LinkedHashMap<UUID, String> party = find(who);
        return party != null && party.firstEntry().getKey().equals(who);
    }

    /** Only the leader can do this. */
    public boolean remove(UUID leader, UUID who) {
        return !leader.equals(who) && isLeader(leader) && areTogether(leader, who) && leave(who);
    }

    public List<List<UUID>> all() {
        return parties.stream().map(party -> List.copyOf(party.keySet())).toList();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (LinkedHashMap<UUID, String> party : parties) {
            ListTag members = new ListTag();
            party.forEach((id, name) -> {
                CompoundTag member = new CompoundTag();
                member.putUUID("Id", id);
                member.putString("Name", name);
                members.add(member);
            });
            list.add(members);
        }
        tag.put("Parties", list);
        return tag;
    }

    public static Parties load(CompoundTag tag, HolderLookup.Provider registries) {
        Parties parties = new Parties();
        for (Tag entry : tag.getList("Parties", Tag.TAG_LIST)) {
            LinkedHashMap<UUID, String> party = new LinkedHashMap<>();
            ((ListTag) entry).forEach(member -> party.put(((CompoundTag) member).getUUID("Id"), ((CompoundTag) member).getString("Name")));
            parties.parties.add(party);
        }
        return parties;
    }
}
