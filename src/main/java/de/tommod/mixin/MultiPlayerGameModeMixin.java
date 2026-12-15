package de.tommod.mixin;

import de.tommod.AntiDrop;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Q im Inventar (THROW). Mit der Maus herausziehen bleibt erlaubt. */
@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
    private void tommod$antiDrop(int containerId, int slotId, int button, ClickType type, Player player,
                                 CallbackInfo info) {
        if (type == ClickType.THROW && slotId >= 0 && slotId < player.containerMenu.slots.size()
                && AntiDrop.blockDrop(player.containerMenu.getSlot(slotId).getItem(), slotId)) {
            info.cancel();
        }
    }
}
