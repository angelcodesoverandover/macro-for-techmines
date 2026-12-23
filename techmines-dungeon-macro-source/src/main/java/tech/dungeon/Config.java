package tech.dungeon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Config {
    public static class Profile {
        public String name = "Dungeon 1", command = "dungeon", dungeonItem = "Dungeon", startItem = "Start";
        public String hardcoreItem = "Hardcore", world = "";
        public String[] difficultyItems = {"Easy", "Medium", "Hard", "Nightmare"};
        public int difficulty = 0, delayTicks = 5;
        public boolean hardcore = false, autoStart = false;
    }

    public List<Profile> profiles = new ArrayList<>();
    public int selected = 0;
    public String accent = "00E5FF", background = "10131A";
    public int opacity = 85, volume = 80;
    public boolean hud = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("techdungeon.json");

    public static Config load() {
        Config c = null;
        try {
            if (Files.exists(FILE)) c = GSON.fromJson(Files.readString(FILE), Config.class);
        } catch (Exception e) {
            System.err.println("[techdungeon] bad config: " + e);
        }
        if (c == null) c = new Config();
        if (c.profiles.isEmpty()) c.profiles.add(new Profile());
        c.selected = Math.floorMod(c.selected, c.profiles.size());
        return c;
    }

    public void save() {
        try { Files.writeString(FILE, GSON.toJson(this)); }
        catch (Exception e) { System.err.println("[techdungeon] save failed: " + e); }
    }

    public Profile current() { return profiles.get(selected); }

    public int color(String hex, int alphaPercent) {
        int rgb;
        try { rgb = Integer.parseInt(hex, 16) & 0xFFFFFF; }
        catch (NumberFormatException e) { rgb = 0xFFFFFF; }
        return (alphaPercent * 255 / 100) << 24 | rgb;
    }
}
