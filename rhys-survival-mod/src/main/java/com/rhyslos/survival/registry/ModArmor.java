package com.rhyslos.survival.registry;

import com.rhyslos.survival.Survival;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class ModArmor {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, Survival.MOD_ID);

    /** Minecraft's own leather clothes, which client.FurColours gives other colours. */
    private static final ResourceLocation LEATHER = ResourceLocation.withDefaultNamespace("leather");

    /** Fur keeps you warm, but barely protects. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> RABBIT_FUR = material("rabbit_fur", 0, 1, 1, 1, () -> ModItems.CURED_RABBIT_PELT);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> FUR = material("fur", 1, 2, 1, 1, () -> ModItems.FUR);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BEAR_FUR = material("bear_fur", 1, 3, 2, 1, () -> ModItems.HEAVY_FUR);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> GOAT_LEATHER = material("goat_leather", 2, 4, 3, 2, () -> ModItems.GOAT_LEATHER);

    private ModArmor() {
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> material(String name, int helmet, int chest, int legs, int boots, Supplier<ItemLike> repairedWith) {
        return MATERIALS.register(name, () -> new ArmorMaterial(Map.of(Type.HELMET, helmet, Type.CHESTPLATE, chest, Type.LEGGINGS, legs, Type.BOOTS, boots, Type.BODY, chest),
                15, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(repairedWith.get()),
                List.of(new ArmorMaterial.Layer(LEATHER, "", true), new ArmorMaterial.Layer(LEATHER, "_overlay", false)), 0, 0));
    }
}
