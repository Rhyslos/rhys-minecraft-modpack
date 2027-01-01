package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModAttachments;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModEffects;
import com.rhyslos.survival.temperature.BodyTemperature;
import com.rhyslos.survival.temperature.Climate;
import com.rhyslos.survival.temperature.Climate.Surroundings;
import com.rhyslos.survival.temperature.TemperatureEvents;
import com.rhyslos.survival.light.ResinTorch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.rhyslos.survival.gametest.TestHelp.BASE;
import static com.rhyslos.survival.gametest.TestHelp.player;

@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class TemperatureTests {
    private static final float SNOW = 0, PLAINS = 0.8F, DESERT = 2;

    private static float at(float biome, boolean night, boolean outside, float wet, float fire, int warm, int metal) {
        return Climate.target(new Surroundings(biome, false, night, outside, 70, wet, fire, warm, metal, 0, false));
    }

    private static float nether(int fireProof, boolean resistant) {
        return Climate.target(new Surroundings(DESERT, true, false, false, 70, 0, 0, 0, 4, fireProof, resistant));
    }

    /** The rules from the plan, as numbers. */
    @GameTest(template = "empty")
    public static void climateFollowsThePlan(GameTestHelper helper) {
        helper.assertTrue(at(PLAINS, false, true, 0, 0, 0, 4) == 0, "plains by day should be comfortable, in any armour");
        helper.assertTrue(at(PLAINS, true, true, 0, 0, 0, 0) > Climate.COLD, "a dry night should be fine");
        float wetNight = at(PLAINS, true, true, 1, 0, 0, 0);
        helper.assertTrue(wetNight < Climate.COLD && wetNight > Climate.FREEZING, "a wet night should make you shiver, but not freeze");

        helper.assertTrue(at(SNOW, false, true, 0, 0, 0, 0) < Climate.FREEZING, "snowy biomes should freeze you without clothes");
        helper.assertTrue(at(SNOW, false, true, 0, 0, 4, 0) > Climate.COLD, "leather should keep you warm in snow");
        helper.assertTrue(at(SNOW, false, true, 0, 0, 0, 4) < at(SNOW, false, true, 0, 0, 0, 0), "metal should be worse than nothing in snow");
        helper.assertTrue(at(SNOW, true, true, 0, 60, 0, 0) > Climate.COLD, "a campfire should be enough on a snowy night");

        helper.assertTrue(at(DESERT, false, true, 0, 0, 0, 0) > Climate.HOT, "the desert should be hot");
        helper.assertTrue(at(DESERT, false, true, 0, 60, 4, 0) < Climate.BURNING, "the desert should never burn you by itself");
        helper.assertTrue(at(DESERT, false, true, 0, 0, 4, 0) > at(DESERT, false, true, 0, 0, 0, 0), "warm clothes should make the desert worse");

        helper.assertTrue(nether(0, false) > Climate.BURNING, "normal armour should boil you in the Nether");
        helper.assertTrue(nether(4, false) < Climate.HOT, "full Fire Protection should make the Nether comfortable");
        helper.assertTrue(nether(0, true) == 0, "Fire Resistance should help too");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bodyChangesSlowly(GameTestHelper helper) {
        float body = 0;
        int seconds = 0;
        while (body >= Climate.FREEZING && seconds < 1000) {
            body = Climate.step(body, -60);
            seconds++;
        }
        helper.assertTrue(seconds > 60 && seconds < 240, "freezing should take one to four minutes, took " + seconds + " seconds");
        int recovery = 0;
        while (body < Climate.COLD && recovery < 1000) {
            body = Climate.step(body, 0);
            recovery++;
        }
        helper.assertTrue(recovery < 30, "warming up should take under half a minute, took " + recovery + " seconds");
        helper.assertTrue(Climate.step(3, 3) == 3 && Climate.step(0, 0) == 0, "should stay put at the target");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyBigFiresWarm(GameTestHelper helper) {
        var pos = helper.absolutePos(BASE);
        helper.setBlock(BASE.north(), ModBlocks.RESIN_TORCH.get().defaultBlockState().setValue(ResinTorch.LIT, true));
        helper.assertTrue(TemperatureEvents.warmthFromFire(helper.getLevel(), pos) == 0, "a torch shouldn't warm you");
        helper.setBlock(BASE.south(2), Blocks.CAMPFIRE);
        helper.assertTrue(TemperatureEvents.warmthFromFire(helper.getLevel(), pos) == 60, "a campfire two blocks away should warm you fully");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void showsHowYouFeel(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        BodyTemperature body = player.getData(ModAttachments.BODY_TEMPERATURE);
        float[] temperatures = {-90, -35, 0, 35, 90};
        for (float temperature : temperatures) {
            body.temperature = temperature;
            TemperatureEvents.update(player);
            var wanted = ModEffects.of(body.temperature);
            List<?> has = ModEffects.TEMPERATURE.stream().filter(player::hasEffect).toList();
            helper.assertTrue(has.equals(wanted == null ? List.of() : List.of(wanted)), "at " + temperature + " it should show " + wanted + ", not " + has);
        }
        player.removeEffectsCuredBy(EffectCures.MILK);
        helper.assertTrue(player.hasEffect(ModEffects.BURNING), "milk shouldn't cool you down");
        player.setGameMode(GameType.CREATIVE);
        TemperatureEvents.update(player);
        helper.assertTrue(ModEffects.TEMPERATURE.stream().noneMatch(player::hasEffect), "it should go away in creative");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void freezingHurtsAndStopsHealing(GameTestHelper helper) {
        ServerPlayer player = player(helper, Items.AIR);
        BodyTemperature body = player.getData(ModAttachments.BODY_TEMPERATURE);
        body.temperature = -30;
        player.setHealth(10);
        player.heal(2);
        helper.assertTrue(player.getHealth() == 11, "shivering should halve healing, health is " + player.getHealth());
        body.temperature = -95;
        player.heal(2);
        helper.assertTrue(player.getHealth() == 11, "freezing should stop healing, health is " + player.getHealth());
        // New players can't be hurt for the first three seconds.
        helper.runAfterDelay(80, () -> {
            body.temperature = -95;
            player.setHealth(10);
            player.tickCount = 160;
            TemperatureEvents.update(player);
            helper.assertTrue(player.getHealth() == 9, "freezing should cost half a heart, health is " + player.getHealth());
            helper.succeed();
        });
    }
}
