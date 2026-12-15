package de.tommod.mixin;

import de.tommod.AntiDrop;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rotes Schloss auf gesperrten Items (Hotbar und Inventar). */
@Mixin(GuiGraphics.class)
public class GuiGraphicsMixin {
    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void tommod$lock(Font font, ItemStack stack, int x, int y, String text, CallbackInfo info) {
        AntiDrop.drawLock((GuiGraphics) (Object) this, stack, x, y);
    }
}
