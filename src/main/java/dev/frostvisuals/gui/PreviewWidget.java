package dev.frostvisuals.gui;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.ModuleManager;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.Setting;
import dev.frostvisuals.core.ThemeManager;
import java.awt.Color;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.LivingEntity;

public final class PreviewWidget {
   private int x;
   private int y;
   private int width;
   private int height;
   private float animTime = 0.0F;
   private boolean dragging = false;
   private double lastMouseX;
   private double lastMouseY;
   private float dragYawOffset = 0.28F;
   private float dragPitchOffset = -0.05F;
   private float targetYawOffset = 0.28F;
   private float targetPitchOffset = -0.05F;
   private Module cachedTargetEsp;
   private Module cachedJumpCircles;
   private Module cachedChinaHat;
   private boolean refsCached = false;

   public void setBounds(int x, int y, int width, int height) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
   }

   public void render(DrawContext ctx, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
      if (this.width > 30 && this.height > 40 && !(alpha <= 0.02F)) {
         this.animTime = this.animTime + Math.min(0.1F, dt);
         float lerp = Math.min(1.0F, dt * 10.0F);
         this.dragYawOffset = this.dragYawOffset + (this.targetYawOffset - this.dragYawOffset) * lerp;
         this.dragPitchOffset = this.dragPitchOffset + (this.targetPitchOffset - this.dragPitchOffset) * lerp;
         int topBg = GuiRenderUtil.multiplyAlpha(-368242408, alpha);
         int botBg = GuiRenderUtil.multiplyAlpha(-234353904, alpha);
         boolean hovered = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.x, this.y, this.width, this.height);
         int border = GuiRenderUtil.multiplyAlpha(!hovered && !this.dragging ? 1282243988 : 2056958156, alpha);
         GuiRenderUtil.drawGlassCard(ctx, this.x, this.y, this.width, this.height, 9, topBg, botBg, border, true);
         int padX = Math.max(8, Math.min(12, this.width / 14));
         int titleY = this.y + Math.max(8, Math.min(11, this.height / 16));
         GuiRenderUtil.drawScaledText(ctx, tr, Lang.tr("Preview"), this.x + padX, titleY, 0.96F, GuiRenderUtil.multiplyAlpha(-854276, alpha), false);
         int innerX1 = this.x + 2;
         int innerY1 = this.y + 2;
         int innerX2 = this.x + this.width - 2;
         int innerY2 = this.y + this.height - 2;
         ctx.enableScissor(innerX1, innerY1, innerX2, innerY2);
         int smoothAccent = ThemeManager.INSTANCE.getSmoothAccentColor();
         if (!this.refsCached) {
            this.refsCached = true;
            this.cachedTargetEsp = ModuleManager.INSTANCE.getByName("Target ESP");
            this.cachedJumpCircles = ModuleManager.INSTANCE.getByName("Jump Circles");
            this.cachedChinaHat = ModuleManager.INSTANCE.getByName("China Hat");
         }
         Module targetEsp = this.cachedTargetEsp;
         Module jumpCircles = this.cachedJumpCircles;
         Module chinaHat = this.cachedChinaHat;
         String espMode = getModeValue(targetEsp, "Mode", "Square");
         String espColorMode = getModeValue(targetEsp, "Color Mode", "Theme");
         int espColor = this.resolvePreviewColor(targetEsp, espColorMode, smoothAccent);
         int espColor2 = this.resolvePreviewSecondaryColor(targetEsp, espColorMode, espColor);
         float espSpeed = (float)getNumberValue(targetEsp, "Speed", 1.0);
         float espScale = (float)getNumberValue(targetEsp, "Scale", 1.0);
         float espThickness = (float)getNumberValue(targetEsp, "Thickness", 1.2);
         int espDensity = Math.max(2, Math.min(8, (int)Math.round(getNumberValue(targetEsp, "Density", 4.0))));
         float espHeightOff = (float)getNumberValue(targetEsp, "Height Offset", 0.0);
         boolean espBloom = getBooleanValue(targetEsp, "Bloom Aura", true);
         float espBloomPower = (float)(getNumberValue(targetEsp, "Bloom Power", 70.0) / 100.0);
         boolean espPulseWave = getBooleanValue(targetEsp, "Pulse Wave", false);
         float glowIntensity = (float)(getNumberValue(targetEsp, "Glow Intensity", 85.0) / 100.0);
         glowIntensity = Math.max(0.3F, Math.min(1.25F, glowIntensity));
         boolean espEnabled = targetEsp == null || targetEsp.isEnabled();
         int jumpColor = getEffectiveModuleColor(jumpCircles, smoothAccent);
         boolean jumpEnabled = jumpCircles == null || jumpCircles.isEnabled();
         float centerX = this.x + this.width * 0.5F;
         float feetY = this.y + this.height * 0.8F;
         float torsoY = this.y + this.height * 0.54F - espHeightOff * 22.0F;
         float espFeetY = feetY - espHeightOff * 22.0F;
         this.renderPerspectiveGrid(ctx, innerX1, innerY1, innerX2, innerY2, alpha);
         float jumpAlpha = (jumpEnabled ? 0.92F : 0.28F) * alpha;
         float jumpPulse = 1.0F + (float)Math.sin(this.animTime * 2.4F) * 0.035F;
         float jumpRx = Math.max(18.0F, this.width * 0.255F) * jumpPulse;
         float jumpRy = jumpRx * 0.34F;
         GuiRenderUtil.drawGlowingEllipseRing(ctx, centerX, feetY + 1.0F, jumpRx, jumpRy, 2.0F, 5.5F, jumpColor, jumpAlpha);
         float ripplePhase = this.animTime * 0.45F % 1.0F;
         if (jumpEnabled) {
            float ripScale = 0.85F + ripplePhase * 0.45F;
            float ripAlpha = (1.0F - ripplePhase) * 0.32F * alpha;
            GuiRenderUtil.drawGlowingEllipseRing(ctx, centerX, feetY + 1.0F, jumpRx * ripScale, jumpRy * ripScale, 1.0F, 2.5F, jumpColor, ripAlpha);
         }

         float scaledRx = this.width * 0.3F * Math.max(0.65F, Math.min(1.45F, espScale));
         float scaledRy = this.height * 0.16F * Math.max(0.65F, Math.min(1.45F, espScale));
         if (espEnabled) {
            if (espBloom && espBloomPower > 0.02F && !"Bloom".equalsIgnoreCase(espMode)) {
               GuiRenderUtil.drawGlowingOrb(
                  ctx, centerX, torsoY, scaledRx * 0.22F, scaledRx * (0.95F + 0.35F * espBloomPower), espColor, 0.32F * espBloomPower * glowIntensity * alpha
               );
            }
            if (espPulseWave) {
               float pw = (this.animTime * 0.8F * Math.max(0.2F, espSpeed)) % 1.0F;
               float pwR = scaledRx * (0.55F + pw * 0.9F);
               GuiRenderUtil.drawGlowingEllipseRing(
                  ctx, centerX, espFeetY - 1.0F, pwR, pwR * 0.34F, 1.2F * espThickness, 3.0F, espColor2, (1.0F - pw) * 0.72F * glowIntensity * alpha
               );
            }
            PreviewTargetEspRenderer.renderLayer(
               ctx, espMode, centerX, torsoY, espFeetY, scaledRx, scaledRy, espColor, espColor2, this.animTime, espSpeed, espThickness, espDensity, glowIntensity * alpha, false
            );
         }

         MinecraftClient mc = MinecraftClient.getInstance();
         LivingEntity entity = mc != null ? mc.player : null;
         if (entity != null && alpha > 0.25F) {
            int entityX1 = this.x + 6;
            int entityY1 = titleY + 10;
            int entityX2 = this.x + this.width - 6;
            int entityY2 = (int)(feetY + 8.0F);
            int boxH = Math.max(40, entityY2 - entityY1);
            int entitySize = Math.max(22, Math.min(68, Math.round(boxH * 0.42F)));
            float idleSway = this.dragging ? 0.0F : (float)Math.sin(this.animTime * 1.15F) * 0.18F;
            float totalYaw = this.dragYawOffset + idleSway;
            float lookX = centerX - (float)Math.sin(totalYaw) * 95.0F;
            float lookY = torsoY - 12.0F + this.dragPitchOffset * 70.0F;

            try {
               InventoryScreen.drawEntity(ctx, entityX1, entityY1, entityX2, entityY2, entitySize, 0.0625F, lookX, lookY, entity);
            } catch (Throwable var54) {
               this.renderFallbackSilhouette(ctx, centerX, torsoY, smoothAccent, alpha);
            }
         } else {
            this.renderFallbackSilhouette(ctx, centerX, torsoY, smoothAccent, alpha);
         }

         if (chinaHat != null && chinaHat.isEnabled()) {
            int hatColor = getEffectiveModuleColor(chinaHat, smoothAccent);
            float hatY = this.y + this.height * 0.275F;
            float hatRx = Math.max(12.0F, this.width * 0.16F);
            GuiRenderUtil.drawGlowingEllipseRing(ctx, centerX, hatY, hatRx, hatRx * 0.28F, 1.5F, 3.5F, hatColor, 0.72F * alpha);
         }

         if (espEnabled) {
            PreviewTargetEspRenderer.renderLayer(
               ctx, espMode, centerX, torsoY, espFeetY, scaledRx, scaledRy, espColor, espColor2, this.animTime, espSpeed, espThickness, espDensity, glowIntensity * alpha, true
            );
         }

         ctx.disableScissor();
      }
   }

   private void renderPerspectiveGrid(DrawContext ctx, int x1, int y1, int x2, int y2, float alpha) {
      int w = x2 - x1;
      int h = y2 - y1;
      float horizonY = y1 + h * 0.62F;
      float vanishX = x1 + w * 0.5F;
      int baseGridColor = -14800581;
      int hLines = 6;

      for (int i = 0; i < hLines; i++) {
         float t = (float)(i + 1) / hLines;
         float quad = t * t;
         int ly = Math.round(horizonY + (y2 - horizonY) * quad);
         float lineAlpha = (0.14F + 0.36F * t) * alpha;
         SmoothShapeRenderer.fillSolid(ctx, x1, ly, w, 1, GuiRenderUtil.withAlpha(baseGridColor, lineAlpha));
      }

      int vLines = 8;

      for (int i = -vLines; i <= vLines; i++) {
         float norm = (float)i / vLines;
         float topX = vanishX + norm * w * 0.55F;
         float botX = vanishX + norm * w * 1.45F;
         float edgeFade = Math.max(0.15F, 1.0F - Math.abs(norm) * 0.55F);
         int col = GuiRenderUtil.withAlpha(baseGridColor, 0.34F * edgeFade * alpha);
         GuiRenderUtil.drawLine(ctx, topX, horizonY, botX, y2, col);
      }
   }

   private int resolvePreviewColor(Module targetEsp, String colorMode, int fallbackAccent) {
      if ("Rainbow".equalsIgnoreCase(colorMode)) {
         return Color.HSBtoRGB(this.animTime * 0.25F % 1.0F, 0.85F, 1.0F) | 0xFF000000;
      } else if ("Health".equalsIgnoreCase(colorMode)) {
         float pulse = 0.5F + 0.5F * (float)Math.sin(this.animTime * 1.6F);
         return GuiRenderUtil.lerpColor(-47531, -11731045, pulse);
      } else if ("Dual".equalsIgnoreCase(colorMode)) {
         int base = getEffectiveModuleColor(targetEsp, fallbackAccent);
         int sec = shiftHueSimple(base, 0.16F);
         float blend = 0.5F + 0.5F * (float)Math.sin(this.animTime * 2.2F);
         return GuiRenderUtil.lerpColor(base, sec, blend);
      } else {
         return getEffectiveModuleColor(targetEsp, fallbackAccent);
      }
   }

   private int resolvePreviewSecondaryColor(Module targetEsp, String colorMode, int primaryColor) {
      if ("Rainbow".equalsIgnoreCase(colorMode)) {
         return Color.HSBtoRGB((this.animTime * 0.25F + 0.25F) % 1.0F, 0.85F, 1.0F) | 0xFF000000;
      } else if ("Health".equalsIgnoreCase(colorMode)) {
         return primaryColor;
      } else if ("Dual".equalsIgnoreCase(colorMode)) {
         return shiftHueSimple(primaryColor, 0.16F);
      } else {
         if (targetEsp != null) {
            for (Setting<?> s : targetEsp.getSettings()) {
               if (s instanceof ColorSetting cs) {
                  return cs.isSyncTheme() ? ThemeManager.INSTANCE.getSecondaryAccentColor() : shiftHueSimple(primaryColor, 0.14F);
               }
            }
         }
         return ThemeManager.INSTANCE.getSecondaryAccentColor();
      }
   }

   private static int shiftHueSimple(int argb, float shift) {
      float[] hsb = Color.RGBtoHSB(argb >>> 16 & 0xFF, argb >>> 8 & 0xFF, argb & 0xFF, null);
      float h = (hsb[0] + shift) % 1.0F;
      if (h < 0.0F) {
         h += 1.0F;
      }
      return Color.HSBtoRGB(h, Math.max(0.55F, hsb[1]), Math.max(0.85F, hsb[2])) | 0xFF000000;
   }

   private static boolean getBooleanValue(Module module, String settingName, boolean fallback) {
      if (module == null) {
         return fallback;
      }
      for (Setting<?> s : module.getSettings()) {
         if (s instanceof BooleanSetting bs && s.getName().equalsIgnoreCase(settingName)) {
            return bs.isEnabled();
         }
      }
      return fallback;
   }

   private void renderFallbackSilhouette(DrawContext ctx, float cx, float cy, int accent, float alpha) {
      int bodyCol = GuiRenderUtil.withAlpha(-14734790, 0.85F * alpha);
      int rimCol = GuiRenderUtil.withAlpha(accent, 0.45F * alpha);
      GuiRenderUtil.fillRoundedRect(ctx, Math.round(cx - 10.0F), Math.round(cy - 36.0F), 20, 20, 3, bodyCol);
      GuiRenderUtil.drawRoundedBorder(ctx, Math.round(cx - 10.0F), Math.round(cy - 36.0F), 20, 20, 3, rimCol);
      GuiRenderUtil.fillRoundedRect(ctx, Math.round(cx - 12.0F), Math.round(cy - 14.0F), 24, 28, 3, bodyCol);
      GuiRenderUtil.drawRoundedBorder(ctx, Math.round(cx - 12.0F), Math.round(cy - 14.0F), 24, 28, 3, rimCol);
      GuiRenderUtil.fillRoundedRect(ctx, Math.round(cx - 11.0F), Math.round(cy + 16.0F), 9, 24, 2, bodyCol);
      GuiRenderUtil.fillRoundedRect(ctx, Math.round(cx + 2.0F), Math.round(cy + 16.0F), 9, 24, 2, bodyCol);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && GuiRenderUtil.isPointInRect(mouseX, mouseY, this.x, this.y, this.width, this.height)) {
         this.dragging = true;
         this.lastMouseX = mouseX;
         this.lastMouseY = mouseY;
         return true;
      } else {
         return false;
      }
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button) {
      if (this.dragging && button == 0) {
         double dx = mouseX - this.lastMouseX;
         double dy = mouseY - this.lastMouseY;
         this.lastMouseX = mouseX;
         this.lastMouseY = mouseY;
         this.targetYawOffset = Math.max(-1.45F, Math.min(1.45F, this.targetYawOffset + (float)dx * 0.022F));
         this.targetPitchOffset = Math.max(-0.65F, Math.min(0.65F, this.targetPitchOffset + (float)dy * 0.015F));
         return true;
      } else {
         return false;
      }
   }

   public void mouseReleased() {
      this.dragging = false;
   }

   private static String getModeValue(Module module, String settingName, String fallback) {
      if (module == null) {
         return fallback;
      } else {
         for (Setting<?> s : module.getSettings()) {
            if (s instanceof ModeSetting ms && s.getName().equalsIgnoreCase(settingName)) {
               return ms.getValue();
            }
         }

         for (Setting<?> sx : module.getSettings()) {
            if (sx instanceof ModeSetting ms) {
               return ms.getValue();
            }
         }

         return fallback;
      }
   }

   private static double getNumberValue(Module module, String settingName, double fallback) {
      if (module == null) {
         return fallback;
      } else {
         for (Setting<?> s : module.getSettings()) {
            if (s instanceof NumberSetting ns && s.getName().equalsIgnoreCase(settingName)) {
               return ns.getValue();
            }
         }

         return fallback;
      }
   }

   private static int getEffectiveModuleColor(Module module, int fallbackAccent) {
      if (module == null) {
         return fallbackAccent;
      } else {
         for (Setting<?> s : module.getSettings()) {
            if (s instanceof ColorSetting cs) {
               return cs.isSyncTheme() ? fallbackAccent : cs.getEffectiveColor();
            }
         }

         return fallbackAccent;
      }
   }
}
