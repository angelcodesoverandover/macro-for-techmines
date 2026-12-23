package tech.dungeon;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class Macro {
    private static final SoundEvent CLICK = SoundEvent.of(Identifier.of("techdungeon", "click"));
    private static final int TIMEOUT = 200; // 10 seconds

    public static String status = "Idle";
    private static final List<String> steps = new ArrayList<>();
    private static Config.Profile profile;
    private static int index, wait, waited;

    public static boolean running() { return profile != null; }

    public static void start(MinecraftClient mc) {
        if (mc.player == null) return;
        profile = TechDungeon.config.current();
        steps.clear();
        add(profile.dungeonItem);
        add(profile.difficultyItems[profile.difficulty]);
        if (profile.hardcore) add(profile.hardcoreItem);
        add(profile.startItem);
        index = 0;
        waited = 0;
        wait = profile.delayTicks;
        String cmd = profile.command.strip();
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        if (cmd.isEmpty()) {
            status = "Open the dungeon menu";
        } else {
            mc.player.networkHandler.sendChatCommand(cmd);
            status = "Ran /" + cmd;
        }
    }

    private static void add(String s) { if (!s.isBlank()) steps.add(s.strip()); }

    public static void stop(String why) {
        profile = null;
        status = why;
    }

    public static void tick(MinecraftClient mc) {
        if (!running()) return;
        if (mc.player == null) { stop("Disconnected"); return; }
        if (index >= steps.size()) { stop("Done"); return; }
        if (++waited > TIMEOUT) { stop("Stopped: couldn't find '" + steps.get(index) + "'"); return; }
        if (wait > 0) { wait--; return; }
        if (!(mc.currentScreen instanceof HandledScreen<?> screen) || screen instanceof InventoryScreen) return;

        String target = steps.get(index);
        // whole words only, so "Hard" does not match "Hardcore"
        Pattern p = Pattern.compile("(?<![a-z])" + Pattern.quote(target) + "(?![a-z])", Pattern.CASE_INSENSITIVE);
        for (Slot slot : screen.getScreenHandler().slots) {
            if (slot.inventory instanceof PlayerInventory || !slot.hasStack()) continue;
            String name = slot.getStack().getName().getString();
            if (!p.matcher(name).find()) continue;
            status = "Clicking '" + name + "' (slot " + slot.id + ")";
            mc.interactionManager.clickSlot(screen.getScreenHandler().syncId, slot.id, 0, SlotActionType.PICKUP, mc.player);
            click(mc);
            index++;
            waited = 0;
            wait = profile.delayTicks;
            return;
        }
        status = "Looking for '" + target + "'";
    }

    public static void click(MinecraftClient mc) {
        mc.getSoundManager().play(PositionedSoundInstance.master(CLICK, 1f, TechDungeon.config.volume / 100f));
    }
}
