package dev.frostvisuals.gui;

import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.visuals.ClickGuiModule;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix3x2fStack;

public final class GuiRenderUtil {
   public static final int WINDOW_TOP = -870044872;
   public static final int WINDOW_BOTTOM = -703260124;
   public static final int WINDOW_BORDER = 1653514424;
   public static final int WINDOW_SHEEN = 652406527;
   public static final int CARD_BG_TOP = -502130912;
   public static final int CARD_BG_BOTTOM = -334753769;
   public static final int CARD_INSPECTOR_TOP = -368176357;
   public static final int CARD_INSPECTOR_BOTTOM = -234222317;
   public static final int CARD_BORDER = 1282243988;
   public static final int CARD_BORDER_HOVER = 2056958156;
   public static final int CARD_BORDER_SELECTED = -588712705;
   public static final int TAB_BAR_BG = -871229922;
   public static final int TAB_BAR_BORDER = 980188564;
   public static final int TAB_ACTIVE_PILL = -722691;
   public static final int SEARCH_BG = 1311980619;
   public static final int SEARCH_BG_FOCUS = 1916487257;
   public static final int SEARCH_BORDER = 1652592549;
   public static final int TEXT_PRIMARY = -854276;
   public static final int TEXT_SECONDARY = -4668204;
   public static final int TEXT_MUTED = -8549730;
   public static final int TEXT_DARK = -16052200;
   public static final int TOGGLE_OFF_BG = -15526112;
   public static final int TOGGLE_OFF_BORDER = 1247307128;
   public static final int TOGGLE_OFF_KNOB = -13353910;
   public static final int SLIDER_TRACK_BG = -13946046;

   private GuiRenderUtil() {
   }

   public static int multiplyAlpha(int argb, float factor) {
      int a = argb >>> 24 & 0xFF;
      int na = Math.max(0, Math.min(255, Math.round(a * Math.max(0.0F, Math.min(1.0F, factor)))));
      return na << 24 | argb & 16777215;
   }

   public static int withAlpha(int rgbOrArgb, int alpha255) {
      int a = Math.max(0, Math.min(255, alpha255));
      return a << 24 | rgbOrArgb & 16777215;
   }

   public static int withAlpha(int rgbOrArgb, float alpha) {
      return withAlpha(rgbOrArgb, Math.round(alpha * 255.0F));
   }

   public static int lerpColor(int c1, int c2, float t) {
      return ThemeManager.INSTANCE.lerpColor(c1, c2, t);
   }

   public static int getContrastTextColor(int bgColor) {
      int r = bgColor >>> 16 & 0xFF;
      int g = bgColor >>> 8 & 0xFF;
      int b = bgColor & 0xFF;
      float lum = (0.299F * r + 0.587F * g + 0.114F * b) / 255.0F;
      return lum > 0.56F ? -16052200 : -854276;
   }

   public static float easeOutCubic(float t) {
      float c = Math.max(0.0F, Math.min(1.0F, t));
      float inv = 1.0F - c;
      return 1.0F - inv * inv * inv;
   }

   public static void fillRoundedRect(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
      if (w > 0 && h > 0 && (color >>> 24 & 0xFF) != 0) {
         int r = Math.min(radius, Math.min(w / 2, h / 2));
         if (r <= 0) {
            if (ClickGuiModule.isSmoothMode() && SmoothShapeRenderer.ensureInitialized()) {
               SmoothShapeRenderer.fillSolid(ctx, x, y, w, h, color);
            } else {
               ctx.fill(x, y, x + w, y + h, color);
            }
         } else if (ClickGuiModule.isSmoothMode() && r >= 2 && SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.fillRoundedRect(ctx, x, y, w, h, r, color);
         } else {
            if (h > 2 * r) {
               ctx.fill(x, y + r, x + w, y + h - r, color);
            }

            for (int dy = 0; dy < r; dy++) {
               int inset = cornerInset(dy, r);
               int leftInner = x + inset;
               int rightInner = x + w - inset;
               if (rightInner > leftInner) {
                  int topY = y + dy;
                  int botY = y + h - 1 - dy;
                  ctx.fill(leftInner, topY, rightInner, topY + 1, color);
                  if (botY != topY) {
                     ctx.fill(leftInner, botY, rightInner, botY + 1, color);
                  }
               }
            }
         }
      }
   }

   public static void fillRoundedRectGradient(DrawContext ctx, int x, int y, int w, int h, int radius, int topColor, int bottomColor) {
      if (w > 0 && h > 0) {
         int r = Math.min(radius, Math.min(w / 2, h / 2));
         if (r <= 0) {
            ctx.fillGradient(x, y, x + w, y + h, topColor, bottomColor);
         } else if (ClickGuiModule.isSmoothMode() && r >= 2 && SmoothShapeRenderer.ensureInitialized()) {
            int base = lerpColor(topColor, bottomColor, 0.5F);
            SmoothShapeRenderer.fillRoundedRect(ctx, x, y, w, h, r, base);
            if (w > 6 && h > 10 && topColor != bottomColor) {
               int topAlpha = topColor >>> 24 & 0xFF;
               int topHighlight = withAlpha(topColor, Math.round(topAlpha * 0.28F));
               SmoothShapeRenderer.fillRoundedRect(ctx, x + 1, y + 1, w - 2, h / 2, Math.max(1, r - 1), topHighlight);
            }
         } else {
            if (h > 2 * r) {
               float tTop = (float)r / h;
               float tBot = (float)(h - r) / h;
               ctx.fillGradient(x, y + r, x + w, y + h - r, lerpColor(topColor, bottomColor, tTop), lerpColor(topColor, bottomColor, tBot));
            }

            for (int dy = 0; dy < r; dy++) {
               int inset = cornerInset(dy, r);
               int leftInner = x + inset;
               int rightInner = x + w - inset;
               if (rightInner > leftInner) {
                  int topY = y + dy;
                  int botY = y + h - 1 - dy;
                  int cTop = lerpColor(topColor, bottomColor, (float)dy / Math.max(1, h - 1));
                  int cBot = lerpColor(topColor, bottomColor, (float)(h - 1 - dy) / Math.max(1, h - 1));
                  ctx.fill(leftInner, topY, rightInner, topY + 1, cTop);
                  if (botY != topY) {
                     ctx.fill(leftInner, botY, rightInner, botY + 1, cBot);
                  }
               }
            }
         }
      }
   }

   public static void drawRoundedBorder(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
      if (w > 1 && h > 1 && (color >>> 24 & 0xFF) != 0) {
         int r = Math.min(radius, Math.min(w / 2, h / 2));
         if (r <= 0) {
            ctx.fill(x, y, x + w, y + 1, color);
            ctx.fill(x, y + h - 1, x + w, y + h, color);
            ctx.fill(x, y + 1, x + 1, y + h - 1, color);
            ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
         } else if (ClickGuiModule.isSmoothMode() && r >= 2 && SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.drawRoundedBorder(ctx, x, y, w, h, r, color);
         } else {
            if (w > 2 * r) {
               ctx.fill(x + r, y, x + w - r, y + 1, color);
               ctx.fill(x + r, y + h - 1, x + w - r, y + h, color);
            }

            if (h > 2 * r) {
               ctx.fill(x, y + r, x + 1, y + h - r, color);
               ctx.fill(x + w - 1, y + r, x + w, y + h - r, color);
            }

            int prevInset = cornerInset(0, r);
            if (prevInset < r) {
               ctx.fill(x + prevInset, y, x + r, y + 1, color);
               ctx.fill(x + w - r, y, x + w - prevInset, y + 1, color);
               ctx.fill(x + prevInset, y + h - 1, x + r, y + h, color);
               ctx.fill(x + w - r, y + h - 1, x + w - prevInset, y + h, color);
            }

            for (int dy = 1; dy < r; dy++) {
               int inset = cornerInset(dy, r);
               int span = Math.max(1, prevInset - inset);
               int ty = y + dy;
               ctx.fill(x + inset, ty, x + inset + span, ty + 1, color);
               ctx.fill(x + w - inset - span, ty, x + w - inset, ty + 1, color);
               int by = y + h - 1 - dy;
               if (by != ty) {
                  ctx.fill(x + inset, by, x + inset + span, by + 1, color);
                  ctx.fill(x + w - inset - span, by, x + w - inset, by + 1, color);
               }

               prevInset = inset;
            }
         }
      }
   }

   private static int cornerInset(int dy, int r) {
      double cy = r - dy - 0.5;
      double dx = r - Math.sqrt(Math.max(0.0, r * r - cy * cy));
      return Math.max(0, (int)Math.floor(dx + 0.35));
   }

   public static void drawRoundedGlow(DrawContext ctx, int x, int y, int w, int h, int radius, int glowColor, int spread, float maxAlpha) {
      if (spread > 0 && !(maxAlpha <= 0.005F)) {
         if (ClickGuiModule.isSmoothMode() && SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.drawSoftGlow(ctx, x, y, w, h, radius, Math.max(2.0F, spread * 1.15F), withAlpha(glowColor, maxAlpha * 0.95F));
         } else {
            int steps = Math.min(2, spread);

            for (int s = steps; s >= 1; s--) {
               int offset = Math.max(1, Math.round((float)s * spread / steps));
               float t = 1.0F - s / (steps + 1.0F);
               float a = maxAlpha * t * t;
               int col = withAlpha(glowColor, a);
               drawRoundedBorder(ctx, x - offset, y - offset, w + offset * 2, h + offset * 2, radius + offset, col);
            }
         }
      }
   }

   public static void drawGlassCard(DrawContext ctx, int x, int y, int w, int h, int radius, int topColor, int bottomColor, int borderColor, boolean topSheen) {
      String theme = ClickGuiModule.getActiveHudTheme();
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      float alpha = (topColor >>> 24 & 0xFF) / 255.0F;
      if ("Hard".equalsIgnoreCase(theme)) {
         fillRoundedRectGradient(ctx, x, y, w, h, 0, topColor, bottomColor);
         drawRoundedBorder(ctx, x, y, w, h, 0, lerpColor(borderColor, accent, 0.2F));
         if (topSheen && h > 16) {
            SmoothShapeRenderer.fillSolid(ctx, x, y, 2, Math.min(18, h / 3), withAlpha(accent, 0.85F * alpha));
         }
      } else if ("Glass".equalsIgnoreCase(theme)) {
         int airyTop = multiplyAlpha(lerpColor(topColor, -1474023614, 0.35F), 0.9F);
         int airyBot = multiplyAlpha(lerpColor(bottomColor, -1273421262, 0.35F), 0.92F);
         fillRoundedRectGradient(ctx, x, y, w, h, radius, airyTop, airyBot);
         if (topSheen && ClickGuiModule.isSmoothMode() && SmoothShapeRenderer.ensureInitialized() && w > 36) {
            SmoothShapeRenderer.drawHorizGlint(ctx, x + w * 0.45F, y + 0.5F, Math.min(w * 0.48F, 90.0F), 4.5F, withAlpha(-1, 0.42F * alpha));
         }

         drawRoundedBorder(ctx, x, y, w, h, radius, lerpColor(borderColor, withAlpha(-1379073, alpha), 0.42F));
      } else if ("Maximalism".equalsIgnoreCase(theme)) {
         fillRoundedRectGradient(ctx, x, y, w, h, radius, topColor, bottomColor);
         if (topSheen && ClickGuiModule.isSmoothMode() && SmoothShapeRenderer.ensureInitialized() && w > 36) {
            SmoothShapeRenderer.drawHorizGlint(ctx, x + w * 0.5F, y + 0.5F, Math.min(w * 0.52F, 96.0F), 5.0F, withAlpha(accent, 0.55F * alpha));
         }

         drawRoundedBorder(ctx, x, y, w, h, radius, lerpColor(borderColor, withAlpha(accent, alpha), 0.45F));
         if (w > 24 && h > 24 && radius >= 4) {
            drawRoundedBorder(
               ctx, x + 2, y + 2, w - 4, h - 4, Math.max(1, radius - 2), withAlpha(ThemeManager.INSTANCE.getSecondaryAccentColor(), 0.22F * alpha)
            );
         }
      } else {
         fillRoundedRectGradient(ctx, x, y, w, h, radius, topColor, bottomColor);
         if (topSheen && w > radius * 2 + 4) {
            SmoothShapeRenderer.fillSolid(ctx, x + radius, y + 1, w - radius * 2, 1, 652406527);
         }

         drawRoundedBorder(ctx, x, y, w, h, radius, borderColor);
      }
   }

   public static void fillCircle(DrawContext ctx, float cx, float cy, float radius, int color) {
      if (!(radius <= 0.0F) && (color >>> 24 & 0xFF) != 0) {
         if (ClickGuiModule.isSmoothMode() && radius >= 1.5F && SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.fillCircle(ctx, cx, cy, radius, color);
         } else {
            int minY = (int)Math.floor(cy - radius);
            int maxY = (int)Math.ceil(cy + radius);
            float r2 = radius * radius;

            for (int py = minY; py <= maxY; py++) {
               float dy = py + 0.5F - cy;
               float rem = r2 - dy * dy;
               if (!(rem <= 0.0F)) {
                  float half = (float)Math.sqrt(rem);
                  int x1 = Math.round(cx - half);
                  int x2 = Math.round(cx + half);
                  if (x2 > x1) {
                     ctx.fill(x1, py, x2, py + 1, color);
                  }
               }
            }
         }
      }
   }

   public static void drawCircleOutline(DrawContext ctx, float cx, float cy, float radius, float thickness, int color) {
      if (!(radius <= 0.0F) && !(thickness <= 0.0F) && (color >>> 24 & 0xFF) != 0) {
         if (SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.drawEllipseRing(ctx, cx, cy, radius, radius, color);
         } else {
            float rOut = radius + thickness * 0.5F;
            float rIn = Math.max(0.0F, radius - thickness * 0.5F);
            drawEllipseRingBand(ctx, cx, cy, rOut, rOut, rIn, rIn, color);
         }
      }
   }

   public static void drawGlowingOrb(DrawContext ctx, float cx, float cy, float coreRadius, float glowRadius, int color, float intensity) {
      if (!(intensity <= 0.01F)) {
         if (glowRadius > coreRadius * 1.15F) {
            fillCircle(ctx, cx, cy, glowRadius, withAlpha(color, intensity * 0.16F));
            fillCircle(ctx, cx, cy, (coreRadius + glowRadius) * 0.52F, withAlpha(color, intensity * 0.34F));
         }

         fillCircle(ctx, cx, cy, Math.max(0.8F, coreRadius), withAlpha(lerpColor(color, -1, 0.55F), Math.min(1.0F, intensity)));
      }
   }

   public static void drawGlowingEllipseRing(
      DrawContext ctx, float cx, float cy, float rx, float ry, float thickness, float glowSpread, int color, float alphaScale
   ) {
      if (!(rx <= 1.0F) && !(ry <= 1.0F) && !(alphaScale <= 0.01F)) {
         int coreColor = withAlpha(lerpColor(color, -1, 0.35F), alphaScale);
         if (SmoothShapeRenderer.ensureInitialized()) {
            int glowColor = glowSpread > 0.5F ? withAlpha(color, 0.44F * alphaScale) : 0;
            SmoothShapeRenderer.drawGlowingEllipseRing(ctx, cx, cy, rx, ry, glowSpread, coreColor, glowColor);
            return;
         }

         float halfT = Math.max(0.5F, thickness * 0.5F);
         if (glowSpread > 0.5F) {
            float g1 = glowSpread * 0.85F;
            drawEllipseRingBand(
               ctx,
               cx,
               cy,
               rx + halfT + g1,
               ry + halfT + g1 * (ry / rx),
               Math.max(0.0F, rx - halfT - g1),
               Math.max(0.0F, ry - halfT - g1 * (ry / rx)),
               withAlpha(color, 0.18F * alphaScale)
            );
            float g2 = glowSpread * 0.42F;
            drawEllipseRingBand(
               ctx,
               cx,
               cy,
               rx + halfT + g2,
               ry + halfT + g2 * (ry / rx),
               Math.max(0.0F, rx - halfT - g2),
               Math.max(0.0F, ry - halfT - g2 * (ry / rx)),
               withAlpha(color, 0.34F * alphaScale)
            );
         }

         drawEllipseRingBand(ctx, cx, cy, rx + halfT, ry + halfT, Math.max(0.0F, rx - halfT), Math.max(0.0F, ry - halfT), coreColor);
      }
   }

   private static void drawEllipseRingBand(DrawContext ctx, float cx, float cy, float rxOut, float ryOut, float rxIn, float ryIn, int color) {
      if (!(rxOut <= 0.5F) && !(ryOut <= 0.5F) && (color >>> 24 & 0xFF) != 0) {
         int minY = (int)Math.floor(cy - ryOut);
         int maxY = (int)Math.ceil(cy + ryOut);
         float invRyOut2 = 1.0F / (ryOut * ryOut);
         float invRyIn2 = ryIn > 0.5F ? 1.0F / (ryIn * ryIn) : 0.0F;

         for (int py = minY; py <= maxY; py++) {
            float dy = py + 0.5F - cy;
            float dy2 = dy * dy;
            float termOut = 1.0F - dy2 * invRyOut2;
            if (!(termOut <= 0.0F)) {
               float halfOut = rxOut * (float)Math.sqrt(termOut);
               int ox1 = Math.round(cx - halfOut);
               int ox2 = Math.round(cx + halfOut);
               if (ox2 > ox1) {
                  if (ryIn > 0.5F && rxIn > 0.5F) {
                     float termIn = 1.0F - dy2 * invRyIn2;
                     if (termIn > 0.0F) {
                        float halfIn = rxIn * (float)Math.sqrt(termIn);
                        int ix1 = Math.round(cx - halfIn);
                        int ix2 = Math.round(cx + halfIn);
                        if (ix1 > ox1) {
                           ctx.fill(ox1, py, ix1, py + 1, color);
                        }

                        if (ox2 > ix2) {
                           ctx.fill(ix2, py, ox2, py + 1, color);
                        }
                        continue;
                     }
                  }

                  ctx.fill(ox1, py, ox2, py + 1, color);
               }
            }
         }
      }
   }

   public static void drawLine(DrawContext ctx, float x1, float y1, float x2, float y2, int color) {
      if ((color >>> 24 & 0xFF) != 0) {
         if (SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.drawLine(ctx, x1, y1, x2, y2, 1.0F, color);
            return;
         }
         float dx = x2 - x1;
         float dy = y2 - y1;
         float len = (float)Math.sqrt(dx * dx + dy * dy);
         if (len < 0.5F) {
            int ix = Math.round(x1);
            int iy = Math.round(y1);
            ctx.fill(ix, iy, ix + 1, iy + 1, color);
         } else {
            Matrix3x2fStack matrices = ctx.getMatrices();
            matrices.pushMatrix();
            matrices.translate(x1, y1);
            matrices.rotate((float)Math.atan2(dy, dx));
            ctx.fill(0, 0, Math.max(1, Math.round(len)), 1, color);
            matrices.popMatrix();
         }
      }
   }

   public static float getScaledTextWidth(TextRenderer tr, String text, float scale) {
      if (text != null && !text.isEmpty()) {
         float effScale = Math.min(1.55F, scale * ClickGuiModule.getFontSizeMultiplier());
         return ClickGuiModule.isSmoothMode() ? SmoothFontRenderer.getWidth(tr, text, effScale) : tr.getWidth(text) * effScale;
      } else {
         return 0.0F;
      }
   }

   public static void drawScaledText(DrawContext ctx, TextRenderer tr, String text, float x, float y, float scale, int color, boolean shadow) {
      if (text != null && !text.isEmpty()) {
         float effScale = Math.min(1.55F, scale * ClickGuiModule.getFontSizeMultiplier());
         if (ClickGuiModule.isSmoothMode()) {
            SmoothFontRenderer.drawText(ctx, tr, text, x, y, effScale, color, shadow);
         } else {
            Matrix3x2fStack matrices = ctx.getMatrices();
            matrices.pushMatrix();
            matrices.translate(x, y);
            matrices.scale(effScale, effScale);
            ctx.drawText(tr, text, 0, 0, color, shadow);
            matrices.popMatrix();
         }
      }
   }

   public static void drawToggleSwitch(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, float animProgress, int accentColor, boolean hovered) {
      GuiControlRenderer.drawToggleSwitch(ctx, tr, x, y, w, h, animProgress, accentColor, hovered);
   }

   public static void drawSlider(DrawContext ctx, int x, int y, int w, int trackH, float progress, int accentColor, boolean activeOrHover) {
      GuiControlRenderer.drawSlider(ctx, x, y, w, trackH, progress, accentColor, activeOrHover);
   }

   public static void drawRainbowHueBar(DrawContext ctx, int x, int y, int w, int h, float hue, boolean activeOrHover) {
      GuiControlRenderer.drawRainbowHueBar(ctx, x, y, w, h, hue, activeOrHover);
   }

   public static void drawSegmentedControl(
      DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, List<String> modes, float animIndex, int selectedIndex, int accentColor, int hoveredIndex
   ) {
      GuiControlRenderer.drawSegmentedControl(ctx, tr, x, y, w, h, modes, animIndex, selectedIndex, accentColor, hoveredIndex);
   }

   public static void drawSearchIcon(DrawContext ctx, float x, float y, float size, int color) {
      GuiControlRenderer.drawSearchIcon(ctx, x, y, size, color);
   }

   public static boolean isPointInRect(double px, double py, int x, int y, int w, int h) {
      return px >= x && px <= x + w && py >= y && py <= y + h;
   }
}
