package rw.modden.mixin;

import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rw.modden.combat.BattleWeapon;

import java.util.OptionalInt;

import static rw.modden.Axorunelostworlds.LOGGER;

@Mixin(ServerPlayerEntity.class)
public class ServerPlayerEntityMixin {
    @Inject(method = "openHandledScreen", at = @At("HEAD"), cancellable = true)
    private void axorune$noScreensInBattle(NamedScreenHandlerFactory factory, CallbackInfoReturnable<OptionalInt> cir) {
        ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
        if (!BattleWeapon.inBattle(self)) return;
        LOGGER.info("[ARLW-WEAPON] {}: container blocked in battle", self.getName().getString());
        cir.setReturnValue(OptionalInt.empty());
    }

    @Inject(method = "openHorseInventory", at = @At("HEAD"), cancellable = true)
    private void axorune$noHorseScreenInBattle(AbstractHorseEntity horse, Inventory inventory, CallbackInfo ci) {
        if (BattleWeapon.inBattle((ServerPlayerEntity) (Object) this)) ci.cancel();
    }
}
