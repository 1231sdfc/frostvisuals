package dev.frostvisuals.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.awt.Color;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fc;

public final class SmoothShapeRenderer {
   private static final Identifier TEX_ATLAS = Identifier.of("frostvisuals", "smooth_unified_atlas");
   public static final int ATLAS = 1024;
   public static final float INV_ATLAS = 1.0F / 1024.0F;
   private static final int CELL = 64;
   private static final int SLICE = 24;

   private static final int CIRCLE_U = 0;
   private static final int CIRCLE_V = 0;
   private static final int RECT_U = 64;
   private static final int RECT_V = 0;
   private static final int BORDER_U = 128;
   private static final int BORDER_V = 0;
   private static final int GLOW_U = 192;
   private static final int GLOW_V = 0;

   private static final int DOME_U = 0;
   private static final int DOME_V = 64;
   private static final int SHEEN_U = 64;
   private static final int SHEEN_V = 64;
   private static final int STAR_U = 128;
   private static final int STAR_V = 64;
   private static final int STEEL_U = 192;
   private static final int STEEL_V = 64;

   private static final int WHITE_U = 0;
   private static final int WHITE_V = 128;
   private static final int VGRAD_U = 64;
   private static final int VGRAD_V = 128;
   private static final int HGLINT_U = 128;
   private static final int HGLINT_V = 128;
   private static final int HGRAD_U = 192;
   private static final int HGRAD_V = 128;

   private static final int RING_U = 0;
   private static final int RING_V = 192;
   private static final int GLOW_RING_U = 64;
   private static final int GLOW_RING_V = 192;
   private static final int RAINBOW_U = 128;
   private static final int RAINBOW_V = 192;
   private static final int RAINBOW_W = 256;
   private static final int RAINBOW_H = 32;

   private static final float WHITE_U1 = 8.0F * INV_ATLAS;
   private static final float WHITE_V1 = 136.0F * INV_ATLAS;
   private static final float WHITE_U2 = 24.0F * INV_ATLAS;
   private static final float WHITE_V2 = 152.0F * INV_ATLAS;

   private static volatile boolean initialized = false;
   private static volatile boolean ready = false;
   private static volatile boolean rebuildPending = false;
   private static volatile TextureSetup cachedTextureSetup = null;

   private SmoothShapeRenderer() {
   }

   /**
    * Defers atlas invalidation until the next frame reset on the render thread
    * so in-flight GuiRenderState elements never reference a destroyed GpuTextureView.
    */
   public static void invalidate() {
      rebuildPending = true;
   }

   public static boolean isRebuildPending() {
      return rebuildPending;
   }

   public static void processPendingRebuild() {
      if (rebuildPending) {
         rebuildPending = false;
         initialized = false;
         ready = false;
         cachedTextureSetup = null;
         SmoothFontRenderer.clearStateOnAtlasInvalidate();
      }
   }

   public static TextureSetup getTextureSetup() {
      return ensureInitialized() ? cachedTextureSetup : null;
   }

   public static boolean ensureInitialized() {
      if (initialized) {
         return ready;
      } else {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null && mc.getTextureManager() != null) {
            initialized = true;

            try {
               NativeImage atlas = buildUnifiedAtlas();
               LinearDynamicTexture tex = new LinearDynamicTexture("frost_unified_atlas", atlas);
               mc.getTextureManager().registerTexture(TEX_ATLAS, tex);
               cachedTextureSetup = TextureSetup.of(tex.getGlTextureView(), tex.getSampler());
               ready = cachedTextureSetup != null;
            } catch (Throwable var3) {
               var3.printStackTrace();
               cachedTextureSetup = null;
               ready = false;
            }

            return ready;
         } else {
            return false;
         }
      }
   }

   private static NativeImage buildUnifiedAtlas() {
      NativeImage img = new NativeImage(ATLAS, ATLAS, true);
      paintCircle(img, CIRCLE_U, CIRCLE_V);
      paintRoundedRect(img, RECT_U, RECT_V);
      paintRoundedBorder(img, BORDER_U, BORDER_V);
      paintSoftGlow(img, GLOW_U, GLOW_V);
      paintGlossDome(img, DOME_U, DOME_V);
      paintDiagonalSheen(img, SHEEN_U, SHEEN_V);
      paintStarFlare(img, STAR_U, STAR_V);
      paintBrushedSteel(img, STEEL_U, STEEL_V);
      paintSolidWhite(img, WHITE_U, WHITE_V, 32);
      paintVertGradient(img, VGRAD_U, VGRAD_V);
      paintHorizGlint(img, HGLINT_U, HGLINT_V);
      paintHorizRoundedGrad(img, HGRAD_U, HGRAD_V);
      paintCrispRing(img, RING_U, RING_V);
      paintSoftGlowRing(img, GLOW_RING_U, GLOW_RING_V);
      paintRainbowStrip(img, RAINBOW_U, RAINBOW_V, RAINBOW_W, RAINBOW_H);
      SmoothFontRenderer.paintIntoUnifiedAtlas(img, 256, ATLAS, ATLAS);
      return img;
   }

   private static void paintCrispRing(NativeImage img, int ox, int oy) {
      float c = 31.5F;
      float midR = 27.5F;
      float halfStroke = 2.0F;
      for (int y = 0; y < 64; y++) {
         float dy = y - c;
         for (int x = 0; x < 64; x++) {
            float dx = x - c;
            float dist = (float)Math.sqrt(dx * dx + dy * dy);
            float d = Math.abs(dist - midR) - halfStroke;
            int a = Math.round(clamp01(0.85F - d) * 255.0F);
            if (a > 0) {
               img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
            }
         }
      }
   }

   private static void paintSoftGlowRing(NativeImage img, int ox, int oy) {
      float c = 31.5F;
      float midR = 22.0F;
      float invSpread = 1.0F / 9.0F;
      for (int y = 0; y < 64; y++) {
         float dy = y - c;
         for (int x = 0; x < 64; x++) {
            float dx = x - c;
            float dist = (float)Math.sqrt(dx * dx + dy * dy);
            float norm = Math.abs(dist - midR) * invSpread;
            if (norm < 1.0F) {
               float glow = (float)Math.exp(-3.2 * norm * norm) * (1.0F - norm);
               float core = clamp01(1.3F - Math.abs(dist - midR) * 0.65F);
               float alpha = clamp01(glow * 0.55F + core * 0.95F);
               int a = Math.round(alpha * 255.0F);
               if (a > 0) {
                  img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
               }
            }
         }
      }
   }

   private static void paintRainbowStrip(NativeImage img, int ox, int oy, int w, int h) {
      float halfH = h * 0.5F;
      float r = halfH - 1.5F;
      float boxHalfW = w * 0.5F - 1.5F;
      float cx = w * 0.5F;
      for (int x = 0; x < w; x++) {
         float hNorm = clamp01((x - 1.5F) / Math.max(1.0F, w - 3.0F));
         int rgb = Color.HSBtoRGB(hNorm, 0.92F, 1.0F) & 16777215;
         float px = Math.abs(x + 0.5F - cx) - (boxHalfW - r);
         for (int y = 0; y < h; y++) {
            float py = Math.abs(y + 0.5F - halfH) - (halfH - 1.5F - r);
            float sd = (float)Math.hypot(Math.max(px, 0.0F), Math.max(py, 0.0F)) + Math.min(Math.max(px, py), 0.0F) - r;
            int a = Math.round(clamp01(0.65F - sd) * 255.0F);
            if (a > 0) {
               img.setColorArgb(ox + x, oy + y, a << 24 | rgb);
            }
         }
      }
   }

   private static void paintHorizRoundedGrad(NativeImage img, int ox, int oy) {
      float half = 32.0F;
      float boxHalf = half - 2.0F;
      float r = 22.0F;

      for (int y = 0; y < 64; y++) {
         for (int x = 0; x < 64; x++) {
            float px = Math.abs(x + 0.5F - half) - (boxHalf - r);
            float py = Math.abs(y + 0.5F - half) - (boxHalf - r);
            float sd = (float)Math.hypot(Math.max(px, 0.0F), Math.max(py, 0.0F)) + Math.min(Math.max(px, py), 0.0F) - r;
            float shapeCov = clamp01(0.65F - sd);
            if (!(shapeCov <= 0.0F)) {
               float u = clamp01((x - 2.0F) / 60.0F);
               int a = Math.round(shapeCov * u * 255.0F);
               if (a > 0) {
                  img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
               }
            }
         }
      }
   }

   private static void paintCircle(NativeImage img, int ox, int oy) {
      float c = 31.5F;
      float rad = 30.0F;

      for (int y = 0; y < 64; y++) {
         for (int x = 0; x < 64; x++) {
            float dx = x - c;
            float dy = y - c;
            float dist = (float)Math.sqrt(dx * dx + dy * dy);
            int a = Math.round(clamp01(rad - dist + 0.75F) * 255.0F);
            if (a > 0) {
               img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
            }
         }
      }
   }

   private static void paintRoundedRect(NativeImage img, int ox, int oy) {
      float half = 32.0F;
      float boxHalf = half - 2.0F;
      float r = 22.0F;

      for (int y = 0; y < 64; y++) {
         for (int x = 0; x < 64; x++) {
            float px = Math.abs(x + 0.5F - half) - (boxHalf - r);
            float py = Math.abs(y + 0.5F - half) - (boxHalf - r);
            float sd = (float)Math.hypot(Math.max(px, 0.0F), Math.max(py, 0.0F)) + Math.min(Math.max(px, py), 0.0F) - r;
            int a = Math.round(clamp01(0.65F - sd) * 255.0F);
            if (a > 0) {
               img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
            }
         }
      }
   }

   private static void paintRoundedBorder(NativeImage img, int ox, int oy) {
      float half = 32.0F;
      float boxHalf = half - 2.0F;
      float r = 22.0F;
      float stroke = 2.8F;

      for (int y = 0; y < 64; y++) {
         for (int x = 0; x < 64; x++) {
            float px = Math.abs(x + 0.5F - half) - (boxHalf - r);
            float py = Math.abs(y + 0.5F - half) - (boxHalf - r);
            float sd = (float)Math.hypot(Math.max(px, 0.0F), Math.max(py, 0.0F)) + Math.min(Math.max(px, py), 0.0F) - r;
            float outer = clamp01(0.65F - sd);
            float inner = clamp01(0.65F - (sd + stroke));
            int a = Math.round(clamp01(outer - inner) * 255.0F);
            if (a > 0) {
               img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
            }
         }
      }
   }

   private static void paintSoftGlow(NativeImage img, int ox, int oy) {
      float half = 32.0F;
      float glowPad = 14.5F;
      float boxHalf = half - glowPad;
      float r = 7.5F;

      for (int y = 0; y < 64; y++) {
         for (int x = 0; x < 64; x++) {
            float px = Math.abs(x + 0.5F - half) - (boxHalf - r);
            float py = Math.abs(y + 0.5F - half) - (boxHalf - r);
            float sd = (float)Math.hypot(Math.max(px, 0.0F), Math.max(py, 0.0F)) + Math.min(Math.max(px, py), 0.0F) - r;
            float alpha;
            if (sd <= 0.0F) {
               alpha = 1.0F;
            } else {
               float norm = sd / (glowPad - 1.0F);
               alpha = norm >= 1.0F ? 0.0F : (float)Math.exp(-3.4 * norm * norm) * (1.0F - norm);
            }

            int a = Math.round(clamp01(alpha) * 255.0F);
            if (a > 0) {
               img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
            }
         }
      }
   }

   private static void paintGlossDome(NativeImage img, int ox, int oy) {
      float half = 32.0F;
      float boxHalf = half - 2.0F;
      float r = 22.0F;

      for (int y = 0; y < 64; y++) {
         float vNorm = y / 63.0F;
         float vFalloff = (float)Math.pow(Math.max(0.0, 1.0 - vNorm), 1.95);

         for (int x = 0; x < 64; x++) {
            float px = Math.abs(x + 0.5F - half) - (boxHalf - r);
            float py = Math.abs(y + 0.5F - half) - (boxHalf - r);
            float sd = (float)Math.hypot(Math.max(px, 0.0F), Math.max(py, 0.0F)) + Math.min(Math.max(px, py), 0.0F) - r;
            float shape = clamp01(0.65F - sd);
            int a = Math.round(clamp01(shape * vFalloff) * 255.0F);
            if (a > 0) {
               img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
            }
         }
      }
   }

   private static void paintDiagonalSheen(NativeImage img, int ox, int oy) {
      for (int y = 1; y < 63; y++) {
         float v = (y + 0.5F) / 64.0F - 0.5F;
         float edgeY = (float)Math.sin(Math.PI * (y + 0.5F) / 64.0);

         for (int x = 1; x < 63; x++) {
            float u = (x + 0.5F) / 64.0F - 0.5F;
            float edgeX = (float)Math.sin(Math.PI * (x + 0.5F) / 64.0);
            float d1 = Math.abs(u * 0.84F + v * 0.54F);
            float d2 = Math.abs((u - 0.14F) * 0.84F + v * 0.54F);
            float b1 = (float)Math.exp(-42.0 * d1 * d1);
            float b2 = 0.38F * (float)Math.exp(-110.0 * d2 * d2);
            int a = Math.round(clamp01((b1 + b2) * edgeX * edgeY) * 255.0F);
            if (a > 0) {
               img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
            }
         }
      }
   }

   private static void paintStarFlare(NativeImage img, int ox, int oy) {
      float c = 31.5F;

      for (int y = 1; y < 63; y++) {
         float dy = (y - c) / (c - 1.0F);

         for (int x = 1; x < 63; x++) {
            float dx = (x - c) / (c - 1.0F);
            float dist = (float)Math.hypot(dx, dy);
            if (!(dist >= 1.0F)) {
               float radial = (float)Math.exp(-6.8 * dist * dist);
               float rayH = (float)Math.exp(-30.0 * dy * dy) * (float)Math.exp(-2.8 * Math.abs(dx));
               float rayV = (float)Math.exp(-30.0 * dx * dx) * (float)Math.exp(-2.8 * Math.abs(dy));
               float edgeMask = clamp01((1.0F - dist) * 2.4F);
               int a = Math.round(clamp01((radial * 0.78F + (rayH + rayV) * 0.9F) * edgeMask) * 255.0F);
               if (a > 0) {
                  img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
               }
            }
         }
      }
   }

   private static void paintBrushedSteel(NativeImage img, int ox, int oy) {
      for (int y = 0; y < 64; y++) {
         float v = y / 63.0F;
         float baseTone = 1.0F - v * 0.56F;
         float groove = y % 3 == 0 ? 0.14F : (y % 3 == 1 ? -0.05F : 0.0F);
         float lum = clamp01(baseTone + groove);
         int g = Math.round(12.0F + lum * 24.0F);
         int r = Math.max(0, g - 3);
         int b = Math.min(255, g + 8);
         int argb = 0xFF000000 | r << 16 | g << 8 | b;

         for (int x = 0; x < 64; x++) {
            img.setColorArgb(ox + x, oy + y, argb);
         }
      }
   }

   private static void paintSolidWhite(NativeImage img, int ox, int oy, int size) {
      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            img.setColorArgb(ox + x, oy + y, -1);
         }
      }
   }

   private static void paintVertGradient(NativeImage img, int ox, int oy) {
      for (int y = 0; y < 64; y++) {
         float v = y / 63.0F;
         int a = Math.round(clamp01(1.0F - v) * 255.0F);
         int argb = a << 24 | 16777215;

         for (int x = 0; x < 64; x++) {
            img.setColorArgb(ox + x, oy + y, argb);
         }
      }
   }

   private static void paintHorizGlint(NativeImage img, int ox, int oy) {
      float c = 31.5F;

      for (int y = 1; y < 63; y++) {
         float dy = (y - c) / (c - 1.0F);

         for (int x = 1; x < 63; x++) {
            float dx = (x - c) / (c - 1.0F);
            float wide = (float)Math.exp(-3.8 * dx * dx - 16.0 * dy * dy);
            float core = (float)Math.exp(-9.0 * dx * dx - 72.0 * dy * dy);
            float edgeX = clamp01((1.0F - Math.abs(dx)) * 3.0F);
            float edgeY = clamp01((1.0F - Math.abs(dy)) * 3.0F);
            int a = Math.round(clamp01((wide * 0.52F + core * 0.92F) * edgeX * edgeY) * 255.0F);
            if (a > 0) {
               img.setColorArgb(ox + x, oy + y, a << 24 | 16777215);
            }
         }
      }
   }

   private static void emitAtlasQuad(DrawContext ctx, float x, float y, float w, float h, float u, float v, float rw, float rh, int argb) {
      TextureSetup tex = cachedTextureSetup;
      if (tex != null) {
         SmoothBatcher.quad(ctx, tex, x, y, x + w, y + h, u * INV_ATLAS, v * INV_ATLAS, (u + rw) * INV_ATLAS, (v + rh) * INV_ATLAS, argb);
      }
   }

   public static void fillSolid(DrawContext ctx, int x, int y, int w, int h, int argb) {
      if (w > 0 && h > 0 && (argb >>> 24 & 0xFF) != 0) {
         if (!ensureInitialized()) {
            ctx.fill(x, y, x + w, y + h, argb);
         } else {
            SmoothBatcher.quad(ctx, cachedTextureSetup, x, y, x + w, y + h, WHITE_U1, WHITE_V1, WHITE_U2, WHITE_V2, argb);
         }
      }
   }

   public static void fillSolidGradient(DrawContext ctx, float x1, float y1, float x2, float y2, int cTL, int cBL, int cBR, int cTR) {
      if (x2 > x1 && y2 > y1 && ((cTL | cBL | cBR | cTR) >>> 24) != 0 && ensureInitialized()) {
         SmoothBatcher.quadGradient(ctx, cachedTextureSetup, x1, y1, x2, y2, WHITE_U1, WHITE_V1, WHITE_U2, WHITE_V2, cTL, cBL, cBR, cTR);
      }
   }

   public static void drawLine(DrawContext ctx, float x1, float y1, float x2, float y2, float thickness, int argb) {
      if ((argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         float dx = x2 - x1;
         float dy = y2 - y1;
         float lenSq = dx * dx + dy * dy;
         float halfT = Math.max(0.5F, thickness * 0.5F);
         if (lenSq < 0.25F) {
            SmoothBatcher.quad(ctx, cachedTextureSetup, x1 - halfT, y1 - halfT, x1 + halfT, y1 + halfT, WHITE_U1, WHITE_V1, WHITE_U2, WHITE_V2, argb);
         } else {
            float invLen = halfT / (float)Math.sqrt(lenSq);
            float nx = -dy * invLen;
            float ny = dx * invLen;
            SmoothBatcher.arbitraryQuad(
               ctx,
               cachedTextureSetup,
               x1 + nx, y1 + ny,
               x1 - nx, y1 - ny,
               x2 - nx, y2 - ny,
               x2 + nx, y2 + ny,
               WHITE_U1, WHITE_V1, WHITE_U2, WHITE_V2,
               argb
            );
         }
      }
   }

   public static void drawEllipseRing(DrawContext ctx, float cx, float cy, float rx, float ry, int argb) {
      if (rx > 0.5F && ry > 0.5F && (argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         float padX = rx * 0.16F + 1.0F;
         float padY = ry * 0.16F + 1.0F;
         emitAtlasQuad(ctx, cx - rx - padX, cy - ry - padY, (rx + padX) * 2.0F, (ry + padY) * 2.0F, RING_U, RING_V, 64.0F, 64.0F, argb);
      }
   }

   public static void drawGlowingEllipseRing(DrawContext ctx, float cx, float cy, float rx, float ry, float glowSpread, int coreArgb, int glowArgb) {
      if (rx > 0.5F && ry > 0.5F && ensureInitialized()) {
         if ((glowArgb >>> 24 & 0xFF) != 0 && glowSpread > 0.4F) {
            float gx = rx + glowSpread * 1.35F;
            float gy = ry + glowSpread * 1.35F * (ry / Math.max(1.0F, rx));
            emitAtlasQuad(ctx, cx - gx * 1.45F, cy - gy * 1.45F, gx * 2.9F, gy * 2.9F, GLOW_RING_U, GLOW_RING_V, 64.0F, 64.0F, glowArgb);
         }
         if ((coreArgb >>> 24 & 0xFF) != 0) {
            drawEllipseRing(ctx, cx, cy, rx, ry, coreArgb);
         }
      }
   }

   public static void drawRainbowBar(DrawContext ctx, float x, float y, float w, float h, int tintArgb) {
      if (w > 1.0F && h > 1.0F && (tintArgb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         emitAtlasQuad(ctx, x, y, w, h, RAINBOW_U, RAINBOW_V, RAINBOW_W, RAINBOW_H, tintArgb);
      }
   }

   public static void fillVertFade(DrawContext ctx, int x, int y, int w, int h, int argb) {
      if (w > 0 && h > 0 && (argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         emitAtlasQuad(ctx, x, y, w, h, 66.0F, 129.0F, 60.0F, 62.0F, argb);
      }
   }

   public static void drawBrushedSteel(DrawContext ctx, int x, int y, int w, int h, int tintArgb) {
      if (w > 0 && h > 0 && (tintArgb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         emitAtlasQuad(ctx, x, y, w, h, 194.0F, 66.0F, 60.0F, 60.0F, tintArgb);
      }
   }

   public static void fillCircle(DrawContext ctx, float cx, float cy, float radius, int argb) {
      if (!(radius <= 0.4F) && (argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         float d = Math.max(2.0F, radius * 2.0F + 1.0F);
         emitAtlasQuad(ctx, cx - d * 0.5F, cy - d * 0.5F, d, d, CIRCLE_U, CIRCLE_V, 64.0F, 64.0F, argb);
      }
   }

   public static void fillRoundedRect(DrawContext ctx, int x, int y, int w, int h, int radius, int argb) {
      if (w > 0 && h > 0 && (argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         drawNineSlice(ctx, RECT_U, RECT_V, x, y, w, h, radius, argb, true);
      }
   }

   public static void drawRoundedBorder(DrawContext ctx, int x, int y, int w, int h, int radius, int argb) {
      if (w > 1 && h > 1 && (argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         drawNineSlice(ctx, BORDER_U, BORDER_V, x, y, w, h, radius, argb, false);
      }
   }

   public static void drawSoftGlow(DrawContext ctx, float x, float y, float w, float h, float radius, float spread, int argb) {
      if (!(w <= 0.0F) && !(h <= 0.0F) && !(spread <= 0.0F) && (argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         float gx = x - spread;
         float gy = y - spread;
         float gw = Math.max(4.0F, w + spread * 2.0F);
         float gh = Math.max(4.0F, h + spread * 2.0F);
         float gr = Math.max(2.0F, radius + spread);
         drawNineSlice(ctx, GLOW_U, GLOW_V, gx, gy, gw, gh, gr, argb, true);
      }
   }

   public static void drawGlossDome(DrawContext ctx, float x, float y, float w, float h, float radius, int argb) {
      if (!(w <= 2.0F) && !(h <= 2.0F) && (argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         drawNineSlice(ctx, DOME_U, DOME_V, x, y, Math.max(2.0F, w), Math.max(2.0F, h), Math.max(1.0F, radius), argb, true);
      }
   }

   public static void drawDiagonalSheen(DrawContext ctx, float x, float y, float w, float h, int argb) {
      if (!(w <= 2.0F) && !(h <= 2.0F) && (argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         emitAtlasQuad(ctx, x, y, Math.max(2.0F, w), Math.max(2.0F, h), SHEEN_U, SHEEN_V, 64.0F, 64.0F, argb);
      }
   }

   public static void drawStarFlare(DrawContext ctx, float cx, float cy, float size, int argb) {
      if (!(size <= 1.5F) && (argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         float d = Math.max(3.0F, size);
         emitAtlasQuad(ctx, cx - d * 0.5F, cy - d * 0.5F, d, d, STAR_U, STAR_V, 64.0F, 64.0F, argb);
      }
   }

   public static void drawHorizGlint(DrawContext ctx, float cx, float cy, float w, float h, int argb) {
      if (!(w <= 2.0F) && !(h <= 1.5F) && (argb >>> 24 & 0xFF) != 0 && ensureInitialized()) {
         float iw = Math.max(4.0F, w);
         float ih = Math.max(2.0F, h);
         emitAtlasQuad(ctx, cx - iw * 0.5F, cy - ih * 0.5F, iw, ih, HGLINT_U, HGLINT_V, 64.0F, 64.0F, argb);
      }
   }

   public static void fillHorizontalGradientRounded(DrawContext ctx, int x, int y, int w, int h, int radius, int startArgb, int endArgb) {
      if (w > 0 && h > 0 && ensureInitialized()) {
         if (radius <= 0) {
            fillSolidGradient(ctx, x, y, x + w, y + h, startArgb, startArgb, endArgb, endArgb);
         } else {
            drawNineSlice(ctx, RECT_U, RECT_V, x, y, w, h, radius, startArgb, true);
            if (startArgb != endArgb && w > 2) {
               drawNineSlice(ctx, HGRAD_U, HGRAD_V, x, y, w, h, radius, endArgb, true);
            }
         }
      }
   }

   private static void drawNineSlice(DrawContext ctx, int ox, int oy, float x, float y, float w, float h, float radius, int argb, boolean drawCenter) {
      TextureSetup tex = cachedTextureSetup;
      if (tex == null) {
         return;
      }
      float r = Math.max(1.0F, Math.min(radius, Math.min(w * 0.5F, h * 0.5F)));
      float midW = w - r * 2.0F;
      float midH = h - r * 2.0F;
      float u0 = ox * INV_ATLAS;
      float u1 = (ox + SLICE) * INV_ATLAS;
      float u2 = (ox + CELL - SLICE) * INV_ATLAS;
      float u3 = (ox + CELL) * INV_ATLAS;
      float v0 = oy * INV_ATLAS;
      float v1 = (oy + SLICE) * INV_ATLAS;
      float v2 = (oy + CELL - SLICE) * INV_ATLAS;
      float v3 = (oy + CELL) * INV_ATLAS;

      Matrix3x2fc m = ctx.getMatrices();
      if (m.m01() == 0.0F && m.m10() == 0.0F) {
         SmoothBatcher.beginDirect(ctx, tex, 9);
         float m00 = m.m00();
         float m11 = m.m11();
         float m20 = m.m20();
         float m21 = m.m21();

         float x0 = x * m00 + m20;
         float x1 = (x + r) * m00 + m20;
         float x2 = (x + w - r) * m00 + m20;
         float x3 = (x + w) * m00 + m20;

         float y0 = y * m11 + m21;
         float y1 = (y + r) * m11 + m21;
         float y2 = (y + h - r) * m11 + m21;
         float y3 = (y + h) * m11 + m21;

         SmoothBatcher.rawScreenQuad(x0, y0, x1, y1, u0, v0, u1, v1, argb);
         SmoothBatcher.rawScreenQuad(x2, y0, x3, y1, u2, v0, u3, v1, argb);
         SmoothBatcher.rawScreenQuad(x0, y2, x1, y3, u0, v2, u1, v3, argb);
         SmoothBatcher.rawScreenQuad(x2, y2, x3, y3, u2, v2, u3, v3, argb);

         if (midW > 0.01F) {
            SmoothBatcher.rawScreenQuad(x1, y0, x2, y1, u1, v0, u2, v1, argb);
            SmoothBatcher.rawScreenQuad(x1, y2, x2, y3, u1, v2, u2, v3, argb);
         }
         if (midH > 0.01F) {
            SmoothBatcher.rawScreenQuad(x0, y1, x1, y2, u0, v1, u1, v2, argb);
            SmoothBatcher.rawScreenQuad(x2, y1, x3, y2, u2, v1, u3, v2, argb);
         }
         if (drawCenter && midW > 0.01F && midH > 0.01F) {
            SmoothBatcher.rawScreenQuad(x1, y1, x2, y2, u1, v1, u2, v2, argb);
         }
      } else {
         float x1 = x + r;
         float x2 = x + w - r;
         float x3 = x + w;
         float y1 = y + r;
         float y2 = y + h - r;
         float y3 = y + h;
         SmoothBatcher.quad(ctx, tex, x, y, x1, y1, u0, v0, u1, v1, argb);
         SmoothBatcher.quad(ctx, tex, x2, y, x3, y1, u2, v0, u3, v1, argb);
         SmoothBatcher.quad(ctx, tex, x, y2, x1, y3, u0, v2, u1, v3, argb);
         SmoothBatcher.quad(ctx, tex, x2, y2, x3, y3, u2, v2, u3, v3, argb);
         if (midW > 0.01F) {
            SmoothBatcher.quad(ctx, tex, x1, y, x2, y1, u1, v0, u2, v1, argb);
            SmoothBatcher.quad(ctx, tex, x1, y2, x2, y3, u1, v2, u2, v3, argb);
         }
         if (midH > 0.01F) {
            SmoothBatcher.quad(ctx, tex, x, y1, x1, y2, u0, v1, u1, v2, argb);
            SmoothBatcher.quad(ctx, tex, x2, y1, x3, y2, u2, v1, u3, v2, argb);
         }
         if (drawCenter && midW > 0.01F && midH > 0.01F) {
            SmoothBatcher.quad(ctx, tex, x1, y1, x2, y2, u1, v1, u2, v2, argb);
         }
      }
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static final class LinearDynamicTexture extends NativeImageBackedTexture {
      LinearDynamicTexture(String name, NativeImage img) {
         super(() -> name, img);
         this.sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
      }
   }
}
