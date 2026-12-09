package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.SmoothShapeRenderer;
import dev.frostvisuals.modules.visuals.ClickGuiModule;
import java.awt.Color;
import net.minecraft.client.gui.DrawContext;

public final class HudStyleRenderer {
   private static final float[] HSB_BUF = new float[3];
   private static final int[] PALETTE_CACHE = new int[3];
   private static int cachedPaletteAccent = 0;
   private static long cachedPaletteBucket = -1L;
   private static double cachedFrameTimeSec = 0.0;

   private HudStyleRenderer() {
   }

   public static void beginFrame() {
      cachedFrameTimeSec = System.currentTimeMillis() % 1000000L / 1000.0;
   }

   private static double frameTimeSec() {
      double t = cachedFrameTimeSec;
      return t > 0.0 ? t : System.currentTimeMillis() % 1000000L / 1000.0;
   }

   public static boolean isGlassStyle() {
      return ClickGuiModule.getActiveHudThemeId() == 0;
   }

   public static boolean isHardStyle() {
      return ClickGuiModule.getActiveHudThemeId() == 2;
   }

   public static boolean isMaximalismStyle() {
      return ClickGuiModule.getActiveHudThemeId() == 3;
   }

   public static int getKeyTileTextColor(float press, int accent) {
      float p = Math.max(0.0F, Math.min(1.0F, press));
      if (isGlassStyle() && p > 0.35F) {
         float t = Math.min(1.0F, (p - 0.35F) / 0.45F);
         return ThemeManager.INSTANCE.lerpColor(-657153, -16116702, t);
      } else {
         return ThemeManager.INSTANCE.lerpColor(-722689, -1, p);
      }
   }

   public static void drawGlassSubPill(DrawContext ctx, float x, float y, float w, float h, float r, float alpha) {
      if (!(w <= 1.0F) && !(h <= 1.0F) && !(alpha <= 0.01F)) {
         float effR = isHardStyle() ? 0.0F : Math.min(r, Math.min(w, h) * 0.46F);
         HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, effR, HudRenderUtil.withAlpha(1745884706, alpha));
         HudRenderUtil.drawRoundedOutline(ctx, x, y, w, h, effR, HudRenderUtil.withAlpha(1022031103, alpha));
      }
   }

   public static void drawTintedGlassPill(DrawContext ctx, float x, float y, float w, float h, float r, int tintColor, float alpha) {
      if (!(w <= 1.0F) && !(h <= 1.0F) && !(alpha <= 0.01F)) {
         float effR = isHardStyle() ? 0.0F : Math.min(r, Math.min(w, h) * 0.49F);
         int fillCol = ThemeManager.INSTANCE.lerpColor(1981098550, tintColor, 0.34F);
         int rimCol = ThemeManager.INSTANCE.lerpColor(-1193412353, tintColor, 0.45F);
         HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, effR, HudRenderUtil.withAlpha(fillCol, alpha));
         HudRenderUtil.drawRoundedOutline(ctx, x, y, w, h, effR, HudRenderUtil.withAlpha(rimCol, alpha));
      }
   }

   public static void drawPanel(DrawContext ctx, float x, float y, float w, float h, float baseRadius, int accentColor, float alpha) {
      if (!(w <= 0.0F) && !(h <= 0.0F) && !(alpha <= 0.01F)) {
         float effAlpha = alpha * ClickGuiModule.getGlassOpacity();
         int themeId = ClickGuiModule.getActiveHudThemeId();
         double timeSec = frameTimeSec();
         switch (themeId) {
            case 0:
               drawGlass(ctx, x, y, w, h, computeRadius(baseRadius, w, h, 2.0F), accentColor, effAlpha, timeSec);
               break;
            case 1:
            default:
               drawGlossy(ctx, x, y, w, h, computeRadius(baseRadius, w, h, 2.5F), accentColor, effAlpha, timeSec);
               break;
            case 2:
               drawHard(ctx, x, y, w, h, accentColor, effAlpha);
               break;
            case 3:
               drawMaximalism(ctx, x, y, w, h, computeRadius(baseRadius, w, h, 2.0F), accentColor, effAlpha, timeSec);
         }
      }
   }

   public static void drawDynamicIsland(DrawContext ctx, int ix, int iy, int pillW, int pillH, int accent, float alpha) {
      if (pillW > 0 && pillH > 0 && !(alpha <= 0.01F)) {
         float effAlpha = alpha * ClickGuiModule.getGlassOpacity();
         int themeId = ClickGuiModule.getActiveHudThemeId();
         double timeSec = frameTimeSec();
         switch (themeId) {
            case 0:
               drawGlass(ctx, ix, iy, pillW, pillH, Math.min(13.0F, pillH * 0.48F), accent, effAlpha, timeSec);
               break;
            case 1:
            default:
               drawGlossy(ctx, ix, iy, pillW, pillH, Math.min(13.5F, pillH * 0.49F), accent, effAlpha, timeSec);
               break;
            case 2:
               drawHard(ctx, ix, iy, pillW, pillH, accent, effAlpha);
               break;
            case 3:
               drawMaximalism(ctx, ix, iy, pillW, pillH, Math.min(13.0F, pillH * 0.47F), accent, effAlpha, timeSec);
         }
      }
   }

   public static void drawKeyTile(DrawContext ctx, float x, float y, float w, float h, float press, int accent) {
      if (!(w <= 0.0F) && !(h <= 0.0F)) {
         float p = Math.max(0.0F, Math.min(1.0F, press));
         float effAlpha = ClickGuiModule.getGlassOpacity();
         int themeId = ClickGuiModule.getActiveHudThemeId();
         double timeSec = frameTimeSec();
         boolean smooth = SmoothShapeRenderer.ensureInitialized();
         if (themeId == 0) {
            float r = Math.min(Math.max(5.0F, ClickGuiModule.getCornerRadius() * 0.65F), Math.min(w, h) * 0.44F);
            if (smooth) {
               if (p > 0.03F) {
                  int glowCol = ThemeManager.INSTANCE.lerpColor(-7407873, accent, 0.35F);
                  SmoothShapeRenderer.drawSoftGlow(ctx, x, y, w, h, r, 5.5F, HudRenderUtil.withAlpha(glowCol, 0.6F * p * effAlpha));
               } else {
                  SmoothShapeRenderer.drawSoftGlow(ctx, x, y + 1.5F, w, h, r, 3.8F, HudRenderUtil.withAlpha(-16513264, 0.3F * effAlpha));
               }
            }

            int litBody = ThemeManager.INSTANCE.lerpColor(-2031873, accent, 0.25F);
            int idleBody = 1646406200;
            int body = ThemeManager.INSTANCE.lerpColor(idleBody, HudRenderUtil.withAlpha(litBody, 0.96F), p);
            HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, r, HudRenderUtil.withAlpha(body, effAlpha));
            if (smooth && w > 6.0F && h > 6.0F) {
               SmoothShapeRenderer.drawGlossDome(
                  ctx,
                  x + 1.0F,
                  y + 1.0F,
                  w - 2.0F,
                  Math.max(4.0F, h * 0.56F),
                  Math.max(1.0F, r - 1.0F),
                  HudRenderUtil.withAlpha(p > 0.2F ? 1442840575 : 552794367, effAlpha)
               );
            }

            int rim = ThemeManager.INSTANCE.lerpColor(-1024789249, -1, p);
            HudRenderUtil.drawRoundedOutline(ctx, x, y, w, h, r, HudRenderUtil.withAlpha(rim, effAlpha));
         } else if (themeId == 2) {
            int ix = Math.round(x);
            int iy = Math.round(y);
            int iw = Math.round(w);
            int ih = Math.round(h);
            int shOff = p > 0.5F ? 1 : 2;
            fill(ctx, ix + shOff, iy + shOff, iw, ih, HudRenderUtil.withAlpha(-16645370, 0.64F * effAlpha));
            fill(ctx, ix - 1, iy - 1, iw + 2, ih + 2, HudRenderUtil.withAlpha(-335215094, effAlpha));
            if (smooth) {
               int steelTint = ThemeManager.INSTANCE.lerpColor(-184549377, ThemeManager.INSTANCE.lerpColor(-150994945, accent, 0.52F), p);
               SmoothShapeRenderer.drawBrushedSteel(ctx, ix, iy, iw, ih, HudRenderUtil.withAlpha(steelTint, effAlpha));
            } else {
               int body = ThemeManager.INSTANCE.lerpColor(-200141282, ThemeManager.INSTANCE.lerpColor(-199547592, accent, 0.46F), p);
               fill(ctx, ix, iy, iw, ih, HudRenderUtil.withAlpha(body, effAlpha));
            }

            fill(ctx, ix + 1, iy + 1, iw - 2, 1, HudRenderUtil.withAlpha(p > 0.1F ? 1493172223 : 620756991, effAlpha));
            int frameCol = ThemeManager.INSTANCE.lerpColor(-1269670540, accent, 0.25F + 0.75F * p);
            drawSharpOutline(ctx, ix, iy, iw, ih, HudRenderUtil.withAlpha(frameCol, effAlpha));
            fill(ctx, ix, iy, 2, ih, HudRenderUtil.withAlpha(accent, (0.55F + 0.45F * p) * effAlpha));
            if (p > 0.05F) {
               fill(ctx, ix, iy + ih - 2, iw, 2, HudRenderUtil.withAlpha(accent, 0.96F * p));
            }
         } else if (themeId == 3) {
            float rx = Math.min(6.0F, Math.min(w, h) * 0.4F);
            int[] pal = maximalismPalette(accent, timeSec);
            int colA = pal[0];
            int colB = pal[1];
            if (smooth) {
               SmoothShapeRenderer.drawSoftGlow(ctx, x, y, w, h, rx, 3.0F + 2.5F * p, HudRenderUtil.withAlpha(colA, (0.2F + 0.36F * p) * effAlpha));
            }

            int core = ThemeManager.INSTANCE.lerpColor(-334885608, ThemeManager.INSTANCE.lerpColor(colA, colB, 0.5F), 0.14F + 0.38F * p);
            HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, rx, HudRenderUtil.withAlpha(core, effAlpha));
            if (smooth && w > 6.0F && h > 6.0F) {
               SmoothShapeRenderer.drawGlossDome(
                  ctx,
                  x + 1.0F,
                  y + 1.0F,
                  w - 2.0F,
                  Math.max(4.0F, h * 0.54F),
                  Math.max(1.0F, rx - 1.0F),
                  HudRenderUtil.withAlpha(colB, (0.22F + 0.2F * p) * effAlpha)
               );
            }

            int border = ThemeManager.INSTANCE.lerpColor(colA, colB, 0.5F + 0.5F * (float)Math.sin(timeSec * 2.2));
            HudRenderUtil.drawRoundedOutline(ctx, x, y, w, h, rx, HudRenderUtil.withAlpha(border, (0.8F + 0.2F * p) * effAlpha));
            if (w > 12.0F && h > 12.0F) {
               HudRenderUtil.drawRoundedOutline(
                  ctx, x + 2.0F, y + 2.0F, w - 4.0F, h - 4.0F, Math.max(1.0F, rx - 2.0F), HudRenderUtil.withAlpha(1191178972, (0.6F + 0.4F * p) * effAlpha)
               );
            }
         } else {
            float rxx = Math.min(Math.max(5.5F, ClickGuiModule.getCornerRadius() * 0.72F), Math.min(w, h) * 0.44F);
            if (smooth) {
               if (p > 0.03F) {
                  SmoothShapeRenderer.drawSoftGlow(ctx, x, y, w, h, rxx, 4.0F, HudRenderUtil.withAlpha(accent, 0.36F * p));
               } else {
                  SmoothShapeRenderer.drawSoftGlow(ctx, x, y + 1.5F, w, h, rxx, 3.5F, HudRenderUtil.withAlpha(-16645112, 0.34F * effAlpha));
               }
            }

            int baseBg = ThemeManager.INSTANCE.lerpColor(-670363363, ThemeManager.INSTANCE.lerpColor(-501930950, accent, 0.48F), p);
            HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, rxx, HudRenderUtil.withAlpha(baseBg, effAlpha));
            if (smooth && w > 6.0F && h > 6.0F) {
               SmoothShapeRenderer.drawGlossDome(
                  ctx,
                  x + 1.0F,
                  y + 1.0F,
                  w - 2.0F,
                  Math.max(4.0F, h * 0.56F),
                  Math.max(1.0F, rxx - 1.0F),
                  HudRenderUtil.withAlpha(955579135, (0.85F + 0.15F * p) * effAlpha)
               );
            }

            int rim = ThemeManager.INSTANCE.lerpColor(-1864831233, accent, 0.32F + 0.68F * p);
            HudRenderUtil.drawRoundedOutline(ctx, x, y, w, h, rxx, HudRenderUtil.withAlpha(rim, effAlpha));
         }
      }
   }

   public static void drawProgressBar(
      DrawContext ctx, float x, float y, float w, float h, float radius, float progress, int bgColor, int fillStart, int fillEnd, int glowColor
   ) {
      float clamped = Math.max(0.0F, Math.min(1.0F, progress));
      int themeId = ClickGuiModule.getActiveHudThemeId();
      boolean smooth = SmoothShapeRenderer.ensureInitialized();
      if (themeId == 0) {
         float r = Math.min(Math.max(radius, h * 0.49F), h * 0.5F);
         HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, r, 1813125414);
         HudRenderUtil.drawRoundedOutline(ctx, x, y, w, h, r, 1289941247);
         if (!(clamped <= 0.005F)) {
            float fillW = Math.max(h, w * clamped);
            if (smooth) {
               int gCol = (glowColor >>> 24 & 0xFF) > 0 ? glowColor : HudRenderUtil.withAlpha(fillEnd, 0.28F);
               SmoothShapeRenderer.drawSoftGlow(ctx, x, y, fillW, h, r, 2.2F, gCol);
            }

            HudRenderUtil.drawHorizontalGradientRounded(ctx, x, y, fillW, h, r, fillStart, fillEnd);
            if (smooth && h >= 3.0F && fillW > 6.0F) {
               SmoothShapeRenderer.drawGlossDome(ctx, x + 0.5F, y + 0.5F, fillW - 1.0F, Math.max(2.0F, h * 0.55F), Math.max(0.8F, r - 0.5F), 1224736767);
               if (clamped > 0.04F && clamped < 0.985F) {
                  SmoothShapeRenderer.drawHorizGlint(ctx, x + fillW - 1.5F, y + h * 0.5F, Math.min(10.0F, fillW * 0.4F), Math.max(3.0F, h * 0.9F), 0xB8FFFFFF);
               }
            }
         }
      } else if (themeId == 2) {
         int ix = Math.round(x);
         int iy = Math.round(y);
         int iw = Math.max(1, Math.round(w));
         int ih = Math.max(1, Math.round(h));
         fill(ctx, ix, iy, iw, ih, -670693363);
         drawSharpOutline(ctx, ix, iy, iw, ih, 1716937594);
         if (clamped > 0.005F) {
            int fw = Math.max(2, Math.round(iw * clamped));
            HudRenderUtil.drawHorizontalGradientRounded(ctx, ix, iy, fw, ih, 0.0F, fillStart, fillEnd);
            if (ih >= 3) {
               fill(ctx, ix, iy, fw, 1, 1090519039);
            }

            fill(ctx, ix + fw - 1, iy, 1, ih, -855638017);
         }
      } else if (themeId == 3) {
         double timeSec = frameTimeSec();
         int[] pal = maximalismPalette(fillStart, timeSec);
         float r = Math.min(radius, h * 0.5F);
         HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, r, -1274475754);
         HudRenderUtil.drawRoundedOutline(ctx, x, y, w, h, r, HudRenderUtil.withAlpha(pal[1], 0.48F));
         if (clamped > 0.005F) {
            float fillWx = Math.max(h, w * clamped);
            int startC = ThemeManager.INSTANCE.lerpColor(fillStart, pal[0], 0.3F);
            int endC = ThemeManager.INSTANCE.lerpColor(fillEnd, pal[1], 0.5F);
            if (smooth) {
               SmoothShapeRenderer.drawSoftGlow(ctx, x, y, fillWx, h, r, 2.5F, HudRenderUtil.withAlpha(endC, 0.32F));
            }

            HudRenderUtil.drawHorizontalGradientRounded(ctx, x, y, fillWx, h, r, startC, endC);
            if (smooth && h >= 3.0F && fillWx > 6.0F) {
               SmoothShapeRenderer.drawGlossDome(ctx, x + 0.5F, y + 0.5F, fillWx - 1.0F, Math.max(2.0F, h * 0.52F), Math.max(0.8F, r - 0.5F), 1224736767);
            }
         }
      } else {
         float r = Math.min(Math.max(radius, h * 0.49F), h * 0.5F);
         HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, r, bgColor);
         if (!(clamped <= 0.005F)) {
            float fillWxx = Math.max(h, w * clamped);
            if (smooth) {
               int gCol = (glowColor >>> 24 & 0xFF) > 0 ? glowColor : HudRenderUtil.withAlpha(fillEnd, 0.24F);
               SmoothShapeRenderer.drawSoftGlow(ctx, x, y, fillWxx, h, r, 2.2F, gCol);
            }

            HudRenderUtil.drawHorizontalGradientRounded(ctx, x, y, fillWxx, h, r, fillStart, fillEnd);
            if (smooth && h >= 3.0F && fillWxx > 6.0F) {
               SmoothShapeRenderer.drawGlossDome(ctx, x + 0.5F, y + 0.5F, fillWxx - 1.0F, Math.max(2.0F, h * 0.52F), Math.max(0.8F, r - 0.5F), 1224736767);
               if (clamped > 0.04F && clamped < 0.985F) {
                  SmoothShapeRenderer.drawHorizGlint(ctx, x + fillWxx - 1.5F, y + h * 0.5F, Math.min(10.0F, fillWxx * 0.4F), Math.max(3.0F, h * 0.9F), 0xB0FFFFFF);
               }
            }
         }
      }
   }

   private static void drawGlass(DrawContext ctx, float x, float y, float w, float h, float r, int accent, float a, double t) {
      boolean smooth = SmoothShapeRenderer.ensureInitialized();
      boolean lowFps = dev.frostvisuals.core.RenderHooks.optimizerLowFpsActive;
      int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
      if (smooth && !lowFps) {
         int shadowTint = ThemeManager.INSTANCE.lerpColor(-16513264, accent, 0.12F);
         SmoothShapeRenderer.drawSoftGlow(ctx, x, y + 2.0F, w, h, r, 6.0F, HudRenderUtil.withAlpha(shadowTint, 0.42F * a));
      } else if (!smooth) {
         HudRenderUtil.drawRoundedRect(ctx, x - 1.0F, y + 1.5F, w + 2.0F, h + 2.0F, r + 1.0F, HudRenderUtil.withAlpha(-16513264, 0.24F * a));
      }

      int frostedBody = ThemeManager.INSTANCE.lerpColor(1713515323, accent, 0.055F);
      HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, r, HudRenderUtil.withAlpha(frostedBody, a));
      if (smooth && !lowFps && w > 8.0F && h > 8.0F) {
         SmoothShapeRenderer.drawGlossDome(
            ctx, x + 1.0F, y + 1.0F, w - 2.0F, Math.max(5.0F, h * 0.62F), Math.max(1.0F, r - 1.0F), HudRenderUtil.withAlpha(687143679, a)
         );
         if (w > 16.0F && h > 14.0F) {
            HudRenderUtil.drawRoundedOutline(ctx, x + 1.0F, y + 1.0F, w - 2.0F, h - 2.0F, Math.max(1.0F, r - 1.0F), HudRenderUtil.withAlpha(0x28FFFFFF, a));
         }
      }

      int rimCol = ThemeManager.INSTANCE.lerpColor(-756091137, accent, 0.18F);
      HudRenderUtil.drawRoundedOutline(ctx, x, y, w, h, r, HudRenderUtil.withAlpha(rimCol, a));
      if (smooth && !lowFps && w >= 24.0F) {
         float glintW = Math.max(18.0F, Math.min(w * 0.58F, 80.0F));
         float glintH = Math.max(4.5F, Math.min(7.5F, h * 0.3F));
         float glintCx = x + w * (0.46F + 0.06F * (float)Math.sin(t * 0.7));
         float shimmer = 0.88F + 0.12F * (float)Math.sin(t * 1.2);
         SmoothShapeRenderer.drawHorizGlint(ctx, glintCx, y + 0.5F, glintW, glintH, HudRenderUtil.withAlpha(-1, 0.86F * shimmer * a));
         SmoothShapeRenderer.drawHorizGlint(ctx, x + w * 0.54F, y + h - 0.5F, glintW * 0.72F, 4.0F, HudRenderUtil.withAlpha(secAccent, 0.42F * shimmer * a));
      }
   }

   private static void drawGlossy(DrawContext ctx, float x, float y, float w, float h, float r, int accent, float a, double t) {
      boolean smooth = SmoothShapeRenderer.ensureInitialized();
      boolean lowFps = dev.frostvisuals.core.RenderHooks.optimizerLowFpsActive;
      int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
      float wave = 0.5F + 0.5F * (float)Math.sin(t * 1.4);
      int blendAccent = ThemeManager.INSTANCE.lerpColor(accent, secAccent, wave * 0.45F);
      if (smooth && !lowFps) {
         int shadowCol = ThemeManager.INSTANCE.lerpColor(-16645111, blendAccent, 0.18F);
         SmoothShapeRenderer.drawSoftGlow(ctx, x, y + 1.8F, w, h, r, 6.0F, HudRenderUtil.withAlpha(shadowCol, 0.46F * a));
      } else if (!smooth) {
         HudRenderUtil.drawRoundedRect(ctx, x - 1.5F, y + 1.0F, w + 3.0F, h + 3.0F, r + 1.5F, HudRenderUtil.withAlpha(-16645112, 0.28F * a));
      }

      int deepBody = ThemeManager.INSTANCE.lerpColor(-603320293, accent, 0.085F);
      HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, r, HudRenderUtil.withAlpha(deepBody, a));
      if (smooth && !lowFps && w > 8.0F && h > 8.0F) {
         int domeCol = ThemeManager.INSTANCE.lerpColor(1022425343, HudRenderUtil.withAlpha(accent, 0.28F), 0.2F);
         SmoothShapeRenderer.drawGlossDome(
            ctx, x + 1.0F, y + 1.0F, w - 2.0F, Math.max(5.0F, h * 0.58F), Math.max(1.0F, r - 1.0F), HudRenderUtil.withAlpha(domeCol, a)
         );
      }

      float innerPad = Math.max(4.0F, r * 0.85F);
      float innerW = w - innerPad * 2.0F;
      if (smooth && !lowFps && innerW > 18.0F && h > 12.0F) {
         float cycle = (float)(t * 0.22 % 1.0);
         if (cycle < 0.46F) {
            float p = cycle / 0.46F;
            float bandW = Math.max(14.0F, Math.min(40.0F, innerW * 0.42F));
            float bx = x + innerPad + (innerW - bandW) * p;
            float fade = (float)Math.sin(p * Math.PI);
            SmoothShapeRenderer.drawDiagonalSheen(ctx, bx, y + 1.0F, bandW, h - 2.0F, HudRenderUtil.withAlpha(821230335, fade * a));
         }
      }

      int rim = ThemeManager.INSTANCE.lerpColor(-1696534273, blendAccent, 0.38F);
      HudRenderUtil.drawRoundedOutline(ctx, x, y, w, h, r, HudRenderUtil.withAlpha(rim, a));
      if (smooth && !lowFps && w >= 24.0F) {
         float gw = Math.max(16.0F, Math.min(w * 0.64F, 88.0F));
         SmoothShapeRenderer.drawHorizGlint(ctx, x + w * 0.5F, y + 0.5F, gw, 5.2F, HudRenderUtil.withAlpha(-1, 0.76F * a));
         SmoothShapeRenderer.drawHorizGlint(ctx, x + w * 0.5F, y + h - 0.5F, gw * 0.86F, 4.8F, HudRenderUtil.withAlpha(secAccent, 0.58F * a));
      }
   }

   private static void drawHard(DrawContext ctx, float x, float y, float w, float h, int accent, float a) {
      int ix = Math.round(x);
      int iy = Math.round(y);
      int iw = Math.max(4, Math.round(w));
      int ih = Math.max(4, Math.round(h));
      int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
      boolean smooth = SmoothShapeRenderer.ensureInitialized();
      fill(ctx, ix + 2, iy + 2, iw, ih, HudRenderUtil.withAlpha(-16645370, 0.68F * a));
      fill(ctx, ix - 1, iy - 1, iw + 2, ih + 2, HudRenderUtil.withAlpha(-301726455, a));
      if (smooth) {
         SmoothShapeRenderer.drawBrushedSteel(ctx, ix, iy, iw, ih, HudRenderUtil.withAlpha(-150994945, a));
      } else {
         fill(ctx, ix, iy, iw, ih, HudRenderUtil.withAlpha(-166521056, a));
      }

      if (iw > 6 && ih > 4) {
         fill(ctx, ix + 3, iy + 1, iw - 4, 1, HudRenderUtil.withAlpha(687865855, a));
         fill(ctx, ix + 3, iy + ih - 2, iw - 4, 1, HudRenderUtil.withAlpha(1375731712, a));
      }

      drawSharpOutline(ctx, ix, iy, iw, ih, HudRenderUtil.withAlpha(-1169006988, a));
      int accentTop = HudRenderUtil.withAlpha(accent, 0.98F * a);
      int accentBot = HudRenderUtil.withAlpha(secAccent, 0.95F * a);
      int halfH = Math.max(1, ih / 2);
      fill(ctx, ix, iy, 2, halfH, accentTop);
      fill(ctx, ix, iy + halfH, 2, ih - halfH, accentBot);
      if (iw >= 20 && ih >= 18) {
         int arm = Math.max(4, Math.min(7, Math.min(iw, ih) / 4));
         fill(ctx, ix + iw - arm, iy, arm, 2, accentTop);
         fill(ctx, ix + iw - 2, iy, 2, arm, accentTop);
         int subAccent = HudRenderUtil.withAlpha(secAccent, 0.72F * a);
         fill(ctx, ix + iw - arm, iy + ih - 1, arm, 1, subAccent);
         fill(ctx, ix + iw - 1, iy + ih - arm, 1, arm, subAccent);
      }
   }

   private static void drawMaximalism(DrawContext ctx, float x, float y, float w, float h, float r, int accent, float a, double t) {
      boolean smooth = SmoothShapeRenderer.ensureInitialized();
      boolean lowFps = dev.frostvisuals.core.RenderHooks.optimizerLowFpsActive;
      int[] pal = maximalismPalette(accent, t);
      int colA = pal[0];
      int colB = pal[1];
      int colC = pal[2];
      float pulse = 0.84F + 0.16F * (float)Math.sin(t * 2.1);
      if (smooth && !lowFps) {
         int haloCol = ThemeManager.INSTANCE.lerpColor(colA, colB, 0.5F + 0.5F * (float)Math.sin(t * 1.6));
         SmoothShapeRenderer.drawSoftGlow(ctx, x, y, w, h, r, 6.2F, HudRenderUtil.withAlpha(haloCol, 0.36F * pulse * a));
      } else if (!smooth) {
         HudRenderUtil.drawRoundedRect(ctx, x - 2.0F, y - 2.0F, w + 4.0F, h + 4.0F, r + 2.0F, HudRenderUtil.withAlpha(colA, 0.22F * a));
      }

      HudRenderUtil.drawRoundedRect(ctx, x, y, w, h, r, HudRenderUtil.withAlpha(-301463019, a));
      if (smooth && !lowFps && w > 10.0F && h > 8.0F) {
         SmoothShapeRenderer.drawGlossDome(
            ctx, x + 1.5F, y + 1.5F, w - 3.0F, Math.max(5.0F, h * 0.6F), Math.max(1.0F, r - 1.5F), HudRenderUtil.withAlpha(colA, 0.26F * a)
         );
         float innerPad = Math.max(4.0F, r * 0.85F);
         float innerW = w - innerPad * 2.0F;
         if (innerW > 18.0F && h > 12.0F) {
            float rayP = (float)(t * 0.17 % 1.0);
            float rayW = Math.max(16.0F, Math.min(44.0F, innerW * 0.45F));
            float rx = x + innerPad + (innerW - rayW) * rayP;
            float rayFade = (float)Math.sin(rayP * Math.PI);
            SmoothShapeRenderer.drawDiagonalSheen(ctx, rx, y + 1.5F, rayW, h - 3.0F, HudRenderUtil.withAlpha(colB, 0.26F * rayFade * a));
         }
      }

      int outerRim = ThemeManager.INSTANCE.lerpColor(colA, colB, 0.5F + 0.5F * (float)Math.sin(t * 2.0));
      HudRenderUtil.drawRoundedOutline(ctx, x, y, w, h, r, HudRenderUtil.withAlpha(outerRim, 0.94F * a));
      if (!lowFps && w > 16.0F && h > 13.0F) {
         int filigree = ThemeManager.INSTANCE.lerpColor(1526723292, colC, 0.28F);
         HudRenderUtil.drawRoundedOutline(ctx, x + 2.2F, y + 2.2F, w - 4.4F, h - 4.4F, Math.max(1.0F, r - 2.2F), HudRenderUtil.withAlpha(filigree, a));
      }

      if (smooth && !lowFps && w >= 26.0F) {
         float gw = Math.max(18.0F, Math.min(w * 0.58F, 82.0F));
         SmoothShapeRenderer.drawHorizGlint(ctx, x + w * 0.5F, y + 0.5F, gw, 6.0F, HudRenderUtil.withAlpha(-1, 0.86F * pulse * a));
         SmoothShapeRenderer.drawHorizGlint(ctx, x + w * 0.5F, y + h - 0.5F, gw * 0.82F, 5.5F, HudRenderUtil.withAlpha(colC, 0.72F * pulse * a));
      }

      if (smooth && !lowFps && w >= 32.0F && h >= 20.0F) {
         float cOff = Math.max(2.5F, Math.min(4.5F, r * 0.35F));
         float b0 = 0.7F + 0.3F * (float)Math.sin(t * 2.4);
         float b1 = 0.7F + 0.3F * (float)Math.sin(t * 2.4 + 2.09);
         SmoothShapeRenderer.drawStarFlare(ctx, x + cOff, y + cOff, 7.5F + 1.5F * b0, HudRenderUtil.withAlpha(-1, 0.85F * b0 * a));
         SmoothShapeRenderer.drawStarFlare(ctx, x + w - cOff, y + h - cOff, 7.5F + 1.5F * b1, HudRenderUtil.withAlpha(colB, 0.85F * b1 * a));
      }
   }

   private static void fill(DrawContext ctx, int x, int y, int w, int h, int color) {
      SmoothShapeRenderer.fillSolid(ctx, x, y, w, h, color);
   }

   private static void drawSharpOutline(DrawContext ctx, int x, int y, int w, int h, int color) {
      fill(ctx, x, y, w, 1, color);
      fill(ctx, x, y + h - 1, w, 1, color);
      fill(ctx, x, y + 1, 1, h - 2, color);
      fill(ctx, x + w - 1, y + 1, 1, h - 2, color);
   }

   private static float computeRadius(float baseRadius, float w, float h, float boost) {
      float userR = Math.max(baseRadius, ClickGuiModule.getCornerRadius() * 0.82F);
      return Math.max(3.0F, Math.min(userR + boost, Math.min(w, h) * 0.48F));
   }

   private static int[] maximalismPalette(int accent, double t) {
      long bucket = (long)(t * 60.0);
      if (bucket == cachedPaletteBucket && accent == cachedPaletteAccent) {
         return PALETTE_CACHE;
      } else {
         cachedPaletteBucket = bucket;
         cachedPaletteAccent = accent;
         int r = accent >>> 16 & 0xFF;
         int g = accent >>> 8 & 0xFF;
         int b = accent & 0xFF;
         Color.RGBtoHSB(r, g, b, HSB_BUF);
         float drift = (float)(t * 0.08 % 1.0);
         float baseHue = (HSB_BUF[0] + drift * 0.25F) % 1.0F;
         float sat = Math.max(0.74F, Math.min(0.94F, HSB_BUF[1] + 0.16F));
         PALETTE_CACHE[0] = Color.HSBtoRGB(baseHue, sat, 1.0F) | 0xFF000000;
         PALETTE_CACHE[1] = Color.HSBtoRGB((baseHue + 0.17F) % 1.0F, sat, 1.0F) | 0xFF000000;
         PALETTE_CACHE[2] = Color.HSBtoRGB((baseHue + 0.82F) % 1.0F, Math.min(0.94F, sat * 0.92F), 1.0F) | 0xFF000000;
         return PALETTE_CACHE;
      }
   }
}
