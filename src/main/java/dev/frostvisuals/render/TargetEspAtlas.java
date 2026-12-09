package dev.frostvisuals.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.io.InputStream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.Identifier;

public final class TargetEspAtlas {
   private static final Identifier TEX_ID = Identifier.of("frostvisuals", "target_esp_atlas_v4");
   private static final Identifier SQUARE_TEX_ID = Identifier.of("frostvisuals", "target_esp_square_png");
   private static final int ATLAS_SIZE = 1024;
   private static final float INV = 1.0F / ATLAS_SIZE;

   // Top row (y = 0..256): 4 sprites of 256x256 each (2px inset prevents linear-filter bleed)
   public static final float ORB_U1 = 2.0F * INV;
   public static final float ORB_V1 = 2.0F * INV;
   public static final float ORB_U2 = 254.0F * INV;
   public static final float ORB_V2 = 254.0F * INV;

   public static final float STAR_U1 = 258.0F * INV;
   public static final float STAR_V1 = 2.0F * INV;
   public static final float STAR_U2 = 510.0F * INV;
   public static final float STAR_V2 = 254.0F * INV;

   public static final float RING_U1 = 514.0F * INV;
   public static final float RING_V1 = 2.0F * INV;
   public static final float RING_U2 = 766.0F * INV;
   public static final float RING_V2 = 254.0F * INV;

   public static final float WISP_U1 = 770.0F * INV;
   public static final float WISP_V1 = 2.0F * INV;
   public static final float WISP_U2 = 1022.0F * INV;
   public static final float WISP_V2 = 254.0F * INV;

   // Second row (y = 256..512): Snowflake (256x256) + QuadStapple (256x256)
   public static final float SNOW_U1 = 2.0F * INV;
   public static final float SNOW_V1 = 258.0F * INV;
   public static final float SNOW_U2 = 254.0F * INV;
   public static final float SNOW_V2 = 510.0F * INV;

   public static final float QUAD_U1 = 258.0F * INV;
   public static final float QUAD_V1 = 258.0F * INV;
   public static final float QUAD_U2 = 510.0F * INV;
   public static final float QUAD_V2 = 510.0F * INV;

   // Bottom half (y = 512..1024): HD Marker (512x512) + HD Square backup (512x512)
   public static final float NURIK_U1 = 2.0F * INV;
   public static final float NURIK_V1 = 514.0F * INV;
   public static final float NURIK_U2 = 510.0F * INV;
   public static final float NURIK_V2 = 1022.0F * INV;

   public static final float SQUARE_U1 = 514.0F * INV;
   public static final float SQUARE_V1 = 514.0F * INV;
   public static final float SQUARE_U2 = 1022.0F * INV;
   public static final float SQUARE_V2 = 1022.0F * INV;

   private static volatile boolean initialized = false;
   private static volatile boolean ready = false;
   private static volatile boolean squareReady = false;
   private static volatile boolean rebuildPending = false;
   private static RenderPipeline pipelineDepth;
   private static RenderPipeline pipelineSeeThrough;
   private static RenderLayer layerDepth;
   private static RenderLayer layerSeeThrough;
   private static RenderLayer layerSquareDepth;
   private static RenderLayer layerSquareSeeThrough;

   private TargetEspAtlas() {
   }

   public static void invalidate() {
      rebuildPending = true;
   }

   public static boolean ensureInitialized() {
      if (rebuildPending) {
         rebuildPending = false;
         initialized = false;
         ready = false;
         squareReady = false;
      }
      if (initialized) {
         return ready;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.getTextureManager() == null) {
         return false;
      }
      initialized = true;
      try {
         if (pipelineDepth == null) {
            pipelineDepth = RenderPipelines.register(
               RenderPipeline.builder(RenderPipelines.POSITION_TEX_COLOR_SNIPPET)
                  .withLocation(Identifier.of("frostvisuals", "pipeline/target_esp_additive"))
                  .withBlend(BlendFunction.LIGHTNING)
                  .withCull(false)
                  .withDepthWrite(false)
                  .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                  .build()
            );
         }
         if (pipelineSeeThrough == null) {
            pipelineSeeThrough = RenderPipelines.register(
               RenderPipeline.builder(RenderPipelines.POSITION_TEX_COLOR_SNIPPET)
                  .withLocation(Identifier.of("frostvisuals", "pipeline/target_esp_additive_seethrough"))
                  .withBlend(BlendFunction.LIGHTNING)
                  .withCull(false)
                  .withDepthWrite(false)
                  .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                  .build()
            );
         }
         if (layerDepth == null) {
            layerDepth = RenderLayer.of(
               "frost_target_esp_additive",
               RenderSetup.builder(pipelineDepth).texture("Sampler0", TEX_ID).translucent().build()
            );
         }
         if (layerSeeThrough == null) {
            layerSeeThrough = RenderLayer.of(
               "frost_target_esp_additive_seethrough",
               RenderSetup.builder(pipelineSeeThrough).texture("Sampler0", TEX_ID).translucent().build()
            );
         }
         if (layerSquareDepth == null) {
            layerSquareDepth = RenderLayer.of(
               "frost_target_esp_square_png",
               RenderSetup.builder(pipelineDepth).texture("Sampler0", SQUARE_TEX_ID).translucent().build()
            );
         }
         if (layerSquareSeeThrough == null) {
            layerSquareSeeThrough = RenderLayer.of(
               "frost_target_esp_square_png_seethrough",
               RenderSetup.builder(pipelineSeeThrough).texture("Sampler0", SQUARE_TEX_ID).translucent().build()
            );
         }

         // Load standalone real square.png directly for native 512x512 crisp CIS Square TargetESP
         NativeImage sqImg = loadBundledPng("/assets/frostvisuals/textures/targetesp/square.png");
         if (sqImg != null) {
            LinearDynamicTexture sqTex = new LinearDynamicTexture("frost_target_esp_square_png", sqImg);
            mc.getTextureManager().registerTexture(SQUARE_TEX_ID, sqTex);
            squareReady = true;
         }

         NativeImage atlasImg = buildAtlas();
         LinearDynamicTexture tex = new LinearDynamicTexture("frost_target_esp_atlas_v4", atlasImg);
         mc.getTextureManager().registerTexture(TEX_ID, tex);
         ready = true;
      } catch (Throwable t) {
         t.printStackTrace();
         ready = false;
      }
      return ready;
   }

   public static RenderLayer getLayer(boolean seeThrough) {
      return seeThrough ? layerSeeThrough : layerDepth;
   }

   public static RenderLayer getSquareLayer(boolean seeThrough) {
      return seeThrough ? layerSquareSeeThrough : layerSquareDepth;
   }

   public static VertexConsumer getBuffer(VertexConsumerProvider consumers, boolean seeThrough) {
      if (consumers == null || !ensureInitialized()) {
         return null;
      }
      RenderLayer layer = seeThrough ? layerSeeThrough : layerDepth;
      if (layer == null) {
         return null;
      }
      Render3DUtil.markDrew(seeThrough ? Render3DUtil.LAYER_TARGET_ESP_SEETHROUGH : Render3DUtil.LAYER_TARGET_ESP_DEPTH);
      return consumers.getBuffer(layer);
   }

   public static VertexConsumer getSquareBuffer(VertexConsumerProvider consumers, boolean seeThrough) {
      if (consumers == null || !ensureInitialized() || !squareReady) {
         return null;
      }
      RenderLayer layer = seeThrough ? layerSquareSeeThrough : layerSquareDepth;
      if (layer == null) {
         return null;
      }
      Render3DUtil.markDrew(seeThrough ? Render3DUtil.LAYER_TARGET_ESP_SQUARE_SEETHROUGH : Render3DUtil.LAYER_TARGET_ESP_SQUARE_DEPTH);
      return consumers.getBuffer(layer);
   }

   public static void emitBillboard(
      VertexConsumer vc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float cx,
      float cy,
      float cz,
      float halfSize,
      float rollRad,
      int cTL,
      int cTR,
      int cBR,
      int cBL,
      float u1,
      float v1,
      float u2,
      float v2
   ) {
      if (vc == null || entry == null || cam == null || !Float.isFinite(halfSize) || halfSize <= 0.001F) {
         return;
      }
      float rrx;
      float rry;
      float rrz;
      float rux;
      float ruy;
      float ruz;
      if (rollRad == 0.0F) {
         rrx = cam.rx * halfSize;
         rry = cam.ry * halfSize;
         rrz = cam.rz * halfSize;
         rux = cam.ux * halfSize;
         ruy = cam.uy * halfSize;
         ruz = cam.uz * halfSize;
      } else {
         float cos = (float)Math.cos(rollRad);
         float sin = (float)Math.sin(rollRad);
         rrx = (cam.rx * cos + cam.ux * sin) * halfSize;
         rry = (cam.ry * cos + cam.uy * sin) * halfSize;
         rrz = (cam.rz * cos + cam.uz * sin) * halfSize;
         rux = (-cam.rx * sin + cam.ux * cos) * halfSize;
         ruy = (-cam.ry * sin + cam.uy * cos) * halfSize;
         ruz = (-cam.rz * sin + cam.uz * cos) * halfSize;
      }

      vc.vertex(entry, cx - rrx + rux, cy - rry + ruy, cz - rrz + ruz).texture(u1, v1).color(cTL);
      vc.vertex(entry, cx + rrx + rux, cy + rry + ruy, cz + rrz + ruz).texture(u2, v1).color(cTR);
      vc.vertex(entry, cx + rrx - rux, cy + rry - ruy, cz + rrz - ruz).texture(u2, v2).color(cBR);
      vc.vertex(entry, cx - rrx - rux, cy - rry - ruy, cz - rrz - ruz).texture(u1, v2).color(cBL);
   }

   public static void emitBillboard(
      VertexConsumer vc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float cx,
      float cy,
      float cz,
      float halfSize,
      float rollRad,
      int color,
      float alpha,
      float u1,
      float v1,
      float u2,
      float v2
   ) {
      if (alpha <= 0.006F || !Float.isFinite(halfSize) || halfSize <= 0.001F || vc == null || entry == null || cam == null) {
         return;
      }
      int argb = Render3DUtil.withAlpha(color, Math.min(1.0F, alpha));
      emitBillboard(vc, entry, cam, cx, cy, cz, halfSize, rollRad, argb, argb, argb, argb, u1, v1, u2, v2);
   }

   public static void emitGlowOrb(
      VertexConsumer vc, Entry entry, Render3DUtil.CameraBasis cam, float cx, float cy, float cz, float radius, int color, float alpha
   ) {
      if (alpha <= 0.006F || radius <= 0.001F || vc == null || entry == null || cam == null) {
         return;
      }
      int a = alpha >= 1.0F ? 255 : (int)(alpha * 255.0F + 0.5F);
      if (a <= 1) {
         return;
      }
      int argb = (a << 24) | (color & 0xFFFFFF);
      float rrx = cam.rx * radius;
      float rry = cam.ry * radius;
      float rrz = cam.rz * radius;
      float rux = cam.ux * radius;
      float ruy = cam.uy * radius;
      float ruz = cam.uz * radius;
      vc.vertex(entry, cx - rrx + rux, cy - rry + ruy, cz - rrz + ruz).texture(ORB_U1, ORB_V1).color(argb);
      vc.vertex(entry, cx + rrx + rux, cy + rry + ruy, cz + rrz + ruz).texture(ORB_U2, ORB_V1).color(argb);
      vc.vertex(entry, cx + rrx - rux, cy + rry - ruy, cz + rrz - ruz).texture(ORB_U2, ORB_V2).color(argb);
      vc.vertex(entry, cx - rrx - rux, cy - rry - ruy, cz - rrz - ruz).texture(ORB_U1, ORB_V2).color(argb);
   }

   public static void emitWisp(
      VertexConsumer vc, Entry entry, Render3DUtil.CameraBasis cam, float cx, float cy, float cz, float radius, int color, float alpha
   ) {
      if (alpha <= 0.006F || radius <= 0.001F || vc == null || entry == null || cam == null) {
         return;
      }
      int a = alpha >= 1.0F ? 255 : (int)(alpha * 255.0F + 0.5F);
      if (a <= 1) {
         return;
      }
      int argb = (a << 24) | (color & 0xFFFFFF);
      float rrx = cam.rx * radius;
      float rry = cam.ry * radius;
      float rrz = cam.rz * radius;
      float rux = cam.ux * radius;
      float ruy = cam.uy * radius;
      float ruz = cam.uz * radius;
      vc.vertex(entry, cx - rrx + rux, cy - rry + ruy, cz - rrz + ruz).texture(WISP_U1, WISP_V1).color(argb);
      vc.vertex(entry, cx + rrx + rux, cy + rry + ruy, cz + rrz + ruz).texture(WISP_U2, WISP_V1).color(argb);
      vc.vertex(entry, cx + rrx - rux, cy + rry - ruy, cz + rrz - ruz).texture(WISP_U2, WISP_V2).color(argb);
      vc.vertex(entry, cx - rrx - rux, cy - rry - ruy, cz - rrz - ruz).texture(WISP_U1, WISP_V2).color(argb);
   }

   public static void emitStarFlare(
      VertexConsumer vc, Entry entry, Render3DUtil.CameraBasis cam, float cx, float cy, float cz, float radius, float rollRad, int color, float alpha
   ) {
      emitBillboard(vc, entry, cam, cx, cy, cz, radius, rollRad, color, alpha, STAR_U1, STAR_V1, STAR_U2, STAR_V2);
   }

   public static void emitSnowflake(
      VertexConsumer vc, Entry entry, Render3DUtil.CameraBasis cam, float cx, float cy, float cz, float radius, float rollRad, int color, float alpha
   ) {
      emitBillboard(vc, entry, cam, cx, cy, cz, radius, rollRad, color, alpha, SNOW_U1, SNOW_V1, SNOW_U2, SNOW_V2);
   }

   public static void emitHorizontalSprite(
      VertexConsumer vc,
      Entry entry,
      float cx,
      float cy,
      float cz,
      float halfSize,
      float rotY,
      int c0,
      int c1,
      int c2,
      int c3,
      float u1,
      float v1,
      float u2,
      float v2
   ) {
      if (vc == null || entry == null || !Float.isFinite(halfSize) || halfSize <= 0.001F) {
         return;
      }
      float cos = (float)Math.cos(rotY) * halfSize;
      float sin = (float)Math.sin(rotY) * halfSize;
      vc.vertex(entry, cx - cos - sin, cy, cz - sin + cos).texture(u1, v1).color(c0);
      vc.vertex(entry, cx + cos - sin, cy, cz + sin + cos).texture(u2, v1).color(c1);
      vc.vertex(entry, cx + cos + sin, cy, cz + sin - cos).texture(u2, v2).color(c2);
      vc.vertex(entry, cx - cos + sin, cy, cz - sin - cos).texture(u1, v2).color(c3);
   }

   private static NativeImage loadBundledPng(String resourcePath) {
      try (InputStream is = TargetEspAtlas.class.getResourceAsStream(resourcePath)) {
         if (is != null) {
            return NativeImage.read(is);
         }
      } catch (Throwable ignored) {
      }
      return null;
   }

   private static boolean blitPngCell(NativeImage dst, String resourcePath, int ox, int oy, int targetSize) {
      NativeImage src = loadBundledPng(resourcePath);
      if (src == null) {
         return false;
      }
      try {
         int sw = src.getWidth();
         int sh = src.getHeight();
         for (int y = 0; y < targetSize; y++) {
            int sy = Math.min(sh - 1, (y * sh) / targetSize);
            for (int x = 0; x < targetSize; x++) {
               int sx = Math.min(sw - 1, (x * sw) / targetSize);
               dst.setColorArgb(ox + x, oy + y, src.getColorArgb(sx, sy));
            }
         }
         return true;
      } finally {
         src.close();
      }
   }

   private static NativeImage buildAtlas() {
      NativeImage img = new NativeImage(ATLAS_SIZE, ATLAS_SIZE, true);
      if (!blitPngCell(img, "/assets/frostvisuals/textures/targetesp/glow.png", 0, 0, 256)) {
         paintGlowOrb(img, 0, 0, 256);
      }
      if (!blitPngCell(img, "/assets/frostvisuals/textures/targetesp/star.png", 256, 0, 256)) {
         paintStarFlare(img, 256, 0, 256);
      }
      paintGlowRing(img, 512, 0, 256);
      paintSoulWisp(img, 768, 0, 256);
      if (!blitPngCell(img, "/assets/frostvisuals/textures/targetesp/snowflake.png", 0, 256, 256)) {
         paintStarFlare(img, 0, 256, 256);
      }
      if (!blitPngCell(img, "/assets/frostvisuals/textures/targetesp/quadstapple.png", 256, 256, 256)) {
         paintGlowRing(img, 256, 256, 256);
      }
      if (!blitPngCell(img, "/assets/frostvisuals/textures/targetesp/marker.png", 0, 512, 512)) {
         paintGlowRing(img, 0, 512, 512);
      }
      if (!blitPngCell(img, "/assets/frostvisuals/textures/targetesp/square.png", 512, 512, 512)) {
         paintGlowRing(img, 512, 512, 512);
      }
      return img;
   }

   private static void paintGlowOrb(NativeImage img, int ox, int oy, int size) {
      float half = (size - 1) * 0.5F;
      float rad = size * 0.46F;
      for (int y = 0; y < size; y++) {
         float dy = (y - half) / rad;
         for (int x = 0; x < size; x++) {
            float dx = (x - half) / rad;
            float r2 = dx * dx + dy * dy;
            if (r2 >= 1.0F) {
               continue;
            }
            float r = (float)Math.sqrt(r2);
            float core = (float)Math.exp(-r2 * 6.8F);
            float halo = (float)Math.exp(-r2 * 2.1F) * 0.58F;
            float edgeFade = Math.max(0.0F, 1.0F - r);
            edgeFade = edgeFade * edgeFade * (3.0F - 2.0F * edgeFade);
            float a = Math.min(1.0F, (core + halo) * edgeFade);
            putWhiteAlpha(img, ox + x, oy + y, a);
         }
      }
   }

   private static void paintSoulWisp(NativeImage img, int ox, int oy, int size) {
      float half = (size - 1) * 0.5F;
      float rad = size * 0.45F;
      for (int y = 0; y < size; y++) {
         float dy = (y - half) / rad;
         for (int x = 0; x < size; x++) {
            float dx = (x - half) / rad;
            float r2 = dx * dx + dy * dy;
            if (r2 >= 1.0F) {
               continue;
            }
            float r = (float)Math.sqrt(r2);
            float hotCore = (float)Math.exp(-r2 * 15.0F);
            float midGlow = (float)Math.exp(-r2 * 4.2F) * 0.68F;
            float outerAura = (float)Math.exp(-r2 * 1.8F) * 0.28F;
            float edge = Math.max(0.0F, 1.0F - r);
            float a = Math.min(1.0F, (hotCore + midGlow + outerAura) * edge * edge);
            putWhiteAlpha(img, ox + x, oy + y, a);
         }
      }
   }

   private static void paintStarFlare(NativeImage img, int ox, int oy, int size) {
      float half = (size - 1) * 0.5F;
      float rad = size * 0.46F;
      for (int y = 0; y < size; y++) {
         float dy = (y - half) / rad;
         for (int x = 0; x < size; x++) {
            float dx = (x - half) / rad;
            float r2 = dx * dx + dy * dy;
            if (r2 >= 1.0F) {
               continue;
            }
            float r = (float)Math.sqrt(r2);
            float ax = Math.abs(dx);
            float ay = Math.abs(dy);
            float core = (float)Math.exp(-r2 * 12.0F);
            float spikeH = (float)Math.exp(-ay * 11.0F) * (float)Math.exp(-ax * 2.4F) * 0.85F;
            float spikeV = (float)Math.exp(-ax * 11.0F) * (float)Math.exp(-ay * 2.4F) * 0.85F;
            float edge = Math.max(0.0F, 1.0F - r);
            float a = Math.min(1.0F, (core + spikeH + spikeV) * edge);
            putWhiteAlpha(img, ox + x, oy + y, a);
         }
      }
   }

   private static void paintGlowRing(NativeImage img, int ox, int oy, int size) {
      float half = (size - 1) * 0.5F;
      float rad = size * 0.46F;
      for (int y = 0; y < size; y++) {
         float dy = (y - half) / rad;
         for (int x = 0; x < size; x++) {
            float dx = (x - half) / rad;
            float r = (float)Math.sqrt(dx * dx + dy * dy);
            if (r >= 1.0F) {
               continue;
            }
            float dRing = Math.abs(r - 0.72F);
            float sharp = (float)Math.exp(-(dRing * dRing) * 260.0F);
            float glow = (float)Math.exp(-(dRing * dRing) * 32.0F) * 0.58F;
            float outerFade = Math.max(0.0F, 1.0F - r);
            float a = Math.min(1.0F, (sharp + glow) * Math.min(1.0F, outerFade * 5.0F));
            putWhiteAlpha(img, ox + x, oy + y, a);
         }
      }
   }

   private static void putWhiteAlpha(NativeImage img, int x, int y, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
      if (a > 0) {
         img.setColorArgb(x, y, a << 24 | 0xFFFFFF);
      }
   }

   private static final class LinearDynamicTexture extends NativeImageBackedTexture {
      LinearDynamicTexture(String name, NativeImage img) {
         super(() -> name, img);
         this.sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
      }
   }
}
