package tech.dungeon;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class MacroScreen extends Screen {
    private static final String[] COLORS = {"00E5FF", "FF3B6B", "7CFF4F", "FFC531", "B56BFF", "FFFFFF"};
    private static final String[] BACKS = {"10131A", "000000", "1B1030", "0E2418", "2A1014", "2B2F36"};
    private boolean looks = false;
    private int left, top;
    private final List<String[]> labels = new ArrayList<>();

    public MacroScreen() { super(Text.literal("Techmines Dungeon Macro")); }

    @Override
    protected void init() {
        Config c = TechDungeon.config;
        Config.Profile p = c.current();
        left = width / 2 - 155;
        top = Math.max(2, height / 2 - 112);
        labels.clear();
        button(left + 5, 20, 148, "Dungeon", () -> looks = false);
        button(left + 157, 20, 148, "Looks & sound", () -> looks = true);

        if (!looks) {
            button(left + 5, 44, 20, "<", () -> c.selected = Math.floorMod(c.selected - 1, c.profiles.size()));
            field(left + 28, 44, 180, p.name, s -> p.name = s);
            button(left + 211, 44, 20, ">", () -> c.selected = (c.selected + 1) % c.profiles.size());
            button(left + 234, 44, 34, "New", () -> {
                Config.Profile n = new Config.Profile();
                n.name = "Dungeon " + (c.profiles.size() + 1);
                c.profiles.add(n);
                c.selected = c.profiles.size() - 1;
            });
            button(left + 271, 44, 34, "Del", () -> {
                if (c.profiles.size() > 1) c.profiles.remove(c.selected);
                c.selected = Math.min(c.selected, c.profiles.size() - 1);
            });
            row("Command", 66, p.command, s -> p.command = s);
            row("Dungeon item", 88, p.dungeonItem, s -> p.dungeonItem = s);
            row("Start item", 110, p.startItem, s -> p.startItem = s);
            button(left + 5, 132, 148, "Mode: " + p.difficultyItems[p.difficulty],
                () -> p.difficulty = (p.difficulty + 1) % 4);
            button(left + 157, 132, 148, "Hardcore: " + onOff(p.hardcore), () -> p.hardcore = !p.hardcore);
            slider(154, "Delay", p.delayTicks, 1, 40, v -> p.delayTicks = v, v -> v * 50 + " ms per click");
            button(left + 5, 176, 148, "Auto start: " + onOff(p.autoStart), () -> p.autoStart = !p.autoStart);
            button(left + 157, 176, 148, p.world.isEmpty() ? "Link this world" : "Unlink world", () -> {
                if (!p.world.isEmpty()) p.world = "";
                else if (client.world != null) p.world = client.world.getRegistryKey().getValue().toString();
            });
            button(left + 5, 200, 300, Macro.running() ? "STOP" : "START NOW", () -> {
                if (Macro.running()) Macro.stop("Stopped");
                else { c.save(); close(); Macro.start(client); }
            });
        } else {
            button(left + 5, 44, 300, "Next accent color", () -> c.accent = next(COLORS, c.accent));
            row("Accent hex", 66, c.accent, s -> c.accent = s);
            button(left + 5, 88, 300, "Next background", () -> c.background = next(BACKS, c.background));
            row("Back hex", 110, c.background, s -> c.background = s);
            slider(132, "Opacity", c.opacity, 20, 100, v -> c.opacity = v, v -> v + "%");
            slider(154, "Click volume", c.volume, 0, 100, v -> c.volume = v, v -> v + "%");
            button(left + 5, 176, 300, "On-screen status: " + onOff(c.hud), () -> c.hud = !c.hud);
        }
    }

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }

    private static String next(String[] list, String now) {
        for (int i = 0; i < list.length; i++)
            if (list[i].equalsIgnoreCase(now)) return list[(i + 1) % list.length];
        return list[0];
    }

    private void button(int x, int y, int w, String text, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> {
            Macro.click(client);
            action.run();
            if (client.currentScreen == this) clearAndInit();
        }).dimensions(x, top + y, w, 20).build());
    }

    private void field(int x, int y, int w, String value, Consumer<String> save) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, top + y + 1, w, 18, Text.empty());
        f.setMaxLength(64);
        f.setText(value);
        f.setChangedListener(save);
        addDrawableChild(f);
    }

    private void row(String label, int y, String value, Consumer<String> save) {
        labels.add(new String[]{label, String.valueOf(y)});
        field(left + 90, y, 214, value, save);
    }

    private void slider(int y, String name, int start, int min, int max,
                        Consumer<Integer> save, java.util.function.IntFunction<String> show) {
        addDrawableChild(new SliderWidget(left + 5, top + y, 300, 20, Text.empty(), (start - min) / (double) (max - min)) {
            { updateMessage(); }
            private int get() { return (int) Math.round(min + value * (max - min)); }
            @Override protected void updateMessage() { setMessage(Text.literal(name + ": " + show.apply(get()))); }
            @Override protected void applyValue() { save.accept(get()); }
        });
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        Config c = TechDungeon.config;
        ctx.fill(left, top, left + 310, top + 224, c.color(c.background, c.opacity));
        ctx.fill(left, top, left + 310, top + 2, c.color(c.accent, 100));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int accent = TechDungeon.config.color(TechDungeon.config.accent, 100);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, top + 7, accent);
        for (String[] l : labels)
            ctx.drawTextWithShadow(textRenderer, l[0], left + 6, top + Integer.parseInt(l[1]) + 6, accent);
    }

    @Override
    public void close() {
        TechDungeon.config.save();
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
