package com.rhyslos.blacksmithing.metal;

import com.mojang.serialization.Codec;
import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.registry.ModComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;

import java.util.Locale;

/** How well a piece was smithed. */
public enum Quality implements StringRepresentable {
    CRUDE(0.8F, 0.95F, -0.5F), PLAIN(1, 1, 0), FINE(1.2F, 1.07F, 0.5F), MASTERWORK(1.4F, 1.15F, 1);

    public static final Codec<Quality> CODEC = StringRepresentable.fromEnum(Quality::values);
    public static final StreamCodec<ByteBuf, Quality> STREAM_CODEC = ByteBufCodecs.idMapper(ByIdMap.continuous(Quality::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP), Quality::ordinal);

    /** Hits this good on average make a masterwork. */
    public static final float PERFECT = 0.88F;

    private final float life;
    private final float speed;
    private final float strength;

    Quality(float life, float speed, float strength) {
        this.life = life;
        this.speed = speed;
        this.strength = strength;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Quality of(ItemStack stack) {
        return stack.getOrDefault(ModComponents.QUALITY, PLAIN);
    }

    /** From 0 to 1, how close the hits were on average. */
    public static Quality fromHits(float average) {
        return average >= PERFECT ? MASTERWORK : average >= 0.68F ? FINE : average >= 0.35F ? PLAIN : CRUDE;
    }

    public Quality worse() {
        return values()[Math.max(ordinal() - 1, 0)];
    }

    /** Makes finished gear better or worse. */
    public void applyTo(ItemStack gear) {
        gear.set(ModComponents.QUALITY, this);
        if (this == PLAIN) {
            return;
        }
        gear.set(DataComponents.MAX_DAMAGE, Math.round(gear.getMaxDamage() * life));
        Tool tool = gear.get(DataComponents.TOOL);
        if (tool != null) {
            gear.set(DataComponents.TOOL, new Tool(tool.rules().stream().map(rule -> new Tool.Rule(rule.blocks(), rule.speed().map(old -> old * speed), rule.correctForDrops())).toList(),
                    tool.defaultMiningSpeed(), tool.damagePerBlock()));
        }
        ItemAttributeModifiers modifiers = gear.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (modifiers.modifiers().isEmpty()) {
            modifiers = gear.getItem().getDefaultAttributeModifiers(gear);
        }
        if (gear.getItem() instanceof ArmorItem armour) {
            if (strength > 0) {
                AttributeModifier tougher = new AttributeModifier(Blacksmithing.id("quality_" + armour.getType().getName()), strength, AttributeModifier.Operation.ADD_VALUE);
                gear.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.withModifierAdded(Attributes.ARMOR_TOUGHNESS, tougher, EquipmentSlotGroup.bySlot(armour.getEquipmentSlot())));
            }
        } else {
            AttributeModifier sharper = new AttributeModifier(Blacksmithing.id("quality"), strength, AttributeModifier.Operation.ADD_VALUE);
            gear.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.withModifierAdded(Attributes.ATTACK_DAMAGE, sharper, EquipmentSlotGroup.MAINHAND));
        }
    }
}
