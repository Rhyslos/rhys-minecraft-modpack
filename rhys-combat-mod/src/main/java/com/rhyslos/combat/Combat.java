package com.rhyslos.combat;

import com.rhyslos.combat.archery.ArcheryEvents;
import com.rhyslos.combat.archery.Fletching;
import com.rhyslos.combat.archery.Quiver;
import com.rhyslos.combat.armour.ArmourEvents;
import com.rhyslos.combat.armour.ArmourMaker;
import com.rhyslos.combat.armour.Pattern;
import com.rhyslos.combat.registry.ModArmor;
import com.rhyslos.combat.registry.ModAttachments;
import com.rhyslos.combat.registry.ModComponents;
import com.rhyslos.combat.enemies.Swarm;
import com.rhyslos.combat.fight.Fight;
import com.rhyslos.combat.fight.FightMessage;
import com.rhyslos.combat.fight.SkeletonArms;
import com.rhyslos.combat.registry.ModEntities;
import com.rhyslos.combat.registry.ModItems;
import com.rhyslos.combat.registry.ModRecipes;
import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.rhylib.shared.ArmourPieces;
import com.rhyslos.rhylib.skills.Skills;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Combat.MOD_ID)
public class Combat {
    public static final String MOD_ID = RhyMods.COMBAT;
    /** Weapons that go through leaves when there's an enemy behind them. */
    public static final TagKey<Item> THROUGH_LEAVES = TagKey.create(Registries.ITEM, id("through_leaves"));

    public Combat(IEventBus modBus, ModContainer container) {
        ModComponents.COMPONENTS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModArmor.MATERIALS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, CombatConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, CombatClientConfig.SPEC);
        ArmourPieces.setMaker(new ArmourMaker());
        Skills.addPage(MOD_ID, "armour");
        CombatWiki.init();
        Quiver.init();
        Fight.init();
        modBus.addListener(FightMessage::register);
        modBus.addListener(NoExperience::hideMending);
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(() -> {
            ModItems.ARROWS.values().forEach(arrow -> DispenserBlock.registerProjectileBehavior(arrow.get()));
            ModItems.BOLTS.values().forEach(bolt -> DispenserBlock.registerProjectileBehavior(bolt.get()));
        }));
        NeoForge.EVENT_BUS.register(ArmourEvents.class);
        NeoForge.EVENT_BUS.register(Pattern.class);
        NeoForge.EVENT_BUS.register(ArcheryEvents.class);
        NeoForge.EVENT_BUS.register(Fletching.class);
        NeoForge.EVENT_BUS.register(Quiver.class);
        NeoForge.EVENT_BUS.register(Fight.class);
        NeoForge.EVENT_BUS.register(SkeletonArms.class);
        NeoForge.EVENT_BUS.register(Swarm.class);
        NeoForge.EVENT_BUS.register(NoExperience.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
