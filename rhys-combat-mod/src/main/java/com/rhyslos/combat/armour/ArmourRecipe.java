package com.rhyslos.combat.armour;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.registry.ModComponents;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.combat.registry.ModRecipes;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

/** Everything you do to armour in a crafting grid that isn't making something new. */
public class ArmourRecipe extends CustomRecipe {
    public static final TagKey<Item> LEATHERS = TagKey.create(Registries.ITEM, Combat.id("leathers"));
    /** A dark green one, until it's dyed. */
    public static final int PLAIN_CAPE = 0x4A6142;

    public enum Kind {
        /** A leather piece and a pattern. You keep the pattern. Without the Blacksmithing mod it also works on finished metal armour. */
        RESHAPE,
        /** Armour for the chest and a cape. */
        ADD_CAPE,
        /** Armour with a cape, all by itself. You get the cape, and the armour stays in the grid. */
        TAKE_CAPE,
        /** Pieces and some leather. Only without the Blacksmithing mod, because there it's done on an armour stand. */
        STRAP,
        /** Worn out leather armour and new leather. Each one fixes a third. */
        MEND;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Kind kind;

    public ArmourRecipe(CraftingBookCategory category, Kind kind) {
        super(category);
        this.kind = kind;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !make(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return make(input);
    }

    private ItemStack make(CraftingInput input) {
        List<ItemStack> things = input.items().stream().filter(stack -> !stack.isEmpty()).toList();
        return switch (kind) {
            case RESHAPE -> things.size() != 2 ? ItemStack.EMPTY : things.get(1).getItem() instanceof PatternItem item ? reshape(things.get(0), item.pattern)
                    : things.get(0).getItem() instanceof PatternItem item ? reshape(things.get(1), item.pattern) : ItemStack.EMPTY;
            case ADD_CAPE -> things.size() != 2 ? ItemStack.EMPTY : things.get(1).is(ModItems.CAPE) ? addCape(things.get(0), things.get(1)) : things.get(0).is(ModItems.CAPE) ? addCape(things.get(1), things.get(0)) : ItemStack.EMPTY;
            case TAKE_CAPE -> things.size() == 1 && things.getFirst().has(ModComponents.CAPE) ? cape(things.getFirst().get(ModComponents.CAPE)) : ItemStack.EMPTY;
            case STRAP -> strap(things);
            case MEND -> mend(things);
        };
    }

    private static ItemStack reshape(ItemStack thing, Pattern pattern) {
        Part part = Armour.piece(thing);
        if (part != null) {
            if (part.kind() != pattern.kind() || part.kind() == com.rhyslos.combat.armour.Kind.PLATE) {
                return ItemStack.EMPTY;
            }
            List<String> shapes = pattern.shapes.getOrDefault(part.piece(), List.of());
            // The same pattern again changes it back.
            boolean has = !shapes.isEmpty() && part.shape().equals(shapes.getFirst());
            return shapes.isEmpty() ? ItemStack.EMPTY : with(thing, has ? null : shapes.getFirst());
        }
        if (RhyMods.isInstalled(RhyMods.BLACKSMITHING) || !(thing.getItem() instanceof ArmorItem)) {
            return ItemStack.EMPTY;
        }
        List<Part> parts = Armour.parts(thing);
        List<Part> changed = parts.stream().map(old -> {
            List<String> shapes = old.kind() == pattern.kind() ? pattern.shapes.getOrDefault(old.piece(), List.of()) : List.<String>of();
            // With more than one to choose from, doing it again gives the next one.
            return shapes.isEmpty() ? old : new Part(old.piece(), shapes.get((shapes.indexOf(old.shape()) + 1) % shapes.size()), old.metal());
        }).toList();
        if (changed.equals(parts)) {
            return ItemStack.EMPTY;
        }
        ItemStack result = thing.copyWithCount(1);
        result.set(ModComponents.PARTS, changed);
        return result;
    }

    private static ItemStack with(ItemStack piece, String shape) {
        ItemStack result = piece.copyWithCount(1);
        if (shape == null) {
            result.remove(ModComponents.SHAPE);
        } else {
            result.set(ModComponents.SHAPE, shape);
        }
        return result;
    }

    private static ItemStack addCape(ItemStack armour, ItemStack cape) {
        if (!(armour.getItem() instanceof ArmorItem item) || item.getType() != ArmorItem.Type.CHESTPLATE || armour.has(ModComponents.CAPE)) {
            return ItemStack.EMPTY;
        }
        ItemStack result = armour.copyWithCount(1);
        result.set(ModComponents.CAPE, DyedItemColor.getOrDefault(cape, PLAIN_CAPE) & 0xFFFFFF);
        return result;
    }

    private static ItemStack cape(int colour) {
        ItemStack cape = new ItemStack(ModItems.CAPE.get());
        if (colour != PLAIN_CAPE) {
            cape.set(DataComponents.DYED_COLOR, new DyedItemColor(colour, true));
        }
        return cape;
    }

    private static ItemStack strap(List<ItemStack> things) {
        if (RhyMods.isInstalled(RhyMods.BLACKSMITHING) || things.stream().filter(stack -> stack.is(LEATHERS)).count() != 1) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> pieces = things.stream().filter(stack -> !stack.is(LEATHERS)).toList();
        List<Part> parts = pieces.stream().map(Armour::piece).toList();
        boolean fits = !parts.isEmpty() && parts.stream().allMatch(part -> part != null && part.piece().armour == parts.getFirst().piece().armour)
                && parts.stream().map(Part::piece).distinct().count() == parts.size();
        return fits ? Armour.join(pieces) : ItemStack.EMPTY;
    }

    private static ItemStack mend(List<ItemStack> things) {
        ItemStack armour = things.stream().filter(stack -> !stack.is(LEATHERS)).findFirst().orElse(ItemStack.EMPTY);
        int leather = things.size() - 1;
        if (leather < 1 || things.stream().filter(stack -> stack.is(LEATHERS)).count() != leather || !armour.isDamaged() || !Armour.isMedium(armour)) {
            return ItemStack.EMPTY;
        }
        int third = (armour.getMaxDamage() + 2) / 3;
        // Not more leather than it needs.
        if (third * (leather - 1) >= armour.getDamageValue()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = armour.copyWithCount(1);
        result.setDamageValue(Math.max(armour.getDamageValue() - third * leather, 0));
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (kind == Kind.RESHAPE && stack.getItem() instanceof PatternItem) {
                remaining.set(i, stack.copyWithCount(1));
            } else if (kind == Kind.TAKE_CAPE && stack.has(ModComponents.CAPE)) {
                ItemStack armour = stack.copyWithCount(1);
                armour.remove(ModComponents.CAPE);
                remaining.set(i, armour);
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= (kind == Kind.TAKE_CAPE ? 1 : 2);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ARMOUR.get(kind).get();
    }
}
