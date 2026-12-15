package de.tommod.mixin;

import de.tommod.TotemHold;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Liest für jedes Wesen aus, in welcher Hand ein Totem liegt. */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void tommod$totem(LivingEntity entity, LivingEntityRenderState state, float partialTick,
                              CallbackInfo info) {
        boolean main = TotemHold.isEnabled() && entity.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
        boolean off = TotemHold.isEnabled() && entity.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        boolean rightHanded = entity.getMainArm() == HumanoidArm.RIGHT;
        state.setData(TotemHold.RIGHT, rightHanded ? main : off);
        state.setData(TotemHold.LEFT, rightHanded ? off : main);
    }
}
