package com.rhyslos.rhylib.mixin;

import com.rhyslos.rhylib.skills.Skills;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Taking something you haven't learned yet out of a crafting grid is only an attempt. */
@Mixin(AbstractContainerMenu.class)
public class AbstractContainerMenuMixin {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void attempt(int slot, int button, ClickType type, Player player, CallbackInfo info) {
        if (type != ClickType.QUICK_CRAFT && type != ClickType.PICKUP_ALL && Skills.tryGrid((AbstractContainerMenu) (Object) this, slot, player)) {
            info.cancel();
        }
    }
}
