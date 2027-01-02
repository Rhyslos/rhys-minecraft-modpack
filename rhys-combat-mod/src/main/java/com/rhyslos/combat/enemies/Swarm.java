package com.rhyslos.combat.enemies;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.CombatConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.List;

/** One zombie is easy. But they call each other, come from all sides, hit at the same time and hold on to you. */
public final class Swarm {
    private static final ResourceLocation TOGETHER = Combat.id("zombies_together");
    private static final ResourceLocation HELD = Combat.id("held_by_zombies");
    /** How far a zombie that sees you can be heard by the others. */
    private static final double CALLS = 14;
    private static boolean calling;

    private Swarm() {
    }

    static boolean belongs(LivingEntity entity) {
        return entity instanceof Zombie && !(entity instanceof ZombifiedPiglin);
    }

    /** All the ones that are after this target, close to it. */
    public static List<Zombie> around(LivingEntity target) {
        return target.level().getEntitiesOfClass(Zombie.class, target.getBoundingBox().inflate(10, 5, 10), zombie -> belongs(zombie) && zombie.isAlive() && zombie.getTarget() == target);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Zombie zombie && belongs(zombie) && !event.getLevel().isClientSide) {
            zombie.goalSelector.addGoal(1, new SurroundGoal(zombie));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onNotice(LivingChangeTargetEvent event) {
        if (calling || !(event.getEntity() instanceof Zombie zombie) || !belongs(zombie) || zombie.getTarget() != null || !(event.getNewAboutToBeSetTarget() instanceof Player player) || zombie.level().isClientSide || !CombatConfig.ZOMBIE_SWARMS.get()) {
            return;
        }
        // The ones that are called don't call again, or the whole world would come.
        calling = true;
        try {
            for (Zombie other : zombie.level().getEntitiesOfClass(Zombie.class, zombie.getBoundingBox().inflate(CALLS, 6, CALLS), other -> other != zombie && belongs(other) && other.getTarget() == null && !other.isNoAi() && other.canAttack(player))) {
                other.setTarget(player);
            }
        } finally {
            calling = false;
        }
    }

    /** Minecraft makes you safe for half a second after each hit, so ten zombies were no worse than one. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHit(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && event.getSource().getDirectEntity() instanceof Zombie zombie && belongs(zombie) && CombatConfig.ZOMBIE_SWARMS.get()) {
            player.invulnerableTime = 0;
        }
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel)) {
            return;
        }
        if (event.getEntity() instanceof Zombie zombie && belongs(zombie) && (zombie.tickCount + zombie.getId()) % 20 == 0) {
            hurry(zombie);
        } else if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 5 == 0) {
            long holding = CombatConfig.ZOMBIE_SWARMS.get() && !player.hasInfiniteMaterials() ? around(player).stream().filter(zombie -> zombie.getBoundingBox().inflate(0.6, 0, 0.6).intersects(player.getBoundingBox())).count() : 0;
            set(player, HELD, holding < 2 ? 0 : -Math.min(holding * 0.12, 0.5));
        }
    }

    /** The more there are after the same player, the faster they go. */
    public static void hurry(Zombie zombie) {
        LivingEntity target = zombie.getTarget();
        int others = target instanceof Player && CombatConfig.ZOMBIE_SWARMS.get() ? around(target).size() - 1 : 0;
        set(zombie, TOGETHER, others < 2 ? 0 : Math.min(others * 0.05, 0.3));
    }

    private static void set(LivingEntity entity, ResourceLocation id, double amount) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        AttributeModifier now = speed.getModifier(id);
        if (now == null ? amount != 0 : now.amount() != amount) {
            speed.removeModifier(id);
            if (amount != 0) {
                speed.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }
}
