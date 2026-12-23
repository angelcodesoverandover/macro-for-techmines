package tech.dungeon;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class TechDungeon implements ClientModInitializer {
    public static Config config;
    private static final KeyBinding.Category CATEGORY =
        KeyBinding.Category.create(Identifier.of("techdungeon", "main"));
    private Object lastWorld;
    private int autoTimer = -1;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding open = key("key.techdungeon.open", GLFW.GLFW_KEY_J);
        KeyBinding toggle = key("key.techdungeon.toggle", GLFW.GLFW_KEY_K);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.world != lastWorld) {
                lastWorld = mc.world;
                autoTimer = -1;
                if (mc.world != null) onWorld(mc);
            }
            if (autoTimer > 0 && --autoTimer == 0) Macro.start(mc);
            while (open.wasPressed()) mc.setScreen(new MacroScreen());
            while (toggle.wasPressed()) {
                autoTimer = -1;
                if (Macro.running()) Macro.stop("Stopped");
                else Macro.start(mc);
            }
            Macro.tick(mc);
        });

        HudElementRegistry.addLast(Identifier.of("techdungeon", "status"), (ctx, counter) -> drawStatus(ctx));
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) ->
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> {
                if (Macro.running()) drawStatus(ctx);
            }));
    }

    private void onWorld(MinecraftClient mc) {
        String id = mc.world.getRegistryKey().getValue().toString();
        for (int i = 0; i < config.profiles.size(); i++) {
            Config.Profile p = config.profiles.get(i);
            if (!p.world.equals(id)) continue;
            config.selected = i;
            if (p.autoStart && !Macro.running()) autoTimer = 40; // let the world load
            return;
        }
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(
            new KeyBinding(name, InputUtil.Type.KEYSYM, code, CATEGORY));
    }

    private static void drawStatus(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!config.hud || mc.player == null) return;
        Config.Profile p = config.current();
        String a = p.name + " | " + p.difficultyItems[p.difficulty] + (p.hardcore ? " HARDCORE" : "")
            + " | " + p.delayTicks * 50 + " ms/click";
        int w = Math.max(mc.textRenderer.getWidth(a), mc.textRenderer.getWidth(Macro.status)) + 10;
        ctx.getMatrices().pushMatrix();
        ctx.fill(4, 4, 4 + w, 30, config.color(config.background, config.opacity));
        ctx.fill(4, 4, 6, 30, config.color(config.accent, 100));
        ctx.drawTextWithShadow(mc.textRenderer, a, 10, 8, config.color(config.accent, 100));
        ctx.drawTextWithShadow(mc.textRenderer, Macro.status, 10, 19, 0xFFFFFFFF);
        ctx.getMatrices().popMatrix();
    }
}
