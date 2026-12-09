package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class MotionBlurModule extends Module {
   public final NumberSetting smoothness = this.addSetting(
      new NumberSetting("Smoothness", "Silky camera turning inertia (up to 95%)", 40.0, 0.0, 95.0, 1.0, "%")
   );
   public final NumberSetting blurStrength = this.addSetting(
      new NumberSetting("Blur Strength", "Directional turn blur intensity (up to 400%)", 110.0, 0.0, 400.0, 10.0, "%")
   );
   public final NumberSetting trailPersistence = this.addSetting(
      new NumberSetting("Trail Persistence", "How long the motion blur trail lingers after fast turns", 1.3, 0.5, 4.0, 0.1, "x")
   );
   public final NumberSetting blurSpread = this.addSetting(
      new NumberSetting("Blur Spread", "How far the directional blur reaches across the screen", 1.2, 0.5, 3.0, 0.1, "x")
   );
   public final BooleanSetting tintAccent = this.addSetting(new BooleanSetting("Frost Tint", "Subtly tints edge blur with your theme color", true));
   private long lastFrameNs = System.nanoTime();
   private float smoothedSpeed = 0.0F;

   public MotionBlurModule() {
      super("Motion Blur", "Smooth directional speed blur & silky camera turn feel", Category.VISUALS, false);
   }

   @Override
   public void onEnable() {
      this.syncHooks();
   }

   @Override
   public void onDisable() {
      RenderHooks.motionBlurEnabled = false;
      RenderHooks.cameraVelX = 0.0F;
      RenderHooks.cameraVelY = 0.0F;
      RenderHooks.smoothAccX = 0.0;
      RenderHooks.smoothAccY = 0.0;
      this.smoothedSpeed = 0.0F;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.syncHooks();
   }

   private void syncHooks() {
      RenderHooks.motionBlurEnabled = this.isEnabled();
      RenderHooks.motionBlurSmoothness = this.smoothness.getFloat() / 100.0F;
      RenderHooks.motionBlurStrength = this.blurStrength.getFloat() / 100.0F;
   }

   public void renderOverlay(DrawContext ctx) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null && mc.currentScreen == null) {
            long now = System.nanoTime();
            float dt = Math.min(0.05F, Math.max(0.001F, (float)(now - this.lastFrameNs) / 1.0E9F));
            this.lastFrameNs = now;
            float persistence = Math.max(0.5F, this.trailPersistence.getFloat());
            float decay = (float)Math.pow(8.0E-4, dt / persistence);
            RenderHooks.cameraVelX *= decay;
            RenderHooks.cameraVelY *= decay;
            double accDecay = Math.pow(2.0E-4, dt / Math.min(2.0F, persistence));
            RenderHooks.smoothAccX *= accDecay;
            RenderHooks.smoothAccY *= accDecay;
            float rawSpeed = (float)Math.hypot(RenderHooks.cameraVelX, RenderHooks.cameraVelY);
            float targetNorm = Math.min(1.35F, rawSpeed / 5.2F);
            float responseRate = Math.max(4.0F, 18.0F / persistence);
            this.smoothedSpeed = this.smoothedSpeed + (targetNorm - this.smoothedSpeed) * Math.min(1.0F, dt * responseRate);
            float strength = this.blurStrength.getFloat() / 100.0F * this.smoothedSpeed;
            if (!(strength < 0.015F)) {
               int sw = ctx.getScaledWindowWidth();
               int sh = ctx.getScaledWindowHeight();
               float spread = this.blurSpread.getFloat();
               int baseRgb = this.tintAccent.isEnabled()
                  ? ThemeManager.INSTANCE.lerpColor(-16118250, ThemeManager.INSTANCE.getSmoothAccentColor(), 0.25F)
                  : -15920872;
               float dirX = Math.max(-1.0F, Math.min(1.0F, RenderHooks.cameraVelX / 3.5F));
               float dirY = Math.max(-1.0F, Math.min(1.0F, RenderHooks.cameraVelY / 3.5F));
               float maxSideFrac = Math.min(0.49F, (0.14F + 0.11F * Math.min(2.5F, strength)) * spread);
               float maxSideW = sw * maxSideFrac;
               float leftWeight = 0.55F + Math.max(0.0F, dirX) * 0.45F;
               float rightWeight = 0.55F + Math.max(0.0F, -dirX) * 0.45F;
               float maxVertFrac = Math.min(0.42F, (0.09F + 0.08F * Math.min(2.5F, strength)) * spread);
               float maxVertH = sh * maxVertFrac;
               float topWeight = 0.5F + Math.max(0.0F, dirY) * 0.5F;
               float botWeight = 0.5F + Math.max(0.0F, -dirY) * 0.5F;

               float aL = Math.min(0.78F, strength * 0.26F * leftWeight);
               float aR = Math.min(0.78F, strength * 0.26F * rightWeight);
               float aT = Math.min(0.68F, strength * 0.2F * topWeight);
               float aB = Math.min(0.68F, strength * 0.2F * botWeight);
               float veilAlpha = Math.min(0.28F, strength * 0.065F);

               if (dev.frostvisuals.gui.SmoothShapeRenderer.ensureInitialized()) {
                  int transparent = baseRgb & 16777215;
                  int cL = ThemeManager.INSTANCE.withAlpha(baseRgb, aL);
                  int cR = ThemeManager.INSTANCE.withAlpha(baseRgb, aR);
                  int cT = ThemeManager.INSTANCE.withAlpha(baseRgb, aT);
                  int cB = ThemeManager.INSTANCE.withAlpha(baseRgb, aB);
                  if (maxSideW > 1.0F) {
                     dev.frostvisuals.gui.SmoothShapeRenderer.fillSolidGradient(ctx, 0.0F, 0.0F, maxSideW, sh, cL, cL, transparent, transparent);
                     dev.frostvisuals.gui.SmoothShapeRenderer.fillSolidGradient(ctx, sw - maxSideW, 0.0F, sw, sh, transparent, transparent, cR, cR);
                  }
                  if (maxVertH > 1.0F) {
                     dev.frostvisuals.gui.SmoothShapeRenderer.fillSolidGradient(ctx, 0.0F, 0.0F, sw, maxVertH, cT, transparent, transparent, cT);
                     dev.frostvisuals.gui.SmoothShapeRenderer.fillSolidGradient(ctx, 0.0F, sh - maxVertH, sw, sh, transparent, cB, cB, transparent);
                  }
                  if (veilAlpha > 0.005F) {
                     dev.frostvisuals.gui.SmoothShapeRenderer.fillSolid(ctx, 0, 0, sw, sh, ThemeManager.INSTANCE.withAlpha(-1378561, veilAlpha));
                  }
                  dev.frostvisuals.gui.SmoothBatcher.flush(ctx);
               } else {
                  ctx.fill(0, 0, sw, sh, ThemeManager.INSTANCE.withAlpha(-1378561, veilAlpha));
               }
            }
         }
      }
   }
}
