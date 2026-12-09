package dev.frostvisuals.gui;

import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.ThemeManager;
import java.awt.Color;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public final class ThemeAccentWidget {
   private int x;
   private int y;
   private int width;
   private int height;
   private final float[] hoverAnims = new float[16];
   private final float[] selectAnims = new float[16];
   private boolean draggingHue1 = false;
   private boolean draggingHue2 = false;
   private int hueX;
   private int hue1Y;
   private int hue2Y;
   private int hueW;
   private int hueH;
   private int modeBtnX;
   private int modeBtnY;
   private int modeBtnW;
   private int modeBtnH;

   public ThemeAccentWidget() {
      int active = ThemeManager.INSTANCE.getAccentIndex();
      if (active >= 0 && active < this.selectAnims.length) {
         this.selectAnims[active] = 1.0F;
      }
   }

   public void setBounds(int x, int y, int width, int height) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
   }

   public void render(DrawContext ctx, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
      if (this.width > 20 && this.height > 20 && !(alpha <= 0.02F)) {
         int topBg = GuiRenderUtil.multiplyAlpha(-502130912, alpha);
         int botBg = GuiRenderUtil.multiplyAlpha(-334753769, alpha);
         boolean cardHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.x, this.y, this.width, this.height);
         int border = GuiRenderUtil.multiplyAlpha(cardHover ? 2056958156 : 1282243988, alpha);
         GuiRenderUtil.drawGlassCard(ctx, this.x, this.y, this.width, this.height, 9, topBg, botBg, border, true);
         int padX = Math.max(8, Math.min(12, this.width / 14));
         int titleY = this.y + Math.max(4, Math.min(7, this.height / 12));
         int accent = ThemeManager.INSTANCE.getSmoothAccentColor();

         // Mode pill on the right of the header
         String modeText = Lang.mode(ThemeManager.INSTANCE.getAnimMode().getDisplayName());
         float mScale = 0.72F;
         this.modeBtnW = Math.min(this.width / 2, Math.round(tr.getWidth(modeText) * mScale) + 10);
         this.modeBtnH = 11;
         this.modeBtnX = this.x + this.width - padX - this.modeBtnW;
         this.modeBtnY = titleY - 1;
         boolean modeHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.modeBtnX, this.modeBtnY, this.modeBtnW, this.modeBtnH);
         boolean animated = ThemeManager.INSTANCE.getAnimMode() != ThemeManager.ThemeAnimMode.STATIC;
         int modeBg = animated
            ? GuiRenderUtil.withAlpha(accent, modeHover ? 0.42F : 0.28F)
            : (modeHover ? 1311980619 : 908275778);
         int modeBorder = animated ? GuiRenderUtil.withAlpha(accent, 0.78F) : (modeHover ? 2056958156 : 1282243988);
         GuiRenderUtil.fillRoundedRect(ctx, this.modeBtnX, this.modeBtnY, this.modeBtnW, this.modeBtnH, 5, GuiRenderUtil.multiplyAlpha(modeBg, alpha));
         GuiRenderUtil.drawRoundedBorder(ctx, this.modeBtnX, this.modeBtnY, this.modeBtnW, this.modeBtnH, 5, GuiRenderUtil.multiplyAlpha(modeBorder, alpha));
         float mtW = tr.getWidth(modeText) * mScale;
         GuiRenderUtil.drawScaledText(
            ctx, tr, modeText, this.modeBtnX + (this.modeBtnW - mtW) * 0.5F, this.modeBtnY + 2.5F, mScale,
            GuiRenderUtil.multiplyAlpha(animated ? -1 : -3614998, alpha), false
         );

         int maxTitleW = Math.max(24, this.modeBtnX - (this.x + padX) - 4);
         String title = GuiTextUtil.trimToScaledWidth(tr, Lang.tr("Theme Accent"), maxTitleW, 0.88F);
         GuiRenderUtil.drawScaledText(ctx, tr, title, this.x + padX, titleY, 0.88F, GuiRenderUtil.multiplyAlpha(-854276, alpha), false);

         int[] presets = ThemeManager.INSTANCE.getPresets();
         int activeIdx = ThemeManager.INSTANCE.isUsingCustomColor() || ThemeManager.INSTANCE.isUsingCustomSecondary()
            ? -1 : ThemeManager.INSTANCE.getAccentIndex();
         int count = presets.length;
         if (count != 0) {
            int cols = Math.min(5, count);
            int rows = (count + cols - 1) / cols;
            this.hueH = 5;
            this.hueX = this.x + padX;
            this.hueW = Math.max(24, this.width - padX * 2);
            this.hue2Y = this.y + this.height - this.hueH - 5;
            this.hue1Y = this.hue2Y - this.hueH - 4;

            int gridTop = titleY + 11;
            int gridBottom = this.hue1Y - 4;
            int availH = Math.max(14, gridBottom - gridTop);
            float rowH = (float)availH / Math.max(1, rows);
            float innerW = Math.max(24.0F, this.width - padX * 2.0F);
            float colW = innerW / cols;
            float radius = Math.max(3.4F, Math.min(5.8F, Math.min(colW * 0.34F, rowH * 0.36F)));
            float lerpRate = Math.min(1.0F, dt * 14.0F);

            for (int i = 0; i < count; i++) {
               int col = i % cols;
               int row = i / cols;
               float cx = this.x + padX + colW * (col + 0.5F);
               float cy = gridTop + rowH * (row + 0.5F);
               boolean hovered = distSq(mouseX, mouseY, cx, cy) <= (radius + 3.2F) * (radius + 3.2F);
               boolean selected = i == activeIdx;
               if (i < this.hoverAnims.length) {
                  this.hoverAnims[i] = this.hoverAnims[i] + ((hovered ? 1.0F : 0.0F) - this.hoverAnims[i]) * lerpRate;
                  this.selectAnims[i] = this.selectAnims[i] + ((selected ? 1.0F : 0.0F) - this.selectAnims[i]) * lerpRate;
               }

               float hAnim = i < this.hoverAnims.length ? this.hoverAnims[i] : (hovered ? 1.0F : 0.0F);
               float sAnim = i < this.selectAnims.length ? this.selectAnims[i] : (selected ? 1.0F : 0.0F);
               int swatchColor = presets[i];
               if (sAnim > 0.03F) {
                  int haloCol = GuiRenderUtil.withAlpha(swatchColor, 0.3F * sAnim * alpha);
                  GuiRenderUtil.drawCircleOutline(ctx, cx, cy, radius + 2.8F, 2.0F, haloCol);
               }

               float ringStrength = Math.max(sAnim, hAnim * 0.45F);
               if (ringStrength > 0.03F) {
                  GuiRenderUtil.drawCircleOutline(ctx, cx, cy, radius + 0.9F, 1.0F, GuiRenderUtil.withAlpha(-16118251, 0.9F * ringStrength * alpha));
                  int ringColor = GuiRenderUtil.lerpColor(-2562312, swatchColor, 0.35F);
                  GuiRenderUtil.drawCircleOutline(
                     ctx, cx, cy, radius + 1.9F, 0.95F, GuiRenderUtil.withAlpha(ringColor, (0.95F * sAnim + 0.45F * hAnim * (1.0F - sAnim)) * alpha)
                  );
               }

               float drawR = radius + hAnim * 0.38F;
               GuiRenderUtil.fillCircle(ctx, cx, cy, drawR, GuiRenderUtil.multiplyAlpha(swatchColor, alpha));
               GuiRenderUtil.drawCircleOutline(ctx, cx, cy, drawR - 0.3F, 0.6F, GuiRenderUtil.withAlpha(-1, (0.16F + 0.16F * sAnim) * alpha));
            }

            // Primary custom hue bar
            this.renderHueBar(ctx, this.hue1Y, ThemeManager.INSTANCE.isUsingCustomColor(), ThemeManager.INSTANCE.getBaseAccentColor(), alpha);
            // Secondary gradient hue bar
            this.renderHueBar(ctx, this.hue2Y, ThemeManager.INSTANCE.isUsingCustomSecondary(), ThemeManager.INSTANCE.getBaseSecondaryColor(), alpha);
         }
      }
   }

   private void renderHueBar(DrawContext ctx, int barY, boolean activeCustom, int currentColor, float alpha) {
      if (SmoothShapeRenderer.ensureInitialized()) {
         SmoothShapeRenderer.drawRainbowBar(ctx, this.hueX, barY, this.hueW, this.hueH, GuiRenderUtil.withAlpha(-1, alpha));
      } else {
         int segments = 18;
         for (int s = 0; s < segments; s++) {
            int sx = this.hueX + s * this.hueW / segments;
            int ex = this.hueX + (s + 1) * this.hueW / segments;
            float h = (float)s / segments;
            int rgb = Color.HSBtoRGB(h, 0.8F, 1.0F) | 0xFF000000;
            SmoothShapeRenderer.fillSolid(ctx, sx, barY, Math.max(1, ex - sx), this.hueH, GuiRenderUtil.multiplyAlpha(rgb, alpha));
         }
      }
      GuiRenderUtil.drawRoundedBorder(
         ctx, this.hueX, barY, this.hueW, this.hueH, 2,
         GuiRenderUtil.multiplyAlpha(activeCustom ? -520093697 : 1486928080, alpha)
      );
      float[] hsb = Color.RGBtoHSB(currentColor >>> 16 & 0xFF, currentColor >>> 8 & 0xFF, currentColor & 0xFF, null);
      float knobX = this.hueX + hsb[0] * this.hueW;
      float knobR = activeCustom ? 3.4F : 2.6F;
      GuiRenderUtil.fillCircle(ctx, knobX, barY + this.hueH * 0.5F, knobR, GuiRenderUtil.multiplyAlpha(-1, alpha));
      GuiRenderUtil.fillCircle(ctx, knobX, barY + this.hueH * 0.5F, knobR - 1.1F, GuiRenderUtil.multiplyAlpha(currentColor, alpha));
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && GuiRenderUtil.isPointInRect(mouseX, mouseY, this.x, this.y, this.width, this.height)) {
         if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.modeBtnX - 2, this.modeBtnY - 2, this.modeBtnW + 4, this.modeBtnH + 4)) {
            ThemeManager.INSTANCE.cycleAnimMode();
            ConfigManager.INSTANCE.saveDefault();
            return true;
         }
         if (mouseX >= this.hueX - 2 && mouseX <= this.hueX + this.hueW + 2) {
            if (mouseY >= this.hue1Y - 2 && mouseY <= this.hue1Y + this.hueH + 2) {
               this.draggingHue1 = true;
               this.applyHueAt(mouseX, false);
               return true;
            }
            if (mouseY >= this.hue2Y - 2 && mouseY <= this.hue2Y + this.hueH + 2) {
               this.draggingHue2 = true;
               this.applyHueAt(mouseX, true);
               return true;
            }
         }

         int[] presets = ThemeManager.INSTANCE.getPresets();
         int count = presets.length;
         if (count == 0) {
            return false;
         }
         int padX = Math.max(8, Math.min(12, this.width / 14));
         int titleY = this.y + Math.max(4, Math.min(7, this.height / 12));
         int cols = Math.min(5, count);
         int rows = (count + cols - 1) / cols;
         int gridTop = titleY + 11;
         int gridBottom = this.hue1Y - 4;
         int availH = Math.max(14, gridBottom - gridTop);
         float rowH = (float)availH / Math.max(1, rows);
         float innerW = Math.max(24.0F, this.width - padX * 2.0F);
         float colW = innerW / cols;
         float hitR = Math.max(5.5F, Math.min(9.5F, Math.min(colW, rowH) * 0.45F));

         for (int i = 0; i < count; i++) {
            int col = i % cols;
            int row = i / cols;
            float cx = this.x + padX + colW * (col + 0.5F);
            float cy = gridTop + rowH * (row + 0.5F);
            if (distSq(mouseX, mouseY, cx, cy) <= hitR * hitR) {
               ThemeManager.INSTANCE.setAccentIndex(i);
               ConfigManager.INSTANCE.saveDefault();
               return true;
            }
         }
         return false;
      }
      return false;
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button) {
      if (button == 0) {
         if (this.draggingHue1) {
            this.applyHueAt(mouseX, false);
            return true;
         }
         if (this.draggingHue2) {
            this.applyHueAt(mouseX, true);
            return true;
         }
      }
      return false;
   }

   public void mouseReleased() {
      if (this.draggingHue1 || this.draggingHue2) {
         this.draggingHue1 = false;
         this.draggingHue2 = false;
         ConfigManager.INSTANCE.saveDefault();
      }
   }

   private void applyHueAt(double mouseX, boolean secondary) {
      float t = Math.max(0.0F, Math.min(1.0F, (float)((mouseX - this.hueX) / Math.max(1, this.hueW))));
      int rgb = Color.HSBtoRGB(t, 0.8F, 1.0F) | 0xFF000000;
      if (secondary) {
         ThemeManager.INSTANCE.setCustomSecondaryColor(rgb);
      } else {
         ThemeManager.INSTANCE.setCustomAccentColor(rgb);
      }
   }

   private static float distSq(double x1, double y1, float x2, float y2) {
      float dx = (float)x1 - x2;
      float dy = (float)y1 - y2;
      return dx * dx + dy * dy;
   }
}
