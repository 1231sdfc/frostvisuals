package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.GuiRenderUtil;
import dev.frostvisuals.modules.hud.HudRenderUtil;
import dev.frostvisuals.modules.hud.HudStyleRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

public class TargetArrowsModule extends Module {
   public final NumberSetting radius = this.addSetting(new NumberSetting("Radius", "Orbit radius around the crosshair", 48.0, 22.0, 95.0, 2.0, "px"));
   public final NumberSetting range = this.addSetting(new NumberSetting("Range", "Max target tracking range", 24.0, 6.0, 48.0, 2.0));
   public final BooleanSetting showDistance = this.addSetting(new BooleanSetting("Show Distance", "Displays target distance in meters next to arrow", true));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Arrow glow color", -9505281, true));

   private float smoothAngleDeg = 0.0F;
   private float smoothAlpha = 0.0F;
   private boolean hasAngle = false;
   private long lastFrameNs = 0L;

   public TargetArrowsModule() {
      super("Arrows", "Smooth glowing directional chevron around crosshair pointing to target", Category.VISUALS, false);
   }

   public void renderHud(DrawContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.player == null || mc.world == null || mc.options.hudHidden || mc.currentScreen != null) {
         return;
      }

      long now = System.nanoTime();
      float dt = this.lastFrameNs == 0L ? 0.016F : Math.min(0.05F, Math.max(0.001F, (now - this.lastFrameNs) / 1.0E9F));
      this.lastFrameNs = now;

      LivingEntity target = TargetTracker.INSTANCE.getCurrentTarget(this.range.getValue());
      boolean valid = target != null && target != mc.player && target.isAlive() && !target.isRemoved();
      this.smoothAlpha += ((valid ? 1.0F : 0.0F) - this.smoothAlpha) * Math.min(1.0F, dt * 12.0F);
      if (this.smoothAlpha <= 0.02F || !valid) {
         if (this.smoothAlpha <= 0.02F) {
            this.hasAngle = false;
         }
         return;
      }

      double dx = target.getX() - mc.player.getX();
      double dz = target.getZ() - mc.player.getZ();
      double dist = Math.hypot(dx, dz);
      if (dist < 0.8) {
         return;
      }

      double worldAngle = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
      float targetDeg = (float)(((worldAngle - mc.player.getYaw()) % 360.0 + 540.0) % 360.0 - 180.0);
      if (!this.hasAngle) {
         this.smoothAngleDeg = targetDeg;
         this.hasAngle = true;
      } else {
         float diff = ((targetDeg - this.smoothAngleDeg) % 360.0F + 540.0F) % 360.0F - 180.0F;
         this.smoothAngleDeg += diff * Math.min(1.0F, dt * 18.0F);
      }

      double rad = Math.toRadians(this.smoothAngleDeg - 90.0F);
      float cx = ctx.getScaledWindowWidth() * 0.5F;
      float cy = ctx.getScaledWindowHeight() * 0.5F;
      float pulse = 1.0F + 0.04F * (float)Math.sin(now / 1.8E8);
      float r = this.radius.getFloat() * pulse;
      float dirX = (float)Math.cos(rad);
      float dirY = (float)Math.sin(rad);
      float perpX = -dirY;
      float perpY = dirX;
      float ax = cx + dirX * r;
      float ay = cy + dirY * r;

      int baseCol = this.color.getEffectiveColor();
      if (target.hurtTime > 0) {
         baseCol = ThemeManager.INSTANCE.lerpColor(baseCol, 0xFFFF2E4C, Math.min(0.9F, target.hurtTime / 10.0F));
      }
      int col = GuiRenderUtil.withAlpha(baseCol, this.smoothAlpha);
      int bright = GuiRenderUtil.withAlpha(0xFFFFFFFF, this.smoothAlpha);

      // Soft ambient halo
      GuiRenderUtil.drawGlowingOrb(ctx, ax, ay, 2.2F, 9.5F, baseCol, 0.36F * this.smoothAlpha);

      // Sleek double-layered chevron wing
      float tipX = ax + dirX * 6.5F;
      float tipY = ay + dirY * 6.5F;
      float leftX = ax - dirX * 4.5F + perpX * 5.6F;
      float leftY = ay - dirY * 4.5F + perpY * 5.6F;
      float rightX = ax - dirX * 4.5F - perpX * 5.6F;
      float rightY = ay - dirY * 4.5F - perpY * 5.6F;
      float notchX = ax - dirX * 1.4F;
      float notchY = ay - dirY * 1.4F;

      GuiRenderUtil.drawLine(ctx, leftX, leftY, tipX, tipY, col);
      GuiRenderUtil.drawLine(ctx, rightX, rightY, tipX, tipY, col);
      GuiRenderUtil.drawLine(ctx, leftX, leftY, notchX, notchY, GuiRenderUtil.withAlpha(baseCol, 0.65F * this.smoothAlpha));
      GuiRenderUtil.drawLine(ctx, rightX, rightY, notchX, notchY, GuiRenderUtil.withAlpha(baseCol, 0.65F * this.smoothAlpha));
      GuiRenderUtil.drawLine(ctx, leftX + dirX * 0.9F, leftY + dirY * 0.9F, tipX, tipY, bright);
      GuiRenderUtil.drawLine(ctx, rightX + dirX * 0.9F, rightY + dirY * 0.9F, tipX, tipY, bright);

      if (this.showDistance.isEnabled()) {
         String dStr = Math.round(dist) + "m";
         float tw = mc.textRenderer.getWidth(dStr) * 0.68F;
         float lx = cx + dirX * (r + 15.0F) - tw * 0.5F;
         float ly = cy + dirY * (r + 15.0F) - 3.5F;
         HudStyleRenderer.drawGlassSubPill(ctx, lx - 3.0F, ly - 1.5F, tw + 6.0F, 9.5F, 3.5F, 0.72F * this.smoothAlpha);
         HudRenderUtil.drawScaledText(ctx, mc.textRenderer, dStr, lx, ly, 0.68F, col, false);
      }
   }
}
