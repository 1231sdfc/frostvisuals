package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.modules.hud.MediaPlayerModule;
import dev.frostvisuals.modules.visuals.TotemPopChamsModule;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
   @Shadow
   public abstract float getFarPlaneDistance();

   @Inject(method = "getBasicProjectionMatrix", at = @At("HEAD"), cancellable = true)
   private void frost$onGetBasicProjectionMatrix(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
      if (RenderHooks.customAspectRatio) {
         Matrix4f matrix = new Matrix4f();
         matrix.perspective(fovDegrees * (float) (Math.PI / 180.0), RenderHooks.aspectRatio, 0.05F, this.getFarPlaneDistance());
         cir.setReturnValue(matrix);
      }
   }

   @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
   private void frost$onGetFov(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
      if (RenderHooks.zoomFovFactor < 0.999F) {
         cir.setReturnValue(Math.max(5.0F, (Float)cir.getReturnValue() * RenderHooks.zoomFovFactor));
      }
   }

   @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
   private void frost$onTiltViewWhenHurt(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
      if (RenderHooks.cameraTweaksEnabled && Math.abs(RenderHooks.cameraStrafeTilt) > 0.01F) {
         matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(RenderHooks.cameraStrafeTilt));
      }
      if (RenderHooks.noHurtCam) {
         ci.cancel();
      }
   }

   @Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true)
   private void frost$onShowFloatingItem(ItemStack stack, CallbackInfo ci) {
      if (stack != null && stack.isOf(Items.TOTEM_OF_UNDYING)) {
         if (MediaPlayerModule.INSTANCE != null) {
            MediaPlayerModule.INSTANCE.onTotemPopped();
         }

         if (TotemPopChamsModule.INSTANCE != null) {
            TotemPopChamsModule.INSTANCE.onSelfTotemPop();
         }
         dev.frostvisuals.modules.hud.SessionStatsHudModule.onSelfTotemPop();

         if (RenderHooks.customTotem) {
            if (RenderHooks.onTotemPopCallback != null) {
               RenderHooks.onTotemPopCallback.run();
            }

            if (RenderHooks.customTotemHideVanillaAnim) {
               ci.cancel();
            }
         }
      }
   }
}
