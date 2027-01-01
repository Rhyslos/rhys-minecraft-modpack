package com.rhyslos.blacksmithing.registry;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.metal.Metal;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;

public final class ModArmor {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, Blacksmithing.MOD_ID);

    // Everyone wears Minecraft's iron armour, which BlacksmithingClient gives the colour of the metal.
    // Iron is 2, 6, 5, 2 and netherite is 3, 8, 6, 3 with 3 toughness.
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> COPPER = material(Metal.COPPER, 1, 4, 3, 1, 0);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BRONZE = material(Metal.BRONZE, 2, 5, 4, 2, 0);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> STEEL = material(Metal.STEEL, 3, 7, 5, 3, 1);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MITHRIL = material(Metal.MITHRIL, 3, 8, 6, 3, 2);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SINANITE = material(Metal.SINANITE, 3, 8, 6, 3, 2);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SILVER = material(Metal.SILVER, 2, 6, 5, 2, 0);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BLACK_STEEL = material(Metal.BLACK_STEEL, 3, 7, 5, 3, 1.5F);

    private ModArmor() {
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> material(Metal metal, int helmet, int chest, int legs, int boots, float toughness) {
        return MATERIALS.register(metal.id(), () -> new ArmorMaterial(Map.of(Type.HELMET, helmet, Type.CHESTPLATE, chest, Type.LEGGINGS, legs, Type.BOOTS, boots, Type.BODY, chest),
                metal == Metal.MITHRIL ? 18 : 10, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(metal.ingot()),
                List.of(new ArmorMaterial.Layer(ResourceLocation.withDefaultNamespace("iron"))), toughness, 0));
    }
}
