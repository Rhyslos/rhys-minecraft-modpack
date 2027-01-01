package com.rhyslos.combat.client;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.CombatClientConfig;
import com.rhyslos.combat.armour.Armour;
import com.rhyslos.combat.armour.ArmourMetal;
import com.rhyslos.combat.armour.ArmourRecipe;
import com.rhyslos.combat.armour.Kind;
import com.rhyslos.combat.armour.Part;
import com.rhyslos.combat.armour.Piece;
import com.rhyslos.combat.registry.ModComponents;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.rhylib.client.ArmourPreview;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

@EventBusSubscriber(modid = Combat.MOD_ID, value = Dist.CLIENT)
public final class CombatClient {
    private CombatClient() {
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ModItems.SHIELDS.values().forEach(shield -> ItemProperties.register(shield.get(), ResourceLocation.withDefaultNamespace("blocking"), (stack, level, holder, seed) -> holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1 : 0)));
        ArmourPreview.drawing = WornArmour::drawInMenu;
        ArmourPreview.drawsStands = CombatClientConfig.NEW_ARMOUR;
    }

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) ArmourShapes::load);
    }

    @SubscribeEvent
    public static void onLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Combat.id("stand_numbers"), StandNumbers::draw);
    }

    /** The pictures are grey where there's metal. */
    @SubscribeEvent
    public static void tintItems(RegisterColorHandlersEvent.Item event) {
        ModItems.MADE.forEach((name, made) -> {
            int metalLayer = made.kind() == Kind.LEATHER && !name.endsWith("_plates") ? 1 : 0;
            event.register((stack, layer) -> layer == metalLayer ? made.metal().colour : -1, ModItems.item(name));
        });
        ModItems.DAGGERS.forEach((metal, daggers) -> event.register((stack, layer) -> layer == 0 ? metal.colour : -1, daggers.get()));
        ModItems.SPEARS.forEach((metal, spear) -> event.register((stack, layer) -> layer == 0 ? metal.colour : -1, spear.get()));
        ModItems.BATTLE_AXES.forEach((metal, axe) -> event.register((stack, layer) -> layer == 0 ? metal.colour : -1, axe.get()));
        ModItems.SWORDS.forEach((metal, sword) -> event.register((stack, layer) -> layer == 0 ? metal.colour : -1, sword.get()));
        event.register((stack, layer) -> layer == 0 ? 0xFF000000 | DyedItemColor.getOrDefault(stack, ArmourRecipe.PLAIN_CAPE) : -1, ModItems.CAPE.get());
    }

    /** Only for the look armour has in normal Minecraft. */
    @SubscribeEvent
    public static void tintOldLook(RegisterClientExtensionsEvent event) {
        ModItems.SHIELDS.values().forEach(shield -> event.registerItem(ShieldRenderer.EXTENSIONS, shield.get()));
        ModItems.MADE.forEach((name, made) -> {
            if (ModItems.item(name) instanceof ArmorItem armour) {
                int tint = made.kind() == Kind.LEATHER ? 0xFF8A5A36 : made.metal().colour;
                event.registerItem(new IClientItemExtensions() {
                    @Override
                    public int getArmorLayerTintColor(ItemStack stack, LivingEntity wearer, ArmorMaterial.Layer layer, int index, int dye) {
                        return tint;
                    }
                }, armour);
            }
        });
    }

    @SubscribeEvent
    public static void onRender(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity wearer = event.getEntity();
        if (!(event.getRenderer().getModel() instanceof PlayerModel<?> model)) {
            return;
        }
        model.hat.visible &= !WornArmour.hides(wearer, EquipmentSlot.HEAD) || Armour.isMedium(wearer.getItemBySlot(EquipmentSlot.HEAD));
        if (WornArmour.hides(wearer, EquipmentSlot.CHEST, Piece.BREASTPLATE)) {
            model.jacket.visible = false;
        }
        if (WornArmour.hides(wearer, EquipmentSlot.CHEST, Piece.PAULDRONS, Piece.GAUNTLETS)) {
            model.leftSleeve.visible = false;
            model.rightSleeve.visible = false;
        }
        if (WornArmour.hides(wearer, EquipmentSlot.LEGS)) {
            model.leftPants.visible = false;
            model.rightPants.visible = false;
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> lines = event.getToolTip();
        Part piece = Armour.piece(stack);
        if (piece != null && piece.piece() != Piece.VISOR && !piece.shape().equals(piece.piece().basicShape(piece.kind()))) {
            lines.add(1, Part.shapeName(piece.piece(), piece.shape()).copy().withStyle(ChatFormatting.BLUE));
        }
        List<Part> parts = Armour.parts(stack);
        if (piece == null && (!(stack.getItem() instanceof ArmorItem) || parts.isEmpty())) {
            return;
        }
        int line = 1;
        if (stack.has(ModComponents.PARTS)) {
            for (Part part : parts) {
                lines.add(line++, Component.literal("- ").append(part.title()).withStyle(ChatFormatting.GRAY));
            }
        }
        if (stack.has(ModComponents.CAPE)) {
            lines.add(line++, Component.translatable("tooltip.rhys_combat.has_cape").withStyle(ChatFormatting.DARK_GREEN));
        }
        boolean mixed = parts.stream().map(Part::kind).distinct().count() > 1;
        Kind kind = piece != null ? piece.kind() : parts.getFirst().kind();
        lines.add(Component.translatable("kind.rhys_combat." + (mixed ? "mixed" : kind.id())).withStyle(ChatFormatting.DARK_AQUA));
        if (piece != null && !(stack.getItem() instanceof ArmorItem) && piece.metal() != ArmourMetal.GOLDEN && ModItems.made(stack.getItem()) != null) {
            lines.add(Component.translatable("tooltip.rhys_combat.strap").withStyle(ChatFormatting.GRAY));
        }
    }
}
