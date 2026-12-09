package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
   @Shadow
   protected abstract void setRotation(float f, float g);

   @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V"))
   private void frost$redirectCameraRotation(Camera camera, float yaw, float pitch) {
      if (RenderHooks.freeLookActive) {
         this.setRotation(RenderHooks.freeLookYaw, RenderHooks.freeLookPitch);
      } else {
         this.setRotation(yaw, pitch);
      }
   }

   @ModifyVariable(method = "clipToSpace", at = @At("HEAD"), argsOnly = true)
   private float frost$modifyCameraDistance(float desiredCameraDistance) {
      if (RenderHooks.cameraTweaksEnabled) {
         return RenderHooks.cameraSmoothDistance;
      }
      return desiredCameraDistance;
   }

   @Inject(method = "clipToSpace", at = @At("HEAD"), cancellable = true)
   private void frost$onClipToSpace(float desiredCameraDistance, CallbackInfoReturnable<Float> cir) {
      if (RenderHooks.cameraTweaksEnabled && RenderHooks.cameraNoClip) {
         cir.setReturnValue(RenderHooks.cameraSmoothDistance);
      }
   }
}
