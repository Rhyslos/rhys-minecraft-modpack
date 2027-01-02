package com.rhyslos.combat.gametest;

import com.rhyslos.combat.Combat;
import com.rhyslos.combat.NoExperience;
import com.rhyslos.combat.enemies.Swarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.rhyslos.combat.gametest.TestHelp.player;

@GameTestHolder(Combat.MOD_ID)
@PrefixGameTestTemplate(false)
public class EnemyTests {
    private static Zombie zombie(GameTestHelper helper, BlockPos at) {
        Zombie zombie = helper.spawn(EntityType.HUSK, at);
        zombie.setBaby(false);
        return zombie;
    }

    /** One that notices you calls the rest, and then they don't wait for each other. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void zombiesSwarm(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        player.setPos(helper.absoluteVec(new Vec3(3.5, 1, 3.5)));
        Zombie[] zombies = {zombie(helper, new BlockPos(1, 1, 3)), zombie(helper, new BlockPos(1, 1, 2)), zombie(helper, new BlockPos(1, 1, 4)), zombie(helper, new BlockPos(2, 1, 1))};
        for (Zombie one : zombies) {
            one.setTarget(null);
        }
        zombies[0].setTarget(player);
        for (Zombie one : zombies) {
            helper.assertTrue(one.getTarget() == player, "they should all come");
        }
        // They forget a pretend player, because it isn't really in the world.
        helper.onEachTick(() -> {
            for (Zombie one : zombies) {
                one.setTarget(player);
            }
        });
        // You can't be hurt right after you join.
        helper.runAfterDelay(70, () -> {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            float all = player.getHealth();
            zombies[0].doHurtTarget(player);
            float one = all - player.getHealth();
            zombies[1].doHurtTarget(player);
            helper.assertTrue(one > 0 && all - player.getHealth() > one * 1.9, "two zombies should hurt twice as much as one, and it's " + one + " and " + (all - player.getHealth()));
            for (Zombie each : zombies) {
                each.setTarget(player);
            }
            Swarm.hurry(zombies[0]);
            helper.assertTrue(zombies[0].getAttributeValue(Attributes.MOVEMENT_SPEED) > zombies[0].getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * 1.05, "they should be faster together, and there are " + Swarm.around(player).size());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void noExperience(GameTestHelper helper) {
        helper.assertFalse(helper.getLevel().addFreshEntity(new ExperienceOrb(helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 2)).getX(), helper.absolutePos(new BlockPos(2, 2, 2)).getY(), helper.absolutePos(new BlockPos(2, 2, 2)).getZ(), 5)), "there should be no orbs");
        ServerPlayer player = player(helper, Items.AIR);
        player.doTick();
        helper.assertTrue(player.experienceLevel == NoExperience.LEVELS, "nothing should ask for levels in vain");
        BlockPos table = new BlockPos(2, 1, 2);
        helper.setBlock(table, Blocks.ENCHANTING_TABLE);
        EnchantmentMenu menu = new EnchantmentMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(table)));
        menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 3));
        menu.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(menu.costs[0] > 0 && menu.clickMenuButton(player, 0), "it should only take lapis");
        helper.assertTrue(menu.getSlot(0).getItem().isEnchanted() && menu.getSlot(1).getItem().getCount() == 2, "the sword should be enchanted for one lapis");
        var mending = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.MENDING);
        helper.assertFalse(mending.is(EnchantmentTags.ON_RANDOM_LOOT) || mending.is(EnchantmentTags.TRADEABLE) || mending.is(EnchantmentTags.IN_ENCHANTING_TABLE), "nobody should find or sell mending");
        helper.succeed();
    }
}
