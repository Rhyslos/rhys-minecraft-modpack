package com.rhyslos.rhylib.skills;

import com.rhyslos.rhylib.Rhylib;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

/** K opens the skill trees, and so does the book in the inventory. */
@EventBusSubscriber(modid = Rhylib.MOD_ID, value = Dist.CLIENT)
public final class SkillClient {
    public static final KeyMapping OPEN = new KeyMapping("key.rhylib.skills", GLFW.GLFW_KEY_K, "key.categories.inventory");
    /** In the inventory, above the shield. */
    private static final int BUTTON_X = 77;
    private static final int BUTTON_Y = 42;

    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId();

    private SkillClient() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
    }

    public static void init() {
        Skills.onNews = SkillClient::onNews;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        // Counts down by itself between the messages from the server.
        Skills.State state = Skills.received();
        SkillBox learning = Skills.box(state.progress().learning);
        if (learning != null && minecraft.level != null && !minecraft.isPaused() && minecraft.level.getGameTime() % 20 == 0) {
            state.progress().left.put(learning.id(), Math.max(state.ticksLeft(learning) - Math.round(20 * state.speed()), 1));
        }
        while (OPEN.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                open();
            }
        }
    }

    private static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        if (Skills.pages().isEmpty()) {
            return;
        }
        if (!Skills.received().on()) {
            minecraft.player.displayClientMessage(Component.translatable("message.rhylib.skills_off"), true);
            return;
        }
        minecraft.setScreen(new SkillScreen());
    }

    /** Tells about new things, but not when you've just joined. */
    private static void onNews(Skills.State before) {
        Minecraft minecraft = Minecraft.getInstance();
        Skills.State now = Skills.received();
        if (!before.on() && now.on() && now.progress().learned.isEmpty() && minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.translatable("message.rhylib.welcome", OPEN.getTranslatedKeyMessage()).withStyle(ChatFormatting.GOLD), false);
        }
        if (!before.on() || minecraft.player == null) {
            return;
        }
        for (SkillPage page : Skills.pages()) {
            for (SkillBox box : page.boxes()) {
                if (now.isLearned(box) && !before.isLearned(box)) {
                    say("learned", box, Component.translatable("message.rhylib.now_make", new ItemStack(box.key().getFirst().icon()).getHoverName()));
                } else if (now.isDone(box) && !before.isDone(box) && page.boxes().stream().anyMatch(next -> next.after().contains(box.id()))) {
                    say("done", box, Component.translatable("message.rhylib.next", OPEN.getTranslatedKeyMessage()));
                }
            }
        }
    }

    private static void say(String what, SkillBox box, Component then) {
        Minecraft minecraft = Minecraft.getInstance();
        Component title = Component.translatable("message.rhylib." + what, box.title());
        // Only one at a time, so they don't cover the screen. The chat has all of them.
        SystemToast.addOrUpdate(minecraft.getToasts(), TOAST, title, then);
        minecraft.player.displayClientMessage(title.copy().withStyle(ChatFormatting.GOLD).append(" ").append(then.copy().withStyle(ChatFormatting.GRAY)), false);
    }

    // The button in the inventory

    private static class BookButton extends Button {
        private final InventoryScreen screen;

        BookButton(InventoryScreen screen) {
            super(0, 0, 18, 18, Component.translatable("screen.rhylib.skills"), button -> open(), DEFAULT_NARRATION);
            this.screen = screen;
            setTooltip(Tooltip.create(Component.translatable("screen.rhylib.skills_button", OPEN.getTranslatedKeyMessage())));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(getX(), getY(), getX() + 18, getY() + 18, isHovered() ? 0xFFFFFFFF : 0xFF373737);
            graphics.fill(getX() + 1, getY() + 1, getX() + 17, getY() + 17, isHovered() ? 0xFFB8B8D8 : 0xFF8B8B8B);
            graphics.renderItem(new ItemStack(Items.WRITABLE_BOOK), getX() + 1, getY() + 1);
        }

        /** The recipe book moves the whole inventory. */
        void follow() {
            setPosition(screen.getGuiLeft() + BUTTON_X, screen.getGuiTop() + BUTTON_Y);
        }
    }

    @SubscribeEvent
    public static void addButton(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen screen && !Skills.pages().isEmpty() && Skills.received().on()) {
            event.addListener(new BookButton(screen));
        }
    }

    @SubscribeEvent
    public static void moveButton(ScreenEvent.Render.Pre event) {
        for (var child : event.getScreen().children()) {
            if (child instanceof BookButton button) {
                button.follow();
            }
        }
    }

    /** Says what to learn when a recipe is right but you can't make it yet. */
    @SubscribeEvent
    public static void drawHint(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen && (screen.getMenu() instanceof CraftingMenu || screen.getMenu() instanceof InventoryMenu)) {
            SkillBox box = Skills.hinted();
            if (box != null) {
                event.getGuiGraphics().drawCenteredString(Minecraft.getInstance().font, Component.translatable("message.rhylib.needs_skill", box.title()), screen.getGuiLeft() + screen.getXSize() / 2, screen.getGuiTop() - 12, 0xFFD060);
            }
        }
    }
}
