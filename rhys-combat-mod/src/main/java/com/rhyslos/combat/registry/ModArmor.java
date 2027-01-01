package com.rhyslos.combat.registry;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.armour.ArmourMetal;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ModArmor {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, Combat.MOD_ID);
    /** The pictures are only used when somebody has turned the new shapes off. */
    public static final Map<ArmourMetal, Holder<ArmorMaterial>> MAIL = new EnumMap<>(ArmourMetal.class);
    public static final Map<ArmourMetal, Holder<ArmorMaterial>> LEATHER = new EnumMap<>(ArmourMetal.class);

    static {
        for (ArmourMetal metal : ArmourMetal.FOR_MAIL) {
            MAIL.put(metal, MATERIALS.register(metal.id() + "_chainmail", () -> new ArmorMaterial(
                    Map.of(Type.HELMET, metal.defence(Type.HELMET), Type.CHESTPLATE, metal.defence(Type.CHESTPLATE), Type.LEGGINGS, metal.defence(Type.LEGGINGS), Type.BOOTS, metal.defence(Type.BOOTS), Type.BODY, metal.defence(Type.CHESTPLATE)),
                    12, SoundEvents.ARMOR_EQUIP_CHAIN, () -> Ingredient.EMPTY, List.of(new ArmorMaterial.Layer(ResourceLocation.withDefaultNamespace("chainmail"))), metal.toughness, metal == ArmourMetal.NETHERITE ? 0.1F : 0)));
        }
        for (ArmourMetal metal : ArmourMetal.FOR_LEATHER) {
            // About a fifth less than plate.
            LEATHER.put(metal, MATERIALS.register(metal.id() + "_leather", () -> new ArmorMaterial(
                    Map.of(Type.HELMET, less(metal, Type.HELMET), Type.CHESTPLATE, less(metal, Type.CHESTPLATE), Type.LEGGINGS, less(metal, Type.LEGGINGS), Type.BOOTS, less(metal, Type.BOOTS), Type.BODY, less(metal, Type.CHESTPLATE)),
                    15, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.LEATHER), List.of(new ArmorMaterial.Layer(ResourceLocation.withDefaultNamespace("leather"))), metal == ArmourMetal.DARK_SILVER ? 2 : metal.toughness * 0.5F, 0)));
        }
    }

    private ModArmor() {
    }

    /** Dark silver is the best in leather. */
    private static int less(ArmourMetal metal, Type type) {
        int whole = metal.defence(type);
        return metal == ArmourMetal.DARK_SILVER ? Math.max(whole - (type == Type.CHESTPLATE || type == Type.LEGGINGS ? 1 : 0), 1) : Math.max(Math.round(whole * 0.8F), 1);
    }
}
