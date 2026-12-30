package com.rhyslos.blacksmithing.smithing;

import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Quality;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModMenus;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.shared.WaterPower;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Hammering hot metal into a shape with good timing, and repairing gear with the same metal. */
public class SmithingMenu extends AbstractContainerMenu {
    public static final ResourceLocation START = Blacksmithing.id("start_piece");
    public static final ResourceLocation HIT = Blacksmithing.id("hit");
    public static final ResourceLocation REPAIR = Blacksmithing.id("repair");
    /** Good enough for a flat stone. An iron anvil needs a real smithing hammer. */
    public static final TagKey<Item> CRUDE_HAMMERS = TagKey.create(Registries.ITEM, Blacksmithing.id("crude_hammers"));
    public static final TagKey<Item> HAMMERS = TagKey.create(Registries.ITEM, Blacksmithing.id("hammers"));

    public enum Station {
        FLAT_STONE, IRON_ANVIL, WATER_HAMMER
    }

    private static final int METAL = 0;
    private static final int GEAR = 1;
    private static final int FIRST_INVENTORY = 2;

    private final Player player;
    private final ContainerLevelAccess access;
    private final Container table = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    /** The station, the shape being made (or -1), hits left, and time left out of 100. */
    private final ContainerData data = new SimpleContainerData(4);

    // Only used on the server.
    private Metal working;
    private float accuracy;
    private long deadline;

    public SmithingMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL, Station.FLAT_STONE);
    }

    public SmithingMenu(int id, Inventory inventory, ContainerLevelAccess access, Station station) {
        super(ModMenus.SMITHING.get(), id);
        this.player = inventory.player;
        this.access = access;
        data.set(0, station.ordinal());
        data.set(1, -1);
        addSlot(new Slot(table, METAL, 17, 24) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Metal.ofIngot(stack) != null;
            }
        });
        addSlot(new Slot(table, GEAR, 17, 56) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.isDamaged() && Metal.ofGear(stack) != null;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 98 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 156));
        }
        addDataSlots(data);
    }

    public static void open(Player player, Level level, BlockPos pos, Station station) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new SmithingMenu(id, inventory, ContainerLevelAccess.create(level, pos), station), level.getBlockState(pos).getBlock().getName()));
    }

    public static void init() {
        PlayerActions.handle(START, (player, shape) -> {
            if (player.containerMenu instanceof SmithingMenu menu && shape >= 0 && shape < Shape.values().length) {
                menu.start(Shape.values()[shape]);
            }
        });
        PlayerActions.handle(HIT, (player, accuracy) -> {
            if (player.containerMenu instanceof SmithingMenu menu) {
                menu.hit(Math.clamp(accuracy, 0, 100) / 100F);
            }
        });
        PlayerActions.handle(REPAIR, (player, nothing) -> {
            if (player.containerMenu instanceof SmithingMenu menu) {
                menu.repair();
            }
        });
    }

    // What the screen shows

    public Station station() {
        return Station.values()[Math.clamp(data.get(0), 0, 2)];
    }

    public Shape shape() {
        return data.get(1) < 0 ? null : Shape.values()[data.get(1)];
    }

    public int hitsLeft() {
        return data.get(2);
    }

    public int timeLeft() {
        return data.get(3);
    }

    private boolean hasHammer() {
        TagKey<Item> hammers = station() == Station.FLAT_STONE ? CRUDE_HAMMERS : HAMMERS;
        return station() == Station.WATER_HAMMER || player.getInventory().contains(stack -> stack.is(hammers));
    }

    /** Why nothing can be made right now, as the end of a language key. Null when all is well. */
    public String problem() {
        ItemStack stack = table.getItem(METAL);
        Metal metal = Metal.ofIngot(stack);
        if (metal == null) {
            return "put_in_hot_metal";
        }
        if (!hasHammer()) {
            return station() == Station.FLAT_STONE ? "needs_mallet" : "needs_hammer";
        }
        if (metal.needsAnvil && station() == Station.FLAT_STONE) {
            return "needs_iron_anvil";
        }
        return Hot.isHot(stack) ? null : "not_hot";
    }

    public boolean canMake(Shape shape) {
        ItemStack stack = table.getItem(METAL);
        Metal metal = Metal.ofIngot(stack);
        return problem() == null && stack.getCount() >= shape.cost && !shape.made(metal).isEmpty();
    }

    public Metal metal() {
        return Metal.ofIngot(table.getItem(METAL));
    }

    /** Each ingot of the same metal fixes a third of it. */
    public int repairCost() {
        ItemStack gear = table.getItem(GEAR);
        Metal metal = Metal.ofGear(gear);
        if (metal == null || !gear.isDamaged() || metal != metal() || metal.needsAnvil && station() == Station.FLAT_STONE) {
            return 0;
        }
        return Math.min((int) Math.ceil(gear.getDamageValue() / (gear.getMaxDamage() / 3.0)), table.getItem(METAL).getCount());
    }

    // What the server does

    public void start(Shape shape) {
        if (shape() != null || !canMake(shape)) {
            return;
        }
        Metal metal = metal();
        if (station() == Station.WATER_HAMMER) {
            if (!access.evaluate(WaterPower::isPowered, false)) {
                player.displayClientMessage(Component.translatable("message.rhys_blacksmithing.needs_water_wheel"), true);
                return;
            }
            // Quick and even, but a machine has no feeling for it.
            int times = table.getItem(METAL).getCount() / shape.cost;
            table.getItem(METAL).shrink(times * shape.cost);
            for (int i = 0; i < times; i++) {
                give(finished(shape, metal, Quality.PLAIN));
            }
            sound(0.7F);
            table.setChanged();
            return;
        }
        // Set the clock first, because taking the ingots checks whether the time is up.
        deadline = player.level().getGameTime() + BlacksmithingConfig.HAMMER_SECONDS.get() * 20L;
        accuracy = 0;
        data.set(1, shape.ordinal());
        data.set(2, BlacksmithingConfig.HITS.get());
        data.set(3, 100);
        working = metal;
        table.getItem(METAL).shrink(shape.cost);
        table.setChanged();
    }

    /** @param close 1 when the timing was perfect */
    public void hit(float close) {
        Shape shape = shape();
        if (shape == null || working == null) {
            return;
        }
        accuracy += close;
        data.set(2, data.get(2) - 1);
        sound(0.8F + close * 0.5F);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(station() == Station.FLAT_STONE ? CRUDE_HAMMERS : HAMMERS)) {
                stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                break;
            }
        }
        if (data.get(2) <= 0) {
            give(finished(shape, working, Quality.fromHits(accuracy / BlacksmithingConfig.HITS.get())));
            working = null;
            data.set(1, -1);
        }
    }

    private ItemStack finished(Shape shape, Metal metal, Quality quality) {
        ItemStack made = shape.made(metal);
        if (shape.isPart()) {
            made.set(ModComponents.QUALITY, quality);
            Hot.heat(made, player.level());
        }
        return made;
    }

    private void giveUp() {
        if (working != null) {
            give(new ItemStack(working.ingot(), shape().cost));
            working = null;
            data.set(1, -1);
        }
    }

    public void repair() {
        int cost = repairCost();
        if (cost == 0 || !hasHammer()) {
            return;
        }
        ItemStack gear = table.getItem(GEAR);
        gear.setDamageValue(Math.max(gear.getDamageValue() - (int) Math.ceil(gear.getMaxDamage() / 3.0) * cost, 0));
        table.getItem(METAL).shrink(cost);
        table.setChanged();
        sound(1);
    }

    private void sound(float pitch) {
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, pitch + 0.3F));
    }

    private void give(ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    @Override
    public void broadcastChanges() {
        if (working != null && player instanceof ServerPlayer) {
            long left = deadline - player.level().getGameTime();
            data.set(3, (int) Math.max(left * 100 / (BlacksmithingConfig.HAMMER_SECONDS.get() * 20L), 0));
            if (left <= 0) {
                giveUp();
                player.displayClientMessage(Component.translatable("message.rhys_blacksmithing.too_cold"), true);
            }
        }
        // Metal on the anvil cools down as well.
        if (player instanceof ServerPlayer) {
            Hot.coolDown(table.getItem(METAL), player.level());
        }
        super.broadcastChanges();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer) {
            giveUp();
            clearContainer(player, table);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!(index < FIRST_INVENTORY ? moveItemStackTo(stack, FIRST_INVENTORY, slots.size(), true) : moveItemStackTo(stack, 0, FIRST_INVENTORY, false))) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> !level.getBlockState(pos).isAir() && player.canInteractWithBlock(pos, 4), true);
    }
}
