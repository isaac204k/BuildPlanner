package dev.buildplanner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;

/** All data, saved as one JSON file with an atomic write and a backup. */
public final class Store {
    public static final class Material {
        public String item;
        public long required;
        Material(String item, long required) { this.item = item; this.required = required; }
    }
    public static final class Project {
        public String id = UUID.randomUUID().toString();
        public String name;
        public List<Material> materials = new ArrayList<>();
    }
    public static final class Settings {
        public boolean hud = true, icons = true, bars = true, hideDone = false, percent = true;
        public boolean notifyPickup = true, notifyMaterial = true, notifyProject = true;
        public float scale = 1f, opacity = 0.8f;
        public int right = 4, top = 56, sort = 0; // sort: 0 manual, 1 name, 2 progress
    }
    public static final class Data {
        public List<Project> projects = new ArrayList<>();
        public String active;
        public Settings settings = new Settings();
        /** world -> project id -> item id -> collected */
        public Map<String, Map<String, Map<String, Long>>> progress = new HashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("buildplanner.json");
    private static final Path BACKUP = FILE.resolveSibling("buildplanner.json.bak");
    public static Data data = new Data();
    private static String world = "unknown";
    private static boolean dirty, canSave = true;
    private static int ticks;

    public static void load() {
        for (Path path : new Path[] {FILE, BACKUP}) {
            if (!Files.exists(path)) continue;
            try {
                Data read = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), Data.class);
                if (read != null) { data = read; return; }
            } catch (IOException | RuntimeException e) {
                System.err.println("[BuildPlanner] Cannot read " + path + ": " + e);
            }
            // Set the damaged file aside so a later save cannot destroy it.
            try {
                Files.move(path, path.resolveSibling(path.getFileName() + ".corrupt-" + System.currentTimeMillis()));
            } catch (IOException e) {
                canSave = false;
            }
        }
    }

    public static void save() {
        if (!dirty || !canSave) return;
        try {
            Path tmp = FILE.resolveSibling("buildplanner.json.tmp");
            Files.writeString(tmp, GSON.toJson(data), StandardCharsets.UTF_8);
            if (Files.exists(FILE)) Files.copy(FILE, BACKUP, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(tmp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } catch (IOException e) {
            System.err.println("[BuildPlanner] Save failed: " + e);
        }
    }

    public static void changed() { dirty = true; }
    public static void tick() { if (++ticks % 100 == 0) save(); }

    public static void enterWorld(Minecraft mc) {
        if (mc.getSingleplayerServer() != null) {
            Path root = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            world = "sp:" + root.getFileName();
        } else {
            world = mc.getCurrentServer() != null ? "mp:" + mc.getCurrentServer().ip : "unknown";
        }
    }

    public static Project active() {
        for (Project p : data.projects) if (p.id.equals(data.active)) return p;
        return null;
    }
    public static long collected(Project p, String item) {
        return data.progress.getOrDefault(world, Map.of()).getOrDefault(p.id, Map.of()).getOrDefault(item, 0L);
    }
    public static void setCollected(Project p, String item, long value) {
        data.progress.computeIfAbsent(world, k -> new HashMap<>())
                .computeIfAbsent(p.id, k -> new HashMap<>()).put(item, Math.max(0, value));
        changed();
    }
    public static void resetProject(Project p) {
        Map<String, Map<String, Long>> w = data.progress.get(world);
        if (w != null) w.remove(p.id);
        changed();
    }
    public static Project create(String name) {
        Project p = new Project();
        p.name = name;
        data.projects.add(p);
        if (active() == null) data.active = p.id;
        changed();
        return p;
    }
    public static void duplicate(Project source, String name) {
        Project copy = create(name);
        for (Material m : source.materials) copy.materials.add(new Material(m.item, m.required));
    }
    public static void delete(Project p) {
        data.projects.remove(p);
        for (Map<String, Map<String, Long>> w : data.progress.values()) w.remove(p.id);
        if (p.id.equals(data.active)) data.active = null;
        changed();
    }
    /** Adds the material, or updates the required amount if it is already listed. */
    public static void put(Project p, String item, long required) {
        for (Material m : p.materials) {
            if (m.item.equals(item)) { m.required = required; changed(); return; }
        }
        p.materials.add(new Material(item, required));
        changed();
    }
    public static boolean complete(Project p) {
        return !p.materials.isEmpty() && p.materials.stream().allMatch(m -> collected(p, m.item) >= m.required);
    }
    public static int percent(Project p) {
        double have = 0, need = 0;
        for (Material m : p.materials) {
            have += Math.min(collected(p, m.item), m.required);
            need += m.required;
        }
        return need == 0 ? 0 : (int) (have * 100 / need);
    }
}
