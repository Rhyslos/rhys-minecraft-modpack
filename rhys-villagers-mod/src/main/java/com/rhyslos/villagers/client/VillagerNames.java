package com.rhyslos.villagers.client;

import com.rhyslos.villagers.people.RhyVillager;
import net.minecraft.network.chat.Component;

final class VillagerNames {
    private VillagerNames() {
    }

    /** Like "Olav, blacksmith". */
    static Component withJob(RhyVillager villager) {
        return Component.translatable("name.rhys_villagers.with_job", villager.getName(), Component.translatable(villager.isBaby() ? "job.rhys_villagers.child" : "job.rhys_villagers." + villager.job().id()));
    }
}
