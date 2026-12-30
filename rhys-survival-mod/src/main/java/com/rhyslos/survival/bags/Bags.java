package com.rhyslos.survival.bags;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.network.PlayerLooks;
import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** The two extra slots every player has: one for a backpack and one for a pouch. */
public class Bags {
    public static final Codec<Bags> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.fieldOf("backpack").forGetter(bags -> bags.backpack),
            ItemStack.OPTIONAL_CODEC.fieldOf("pouch").forGetter(bags -> bags.pouch)
    ).apply(instance, Bags::new));

    public static final ResourceLocation OPEN = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "open_bags");
    /** 1 when wearing a backpack, so others can see it. */
    public static final ResourceLocation LOOK = ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "backpack");

    public enum Kind {
        BACKPACK(4), POUCH(2);

        public final int rows;

        Kind(int rows) {
            this.rows = rows;
        }
    }

    private ItemStack backpack;
    private ItemStack pouch;

    public Bags(ItemStack backpack, ItemStack pouch) {
        this.backpack = backpack;
        this.pouch = pouch;
    }

    public ItemStack get(Kind kind) {
        return kind == Kind.BACKPACK ? backpack : pouch;
    }

    public void set(Kind kind, ItemStack stack) {
        if (kind == Kind.BACKPACK) {
            backpack = stack;
        } else {
            pouch = stack;
        }
    }

    public static void init() {
        PlayerLooks.add(LOOK, player -> player.getData(ModAttachments.BAGS).backpack.isEmpty() ? 0 : 1);
        PlayerActions.handle(OPEN, (player, nothing) -> {
            if (player.isAlive() && !player.isSpectator()) {
                open(player);
            }
        });
    }

    public static void open(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new BagsMenu(id, inventory, player.getData(ModAttachments.BAGS)), Component.translatable("container.rhys_survival.bags")));
    }

    public static void changed(ServerPlayer player) {
        PlayerLooks.update(player, LOOK);
    }

    /** Bags drop with everything else you carry. */
    @SubscribeEvent
    public static void onDeath(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        Bags bags = player.getData(ModAttachments.BAGS);
        for (Kind kind : Kind.values()) {
            if (!bags.get(kind).isEmpty()) {
                ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getEyeY() - 0.3, player.getZ(), bags.get(kind));
                item.setPickUpDelay(40);
                event.getDrops().add(item);
                bags.set(kind, ItemStack.EMPTY);
            }
        }
        changed(player);
    }
}
