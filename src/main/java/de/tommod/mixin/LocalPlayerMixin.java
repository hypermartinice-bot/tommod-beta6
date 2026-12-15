package de.tommod.mixin;

import de.tommod.AntiDrop;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Q ohne geöffnetes Inventar. */
@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {
    @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
    private void tommod$antiDrop(boolean entireStack, CallbackInfoReturnable<Boolean> info) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (AntiDrop.blockDrop(player.getMainHandItem(), -1 - player.getInventory().getSelectedSlot())) {
            info.setReturnValue(false);
        }
    }
}
