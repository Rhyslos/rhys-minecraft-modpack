package com.rhyslos.combat.registry;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.archery.ArrowKind;
import com.rhyslos.combat.archery.BowKind;
import com.rhyslos.combat.archery.CombatArrowItem;
import com.rhyslos.combat.archery.CombatBow;
import com.rhyslos.combat.archery.CombatCrossbow;
import com.rhyslos.combat.archery.CrossbowKind;
import com.rhyslos.combat.archery.QuiverItem;
import com.rhyslos.combat.armour.ArmourMetal;
import com.rhyslos.combat.fight.BattleAxe;
import com.rhyslos.combat.fight.Dagger;
import com.rhyslos.combat.fight.Spear;
import com.rhyslos.combat.fight.TwoHanded;
import com.rhyslos.combat.fight.TwoHandedSword;
import com.rhyslos.combat.armour.Kind;
import com.rhyslos.combat.armour.Pattern;
import com.rhyslos.combat.armour.PatternItem;
import com.rhyslos.combat.armour.Piece;
import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.combat.shield.CombatShield;
import com.rhyslos.combat.shield.ShieldKind;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Combat.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Combat.MOD_ID);

    /** What an item made in every metal is. The piece is null for materials and for finished armour made of several pieces. */
    public record Made(ArmourMetal metal, Kind kind, Piece piece) {
    }

    /** Everything that's made in every metal, by name. */
    public static final Map<String, Made> MADE = new LinkedHashMap<>();

    static {
        for (ArmourMetal metal : ArmourMetal.FOR_MAIL) {
            simple(metal, "rivets", Kind.MAIL, null);
            simple(metal, "mail", Kind.MAIL, null);
            armour(metal, "mail_coif", Kind.MAIL, Piece.HELMET, ArmorItem.Type.HELMET);
            simple(metal, "mail_shirt", Kind.MAIL, Piece.BREASTPLATE);
            simple(metal, "mail_sleeves", Kind.MAIL, Piece.PAULDRONS);
            simple(metal, "mail_gloves", Kind.MAIL, Piece.GAUNTLETS);
            simple(metal, "mail_leggings", Kind.MAIL, Piece.CUISSES);
            simple(metal, "mail_stockings", Kind.MAIL, Piece.GREAVES);
            armour(metal, "chainmail_chestplate", Kind.MAIL, null, ArmorItem.Type.CHESTPLATE);
            armour(metal, "chainmail_leggings", Kind.MAIL, null, ArmorItem.Type.LEGGINGS);
        }
        for (ArmourMetal metal : ArmourMetal.FOR_LEATHER) {
            simple(metal, "plates", Kind.LEATHER, null);
            armour(metal, "rangers_hood", Kind.LEATHER, Piece.HELMET, ArmorItem.Type.HELMET);
            simple(metal, "brigandine", Kind.LEATHER, Piece.BREASTPLATE);
            simple(metal, "archers_caps", Kind.LEATHER, Piece.PAULDRONS);
            simple(metal, "bracers", Kind.LEATHER, Piece.GAUNTLETS);
            simple(metal, "plated_trousers", Kind.LEATHER, Piece.CUISSES);
            simple(metal, "leg_wraps", Kind.LEATHER, Piece.GREAVES);
            armour(metal, "soft_boots", Kind.LEATHER, Piece.BOOTS, ArmorItem.Type.BOOTS);
            armour(metal, "leather_chestplate", Kind.LEATHER, null, ArmorItem.Type.CHESTPLATE);
            armour(metal, "leather_leggings", Kind.LEATHER, null, ArmorItem.Type.LEGGINGS);
        }
    }

    static {
        // The first test version had rhycorium here.
        MADE.keySet().stream().filter(name -> name.startsWith("dark_silver_")).forEach(name -> ITEMS.addAlias(Combat.id(name.replace("dark_silver_", "rhycorium_")), Combat.id(name)));
    }

    public static final Map<BowKind, DeferredItem<CombatBow>> BOWS = new EnumMap<>(BowKind.class);
    public static final Map<ArrowKind, DeferredItem<CombatArrowItem>> ARROWS = new EnumMap<>(ArrowKind.class);
    public static final Map<CrossbowKind, DeferredItem<CombatCrossbow>> CROSSBOWS = new EnumMap<>(CrossbowKind.class);
    public static final Map<ArrowKind, DeferredItem<CombatArrowItem>> BOLTS = new EnumMap<>(ArrowKind.class);

    static {
        for (BowKind kind : BowKind.values()) {
            BOWS.put(kind, ITEMS.register(kind.id(), () -> new CombatBow(kind)));
        }
        for (ArrowKind kind : ArrowKind.ARROWS) {
            ARROWS.put(kind, ITEMS.register(kind.id(), () -> new CombatArrowItem(kind, false)));
        }
        for (CrossbowKind kind : CrossbowKind.values()) {
            CROSSBOWS.put(kind, ITEMS.register(kind.id(), () -> new CombatCrossbow(kind)));
        }
        for (ArrowKind kind : List.of(ArrowKind.FLINT, ArrowKind.HUNTING, ArrowKind.BODKIN, ArrowKind.FIRE)) {
            BOLTS.put(kind, ITEMS.register(kind.bolt(), () -> new CombatArrowItem(kind, true)));
        }
    }

    public static final Map<ArmourMetal, DeferredItem<TwoHandedSword>> SWORDS = new EnumMap<>(ArmourMetal.class);
    public static final Map<ArmourMetal, DeferredItem<Dagger>> DAGGERS = new EnumMap<>(ArmourMetal.class);
    public static final Map<ShieldKind, DeferredItem<CombatShield>> SHIELDS = new EnumMap<>(ShieldKind.class);
    public static final Map<ArmourMetal, DeferredItem<Spear>> SPEARS = new EnumMap<>(ArmourMetal.class);
    public static final Map<ArmourMetal, DeferredItem<BattleAxe>> BATTLE_AXES = new EnumMap<>(ArmourMetal.class);

    static {
        for (ShieldKind kind : ShieldKind.values()) {
            SHIELDS.put(kind, ITEMS.register(kind.id(), () -> new CombatShield(kind)));
        }
        for (ArmourMetal metal : ArmourMetal.FOR_MAIL) {
            SWORDS.put(metal, ITEMS.register(metal.id() + "_two_handed_sword", () -> new TwoHandedSword(metal)));
            SPEARS.put(metal, ITEMS.register(metal.id() + "_spear", () -> new Spear(metal)));
            DAGGERS.put(metal, ITEMS.register(metal.id() + "_dagger", () -> new Dagger(metal)));
            BATTLE_AXES.put(metal, ITEMS.register(metal.id() + "_battle_axe", () -> new BattleAxe(metal)));
        }
    }

    public static final DeferredItem<QuiverItem> SMALL_QUIVER = ITEMS.register("small_quiver", () -> new QuiverItem(false, 32));
    public static final DeferredItem<QuiverItem> LARGE_QUIVER = ITEMS.register("large_quiver", () -> new QuiverItem(true, 64));
    public static final DeferredItem<Item> ARROW_SHAFT = ITEMS.registerSimpleItem("arrow_shaft");
    public static final DeferredItem<Item> FEATHER_FLETCHING = ITEMS.registerSimpleItem("feather_fletching");
    public static final DeferredItem<Item> PARCHMENT_FLETCHING = ITEMS.registerSimpleItem("parchment_fletching");
    public static final DeferredItem<Item> FLINT_ARROWHEAD = ITEMS.registerSimpleItem("flint_arrowhead");
    public static final DeferredItem<Item> HUNTING_ARROWHEAD = ITEMS.registerSimpleItem("hunting_arrowhead");
    public static final DeferredItem<Item> BODKIN_ARROWHEAD = ITEMS.registerSimpleItem("bodkin_arrowhead");
    public static final DeferredItem<Item> FIRE_ARROWHEAD = ITEMS.registerSimpleItem("fire_arrowhead");
    /** Sinew and the strings need the Survival mod, which has the rack to dry it on. */
    public static final DeferredItem<Item> SINEW = ITEMS.registerSimpleItem("sinew");
    public static final DeferredItem<Item> DRIED_SINEW = ITEMS.registerSimpleItem("dried_sinew");
    public static final DeferredItem<Item> SINEW_STRING = ITEMS.registerSimpleItem("sinew_string");
    public static final DeferredItem<Item> SILK_STRING = ITEMS.registerSimpleItem("silk_string");
    public static final DeferredItem<Item> BOLT_SHAFT = ITEMS.registerSimpleItem("bolt_shaft");
    public static final DeferredItem<Item> BOLT_FLETCHING = ITEMS.registerSimpleItem("bolt_fletching");
    public static final DeferredItem<Item> IRON_TRIGGER = ITEMS.registerSimpleItem("iron_trigger");
    public static final DeferredItem<Item> BOW_GRIP = ITEMS.registerSimpleItem("bow_grip");

    public static final DeferredItem<Item> CAPE = ITEMS.registerSimpleItem("cape", new Item.Properties().stacksTo(1));
    public static final Map<Pattern, DeferredItem<PatternItem>> PATTERNS = new EnumMap<>(Pattern.class);

    static {
        for (Pattern pattern : Pattern.values()) {
            PATTERNS.put(pattern, ITEMS.register(pattern.id() + "_pattern", () -> new PatternItem(pattern)));
        }
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rhys_combat"))
            .icon(() -> new ItemStack(item("steel_mail_coif")))
            .displayItems((parameters, output) -> ITEMS.getEntries().stream().map(DeferredHolder::get).filter(ModItems::canBeMade).forEach(output::accept))
            .build());

    private ModItems() {
    }

    /** The metals Minecraft has itself. */
    private static final Set<ArmourMetal> WITHOUT_SMITHING = Set.of(ArmourMetal.COPPER, ArmourMetal.IRON, ArmourMetal.NETHERITE);

    public static Item ingot(ArmourMetal metal) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(WITHOUT_SMITHING.contains(metal) ? "minecraft" : RhyMods.BLACKSMITHING, metal.id() + "_ingot"));
    }

    public static Item item(String name) {
        return BuiltInRegistries.ITEM.get(Combat.id(name));
    }

    /** What one of our items is, or null when it isn't made in different metals. */
    public static Made made(Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals(Combat.MOD_ID) ? MADE.get(id.getPath()) : null;
    }

    /** Without the Blacksmithing mod there's no bronze, steel and so on. */
    public static boolean canBeMade(Item item) {
        if (item == SINEW.get() || item == DRIED_SINEW.get() || item == SINEW_STRING.get()) {
            return RhyMods.isInstalled(RhyMods.SURVIVAL);
        }
        if (item instanceof TwoHanded weapon) {
            return RhyMods.isInstalled(RhyMods.BLACKSMITHING) || WITHOUT_SMITHING.contains(weapon.metal());
        }
        if (item instanceof Dagger dagger) {
            return RhyMods.isInstalled(RhyMods.BLACKSMITHING) || WITHOUT_SMITHING.contains(dagger.metal());
        }
        Made made = made(item);
        return made == null || RhyMods.isInstalled(RhyMods.BLACKSMITHING) || WITHOUT_SMITHING.contains(made.metal);
    }

    private static Item.Properties properties(ArmourMetal metal) {
        return metal.isFireproof() ? new Item.Properties().fireResistant() : new Item.Properties();
    }

    private static void simple(ArmourMetal metal, String name, Kind kind, Piece piece) {
        MADE.put(metal.id() + "_" + name, new Made(metal, kind, piece));
        ITEMS.registerSimpleItem(metal.id() + "_" + name, properties(metal));
    }

    private static void armour(ArmourMetal metal, String name, Kind kind, Piece piece, ArmorItem.Type type) {
        MADE.put(metal.id() + "_" + name, new Made(metal, kind, piece));
        var material = (kind == Kind.MAIL ? ModArmor.MAIL : ModArmor.LEATHER).get(metal);
        ITEMS.register(metal.id() + "_" + name, () -> new ArmorItem(material, type, properties(metal).durability(type.getDurability(metal.life))));
    }
}
