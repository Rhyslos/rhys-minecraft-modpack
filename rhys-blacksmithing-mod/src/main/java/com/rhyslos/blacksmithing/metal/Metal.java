package com.rhyslos.blacksmithing.metal;

import com.mojang.serialization.Codec;
import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.smithing.Work;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.Locale;

/**
 * Every metal you can smith. The heat is 1 for a crude furnace, 2 for a forge with bellows and 3 for a foundry.
 * Then how many seconds it takes to heat in a brick forge, and how many it stays hot enough to shape.
 * Most things take a little longer to hammer than that, so they have to be heated once more.
 */
public enum Metal {
    COPPER(1, 10, 18, false, "minecraft"),
    BRONZE(1, 11, 20, false, Blacksmithing.MOD_ID),
    IRON(2, 12, 21, true, "minecraft"),
    STEEL(2, 14, 22, true, Blacksmithing.MOD_ID),
    MITHRIL(3, 18, 23, true, Blacksmithing.MOD_ID),
    /** As strong as mithril, but it lasts far longer and isn't light. */
    SINANITE(3, 19, 24, true, Blacksmithing.MOD_ID),
    NETHERITE(3, 20, 25, true, "minecraft"),
    /** For hunting the undead. */
    SILVER(2, 12, 21, true, Blacksmithing.MOD_ID),
    /** Silver and rhycorium. Only for the small plates in the Combat mod's leather armour. */
    DARK_SILVER(2, 13, 21, true, Blacksmithing.MOD_ID),
    /** Steel and obsidian. Only for weapons and armour. The axe head is for battle axes. */
    BLACK_STEEL(2, 15, 22, true, Blacksmithing.MOD_ID);

    /** Bad saved data becomes iron. */
    public static final Codec<Metal> CODEC = Codec.STRING.xmap(name -> Arrays.stream(values()).filter(metal -> metal.id().equals(name)).findFirst().orElse(IRON), Metal::id);

    public final int heat;
    public final int heatSeconds;
    public final int hotSeconds;
    /** Too hard for a flat stone. */
    public final boolean needsAnvil;
    private final String ingotNamespace;

    Metal(int heat, int heatSeconds, int hotSeconds, boolean needsAnvil, String ingotNamespace) {
        this.heat = heat;
        this.heatSeconds = heatSeconds;
        this.hotSeconds = hotSeconds;
        this.needsAnvil = needsAnvil;
        this.ingotNamespace = ingotNamespace;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether this metal is used for a part at all. */
    public boolean makes(Shape part) {
        return this != DARK_SILVER && (this != BLACK_STEEL || part.armour() != null || part == Shape.BLADE || part == Shape.AXE_HEAD);
    }

    /** The top metals survive lava when you drop them. */
    public boolean isFireproof() {
        return this == MITHRIL || this == SINANITE || this == NETHERITE;
    }

    public Item ingot() {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(ingotNamespace, id() + "_ingot"));
    }

    /** The metal of an ingot, or null. */
    public static Metal ofIngot(ItemStack stack) {
        for (Metal metal : values()) {
            if (!stack.isEmpty() && stack.is(metal.ingot())) {
                return metal;
            }
        }
        return null;
    }

    /** What anything smithed is made of: ingots, unfinished pieces, parts and gear. Iron when it can't be told. */
    public static Metal of(ItemStack stack) {
        Work work = stack.get(ModComponents.WORK);
        Metal known = work != null ? work.metal() : ofIngot(stack) != null ? ofIngot(stack) : ofGear(stack);
        if (known != null) {
            return known;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return Arrays.stream(values()).filter(metal -> id.startsWith(metal.id() + "_")).findFirst().orElse(IRON);
    }

    /** Chainmail and two-handed weapons from the Combat mod are mended like any other metal. */
    private static boolean isFromCombat(ResourceLocation id) {
        return id.getNamespace().equals(RhyMods.COMBAT) && (id.getPath().contains("_chainmail_") || id.getPath().endsWith("_mail_coif") || id.getPath().endsWith("_two_handed_sword") || id.getPath().endsWith("_battle_axe") || id.getPath().endsWith("_spear") || id.getPath().endsWith("_daggers"));
    }

    /** What finished gear is made of, so it can be repaired with the same metal. Null for anything else. */
    public static Metal ofGear(ItemStack stack) {
        if (!stack.isDamageableItem()) {
            return null;
        }
        if (stack.is(Items.SHEARS) || stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.SHIELD)) {
            return IRON;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id.getPath().startsWith("chainmail_")) {
            return IRON;
        }
        if (id.getPath().equals("smithing_hammer")) {
            return BRONZE;
        }
        for (Metal metal : values()) {
            if (id.getPath().startsWith(metal.id() + "_") && (id.getNamespace().equals("minecraft") || id.getNamespace().equals(Blacksmithing.MOD_ID) || isFromCombat(id))) {
                return metal;
            }
        }
        return null;
    }
}
