package com.rhyslos.blacksmithing.smithing;

import com.rhyslos.blacksmithing.Blacksmithing;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The water-powered hammer. It shapes and repairs by itself, but it has no feeling for it. */
public class SmithingMenu extends AbstractContainerMenu {
    public static final ResourceLocation START = Blacksmithing.id("start_piece");
    public static final ResourceLocation REPAIR = Blacksmithing.id("repair");
    /** Good enough for a flat stone. An iron anvil needs a real smithing hammer. */
    public static final TagKey<Item> CRUDE_HAMMERS = TagKey.create(Registries.ITEM, Blacksmithing.id("crude_hammers"));
    public static final TagKey<Item> HAMMERS = TagKey.create(Registries.ITEM, Blacksmithing.id("hammers"));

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
    public SmithingMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public SmithingMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.SMITHING.get(), id);
        this.player = inventory.player;
        this.access = access;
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
    }

    public static void open(Player player, Level level, BlockPos pos) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new SmithingMenu(id, inventory, ContainerLevelAccess.create(level, pos)), level.getBlockState(pos).getBlock().getName()));
    }

    public static void init() {
        PlayerActions.handle(START, (player, shape) -> {
            if (player.containerMenu instanceof SmithingMenu menu && shape >= 0 && shape < Shape.values().length) {
                menu.start(Shape.values()[shape]);
            }
        });
        PlayerActions.handle(REPAIR, (player, nothing) -> {
            if (player.containerMenu instanceof SmithingMenu menu) {
                menu.repair();
            }
        });
    }

    // What the screen shows

    /** Why nothing can be made right now, as the end of a language key. Null when all is well. */
    public String problem() {
        ItemStack stack = table.getItem(METAL);
        Metal metal = Metal.ofIngot(stack);
        if (metal == null) {
            return "put_in_hot_metal";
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
        if (metal == null || !gear.isDamaged() || metal != metal() || !Hot.isHot(table.getItem(METAL))) {
            return 0;
        }
        return Math.min((int) Math.ceil(gear.getDamageValue() / (gear.getMaxDamage() / 3.0)), table.getItem(METAL).getCount());
    }

    // What the server does

    public void start(Shape shape) {
        if (!canMake(shape)) {
            return;
        }
        if (!hasPower()) {
            return;
        }
        Metal metal = metal();
        int times = table.getItem(METAL).getCount() / shape.cost;
        table.getItem(METAL).shrink(times * shape.cost);
        for (int i = 0; i < times; i++) {
            give(finished(shape, metal));
        }
        sound(0.7F);
        table.setChanged();
    }

    private boolean hasPower() {
        boolean powered = access.evaluate(WaterPower::isPowered, false);
        if (!powered) {
            player.displayClientMessage(Component.translatable("message.rhys_blacksmithing.needs_water_wheel"), true);
        }
        return powered;
    }

    private ItemStack finished(Shape shape, Metal metal) {
        ItemStack made = shape.made(metal);
        if (shape.isPart()) {
            made.set(ModComponents.QUALITY, Quality.PLAIN);
            Hot.heat(made, player.level());
        }
        return made;
    }

    public void repair() {
        int cost = repairCost();
        if (cost == 0 || !hasPower()) {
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
        // Metal in here cools down as well.
        if (player instanceof ServerPlayer) {
            Hot.coolDown(table.getItem(METAL), player.level());
        }
        super.broadcastChanges();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer) {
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
