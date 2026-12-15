package de.tommod.mixin;

import de.tommod.TotemPop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ereignis 35 = ein Totem wurde benutzt. */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    // RETURN erreicht nur der Spiel-Thread, der Netzwerk-Thread bricht vorher ab.
    @Inject(method = "handleEntityEvent", at = @At("RETURN"))
    private void tommod$totemPop(ClientboundEntityEventPacket packet, CallbackInfo info) {
        Minecraft client = Minecraft.getInstance();
        if (packet.getEventId() == 35 && client.level != null
                && packet.getEntity(client.level) instanceof AbstractClientPlayer player) {
            TotemPop.onPop(player);
        }
    }
}
