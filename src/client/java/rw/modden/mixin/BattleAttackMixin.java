package rw.modden.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rw.modden.BattleInputBlocker;

// isTargetingMineableBlock добавляет в MinecraftClient миксин Better Combat (приоритет 1000), наш должен применяться после него.
@Mixin(value = MinecraftClient.class, priority = 1500)
public class BattleAttackMixin {
    @Inject(method = "isTargetingMineableBlock", at = @At("HEAD"), cancellable = true, remap = false)
    private void axorune$attackInsteadOfMining(CallbackInfoReturnable<Boolean> cir) {
        if (BattleInputBlocker.inBattle()) cir.setReturnValue(false);
    }
}
