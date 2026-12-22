package rw.modden.combat;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import static rw.modden.Axorunelostworlds.LOGGER;

public record ReturnPoint(Identifier world, Vec3d position, float yaw, float pitch) {
    public void teleport(ServerPlayerEntity player) {
        ServerWorld target = player.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD, world));
        if (target == null) {
            LOGGER.warn("[ARLW-BATTLE] {}: cannot return to {}, no such world", player.getName().getString(), world);
            return;
        }
        player.teleport(target, position.x, position.y, position.z, yaw, pitch);
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("world", world.toString());
        nbt.putDouble("x", position.x);
        nbt.putDouble("y", position.y);
        nbt.putDouble("z", position.z);
        nbt.putFloat("yaw", yaw);
        nbt.putFloat("pitch", pitch);
        return nbt;
    }
    public static ReturnPoint fromNbt(NbtCompound nbt) {
        return new ReturnPoint(new Identifier(nbt.getString("world")), new Vec3d(nbt.getDouble("x"), nbt.getDouble("y"), nbt.getDouble("z")), nbt.getFloat("yaw"), nbt.getFloat("pitch"));
    }
}
