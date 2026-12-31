package com.rhyslos.blacksmithing;

import com.rhyslos.blacksmithing.client.AnvilScreen;
import com.rhyslos.blacksmithing.client.Hammering;
import com.rhyslos.blacksmithing.smithing.Forging;
import com.rhyslos.rhylib.client.BodyPoses;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** Only runs in a player's game, not on a server. */
@Mod(value = Blacksmithing.MOD_ID, dist = Dist.CLIENT)
public class BlacksmithingClientSetup {
    public BlacksmithingClientSetup() {
        Forging.openList = pos -> Minecraft.getInstance().setScreen(new AnvilScreen());
        BodyPoses.add(Hammering::pose);
    }
}
