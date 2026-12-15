package de.tommod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.tommod.duck.RaisedArm;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Die Haltung wird erst beim Zeichnen gesetzt, damit Zombie-, Skelett- und
 * Piglin-Animationen sie nicht wieder überschreiben.
 */
@Mixin(ModelPart.class)
public class ModelPartMixin implements RaisedArm {
    @Shadow
    public float xRot;
    @Shadow
    public float yRot;
    @Shadow
    public float zRot;

    @Unique
    private boolean tommod$raised;

    @Override
    public void tommod$setRaised(boolean raised) {
        tommod$raised = raised;
    }

    @Inject(method = "resetPose", at = @At("HEAD"))
    private void tommod$reset(CallbackInfo info) {
        tommod$raised = false;
    }

    @Inject(method = "translateAndRotate", at = @At("HEAD"))
    private void tommod$raise(PoseStack pose, CallbackInfo info) {
        if (tommod$raised) {
            xRot = -2.1f;
            yRot = 0;
            zRot = 0;
        }
    }
}
