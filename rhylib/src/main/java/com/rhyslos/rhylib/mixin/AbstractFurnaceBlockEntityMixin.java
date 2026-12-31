package com.rhyslos.rhylib.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.rhyslos.rhylib.shared.Fuel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes fast fuel work in normal furnaces, smokers and blast furnaces. */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {
    @Shadow
    protected NonNullList<ItemStack> items;
    @Shadow
    int litTime;
    @Shadow
    int cookingProgress;
    @Shadow
    int cookingTotalTime;

    @Unique
    private int rhylib$speed = 1;

    /** The fuel is gone once it's lit, so its speed has to be read before. It's 0 while something is burning already. */
    @Inject(method = "serverTick", at = @At("HEAD"))
    private static void lookAtFuel(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity furnace, CallbackInfo info, @Share("next") LocalIntRef next) {
        AbstractFurnaceBlockEntityMixin self = (AbstractFurnaceBlockEntityMixin) (Object) furnace;
        // At 1 it goes out this tick, and the next piece can be lit right away.
        next.set(self.litTime > 1 ? 0 : Fuel.speed(self.items.get(1)));
    }

    @Inject(method = "serverTick", at = @At("RETURN"))
    private static void hurry(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity furnace, CallbackInfo info, @Share("next") LocalIntRef next) {
        AbstractFurnaceBlockEntityMixin self = (AbstractFurnaceBlockEntityMixin) (Object) furnace;
        if (next.get() > 0 && self.litTime > 0) {
            self.rhylib$speed = next.get();
        }
        if (self.rhylib$speed > 1 && self.litTime > 0 && self.cookingProgress > 0) {
            // The last tick is left to Minecraft, which finishes the item.
            self.cookingProgress = Math.min(self.cookingProgress + self.rhylib$speed - 1, self.cookingTotalTime - 1);
        }
    }
}
