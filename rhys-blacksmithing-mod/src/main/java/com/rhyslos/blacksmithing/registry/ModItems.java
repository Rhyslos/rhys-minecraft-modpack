package com.rhyslos.blacksmithing.registry;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.arrow.ExplosiveArrowItem;
import com.rhyslos.blacksmithing.arrow.SilverArrowItem;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.smithing.FailedWorkItem;
import com.rhyslos.blacksmithing.smithing.TongsItem;
import com.rhyslos.blacksmithing.smithing.UnfinishedArmourItem;
import com.rhyslos.blacksmithing.smithing.UnfinishedPieceItem;
import com.rhyslos.rhylib.RhyMods;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Blacksmithing.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Blacksmithing.MOD_ID);

    public static final DeferredItem<Item> RAW_COPPER_NUGGET = ITEMS.registerSimpleItem("raw_copper_nugget");
    public static final DeferredItem<Item> RAW_TIN_NUGGET = ITEMS.registerSimpleItem("raw_tin_nugget");
    public static final DeferredItem<Item> RAW_IRON_NUGGET = ITEMS.registerSimpleItem("raw_iron_nugget");
    public static final DeferredItem<Item> RAW_GOLD_NUGGET = ITEMS.registerSimpleItem("raw_gold_nugget");
    public static final DeferredItem<Item> RAW_MITHRIL_NUGGET = ITEMS.registerSimpleItem("raw_mithril_nugget");
    public static final DeferredItem<Item> RAW_SINANITE_NUGGET = ITEMS.registerSimpleItem("raw_sinanite_nugget");
    public static final DeferredItem<Item> RAW_SILVER_NUGGET = ITEMS.registerSimpleItem("raw_silver_nugget");
    public static final DeferredItem<Item> TIN_INGOT = ITEMS.registerSimpleItem("tin_ingot");
    public static final DeferredItem<Item> BRONZE_INGOT = ITEMS.registerSimpleItem("bronze_ingot");
    public static final DeferredItem<Item> STEEL_INGOT = ITEMS.registerSimpleItem("steel_ingot");
    public static final DeferredItem<Item> MITHRIL_INGOT = ITEMS.registerSimpleItem("mithril_ingot", new Item.Properties().fireResistant());
    public static final DeferredItem<Item> SINANITE_INGOT = ITEMS.registerSimpleItem("sinanite_ingot", new Item.Properties().fireResistant());
    public static final DeferredItem<Item> SILVER_INGOT = ITEMS.registerSimpleItem("silver_ingot");
    public static final DeferredItem<Item> DARK_SILVER_INGOT = ITEMS.registerSimpleItem("dark_silver_ingot");
    public static final DeferredItem<Item> BLACK_STEEL_INGOT = ITEMS.registerSimpleItem("black_steel_ingot");

    /** Burns four times as long as coal. */
    public static final DeferredItem<Item> RHYCORIUM = ITEMS.registerSimpleItem("rhycorium");
    /** For the foundry. Only this gets it hot enough for the top metals. */
    public static final DeferredItem<Item> RHYCORIUM_BRIQUETTE = ITEMS.registerSimpleItem("rhycorium_briquette");
    /** Burns as briefly as coal, but three times as fast. */
    public static final DeferredItem<Item> BLAZING_RHYCORIUM = ITEMS.registerSimpleItem("blazing_rhycorium");
    public static final DeferredItem<Item> EXPLOSIVE_ARROWHEAD = ITEMS.registerSimpleItem("explosive_arrowhead");
    public static final DeferredItem<ExplosiveArrowItem> EXPLOSIVE_ARROW = ITEMS.registerItem("explosive_arrow", ExplosiveArrowItem::new);
    public static final DeferredItem<Item> SILVER_ARROWHEAD = ITEMS.registerSimpleItem("silver_arrowhead");
    public static final DeferredItem<SilverArrowItem> SILVER_ARROW = ITEMS.registerItem("silver_arrow", SilverArrowItem::new);

    public static final DeferredItem<Item> SMITHING_HAMMER = ITEMS.registerSimpleItem("smithing_hammer", new Item.Properties().durability(400));
    public static final DeferredItem<TongsItem> TONGS = ITEMS.registerItem("tongs", TongsItem::new, new Item.Properties().stacksTo(1));
    /** Metal you've started on, taken off the anvil. */
    public static final DeferredItem<Item> UNFINISHED_PIECE = ITEMS.registerItem("unfinished_piece", UnfinishedPieceItem::new, new Item.Properties().stacksTo(1));
    /** Pieces of armour hanging on an armour stand. */
    public static final DeferredItem<UnfinishedArmourItem> UNFINISHED_ARMOUR = ITEMS.registerItem("unfinished_armour", UnfinishedArmourItem::new, new Item.Properties().stacksTo(1));
    /** What a failed attempt leaves behind. */
    public static final DeferredItem<FailedWorkItem> FAILED_METALWORK = ITEMS.registerItem("failed_metalwork", FailedWorkItem::new);
    public static final DeferredItem<Item> INGOT_MOULD = ITEMS.registerSimpleItem("ingot_mould", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> NAILS = ITEMS.registerSimpleItem("nails");
    public static final DeferredItem<Item> LEATHER_STRAPS = ITEMS.registerSimpleItem("leather_straps");
    public static final DeferredItem<Item> COOLING_INLAY = ITEMS.registerSimpleItem("cooling_inlay");

    // Iron is 250 uses, speed 6 and 2 damage. Netherite is 2031, 9 and 4.
    private static final Tier COPPER = new SimpleTier(BlockTags.INCORRECT_FOR_STONE_TOOL, 160, 4.5F, 1, 8, () -> Ingredient.of(Metal.COPPER.ingot()));
    private static final Tier BRONZE = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 230, 5.7F, 2, 12, () -> Ingredient.of(Metal.BRONZE.ingot()));
    private static final Tier STEEL = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 900, 7.5F, 3, 12, () -> Ingredient.of(Metal.STEEL.ingot()));
    private static final Tier MITHRIL = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2800, 10, 4, 18, () -> Ingredient.of(Metal.MITHRIL.ingot()));
    private static final Tier SINANITE = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 7000, 9, 4, 12, () -> Ingredient.of(Metal.SINANITE.ingot()));
    /** A little faster than iron, but it wears out sooner. */
    private static final Tier SILVER = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 200, 6.5F, 2, 16, () -> Ingredient.of(Metal.SILVER.ingot()));
    private static final Tier BLACK_STEEL = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1000, 7.5F, 3.5F, 12, () -> Ingredient.of(Metal.BLACK_STEEL.ingot()));

    static {
        for (Metal metal : Metal.values()) {
            for (Shape part : Shape.PARTS) {
                if (metal.makes(part)) {
                    ITEMS.registerSimpleItem(metal.id() + "_" + part.id(), metal.isFireproof() ? new Item.Properties().fireResistant() : new Item.Properties());
                }
            }
        }
        gear(Metal.COPPER, COPPER, ModArmor.COPPER, 11);
        gear(Metal.BRONZE, BRONZE, ModArmor.BRONZE, 14);
        gear(Metal.STEEL, STEEL, ModArmor.STEEL, 26);
        gear(Metal.MITHRIL, MITHRIL, ModArmor.MITHRIL, 45);
        gear(Metal.SINANITE, SINANITE, ModArmor.SINANITE, 110);
        gear(Metal.SILVER, SILVER, ModArmor.SILVER, 13);
        sword(Metal.BLACK_STEEL, BLACK_STEEL);
        armour(Metal.BLACK_STEEL, ModArmor.BLACK_STEEL, 28);
        for (var block : ModBlocks.BLOCKS.getEntries()) {
            ITEMS.registerSimpleBlockItem(block);
        }
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rhys_blacksmithing"))
            .icon(() -> SMITHING_HAMMER.get().getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().stream().filter(item -> item.get() != UNFINISHED_PIECE.get() && item.get() != UNFINISHED_ARMOUR.get() && !isHead(item.get()) && !isUseless(item.get())).forEach(item -> output.accept(item.get())))
            .build());

    private ModItems() {
    }

    /** Only the shape of a tool on the anvil. Nobody can hold one by itself. */
    private static boolean isHead(Item item) {
        Shape shape = Shape.of(item.getDefaultInstance());
        return shape != null && shape.armour() == null;
    }

    /** Dark silver is only for the Combat mod. */
    public static boolean isUseless(Item item) {
        return !RhyMods.isInstalled(RhyMods.COMBAT) && (item == DARK_SILVER_INGOT.get() || item == ModBlocks.DARK_SILVER_BLOCK.asItem());
    }

    private static void gear(Metal metal, Tier tier, Holder<ArmorMaterial> armour, int armourLife) {
        String id = metal.id();
        ITEMS.register(id + "_pickaxe", () -> new PickaxeItem(tier, properties(metal).attributes(PickaxeItem.createAttributes(tier, 1, -2.8F))));
        ITEMS.register(id + "_axe", () -> new AxeItem(tier, properties(metal).attributes(AxeItem.createAttributes(tier, 6, -3.1F))));
        ITEMS.register(id + "_shovel", () -> new ShovelItem(tier, properties(metal).attributes(ShovelItem.createAttributes(tier, 1.5F, -3))));
        ITEMS.register(id + "_hoe", () -> new HoeItem(tier, properties(metal).attributes(HoeItem.createAttributes(tier, -2, -1))));
        sword(metal, tier);
        armour(metal, armour, armourLife);
    }

    private static void sword(Metal metal, Tier tier) {
        ITEMS.register(metal.id() + "_sword", () -> new SwordItem(tier, properties(metal).attributes(SwordItem.createAttributes(tier, 3, -2.4F))));
    }

    private static void armour(Metal metal, Holder<ArmorMaterial> armour, int armourLife) {
        for (ArmorItem.Type type : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
            ITEMS.register(metal.id() + "_" + type.getName(), () -> new ArmorItem(armour, type, properties(metal).durability(type.getDurability(armourLife))));
        }
    }

    private static Item.Properties properties(Metal metal) {
        return metal.isFireproof() ? new Item.Properties().fireResistant() : new Item.Properties();
    }
}
