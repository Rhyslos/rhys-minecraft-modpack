package com.rhyslos.combat.armour;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.registry.ModComponents;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** What loose pieces and finished armour are made of. It also knows the armour of Minecraft and the Blacksmithing mod, by name. */
public final class Armour {
    private static final Map<String, Piece> SMITHED = Map.of("skull_cap", Piece.HELMET, "visor", Piece.VISOR, "breastplate", Piece.BREASTPLATE, "pauldrons", Piece.PAULDRONS,
            "gauntlets", Piece.GAUNTLETS, "cuisses", Piece.CUISSES, "greaves", Piece.GREAVES, "sabatons", Piece.BOOTS);
    private static final Map<ArmorItem.Type, Float> SHARE = new EnumMap<>(Map.of(ArmorItem.Type.HELMET, 0.15F, ArmorItem.Type.CHESTPLATE, 0.4F, ArmorItem.Type.LEGGINGS, 0.3F, ArmorItem.Type.BOOTS, 0.15F));

    private Armour() {
    }

    /** A loose piece, or null for anything else. */
    public static Part piece(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        ModItems.Made made = ModItems.made(stack.getItem());
        if (made != null) {
            return made.piece() == null || stack.getItem() instanceof ArmorItem ? null : part(made.piece(), stack.getOrDefault(ModComponents.SHAPE, made.piece().basicShape(made.kind())), made.metal());
        }
        ArmourMetal metal = id.getNamespace().equals(RhyMods.BLACKSMITHING) ? ArmourMetal.startOf(id.getPath()) : null;
        Piece piece = metal == null ? null : SMITHED.get(id.getPath().substring(metal.id().length() + 1));
        return piece == null ? null : part(piece, stack.getOrDefault(ModComponents.SHAPE, piece.basicShape(Kind.PLATE)), metal);
    }

    private static Part part(Piece piece, String shape, ArmourMetal metal) {
        return new Part(piece, shape, metal);
    }

    /** Everything a suit of armour was put together from. Empty for anything that isn't made of metal. */
    public static List<Part> parts(ItemStack stack) {
        List<Part> known = stack.get(ModComponents.PARTS);
        if (known != null) {
            return known;
        }
        if (!(stack.getItem() instanceof ArmorItem armour)) {
            return List.of();
        }
        ModItems.Made made = ModItems.made(stack.getItem());
        if (made != null) {
            return made.piece() != null ? List.of(part(made.piece(), stack.getOrDefault(ModComponents.SHAPE, made.piece().basicShape(made.kind())), made.metal())) : whole(armour.getType(), made.kind(), made.metal());
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        boolean vanilla = id.getNamespace().equals("minecraft");
        if (!vanilla && !id.getNamespace().equals(RhyMods.BLACKSMITHING)) {
            return List.of();
        }
        if (vanilla && id.getPath().startsWith("chainmail_")) {
            return whole(armour.getType(), Kind.MAIL, ArmourMetal.IRON);
        }
        ArmourMetal metal = ArmourMetal.startOf(id.getPath());
        return metal == null ? List.of() : whole(armour.getType(), Kind.PLATE, metal);
    }

    private static List<Part> whole(ArmorItem.Type type, Kind kind, ArmourMetal metal) {
        return Piece.of(type).stream().filter(piece -> piece != Piece.VISOR || kind == Kind.PLATE).map(piece -> part(piece, piece.basicShape(kind), metal)).toList();
    }

    // Putting it together

    /** The finished armour, or nothing when the main piece isn't there. */
    public static ItemStack join(List<ItemStack> pieces) {
        List<Part> parts = new ArrayList<>(pieces.stream().map(Armour::piece).toList());
        if (parts.contains(null)) {
            return ItemStack.EMPTY;
        }
        parts.sort(Comparator.comparing(Part::piece));
        if (parts.isEmpty() || !parts.getFirst().piece().isMain()) {
            return ItemStack.EMPTY;
        }
        ItemStack armour = worn(parts.getFirst());
        if (armour.isEmpty() || !(armour.getItem() instanceof ArmorItem item)) {
            return ItemStack.EMPTY;
        }
        // Armour that's all the same is just that, so it stacks up with what's bought and found.
        if (!parts.equals(parts(armour))) {
            armour.set(ModComponents.PARTS, List.copyOf(parts));
            if (!sameButForShapes(parts, parts(new ItemStack(item)))) {
                setStrength(armour, item, parts);
            }
        }
        return armour;
    }

    private static boolean sameButForShapes(List<Part> parts, List<Part> whole) {
        if (parts.size() != whole.size()) {
            return false;
        }
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            Part other = whole.get(i);
            if (part.piece() != other.piece() || part.metal() != other.metal() || part.kind() != other.kind()) {
                return false;
            }
        }
        return true;
    }

    /** The kind and the metal of the main piece decide which item it becomes. */
    private static ItemStack worn(Part main) {
        ArmorItem.Type type = main.piece().armour;
        String metal = main.metal().id() + "_";
        for (ResourceLocation id : switch (main.kind()) {
            case MAIL -> List.of(Combat.id(metal + "chainmail_" + type.getName()));
            case LEATHER -> List.of(Combat.id(metal + "leather_" + type.getName()));
            case PLATE -> List.of(ResourceLocation.fromNamespaceAndPath(RhyMods.BLACKSMITHING, metal + type.getName()), ResourceLocation.withDefaultNamespace(metal + type.getName()));
        }) {
            if (BuiltInRegistries.ITEM.containsKey(id)) {
                return new ItemStack(BuiltInRegistries.ITEM.get(id));
            }
        }
        return ItemStack.EMPTY;
    }

    /** Each piece counts for its own share, in its own metal. */
    private static void setStrength(ItemStack armour, ArmorItem item, List<Part> parts) {
        double defence = 0;
        double toughness = 0;
        double life = 0;
        double share = 0;
        double knockback = 0;
        for (Part part : parts) {
            // A coif has nothing to strap a visor to, so it's the whole helmet.
            double counts = part.piece() == Piece.HELMET && part.kind() != Kind.PLATE ? 1 : part.piece().share;
            defence += counts * part.metal().defence(item.getType()) * part.kind().strength;
            toughness += counts * part.metal().toughness * (part.kind() == Kind.LEATHER ? 0.5 : 1);
            knockback += part.metal() == ArmourMetal.NETHERITE && part.kind() != Kind.LEATHER ? counts * 0.1 : 0;
            life += counts * part.metal().life;
            share += counts;
        }
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(item.getEquipmentSlot());
        // The same name as Minecraft's own, so it replaces it.
        ResourceLocation id = ResourceLocation.withDefaultNamespace("armor." + item.getType().getName());
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, half(defence), AttributeModifier.Operation.ADD_VALUE), slot)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, half(toughness), AttributeModifier.Operation.ADD_VALUE), slot);
        if (knockback > 0) {
            builder.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, Math.round(knockback * 100) / 100.0, AttributeModifier.Operation.ADD_VALUE), slot);
        }
        armour.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
        armour.set(DataComponents.MAX_DAMAGE, item.getType().getDurability((int) Math.round(life / share)));
    }

    private static double half(double number) {
        return Math.round(number * 2) / 2.0;
    }

    // What you're wearing

    /** Only leather with metal on it, without a single piece of plate or mail. */
    public static boolean isMedium(ItemStack stack) {
        List<Part> parts = parts(stack);
        return !parts.isEmpty() && parts.stream().allMatch(part -> part.kind() == Kind.LEATHER);
    }

    /** From 0 to 1, how much of the body is covered by this kind. */
    public static float covered(LivingEntity wearer, Kind kind) {
        float covered = 0;
        for (ItemStack stack : wearer.getArmorSlots()) {
            if (stack.getItem() instanceof ArmorItem armour) {
                covered += SHARE.getOrDefault(armour.getType(), 0F) * share(stack, kind);
            }
        }
        return covered;
    }

    /** From 0 to 1, how much of one suit is this kind. */
    public static float share(ItemStack stack, Kind kind) {
        float share = 0;
        for (Part part : parts(stack)) {
            if (part.kind() == kind) {
                share += part.piece() == Piece.HELMET && kind != Kind.PLATE ? 1 : part.piece().share;
            }
        }
        return Math.min(share, 1);
    }
}
