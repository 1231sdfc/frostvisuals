package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.SmoothFontRenderer;
import dev.frostvisuals.gui.SmoothShapeRenderer;
import dev.frostvisuals.modules.visuals.ClickGuiModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public final class HudRenderUtil {
   public static final int GLASS_BG = -871229922;
   public static final int GLASS_BG_DARK = -552791784;
   public static final int GLASS_BORDER = 1151382732;
   public static final int GLASS_TOP_SHEEN = 385875967;
   public static final int TEXT_PRIMARY = -722689;
   public static final int TEXT_MUTED = -6641476;

   private HudRenderUtil() {
   }

   public static void drawFrostedPanel(DrawContext context, float x, float y, float w, float h, float radius, int accentColor, float alpha) {
      HudStyleRenderer.drawPanel(context, x, y, w, h, radius, accentColor, alpha);
   }

   public static void drawRoundedRect(DrawContext context, float x, float y, float w, float h, float radius, int color) {
      if (!(w <= 0.0F) && !(h <= 0.0F) && (color >>> 24 & 0xFF) != 0) {
         int x0 = Math.round(x);
         int y0 = Math.round(y);
         int iw = Math.max(1, Math.round(w));
         int ih = Math.max(1, Math.round(h));
         float r = Math.max(0.0F, Math.min(radius, Math.min(iw, ih) / 2.0F));
         int ir = Math.round(r);
         if (ir <= 0) {
            SmoothShapeRenderer.fillSolid(context, x0, y0, iw, ih, color);
         } else if (ClickGuiModule.isSmoothMode() && ir >= 2 && SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.fillRoundedRect(context, x0, y0, iw, ih, ir, color);
         } else {
            for (int dy = 0; dy < ir; dy++) {
               int inset = cornerInset(dy, ir);
               context.fill(x0 + inset, y0 + dy, x0 + iw - inset, y0 + dy + 1, color);
            }

            int midTop = y0 + ir;
            int midBot = y0 + ih - ir;
            if (midBot > midTop) {
               context.fill(x0, midTop, x0 + iw, midBot, color);
            }

            for (int dy = 0; dy < ir; dy++) {
               int inset = cornerInset(ir - 1 - dy, ir);
               int rowY = y0 + ih - ir + dy;
               context.fill(x0 + inset, rowY, x0 + iw - inset, rowY + 1, color);
            }
         }
      }
   }

   public static void drawRoundedOutline(DrawContext context, float x, float y, float w, float h, float radius, int color) {
      if (!(w <= 1.0F) && !(h <= 1.0F) && (color >>> 24 & 0xFF) != 0) {
         int x0 = Math.round(x);
         int y0 = Math.round(y);
         int iw = Math.max(2, Math.round(w));
         int ih = Math.max(2, Math.round(h));
         int ir = Math.round(Math.max(0.0F, Math.min(radius, Math.min(iw, ih) / 2.0F)));
         if (ir <= 0) {
            SmoothShapeRenderer.fillSolid(context, x0, y0, iw, 1, color);
            SmoothShapeRenderer.fillSolid(context, x0, y0 + ih - 1, iw, 1, color);
            SmoothShapeRenderer.fillSolid(context, x0, y0 + 1, 1, ih - 2, color);
            SmoothShapeRenderer.fillSolid(context, x0 + iw - 1, y0 + 1, 1, ih - 2, color);
         } else if (ClickGuiModule.isSmoothMode() && ir >= 2 && SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.drawRoundedBorder(context, x0, y0, iw, ih, ir, color);
         } else {
            int topStart = x0 + cornerInset(0, ir);
            int topEnd = x0 + iw - cornerInset(0, ir);
            context.fill(topStart, y0, topEnd, y0 + 1, color);
            context.fill(topStart, y0 + ih - 1, topEnd, y0 + ih, color);
            context.fill(x0, y0 + ir, x0 + 1, y0 + ih - ir, color);
            context.fill(x0 + iw - 1, y0 + ir, x0 + iw, y0 + ih - ir, color);
            int prevInset = cornerInset(0, ir);

            for (int dy = 1; dy < ir; dy++) {
               int inset = cornerInset(dy, ir);
               int span = Math.max(1, prevInset - inset);
               int ty = y0 + dy;
               context.fill(x0 + inset, ty, x0 + inset + span, ty + 1, color);
               context.fill(x0 + iw - inset - span, ty, x0 + iw - inset, ty + 1, color);
               int by = y0 + ih - 1 - dy;
               context.fill(x0 + inset, by, x0 + inset + span, by + 1, color);
               context.fill(x0 + iw - inset - span, by, x0 + iw - inset, by + 1, color);
               prevInset = inset;
            }
         }
      }
   }

   private static int cornerInset(int dy, int radius) {
      double distY = radius - (dy + 0.5);
      double dx = radius - Math.sqrt(Math.max(0.0, radius * radius - distY * distY));
      return Math.max(0, (int)Math.floor(dx + 0.35));
   }

   public static void drawProgressBar(
      DrawContext context, float x, float y, float w, float h, float radius, float progress, int bgColor, int fillStart, int fillEnd, int glowColor
   ) {
      HudStyleRenderer.drawProgressBar(context, x, y, w, h, radius, progress, bgColor, fillStart, fillEnd, glowColor);
   }

   public static void drawHorizontalGradientRounded(DrawContext context, float x, float y, float w, float h, float radius, int startColor, int endColor) {
      int x0 = Math.round(x);
      int y0 = Math.round(y);
      int iw = Math.max(1, Math.round(w));
      int ih = Math.max(1, Math.round(h));
      if (startColor != endColor && iw > 2) {
         int ir = Math.round(Math.max(0.0F, Math.min(radius, Math.min(iw, ih) / 2.0F)));
         if (ClickGuiModule.isSmoothMode() && SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.fillHorizontalGradientRounded(context, x0, y0, iw, ih, ir, startColor, endColor);
         } else {
            int steps = Math.min(iw, 5);

            for (int i = 0; i < steps; i++) {
               int sx = x0 + i * iw / steps;
               int ex = x0 + (i + 1) * iw / steps;
               if (ex > sx) {
                  float t = steps <= 1 ? 0.0F : (float)i / (steps - 1);
                  int c = ThemeManager.INSTANCE.lerpColor(startColor, endColor, t);
                  if (ir > 0 && (sx < x0 + ir || ex > x0 + iw - ir)) {
                     for (int dy = 0; dy < ir; dy++) {
                        int inset = cornerInset(dy, ir);
                        int cs = Math.max(sx, x0 + inset);
                        int ce = Math.min(ex, x0 + iw - inset);
                        if (ce > cs) {
                           SmoothShapeRenderer.fillSolid(context, cs, y0 + dy, ce - cs, 1, c);
                           SmoothShapeRenderer.fillSolid(context, cs, y0 + ih - 1 - dy, ce - cs, 1, c);
                        }
                     }

                     int midTop = y0 + ir;
                     int midBot = y0 + ih - ir;
                     if (midBot > midTop) {
                        SmoothShapeRenderer.fillSolid(context, sx, midTop, ex - sx, midBot - midTop, c);
                     }
                  } else {
                     SmoothShapeRenderer.fillSolid(context, sx, y0, ex - sx, ih, c);
                  }
               }
            }
         }
      } else {
         drawRoundedRect(context, x0, y0, iw, ih, radius, startColor);
      }
   }

   public static void drawItemWithCount(DrawContext context, MinecraftClient mc, ItemStack stack, int x, int y, boolean showOverlay) {
      if (stack != null && !stack.isEmpty()) {
         dev.frostvisuals.gui.SmoothBatcher.flush(context);
         context.drawItem(stack, x, y);
         if (showOverlay && mc != null) {
            context.drawStackOverlay(mc.textRenderer, stack, x, y);
         }
      }
   }

   public static void pushScissor(DrawContext context, int x, int y, int w, int h) {
      context.enableScissor(x, y, x + Math.max(0, w), y + Math.max(0, h));
   }

   public static void popScissor(DrawContext context) {
      context.disableScissor();
   }

   public static float getTextWidth(TextRenderer tr, String text) {
      if (tr != null && text != null && !text.isEmpty()) {
         float fontMul = ClickGuiModule.getFontSizeMultiplier();
         return ClickGuiModule.isSmoothMode() ? SmoothFontRenderer.getWidth(tr, text, fontMul) : tr.getWidth(text) * fontMul;
      } else {
         return 0.0F;
      }
   }

   public static float getScaledTextWidth(TextRenderer tr, String text, float scale) {
      if (tr != null && text != null && !text.isEmpty()) {
         float effScale = scale * ClickGuiModule.getFontSizeMultiplier();
         return ClickGuiModule.isSmoothMode() ? SmoothFontRenderer.getWidth(tr, text, effScale) : tr.getWidth(text) * effScale;
      } else {
         return 0.0F;
      }
   }

   public static void drawText(DrawContext context, TextRenderer tr, String text, float x, float y, int color, boolean shadow) {
      if (tr != null && text != null && !text.isEmpty()) {
         float fontMul = ClickGuiModule.getFontSizeMultiplier();
         if (ClickGuiModule.isSmoothMode()) {
            SmoothFontRenderer.drawText(context, tr, text, x, y, fontMul, color, shadow);
         } else if (Math.abs(fontMul - 1.0F) > 0.01F) {
            drawScaledText(context, tr, text, x, y, 1.0F, color, shadow);
         } else {
            context.drawText(tr, text, Math.round(x), Math.round(y), color, shadow);
         }
      }
   }

   public static void drawScaledText(DrawContext context, TextRenderer tr, String text, float x, float y, float scale, int color, boolean shadow) {
      if (tr != null && text != null && !text.isEmpty()) {
         float effScale = scale * ClickGuiModule.getFontSizeMultiplier();
         if (ClickGuiModule.isSmoothMode()) {
            SmoothFontRenderer.drawText(context, tr, text, x, y, effScale, color, shadow);
         } else {
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(x, y);
            context.getMatrices().scale(effScale, effScale);
            context.drawText(tr, text, 0, 0, color, shadow);
            context.getMatrices().popMatrix();
         }
      }
   }

   public static int withAlpha(int color, float alpha) {
      return ThemeManager.INSTANCE.withAlpha(color, alpha);
   }

   public static String toRoman(int number) {
      return switch (number) {
         case 1 -> "I";
         case 2 -> "II";
         case 3 -> "III";
         case 4 -> "IV";
         case 5 -> "V";
         case 6 -> "VI";
         case 7 -> "VII";
         case 8 -> "VIII";
         case 9 -> "IX";
         case 10 -> "X";
         default -> String.valueOf(number);
      };
   }

   public static String formatDuration(int ticks) {
      int totalSeconds = Math.max(0, ticks / 20);
      int mins = totalSeconds / 60;
      int secs = totalSeconds % 60;
      StringBuilder sb = new StringBuilder(6);
      if (mins < 10) {
         sb.append('0');
      }

      sb.append(mins).append(':');
      if (secs < 10) {
         sb.append('0');
      }

      sb.append(secs);
      return sb.toString();
   }

   public static String formatTenths(float value) {
      int tenths = Math.round(value * 10.0F);
      boolean neg = tenths < 0;
      if (neg) {
         tenths = -tenths;
      }

      int whole = tenths / 10;
      int frac = tenths % 10;
      return neg ? "-" + whole + "." + frac : whole + "." + frac;
   }

   public static String formatHundredths(float value) {
      int hundredths = Math.round(value * 100.0F);
      boolean neg = hundredths < 0;
      if (neg) {
         hundredths = -hundredths;
      }

      int whole = hundredths / 100;
      int frac = hundredths % 100;
      String fStr = frac < 10 ? "0" + frac : String.valueOf(frac);
      return neg ? "-" + whole + "." + fStr : whole + "." + fStr;
   }
}
