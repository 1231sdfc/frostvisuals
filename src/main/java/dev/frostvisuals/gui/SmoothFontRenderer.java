package dev.frostvisuals.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;

public final class SmoothFontRenderer {
   private static final float NATIVE_FONT_PX = 40.0F;
   private static final float BASE_MC_HEIGHT = 8.6F;
   private static final int[] MC_COLORS = new int[]{
      0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,
      0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
      0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
      0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
   };
   private static final Map<Character, Glyph> GLYPHS = new HashMap<>(256);
   private static final Glyph[] ASCII_GLYPHS = new Glyph[128];
   private static final Glyph[] CYRILLIC_GLYPHS = new Glyph[96];
   private static final Glyph[] LOOKUP_BUF = new Glyph[256];
   private static final int[] COLOR_BUF = new int[256];
   private static final boolean[] SPACE_BUF = new boolean[256];
   private static final int WIDTH_CACHE_SIZE = 512;
   private static final int WIDTH_CACHE_MASK = WIDTH_CACHE_SIZE - 1;
   private static final String[] WIDTH_CACHE_TEXT = new String[WIDTH_CACHE_SIZE];
   private static final float[] WIDTH_CACHE_SCALE = new float[WIDTH_CACHE_SIZE];
   private static final float[] WIDTH_CACHE_VAL = new float[WIDTH_CACHE_SIZE];
   private static float nativeLineHeight = 32.0F;
   private static volatile boolean fontReady = false;
   private static volatile String fontStyle = "Modern";

   private SmoothFontRenderer() {
   }

   public static void setFontStyle(String style) {
      String normalized = style != null && !style.isEmpty() ? style : "Modern";
      if (!normalized.equalsIgnoreCase(fontStyle)) {
         fontStyle = normalized;
         invalidate();
      }
   }

   public static void invalidate() {
      SmoothShapeRenderer.invalidate();
   }

   static void clearStateOnAtlasInvalidate() {
      fontReady = false;
      Arrays.fill(WIDTH_CACHE_TEXT, null);
   }

   public static boolean ensureInitialized() {
      return SmoothShapeRenderer.ensureInitialized() && fontReady;
   }

   static void paintIntoUnifiedAtlas(NativeImage nativeImg, int startY, int atlasW, int atlasH) {
      GLYPHS.clear();
      Arrays.fill(ASCII_GLYPHS, null);
      Arrays.fill(CYRILLIC_GLYPHS, null);
      Arrays.fill(WIDTH_CACHE_TEXT, null);
      fontReady = false;

      int regionH = atlasH - startY;
      if (regionH < 64) {
         return;
      }

      BufferedImage buf = new BufferedImage(atlasW, regionH, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = buf.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
      g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      Font font = pickSmoothFont();
      g.setFont(font);
      g.setColor(Color.WHITE);
      FontMetrics fm = g.getFontMetrics();
      int ascent = fm.getAscent();
      int cellH = fm.getHeight() + 2;
      nativeLineHeight = Math.max(20.0F, fm.getAscent() + fm.getDescent() * 0.6F);

      StringBuilder chars = new StringBuilder(280);
      for (char c = ' '; c <= '~'; c++) {
         chars.append(c);
      }
      for (char c = 1040; c <= 1103; c++) {
         chars.append(c);
      }
      chars.append("Ёё");
      chars.append("❄◀▶▲▼★◆•→←↑↓◉✦▣⚡⚙⋮×⏸…♪♫♥♦∞°—–«»№₽€£");

      int curX = 3;
      int curY = 3;
      int pad = 5;
      float invW = 1.0F / atlasW;
      float invH = 1.0F / atlasH;

      for (int i = 0; i < chars.length(); i++) {
         char ch = chars.charAt(i);
         if (!GLYPHS.containsKey(ch) && (font.canDisplay(ch) || ch <= 127)) {
            float adv = Math.max(4.0F, (float)fm.getStringBounds(String.valueOf(ch), g).getWidth());
            int drawW = Math.max(6, (int)Math.ceil(adv) + 6);
            if (curX + drawW + pad >= atlasW) {
               curX = 3;
               curY += cellH + pad;
            }
            if (curY + cellH >= regionH) {
               break;
            }

            g.drawString(String.valueOf(ch), curX + 2, curY + ascent);
            int atlasY = startY + curY;
            Glyph glyph = new Glyph(
               curX * invW,
               atlasY * invH,
               (curX + drawW) * invW,
               (atlasY + cellH) * invH,
               drawW,
               cellH,
               adv
            );
            GLYPHS.put(ch, glyph);
            if (ch < 128) {
               ASCII_GLYPHS[ch] = glyph;
            } else if (ch >= 1024 && ch < 1120) {
               CYRILLIC_GLYPHS[ch - 1024] = glyph;
            }

            curX += drawW + pad;
         }
      }

      g.dispose();

      int usedH = Math.min(regionH, curY + cellH + 2);
      int[] pixels = ((DataBufferInt)buf.getRaster().getDataBuffer()).getData();
      for (int y = 0; y < usedH; y++) {
         int rowOff = y * atlasW;
         int dstY = startY + y;
         for (int x = 0; x < atlasW; x++) {
            int argb = pixels[rowOff + x];
            if ((argb >>> 24) != 0) {
               nativeImg.setColorArgb(x, dstY, argb);
            }
         }
      }

      fontReady = !GLYPHS.isEmpty();
   }

   private static Font pickSmoothFont() {
      int px = Math.round(NATIVE_FONT_PX);
      String style = fontStyle == null ? "Modern" : fontStyle;
      if ("Mono".equalsIgnoreCase(style)) {
         String[] monoFonts = new String[]{"JetBrains Mono Medium", "Cascadia Mono SemiBold", "Cascadia Code", "Consolas", "Monospaced"};
         for (String name : monoFonts) {
            Font f = new Font(name, Font.PLAIN, px);
            if (f.getFamily().equalsIgnoreCase(name) || f.getFontName().equalsIgnoreCase(name) || name.equals("Monospaced")) {
               return f;
            }
         }
      } else if ("Geometric".equalsIgnoreCase(style)) {
         String[] geoFonts = new String[]{"Montserrat SemiBold", "Bahnschrift SemiBold", "Bahnschrift", "Century Gothic", "Trebuchet MS", "Segoe UI Semibold"};
         for (String name : geoFonts) {
            Font f = new Font(name, Font.PLAIN, px);
            if (f.getFamily().equalsIgnoreCase(name) || f.getFontName().equalsIgnoreCase(name)) {
               return f;
            }
         }
      } else if ("Bold".equalsIgnoreCase(style)) {
         String[] boldFonts = new String[]{"Inter", "Segoe UI", "Roboto", "Arial", "SansSerif"};
         for (String name : boldFonts) {
            Font f = new Font(name, Font.BOLD, px);
            if (f.getFamily().equalsIgnoreCase(name) || name.equals("SansSerif")) {
               return f;
            }
         }
      }

      String[] mediumFonts = new String[]{"Inter Medium", "Segoe UI Semibold", "SF Pro Display", "Segoe UI Variable Display Semib", "Segoe UI"};
      for (String name : mediumFonts) {
         Font f = new Font(name, Font.PLAIN, px);
         if (f.getFamily().equalsIgnoreCase(name) || f.getFontName().equalsIgnoreCase(name)) {
            return f;
         }
      }

      String[] fallback = new String[]{"Roboto", "Arial", "SansSerif"};
      for (String name : fallback) {
         Font f = new Font(name, Font.PLAIN, px);
         if (f.getFamily().equalsIgnoreCase(name) || name.equals("SansSerif")) {
            return f;
         }
      }

      return new Font("SansSerif", Font.PLAIN, px);
   }

   private static Glyph lookup(char ch) {
      if (ch < 128) {
         return ASCII_GLYPHS[ch];
      } else {
         return ch >= 1024 && ch < 1120 ? CYRILLIC_GLYPHS[ch - 1024] : GLYPHS.get(ch);
      }
   }

   private static int hexDigit(char c) {
      if (c >= '0' && c <= '9') {
         return c - '0';
      } else if (c >= 'a' && c <= 'f') {
         return 10 + (c - 'a');
      } else if (c >= 'A' && c <= 'F') {
         return 10 + (c - 'A');
      } else {
         return -1;
      }
   }

   public static float getWidth(TextRenderer fallback, String text, float scale) {
      if (text != null && !text.isEmpty()) {
         if (!ensureInitialized()) {
            return fallback.getWidth(text) * scale;
         } else {
            int slot = (text.hashCode() * 31 ^ Float.floatToIntBits(scale)) & WIDTH_CACHE_MASK;
            if (WIDTH_CACHE_SCALE[slot] == scale && text.equals(WIDTH_CACHE_TEXT[slot])) {
               return WIDTH_CACHE_VAL[slot];
            } else {
               float ratio = BASE_MC_HEIGHT / nativeLineHeight * scale;
               float w = 0.0F;
               int len = text.length();

               for (int i = 0; i < len; i++) {
                  char ch = text.charAt(i);
                  if (ch == 167 && i + 1 < len) {
                     char code = text.charAt(i + 1);
                     if ((code == 'x' || code == 'X') && i + 13 < len) {
                        i += 13;
                     } else {
                        i++;
                     }
                  } else {
                     Glyph gl = lookup(ch);
                     w += gl != null ? gl.advance * ratio : fallback.getWidth(String.valueOf(ch)) * scale;
                  }
               }

               WIDTH_CACHE_TEXT[slot] = text;
               WIDTH_CACHE_SCALE[slot] = scale;
               WIDTH_CACHE_VAL[slot] = w;
               return w;
            }
         }
      } else {
         return 0.0F;
      }
   }

   public static void drawText(DrawContext ctx, TextRenderer fallback, String text, float x, float y, float scale, int argb, boolean shadow) {
      if (text == null || text.isEmpty() || (argb >>> 24 & 0xFF) == 0) {
         return;
      }
      int len = text.length();
      TextureSetup tex = SmoothShapeRenderer.getTextureSetup();
      if (tex == null || !fontReady || len > LOOKUP_BUF.length) {
         drawFallback(ctx, fallback, text, x, y, scale, argb, shadow);
         return;
      }

      boolean hasFormat = text.indexOf(167) >= 0;
      int outCount = 0;
      int alphaMask = argb & 0xFF000000;
      int curCol = argb;

      if (!hasFormat) {
         for (int i = 0; i < len; i++) {
            char ch = text.charAt(i);
            Glyph gl = lookup(ch);
            if (gl == null) {
               drawFallback(ctx, fallback, text, x, y, scale, argb, shadow);
               return;
            }
            LOOKUP_BUF[i] = gl;
            SPACE_BUF[i] = ch == ' ';
         }
         outCount = len;
      } else {
         for (int i = 0; i < len; i++) {
            char ch = text.charAt(i);
            if (ch == 167 && i + 1 < len) {
               char code = text.charAt(i + 1);
               if ((code == 'x' || code == 'X') && i + 13 < len) {
                  int r1 = hexDigit(text.charAt(i + 3));
                  int r2 = hexDigit(text.charAt(i + 5));
                  int g1 = hexDigit(text.charAt(i + 7));
                  int g2 = hexDigit(text.charAt(i + 9));
                  int b1 = hexDigit(text.charAt(i + 11));
                  int b2 = hexDigit(text.charAt(i + 13));
                  if (r1 >= 0 && r2 >= 0 && g1 >= 0 && g2 >= 0 && b1 >= 0 && b2 >= 0) {
                     curCol = alphaMask | ((r1 << 4 | r2) << 16) | ((g1 << 4 | g2) << 8) | (b1 << 4 | b2);
                     i += 13;
                     continue;
                  }
               }

               int idx = hexDigit(code);
               if (idx >= 0) {
                  curCol = alphaMask | MC_COLORS[idx];
               } else if (code == 'r' || code == 'R') {
                  curCol = argb;
               }
               i++;
               continue;
            }

            Glyph gl = lookup(ch);
            if (gl == null) {
               drawFallback(ctx, fallback, text, x, y, scale, argb, shadow);
               return;
            }
            LOOKUP_BUF[outCount] = gl;
            COLOR_BUF[outCount] = curCol;
            SPACE_BUF[outCount] = ch == ' ';
            outCount++;
         }
      }

      if (outCount == 0) {
         return;
      }

      float ratio = BASE_MC_HEIGHT / nativeLineHeight * scale;
      float baseY = y - 0.8F * scale;
      Matrix3x2fc m = ctx.getMatrices();
      if (m.m01() == 0.0F && m.m10() == 0.0F) {
         SmoothBatcher.beginDirect(ctx, tex, shadow ? outCount * 2 : outCount);
         float m00 = m.m00();
         float m11 = m.m11();
         float m20 = m.m20();
         float m21 = m.m21();
         float sxBase = x * m00 + m20;
         float syBase = baseY * m11 + m21;
         float rx = ratio * m00;
         float ry = ratio * m11;

         if (shadow) {
            int shadowCol = ((argb >>> 24 & 0xFF) * 115 >>> 8) << 24;
            float sx = sxBase + 2.0F * rx;
            float sy = syBase + 2.0F * ry;
            for (int i = 0; i < outCount; i++) {
               Glyph gl = LOOKUP_BUF[i];
               if (!SPACE_BUF[i]) {
                  SmoothBatcher.rawScreenQuad(sx, sy, sx + gl.w * rx, sy + gl.h * ry, gl.u1, gl.v1, gl.u2, gl.v2, shadowCol);
               }
               sx += gl.advance * rx;
            }
         }

         float cx = sxBase;
         for (int i = 0; i < outCount; i++) {
            Glyph gl = LOOKUP_BUF[i];
            if (!SPACE_BUF[i]) {
               SmoothBatcher.rawScreenQuad(cx, syBase, cx + gl.w * rx, syBase + gl.h * ry, gl.u1, gl.v1, gl.u2, gl.v2, hasFormat ? COLOR_BUF[i] : argb);
            }
            cx += gl.advance * rx;
         }
      } else {
         if (shadow) {
            int shadowCol = ((argb >>> 24 & 0xFF) * 115 >>> 8) << 24;
            float sx = x + 2.0F * ratio;
            float sy = baseY + 2.0F * ratio;
            for (int i = 0; i < outCount; i++) {
               Glyph gl = LOOKUP_BUF[i];
               if (!SPACE_BUF[i]) {
                  SmoothBatcher.quad(ctx, tex, sx, sy, sx + gl.w * ratio, sy + gl.h * ratio, gl.u1, gl.v1, gl.u2, gl.v2, shadowCol);
               }
               sx += gl.advance * ratio;
            }
         }

         float cx = x;
         for (int i = 0; i < outCount; i++) {
            Glyph gl = LOOKUP_BUF[i];
            if (!SPACE_BUF[i]) {
               SmoothBatcher.quad(ctx, tex, cx, baseY, cx + gl.w * ratio, baseY + gl.h * ratio, gl.u1, gl.v1, gl.u2, gl.v2, hasFormat ? COLOR_BUF[i] : argb);
            }
            cx += gl.advance * ratio;
         }
      }
   }

   private static void drawFallback(DrawContext ctx, TextRenderer fallback, String text, float x, float y, float scale, int argb, boolean shadow) {
      Matrix3x2fStack m = ctx.getMatrices();
      m.pushMatrix();
      m.translate(x, y);
      m.scale(scale, scale);
      ctx.drawText(fallback, text, 0, 0, argb, shadow);
      m.popMatrix();
   }

   private record Glyph(float u1, float v1, float u2, float v2, float w, float h, float advance) {
   }
}
