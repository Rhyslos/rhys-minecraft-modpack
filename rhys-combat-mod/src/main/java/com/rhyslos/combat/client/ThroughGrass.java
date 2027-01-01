package com.rhyslos.combat.client;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.fight.Fight;
import com.rhyslos.combat.fight.TwoHanded;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;

/**
 * In normal Minecraft you hit the grass in front of an enemy, and not the enemy. Here any attack goes through grass and
 * flowers, when there's someone behind them that you can reach. It also goes through leaves if you hold a weapon.
 */
@EventBusSubscriber(modid = Combat.MOD_ID, value = Dist.CLIENT)
public final class ThroughGrass {
    private ThroughGrass() {
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!event.isAttack() || player == null || minecraft.level == null || TwoHanded.isHeldBy(player) || !(minecraft.hitResult instanceof BlockHitResult block) || block.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockState state = minecraft.level.getBlockState(block.getBlockPos());
        boolean soft = state.getCollisionShape(minecraft.level, block.getBlockPos()).isEmpty();
        if (!soft && !(state.is(BlockTags.LEAVES) && player.getMainHandItem().is(Combat.THROUGH_LEAVES))) {
            return;
        }
        double reach = player.entityInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1).scale(reach);
        EntityHitResult behind = ProjectileUtil.getEntityHitResult(player, eye, eye.add(look), player.getBoundingBox().expandTowards(look).inflate(1), entity -> entity instanceof LivingEntity && !entity.isSpectator() && entity.isPickable(), reach * reach);
        if (behind != null && Fight.isOpen(minecraft.level, eye, behind.getLocation())) {
            // The game looks at this right after, and attacks whoever it is.
            minecraft.hitResult = behind;
        }
    }
}
