package com.rhyslos.combat.armour;

import com.rhyslos.combat.registry.ModComponents;
import com.rhyslos.rhylib.shared.ArmourPieces;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Tells the Blacksmithing mod's anvil and armour stand about shapes and pieces. */
public final class ArmourMaker implements ArmourPieces.Maker {
    @Override
    public ArmorItem.Type slot(ItemStack piece) {
        Part part = Armour.piece(piece);
        return part == null ? null : part.piece().armour;
    }

    @Override
    public String name(ItemStack piece) {
        return Armour.piece(piece).piece().getSerializedName();
    }

    @Override
    public List<Component> missing(List<ItemStack> pieces) {
        List<Piece> there = pieces.stream().map(Armour::piece).map(Part::piece).toList();
        return Piece.of(there.getFirst().armour).stream().filter(piece -> !there.contains(piece)).<Component>map(piece -> Component.translatable("piece.rhys_combat." + piece.getSerializedName())).toList();
    }

    @Override
    public ItemStack join(List<ItemStack> pieces) {
        return Armour.join(pieces);
    }

    @Override
    public float share(ItemStack armour, String metal) {
        return Armour.share(armour, part -> part.metal().id().equals(metal));
    }

    @Override
    public List<Component> shapes(Player player, ItemStack piece) {
        Part part = Armour.piece(piece);
        if (part == null || part.kind() != Kind.PLATE || part.piece() == Piece.VISOR) {
            return List.of();
        }
        return Pattern.shapes(player, part.piece()).stream().map(shape -> Part.shapeName(part.piece(), shape)).toList();
    }

    @Override
    public void shape(Player player, ItemStack piece, int shape) {
        Part part = Armour.piece(piece);
        if (part != null && part.kind() == Kind.PLATE && part.piece() != Piece.VISOR && shape > 0) {
            List<String> shapes = Pattern.shapes(player, part.piece());
            if (shape < shapes.size()) {
                piece.set(ModComponents.SHAPE, shapes.get(shape));
            }
        }
    }
}
