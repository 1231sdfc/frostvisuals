package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;

public class CameraTweaksModule extends Module {
   public final NumberSetting thirdPersonDistance = this.addSetting(
      new NumberSetting("3rd Person Dist", "Camera distance in F5 third-person view", 4.2, 2.0, 8.0, 0.1, "m")
   );
   public final BooleanSetting smoothF5 = this.addSetting(
      new BooleanSetting("Smooth F5", "Smoothly animates camera distance when switching perspective", true)
   );
   public final NumberSetting smoothSpeed = this.addSetting(
      new NumberSetting("Smooth Speed", "Speed of smooth F5 camera zoom", 10.0, 3.0, 22.0, 1.0)
   );
   public final BooleanSetting cameraNoClip = this.addSetting(
      new BooleanSetting("Camera NoClip", "Prevents third-person camera from clipping into walls", false)
   );
   public final BooleanSetting strafeTilt = this.addSetting(
      new BooleanSetting("Strafe Tilt", "Subtle cinematic screen roll when strafing left/right", true)
   );
   public final NumberSetting tiltAngle = this.addSetting(
      new NumberSetting("Tilt Angle", "Maximum camera roll angle while strafing", 2.2, 0.4, 6.0, 0.2, "°")
   );

   private boolean wasThirdPerson = false;
   private float currentDist = 4.0F;
   private float currentTilt = 0.0F;
   private long lastFrameNs = 0L;

   public CameraTweaksModule() {
      super("Camera Tweaks", "Custom F5 distance, smooth perspective zoom, Camera NoClip & strafe tilt", Category.WORLD, false);
      this.smoothSpeed.setVisibility(this.smoothF5::isEnabled);
      this.tiltAngle.setVisibility(this.strafeTilt::isEnabled);
   }

   @Override
   public void onDisable() {
      RenderHooks.cameraTweaksEnabled = false;
      RenderHooks.cameraNoClip = false;
      RenderHooks.cameraStrafeTilt = 0.0F;
      this.currentTilt = 0.0F;
      this.wasThirdPerson = false;
   }

   public void updateFrame(MinecraftClient mc) {
      if (!this.isEnabled() || mc == null || mc.player == null) {
         RenderHooks.cameraTweaksEnabled = false;
         RenderHooks.cameraNoClip = false;
         RenderHooks.cameraStrafeTilt = 0.0F;
         return;
      }

      long now = System.nanoTime();
      float dt = this.lastFrameNs == 0L ? 0.016F : Math.min(0.05F, Math.max(0.001F, (now - this.lastFrameNs) / 1.0E9F));
      this.lastFrameNs = now;

      boolean thirdPerson = !mc.options.getPerspective().isFirstPerson();
      float targetDist = this.thirdPersonDistance.getFloat();
      if (thirdPerson && !this.wasThirdPerson && this.smoothF5.isEnabled()) {
         this.currentDist = 0.45F;
      }
      this.wasThirdPerson = thirdPerson;

      if (this.smoothF5.isEnabled()) {
         float rate = Math.min(1.0F, dt * this.smoothSpeed.getFloat());
         this.currentDist += (targetDist - this.currentDist) * rate;
      } else {
         this.currentDist = targetDist;
      }

      float targetTilt = 0.0F;
      if (this.strafeTilt.isEnabled() && mc.currentScreen == null) {
         int strafeDir = (mc.options.rightKey.isPressed() ? 1 : 0) - (mc.options.leftKey.isPressed() ? 1 : 0);
         if (strafeDir != 0) {
            float speedMul = mc.player.isSprinting() ? 1.15F : 1.0F;
            targetTilt = strafeDir * this.tiltAngle.getFloat() * speedMul;
         }
      }
      float tiltRate = Math.min(1.0F, dt * 11.0F);
      this.currentTilt += (targetTilt - this.currentTilt) * tiltRate;
      if (Math.abs(this.currentTilt) < 0.01F && targetTilt == 0.0F) {
         this.currentTilt = 0.0F;
      }

      RenderHooks.cameraTweaksEnabled = true;
      RenderHooks.cameraDistance = targetDist;
      RenderHooks.cameraSmoothDistance = this.currentDist;
      RenderHooks.cameraNoClip = this.cameraNoClip.isEnabled();
      RenderHooks.cameraStrafeTilt = this.currentTilt;
   }
}
