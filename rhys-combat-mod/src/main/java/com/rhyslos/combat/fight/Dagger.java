package com.rhyslos.combat.fight;

import com.rhyslos.combat.armour.ArmourMetal;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A very short sword. Alone it's fought with like one, and with one in each hand it gets much quicker. */
public class Dagger extends SwordItem {
    private final ArmourMetal metal;

    public Dagger(ArmourMetal metal) {
        super(TwoHanded.tier(metal), TwoHanded.properties(metal).attributes(createAttributes(TwoHanded.tier(metal), 2, -1.6F)));
        this.metal = metal;
    }

    public ArmourMetal metal() {
        return metal;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        TwoHanded.explain(lines, "tooltip.rhys_combat.dagger", "tooltip.rhys_combat.daggers", "tooltip.rhys_combat.daggers_dash");
    }
}
