package com.rhyslos.combat.mixin;

import com.rhyslos.combat.client.FightModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skeletons aim with any bow, and hold a two-handed sword like you do. */
@Mixin(SkeletonModel.class)
public class SkeletonModelMixin {
    @Redirect(method = {"prepareMobModel(Lnet/minecraft/world/entity/Mob;FFF)V", "setupAnim(Lnet/minecraft/world/entity/Mob;FFFFF)V"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"), require = 0)
    private boolean anyBow(ItemStack stack, Item item) {
        return item == Items.BOW ? stack.getItem() instanceof BowItem : stack.is(item);
    }

    /** Skeletons move their arms again after everyone else has. */
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/Mob;FFFFF)V", at = @At("TAIL"))
    private void pose(Mob mob, float walk, float walkAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        FightModel.apply((HumanoidModel<?>) (Object) this, mob);
    }
}
