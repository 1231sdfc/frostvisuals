package dev.frostvisuals.gui;

import dev.frostvisuals.core.Lang;
import java.awt.Color;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public final class GuiControlRenderer {
   private GuiControlRenderer() {
   }

   public static void drawToggleSwitch(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, float animProgress, int accentColor, boolean hovered) {
      float p = Math.max(0.0F, Math.min(1.0F, animProgress));
      int r = h / 2;
      if (p > 0.05F) {
         GuiRenderUtil.drawRoundedGlow(ctx, x, y, w, h, r, accentColor, 4, (hovered ? 0.34F : 0.25F) * p);
      }

      int trackCol = GuiRenderUtil.lerpColor(-15526112, accentColor, p);
      GuiRenderUtil.fillRoundedRect(ctx, x, y, w, h, r, trackCol);
      int borderCol = GuiRenderUtil.lerpColor(
         hovered ? 1786087070 : 1247307128, GuiRenderUtil.withAlpha(GuiRenderUtil.lerpColor(accentColor, -1, 0.45F), 0.75F), p
      );
      GuiRenderUtil.drawRoundedBorder(ctx, x, y, w, h, r, borderCol);
      float textScale = Math.max(0.65F, Math.min(0.82F, (h - 5.0F) / 9.0F));
      float textY = y + (h - 8.0F * textScale) * 0.5F + 0.5F;
      if (p >= 0.45F) {
         float alpha = Math.min(1.0F, (p - 0.45F) / 0.55F);
         int labelCol = GuiRenderUtil.multiplyAlpha(GuiRenderUtil.getContrastTextColor(accentColor), alpha);
         String label = Lang.tr("ON");
         float lw = GuiRenderUtil.getScaledTextWidth(tr, label, textScale);
         float leftSpace = w - h;
         float tx = x + 3.0F + Math.max(0.0F, (leftSpace - lw) * 0.5F);
         GuiRenderUtil.drawScaledText(ctx, tr, label, tx, textY, textScale, labelCol, false);
      } else {
         float alpha = Math.min(1.0F, (0.45F - p) / 0.45F);
         int labelCol = GuiRenderUtil.multiplyAlpha(-8550245, alpha);
         String label = Lang.tr("OFF");
         float lw = GuiRenderUtil.getScaledTextWidth(tr, label, textScale);
         float rightSpace = w - h;
         float tx = x + h - 2.0F + Math.max(0.0F, (rightSpace - lw) * 0.5F);
         GuiRenderUtil.drawScaledText(ctx, tr, label, tx, textY, textScale, labelCol, false);
      }

      float knobR = (h - 4.5F) * 0.5F;
      float knobMinX = x + r;
      float knobMaxX = x + w - r;
      float knobCx = knobMinX + (knobMaxX - knobMinX) * p;
      float knobCy = y + h * 0.5F;
      if (p > 0.2F) {
         GuiRenderUtil.fillCircle(ctx, knobCx, knobCy + 0.5F, knobR + 0.5F, GuiRenderUtil.withAlpha(-16777216, 0.22F * p));
      }

      int knobCol = GuiRenderUtil.lerpColor(-13353910, -459521, p);
      GuiRenderUtil.fillCircle(ctx, knobCx, knobCy, knobR, knobCol);
   }

   public static void drawSlider(DrawContext ctx, int x, int y, int w, int trackH, float progress, int accentColor, boolean activeOrHover) {
      float p = Math.max(0.0F, Math.min(1.0F, progress));
      int r = Math.max(2, trackH / 2);
      GuiRenderUtil.fillRoundedRect(ctx, x, y, w, trackH, r, -13946046);
      int fillW = Math.max(trackH, Math.round(w * p));
      if (p > 0.005F) {
         GuiRenderUtil.drawRoundedGlow(ctx, x, y, fillW, trackH, r, accentColor, 3, activeOrHover ? 0.34F : 0.22F);
         GuiRenderUtil.fillRoundedRect(ctx, x, y, fillW, trackH, r, accentColor);
      }

      float thumbX = x + w * p;
      float thumbY = y + trackH * 0.5F;
      float thumbR = activeOrHover ? 5.2F : 4.6F;
      GuiRenderUtil.fillCircle(ctx, thumbX, thumbY + 0.6F, thumbR + 0.8F, 1157627904);
      GuiRenderUtil.fillCircle(ctx, thumbX, thumbY, thumbR, -1);
   }

   public static void drawRainbowHueBar(DrawContext ctx, int x, int y, int w, int h, float hue, boolean activeOrHover) {
      if (w > 4 && h > 4) {
         int r = Math.min(5, h / 2);
         if (SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.drawRainbowBar(ctx, x, y, w, h, -1);
         } else {
            for (int dx = 0; dx < w; dx += 2) {
               int colW = Math.min(2, w - dx);
               float hNorm = (float)dx / Math.max(1, w - 1);
               int rgb = Color.HSBtoRGB(hNorm, 0.92F, 1.0F) | 0xFF000000;
               int topInset = 0;
               if (dx < r) {
                  double rx = r - dx - 0.5;
                  topInset = (int)Math.ceil(r - Math.sqrt(Math.max(0.0, r * r - rx * rx)));
               } else if (dx >= w - r) {
                  double rx = dx - (w - r) + 0.5;
                  topInset = (int)Math.ceil(r - Math.sqrt(Math.max(0.0, r * r - rx * rx)));
               }

               int y1 = y + topInset;
               int y2 = y + h - topInset;
               if (y2 > y1) {
                  ctx.fill(x + dx, y1, x + dx + colW, y2, rgb);
               }
            }
         }

         GuiRenderUtil.drawRoundedBorder(ctx, x, y, w, h, r, activeOrHover ? -2130706433 : 1172105464);
         float clampedHue = Math.max(0.0F, Math.min(1.0F, hue));
         float thumbX = x + 4.0F + (w - 8.0F) * clampedHue;
         float thumbY = y + h * 0.5F;
         float thumbR = activeOrHover ? 4.8F : 4.2F;
         GuiRenderUtil.fillCircle(ctx, thumbX, thumbY, thumbR + 1.1F, -1610085358);
         GuiRenderUtil.fillCircle(ctx, thumbX, thumbY, thumbR, -1);
      }
   }

   public static void drawSegmentedControl(
      DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, List<String> modes, float animIndex, int selectedIndex, int accentColor, int hoveredIndex
   ) {
      if (modes != null && !modes.isEmpty()) {
         int r = h / 2;
         GuiRenderUtil.fillRoundedRect(ctx, x, y, w, h, r, -670232296);
         GuiRenderUtil.drawRoundedBorder(ctx, x, y, w, h, r, 1146973572);
         int count = modes.size();
         float segW = (float)(w - 4) / count;
         float clampedAnim = Math.max(0.0F, Math.min((float)(count - 1), animIndex));
         int pillX = Math.round(x + 2 + clampedAnim * segW);
         int pillW = Math.max(8, Math.round(segW));
         int pillY = y + 2;
         int pillH = h - 4;
         int pillR = pillH / 2;
         GuiRenderUtil.drawRoundedGlow(ctx, pillX, pillY, pillW, pillH, pillR, accentColor, 3, 0.28F);
         GuiRenderUtil.fillRoundedRect(ctx, pillX, pillY, pillW, pillH, pillR, accentColor);
         int activeTextCol = GuiRenderUtil.getContrastTextColor(accentColor);
         float textScale = count > 3 ? 0.8F : 0.9F;

         for (int i = 0; i < count; i++) {
            String label = Lang.mode(modes.get(i));
            float sx = x + 2 + i * segW;
            float maxLabelW = segW - 4.0F;
            float scale = textScale;
            float measuredW = GuiRenderUtil.getScaledTextWidth(tr, label, scale);
            if (measuredW > maxLabelW && measuredW > 0.0F) {
               scale = Math.max(0.55F, scale * (maxLabelW / measuredW));
               measuredW = GuiRenderUtil.getScaledTextWidth(tr, label, scale);
            }

            float tx = sx + (segW - measuredW) * 0.5F;
            float ty = y + (h - 8.0F * scale) * 0.5F + 0.5F;
            int textCol = i == selectedIndex ? activeTextCol : (i == hoveredIndex ? -854276 : -4668204);
            GuiRenderUtil.drawScaledText(ctx, tr, label, tx, ty, scale, textCol, false);
         }
      }
   }

   public static void drawSearchIcon(DrawContext ctx, float x, float y, float size, int color) {
      float r = size * 0.34F;
      float cx = x + r + 1.0F;
      float cy = y + r + 1.0F;
      GuiRenderUtil.drawCircleOutline(ctx, cx, cy, r, 1.15F, color);
      float startX = cx + r * 0.72F;
      float startY = cy + r * 0.72F;
      float endX = x + size - 0.5F;
      float endY = y + size - 0.5F;
      GuiRenderUtil.drawLine(ctx, startX, startY, endX, endY, color);
      GuiRenderUtil.drawLine(ctx, startX + 0.5F, startY, endX + 0.5F, endY, GuiRenderUtil.multiplyAlpha(color, 0.65F));
   }
}
