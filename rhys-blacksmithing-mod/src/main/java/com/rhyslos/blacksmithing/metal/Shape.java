package com.rhyslos.blacksmithing.metal;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

import static com.rhyslos.blacksmithing.metal.Metal.BRONZE;
import static com.rhyslos.blacksmithing.metal.Metal.COPPER;
import static com.rhyslos.blacksmithing.metal.Metal.IRON;
import static com.rhyslos.blacksmithing.metal.Metal.STEEL;

/** What you can shape hot metal into. The first six are parts that get a quality and are put together afterwards. */
public enum Shape {
    PICKAXE_HEAD(3), AXE_HEAD(3), SHOVEL_HEAD(1), HOE_HEAD(2), BLADE(2), ARMOUR_PLATE(2),
    SMITHING_HAMMER(3), NAILS(1), SAW_BLADE(2), GEAR(2);

    public static final List<Shape> PARTS = List.of(PICKAXE_HEAD, AXE_HEAD, SHOVEL_HEAD, HOE_HEAD, BLADE, ARMOUR_PLATE);

    /** How many ingots it takes. */
    public final int cost;

    Shape(int cost) {
        this.cost = cost;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isPart() {
        return PARTS.contains(this);
    }

    /** What you get, or nothing if this metal can't be made into it. Saw blades and gears belong to the Survival mod. */
    public ItemStack made(Metal metal) {
        return switch (this) {
            case SMITHING_HAMMER -> metal == BRONZE || metal == IRON || metal == STEEL ? find(Blacksmithing.MOD_ID, "smithing_hammer", 1) : ItemStack.EMPTY;
            case NAILS -> metal == COPPER || metal == IRON ? find(Blacksmithing.MOD_ID, "nails", 8) : ItemStack.EMPTY;
            case SAW_BLADE -> metal == COPPER || metal == IRON ? find(RhyMods.SURVIVAL, metal.id() + "_saw_blade", 1) : ItemStack.EMPTY;
            case GEAR -> metal == IRON ? find(RhyMods.SURVIVAL, "gear", 1) : ItemStack.EMPTY;
            default -> find(Blacksmithing.MOD_ID, metal.id() + "_" + id(), 1);
        };
    }

    private static ItemStack find(String namespace, String path, int count) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, count);
    }
}
