package rw.modden.combat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static rw.modden.Axorunelostworlds.LOGGER;

public final class PairedWeapons {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("arlw/paired_weapon.json");
    private static final Set<String> custom = new LinkedHashSet<>();

    private static boolean broken;

    private PairedWeapons() {}

    public static void initialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> reload());
    }

    public static boolean isPaired(ItemStack stack) {
        return stack.isIn(BattleWeapon.PAIRED) || custom.contains(Registries.ITEM.getId(stack.getItem()).toString());
    }

    public static List<String> builtIn() {
        List<String> ids = new ArrayList<>();
        for(var entry: Registries.ITEM.iterateEntries(BattleWeapon.PAIRED)) ids.add(Registries.ITEM.getId(entry.value()).toString());
        return ids;
    }

    public static boolean isBuiltIn(String id) { return builtIn().contains(id); }
    public static boolean isBroken() { return broken; }
    public static Set<String> custom() { return Collections.unmodifiableSet(custom); }

    public static List<String> reload() {
        custom.clear();
        broken = false;
        List<String> errors = new ArrayList<>();
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                List<String> ids = GSON.fromJson(reader, new TypeToken<List<String>>(){}.getType());
                if (ids != null) for(String id: ids) {
                    if (id == null) continue;
                    custom.add(id);
                    if (!BattleWeapon.itemExists(id)) errors.add("No such item: " + id);
                }
            } catch (IOException | JsonParseException e) {
                broken = true;
                errors.add("Cannot read " + FILE + ": " + e.getMessage());
            }
        }
        for(String error: errors) LOGGER.error("[ARLW-WEAPON] Paired: {}", error);
        LOGGER.info("[ARLW-WEAPON] Loaded {} custom paired weapon(s) from {}: {}, built-in: {}", custom.size(), FILE, custom, builtIn());
        return errors;
    }

    public static boolean add(String id) {
        if (broken || !custom.add(id)) return false;
        if (!write()) {
            custom.remove(id);
            return false;
        }
        LOGGER.info("[ARLW-WEAPON] {} is now paired", id);
        return true;
    }

    public static boolean remove(String id) {
        if (broken || !custom.remove(id)) return false;
        if (!write()) {
            custom.add(id);
            return false;
        }
        LOGGER.info("[ARLW-WEAPON] {} is no longer paired", id);
        return true;
    }

    private static boolean write() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(custom, writer);
            }
            return true;
        } catch (IOException e) {
            LOGGER.error("[ARLW-WEAPON] Cannot save {}: {}", FILE, e.getMessage());
            return false;
        }
    }
}
