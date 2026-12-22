package rw.modden.combat;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.Dismounting;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import rw.modden.effects.EffectsFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

// Файл события из config/arlwEvents. Высота "~" — ближайшее к поверхности место, где игрок может стоять.
public record EventFile(String world, List<JsonPrimitive> coordinate, boolean hasBuff, List<String> buffes,
                        boolean hasDebuff, List<String> de_buffes, boolean returnBack) {
    private static final Gson GSON = new Gson();
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("arlwEvents");
    private static final String SURFACE = "~";
    private static final int SEARCH_RADIUS = 16;

    public static class EventException extends Exception {
        public EventException(String message) { super(message); }
    }

    public static List<String> names() {
        try (Stream<Path> files = Files.list(DIR)) {
            return files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".json")).map(name -> name.replace(".json", "")).toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    public static EventFile load(String fileName) throws EventException {
        Path path = DIR.resolve(fileName.endsWith(".json")?fileName:fileName + ".json");
        if (!Files.exists(path)) throw new EventException("Event file not found: " + path);
        try (Reader reader = Files.newBufferedReader(path)) {
            EventFile event = GSON.fromJson(reader, EventFile.class);
            if (event == null) throw new EventException("Event file is empty");
            return event;
        } catch (IOException | JsonParseException e) {
            throw new EventException("Event file error: " + (e.getCause() == null?e.getMessage():e.getCause().getMessage()));
        }
    }

    public List<StatusEffect> effects() throws EventException {
        List<StatusEffect> effects = new ArrayList<>();
        if (hasBuff) addEffects("buffes", buffes, effects);
        if (hasDebuff) addEffects("de_buffes", de_buffes, effects);
        return effects;
    }
    private static void addEffects(String field, List<String> names, List<StatusEffect> effects) throws EventException {
        if (names == null) throw new EventException("Event file error: no list \"" + field + "\"");
        for(String name: names) {
            StatusEffect effect = name == null?null:new EffectsFactory().getVanillaEffects(name);
            if (effect == null) throw new EventException("Event file error: unknown effect " + name + " in \"" + field + "\"");
            effects.add(effect);
        }
    }

    public ServerWorld findWorld(MinecraftServer server) throws EventException {
        Identifier id = world == null?null:Identifier.tryParse(world);
        ServerWorld found = id == null?null:server.getWorld(RegistryKey.of(RegistryKeys.WORLD, id));
        if (found == null) throw new EventException("Event file error: unknown world " + world);
        return found;
    }

    public Vec3d findPosition(ServerWorld target) throws EventException {
        if (coordinate == null || coordinate.size() != 3 || coordinate.contains(null)) throw new EventException("Event file error: \"coordinate\" must be [x, y, z]");
        double x = number(0), z = number(2);
        if (!coordinate.get(1).getAsString().equals(SURFACE)) return new Vec3d(x, number(1), z);
        Vec3d position = surface(target, MathHelper.floor(x), MathHelper.floor(z));
        if (position == null) throw new EventException("No place to stand near " + coordinate.get(0) + " " + coordinate.get(2));
        return position;
    }
    private double number(int index) throws EventException {
        try {
            return coordinate.get(index).getAsDouble();
        } catch (NumberFormatException e) {
            throw new EventException("Event file error: bad coordinate " + coordinate.get(index));
        }
    }

    private static Vec3d surface(ServerWorld world, int x, int z) {
        for(int radius = 0; radius<=SEARCH_RADIUS; radius++)
            for(int dx = -radius; dx<=radius; dx++)
                for(int dz = -radius; dz<=radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    Vec3d position = standable(world, x + dx, z + dz);
                    if (position != null) return position;
                }
        return null;
    }

    private static Vec3d standable(ServerWorld world, int x, int z) {
        world.getChunk(x >> 4, z >> 4);
        boolean ceiling = world.getDimension().hasCeiling();
        int top = ceiling?world.getBottomY() + world.getDimension().logicalHeight() - 2:world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
        for(BlockPos.Mutable pos = new BlockPos.Mutable(x, top, z); pos.getY()>world.getBottomY(); pos.move(0, -1, 0)) {
            if (!world.getFluidState(pos).isEmpty()) {
                if (ceiling) continue;
                return null;
            }
            if (world.getBlockState(pos.down()).isIn(BlockTags.LEAVES)) continue;
            Vec3d position = Dismounting.findRespawnPos(EntityType.PLAYER, world, pos, true);
            if (position != null) return position;
        }
        return null;
    }
}
