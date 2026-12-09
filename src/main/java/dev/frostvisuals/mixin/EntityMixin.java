package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
   @Shadow
   public float lastPitch;
   @Shadow
   public float lastYaw;

   @Shadow
   public abstract void setPitch(float f);

   @Shadow
   public abstract void setYaw(float f);

   @Shadow
   public abstract float getPitch();

   @Shadow
   public abstract float getYaw();

   @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
   private void frost$onChangeLookDirection(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
      if (!RenderHooks.freeLookActive && !RenderHooks.motionBlurEnabled && (!RenderHooks.zoomActive || !(RenderHooks.zoomSensFactor < 0.99F))) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && (Object)this == mc.player) {
         if (RenderHooks.zoomActive && RenderHooks.zoomSensFactor < 0.99F) {
            cursorDeltaX *= RenderHooks.zoomSensFactor;
            cursorDeltaY *= RenderHooks.zoomSensFactor;
         }

         if (RenderHooks.freeLookActive) {
            RenderHooks.freeLookYaw += (float)(cursorDeltaX * 0.15);
            RenderHooks.freeLookPitch = Math.max(-90.0F, Math.min(90.0F, RenderHooks.freeLookPitch + (float)(cursorDeltaY * 0.15)));
            ci.cancel();
         } else if (!RenderHooks.motionBlurEnabled) {
            if (RenderHooks.zoomActive && RenderHooks.zoomSensFactor < 0.99F) {
               float dPitch = (float)(cursorDeltaY * 0.15);
               float dYaw = (float)(cursorDeltaX * 0.15);
               this.setPitch(Math.max(-90.0F, Math.min(90.0F, this.getPitch() + dPitch)));
               this.setYaw(this.getYaw() + dYaw);
               this.lastPitch = Math.max(-90.0F, Math.min(90.0F, this.lastPitch + dPitch));
               this.lastYaw += dYaw;
               ci.cancel();
            }
         } else {
            float vx = (float)(cursorDeltaX * 0.15);
            float vy = (float)(cursorDeltaY * 0.15);
            RenderHooks.cameraVelX = RenderHooks.cameraVelX * 0.65F + vx * 0.35F;
            RenderHooks.cameraVelY = RenderHooks.cameraVelY * 0.65F + vy * 0.35F;
            float smooth = RenderHooks.motionBlurSmoothness;
            if (smooth > 0.02F) {
               double alpha = Math.max(0.06, 1.0 - smooth * 0.9);
               RenderHooks.smoothAccX = RenderHooks.smoothAccX * (1.0 - alpha) + cursorDeltaX * alpha;
               RenderHooks.smoothAccY = RenderHooks.smoothAccY * (1.0 - alpha) + cursorDeltaY * alpha;
               float dPitch = (float)(RenderHooks.smoothAccY * 0.15);
               float dYaw = (float)(RenderHooks.smoothAccX * 0.15);
               float newPitch = Math.max(-90.0F, Math.min(90.0F, this.getPitch() + dPitch));
               float newYaw = this.getYaw() + dYaw;
               this.setPitch(newPitch);
               this.setYaw(newYaw);
               this.lastPitch = Math.max(-90.0F, Math.min(90.0F, this.lastPitch + dPitch));
               this.lastYaw += dYaw;
               ci.cancel();
            }
         }
      }
   }
}
