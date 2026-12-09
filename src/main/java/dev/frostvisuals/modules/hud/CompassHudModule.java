package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.NavigationManager;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.core.WaypointsManager;
import dev.frostvisuals.gui.SmoothShapeRenderer;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class CompassHudModule extends HudModule {
   private static final String[] CARDINALS = new String[]{"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

   public final NumberSetting barWidth = this.addSetting(new NumberSetting("Width", "Compass bar width in pixels", 210.0, 140.0, 320.0, 10.0, "px"));
   public final BooleanSetting showWaypoints = this.addSetting(new BooleanSetting("Show Waypoints", "Shows saved waypoints as colored markers on the compass", true));
   public final BooleanSetting showNavigation = this.addSetting(new BooleanSetting("Show GPS Target", "Shows active GPS navigation target on the compass", true));
   public final BooleanSetting showDegrees = this.addSetting(new BooleanSetting("Show Degrees", "Shows exact numeric heading angle in center pill", true));

   public CompassHudModule() {
      super("Compass HUD", "Sleek top compass bar with Waypoints & GPS Navigation markers", false, 320.0F, 8.0F, 210.0F, 26.0F);
   }

   @Override
   public void renderHud(DrawContext ctx, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.textRenderer == null) {
         return;
      }
      TextRenderer tr = mc.textRenderer;
      float w = this.barWidth.getFloat();
      float h = this.showDegrees.isEnabled() ? 27.0F : 22.0F;
      this.width = w;
      this.height = h;

      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      int accent2 = ThemeManager.INSTANCE.getSecondaryAccentColor();
      HudRenderUtil.drawFrostedPanel(ctx, 0.0F, 0.0F, w, h, 8.0F, accent, 0.94F);

      float yaw = 0.0F;
      if (mc.player != null) {
         yaw = mc.player.getYaw(tickDelta);
      }
      float normYaw = ((yaw % 360.0F) + 360.0F) % 360.0F;
      float fovSpan = 160.0F;
      float halfW = (w - 16.0F) * 0.5F;
      float centerX = w * 0.5F;
      float tickBaseY = this.showDegrees.isEnabled() ? 16.0F : 13.0F;

      // Center indicator chevron/line with soft glow
      if (SmoothShapeRenderer.ensureInitialized()) {
         SmoothShapeRenderer.drawSoftGlow(ctx, centerX - 1.5F, 1.5F, 3.0F, 5.0F, 1.5F, 2.5F, HudRenderUtil.withAlpha(accent, 0.45F));
      }
      SmoothShapeRenderer.fillSolid(ctx, Math.round(centerX), 2, 1, 5, accent);
      SmoothShapeRenderer.fillSolid(ctx, Math.round(centerX - 1.0F), 2, 3, 2, HudRenderUtil.withAlpha(accent2, 0.72F));

      // Draw degree ticks every 15 degrees
      int baseStep = ((int)Math.floor(normYaw / 15.0F)) * 15;
      for (int offset = -90; offset <= 90; offset += 15) {
         float deg = ((baseStep + offset) % 360.0F + 360.0F) % 360.0F;
         float diff = wrapDeltaDeg(deg - normYaw);
         if (Math.abs(diff) > fovSpan * 0.5F) {
            continue;
         }
         float norm = diff / (fovSpan * 0.5F);
         float tx = centerX + norm * halfW;
         float edgeFade = Math.max(0.0F, Math.min(1.0F, (1.0F - Math.abs(norm)) * 3.8F));

         int degInt = Math.round(deg) % 360;
         boolean isCardinal = degInt % 45 == 0;
         if (isCardinal) {
            int idx = (degInt / 45) % 8;
            String lbl = CARDINALS[idx];
            boolean major = degInt % 90 == 0;
            int col = major
               ? (degInt == 180 ? ThemeManager.INSTANCE.lerpColor(0xFFFFFFFF, accent, 0.45F) : 0xFFF2F7FF)
               : 0xFFB8C7DC;
            float sc = major ? 0.85F : 0.72F;
            float lw = tr.getWidth(lbl) * sc;
            HudRenderUtil.drawScaledText(ctx, tr, lbl, tx - lw * 0.5F, 5.5F, sc, HudRenderUtil.withAlpha(col, edgeFade), false);
            SmoothShapeRenderer.fillSolid(ctx, Math.round(tx), Math.round(tickBaseY), 1, major ? 4 : 3, HudRenderUtil.withAlpha(col, 0.55F * edgeFade));
         } else {
            SmoothShapeRenderer.fillSolid(ctx, Math.round(tx), Math.round(tickBaseY + 1.0F), 1, 2, HudRenderUtil.withAlpha(0xFF93A8C4, 0.38F * edgeFade));
         }
      }

      // Draw Waypoints markers
      if (this.showWaypoints.isEnabled() && mc.player != null) {
         List<WaypointsManager.Waypoint> wps = WaypointsManager.INSTANCE.getForCurrentWorld(mc);
         for (WaypointsManager.Waypoint wp : wps) {
            double dx = wp.x() - mc.player.getX();
            double dz = wp.z() - mc.player.getZ();
            double dist = Math.hypot(dx, dz);
            if (dist < 1.5) {
               continue;
            }
            float targetYaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float diff = wrapDeltaDeg(targetYaw - normYaw);
            if (Math.abs(diff) <= fovSpan * 0.5F) {
               float norm = diff / (fovSpan * 0.5F);
               float mx = centerX + norm * halfW;
               float fade = Math.max(0.15F, Math.min(1.0F, (1.0F - Math.abs(norm)) * 3.5F));
               int wpCol = HudRenderUtil.withAlpha(wp.color(), fade);
               HudRenderUtil.drawRoundedRect(ctx, mx - 2.0F, tickBaseY - 1.0F, 4.0F, 4.0F, 1.5F, wpCol);
               String dTxt = Math.round(dist) + "m";
               float dw = tr.getWidth(dTxt) * 0.56F;
               HudRenderUtil.drawScaledText(ctx, tr, dTxt, mx - dw * 0.5F, tickBaseY + 4.0F, 0.56F, wpCol, false);
            }
         }
      }

      // Draw Active GPS Navigation marker
      if (this.showNavigation.isEnabled() && NavigationManager.INSTANCE.isActive() && mc.player != null) {
         double dx = NavigationManager.INSTANCE.getTargetX() - mc.player.getX();
         double dz = NavigationManager.INSTANCE.getTargetZ() - mc.player.getZ();
         double dist = Math.hypot(dx, dz);
         float targetYaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
         float diff = wrapDeltaDeg(targetYaw - normYaw);
         float clamped = Math.max(-fovSpan * 0.48F, Math.min(fovSpan * 0.48F, diff));
         float norm = clamped / (fovSpan * 0.5F);
         float mx = centerX + norm * halfW;
         int navCol = ThemeManager.INSTANCE.lerpColor(accent, accent2, 0.5F);
         HudRenderUtil.drawRoundedRect(ctx, mx - 2.5F, tickBaseY - 2.0F, 5.0F, 5.0F, 2.0F, navCol);
         String navTxt = "◆ " + Math.round(dist) + "m";
         float nw = tr.getWidth(navTxt) * 0.62F;
         HudRenderUtil.drawScaledText(ctx, tr, navTxt, mx - nw * 0.5F, tickBaseY + 3.5F, 0.62F, navCol, false);
      }

      if (this.showDegrees.isEnabled()) {
         String degStr = Math.round(normYaw) + "°";
         float dw = tr.getWidth(degStr) * 0.66F;
         float pillW = dw + 8.0F;
         HudStyleRenderer.drawTintedGlassPill(ctx, centerX - pillW * 0.5F, h - 9.0F, pillW, 8.5F, 3.5F, accent, 0.92F);
         HudRenderUtil.drawScaledText(ctx, tr, degStr, centerX - dw * 0.5F, h - 7.5F, 0.66F, 0xFFF5FAFF, false);
      }
   }

   private static float wrapDeltaDeg(float deg) {
      float d = ((deg % 360.0F) + 540.0F) % 360.0F - 180.0F;
      return d;
   }
}
