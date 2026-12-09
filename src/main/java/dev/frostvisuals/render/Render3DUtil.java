package dev.frostvisuals.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.cosmetics.CapeModule;
import java.awt.Color;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

public final class Render3DUtil {
   static final float TWO_PI = (float) (Math.PI * 2);
   private static final int ORB_SEGS = 6;
   private static final float[] ORB_COS = new float[ORB_SEGS + 1];
   private static final float[] ORB_SIN = new float[ORB_SEGS + 1];
   static final int HEART_SEGS = 8;
   static final float[] HEART_X = new float[HEART_SEGS + 1];
   static final float[] HEART_Y = new float[HEART_SEGS + 1];
   static final float[] SNOW_COS = new float[]{1.0F, 0.5F, -0.5F};
   static final float[] SNOW_SIN = new float[]{0.0F, 0.8660254F, 0.8660254F};
   private static final Render3DUtil.CameraBasis SHARED_BASIS = new Render3DUtil.CameraBasis();
   private static final float[] HSB_SCRATCH = new float[3];
   private static final Matrix4f BILLBOARD_MAT = new Matrix4f();

   public static final int LAYER_LIGHTNING = 1;
   public static final int LAYER_DEBUG_QUADS = 2;
   public static final int LAYER_LINES = 4;
   public static final int LAYER_LINES_TRANSLUCENT = 8;
   public static final int LAYER_TEXT = 16;
   public static final int LAYER_TARGET_ESP_DEPTH = 32;
   public static final int LAYER_TARGET_ESP_SEETHROUGH = 64;
   public static final int LAYER_CUSTOM_CAPE = 128;
   public static final int LAYER_TARGET_ESP_SQUARE_DEPTH = 256;
   public static final int LAYER_TARGET_ESP_SQUARE_SEETHROUGH = 512;
   public static final int LAYER_LIGHTNING_SEETHROUGH = 1024;
   public static final int LAYER_DEBUG_QUADS_SEETHROUGH = 2048;
   public static final int LAYER_LINES_SEETHROUGH = 4096;
   private static final Vector4f PROJECT_SCRATCH = new Vector4f();
   private static int drewLayersMask = 0;
   private static boolean seeThrough = false;
   private static RenderPipeline pipelineLightningSeeThrough;
   private static RenderPipeline pipelineDebugQuadsSeeThrough;
   private static RenderPipeline pipelineLinesSeeThrough;
   private static RenderLayer layerLightningSeeThrough;
   private static RenderLayer layerDebugQuadsSeeThrough;
   private static RenderLayer layerLinesSeeThrough;

   private Render3DUtil() {
   }

   public static void setSeeThrough(boolean enabled) {
      seeThrough = enabled;
   }

   public static boolean isSeeThrough() {
      return seeThrough;
   }

   private static void ensureSeeThroughLayers() {
      if (layerLightningSeeThrough != null) {
         return;
      }
      try {
         if (pipelineLightningSeeThrough == null) {
            pipelineLightningSeeThrough = RenderPipelines.register(
               RenderPipeline.builder(RenderPipelines.POSITION_COLOR_SNIPPET)
                  .withLocation(Identifier.of("frostvisuals", "pipeline/lightning_seethrough"))
                  .withBlend(BlendFunction.LIGHTNING)
                  .withCull(false)
                  .withDepthWrite(false)
                  .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                  .build()
            );
         }
         if (pipelineDebugQuadsSeeThrough == null) {
            pipelineDebugQuadsSeeThrough = RenderPipelines.register(
               RenderPipeline.builder(RenderPipelines.POSITION_COLOR_SNIPPET)
                  .withLocation(Identifier.of("frostvisuals", "pipeline/debug_quads_seethrough"))
                  .withCull(false)
                  .withDepthWrite(false)
                  .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                  .build()
            );
         }
         if (pipelineLinesSeeThrough == null) {
            pipelineLinesSeeThrough = RenderPipelines.register(
               RenderPipeline.builder(RenderPipelines.RENDERTYPE_LINES_SNIPPET)
                  .withLocation(Identifier.of("frostvisuals", "pipeline/lines_seethrough"))
                  .withDepthWrite(false)
                  .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                  .build()
            );
         }
         layerLightningSeeThrough = RenderLayer.of(
            "frost_lightning_seethrough",
            RenderSetup.builder(pipelineLightningSeeThrough).translucent().build()
         );
         layerDebugQuadsSeeThrough = RenderLayer.of(
            "frost_debug_quads_seethrough",
            RenderSetup.builder(pipelineDebugQuadsSeeThrough).translucent().build()
         );
         layerLinesSeeThrough = RenderLayer.of(
            "frost_lines_seethrough",
            RenderSetup.builder(pipelineLinesSeeThrough).translucent().build()
         );
      } catch (Throwable ignored) {
      }
   }

   public static RenderLayer lightningLayer() {
      if (seeThrough) {
         ensureSeeThroughLayers();
         if (layerLightningSeeThrough != null) {
            drewLayersMask |= LAYER_LIGHTNING_SEETHROUGH;
            return layerLightningSeeThrough;
         }
      }
      markDrewLightning();
      return RenderLayers.lightning();
   }

   public static RenderLayer debugQuadsLayer() {
      if (seeThrough) {
         ensureSeeThroughLayers();
         if (layerDebugQuadsSeeThrough != null) {
            drewLayersMask |= LAYER_DEBUG_QUADS_SEETHROUGH;
            return layerDebugQuadsSeeThrough;
         }
      }
      drewLayersMask |= LAYER_DEBUG_QUADS;
      return RenderLayers.debugQuads();
   }

   public static RenderLayer linesLayer(boolean translucent) {
      if (seeThrough) {
         ensureSeeThroughLayers();
         if (layerLinesSeeThrough != null) {
            drewLayersMask |= LAYER_LINES_SEETHROUGH;
            return layerLinesSeeThrough;
         }
      }
      drewLayersMask |= translucent ? LAYER_LINES_TRANSLUCENT : LAYER_LINES;
      return translucent ? RenderLayers.linesTranslucent() : RenderLayers.lines();
   }

   public static void resetDrawTracking() {
      drewLayersMask = 0;
   }

   public static void markDrew(int layerBit) {
      drewLayersMask |= layerBit;
   }

   public static void markDrewLightning() {
      drewLayersMask |= seeThrough && layerLightningSeeThrough != null ? LAYER_LIGHTNING_SEETHROUGH : LAYER_LIGHTNING;
   }

   public static void markDrewText() {
      drewLayersMask |= LAYER_TEXT;
   }

   public static boolean didDraw() {
      return drewLayersMask != 0;
   }

   public static Vec3d getCameraPos(WorldRenderContext ctx) {
      if (ctx != null && ctx.worldState() != null && ctx.worldState().cameraRenderState != null && ctx.worldState().cameraRenderState.pos != null) {
         return ctx.worldState().cameraRenderState.pos;
      } else {
         MinecraftClient mc = MinecraftClient.getInstance();
         return mc.gameRenderer.getCamera().getCameraPos();
      }
   }

   public static float getTickDelta() {
      return MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
   }

   public static Vec3d lerpPos(Entity entity, float tickDelta) {
      return entity.getLerpedPos(tickDelta);
   }

   public static boolean projectToScreen(double wx, double wy, double wz, Vec3d camPos, int scaledW, int scaledH, float[] outXY) {
      if (!RenderHooks.worldMatricesValid || camPos == null || outXY == null || outXY.length < 2) {
         return false;
      }
      float rx = (float)(wx - camPos.x);
      float ry = (float)(wy - camPos.y);
      float rz = (float)(wz - camPos.z);
      PROJECT_SCRATCH.set(rx, ry, rz, 1.0F);
      RenderHooks.worldPosMatrix.transform(PROJECT_SCRATCH);
      RenderHooks.worldProjMatrix.transform(PROJECT_SCRATCH);
      if (PROJECT_SCRATCH.w <= 0.001F) {
         return false;
      }
      float invW = 1.0F / PROJECT_SCRATCH.w;
      float ndcX = PROJECT_SCRATCH.x * invW;
      float ndcY = PROJECT_SCRATCH.y * invW;
      float ndcZ = PROJECT_SCRATCH.z * invW;
      if (ndcZ < -1.05F || ndcZ > 1.05F) {
         return false;
      }
      outXY[0] = (ndcX * 0.5F + 0.5F) * scaledW;
      outXY[1] = (0.5F - ndcY * 0.5F) * scaledH;
      return true;
   }

   public static int withAlpha(int argb, float alpha) {
      return ThemeManager.INSTANCE.withAlpha(argb, alpha);
   }

   public static int brighten(int argb, float amount) {
      float t = Math.max(0.0F, Math.min(1.0F, amount));
      int a = argb >>> 24 & 0xFF;
      int r = argb >>> 16 & 0xFF;
      int g = argb >>> 8 & 0xFF;
      int b = argb & 0xFF;
      r = Math.min(255, Math.round(r + (255 - r) * t));
      g = Math.min(255, Math.round(g + (255 - g) * t));
      b = Math.min(255, Math.round(b + (255 - b) * t));
      return a << 24 | r << 16 | g << 8 | b;
   }

   public static int rainbow(float hue01, float alpha) {
      float h = hue01 - (float)Math.floor(hue01);
      int rgb = fastHsbToRgb(h, 0.85F, 1.0F);
      int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
      return a << 24 | rgb;
   }

   public static int shiftHue(int argb, float hueShift) {
      int a = argb >>> 24 & 0xFF;
      int r = argb >>> 16 & 0xFF;
      int g = argb >>> 8 & 0xFF;
      int b = argb & 0xFF;
      Color.RGBtoHSB(r, g, b, HSB_SCRATCH);
      float newHue = (HSB_SCRATCH[0] + hueShift) % 1.0F;
      if (newHue < 0.0F) {
         newHue++;
      }

      int rgb = fastHsbToRgb(newHue, Math.max(0.55F, HSB_SCRATCH[1]), Math.max(0.85F, HSB_SCRATCH[2]));
      return a << 24 | rgb;
   }

   private static int fastHsbToRgb(float h, float s, float v) {
      float hh = (h - (float)Math.floor(h)) * 6.0F;
      int sector = (int)hh;
      float f = hh - sector;
      float p = v * (1.0F - s);
      float q = v * (1.0F - s * f);
      float t = v * (1.0F - s * (1.0F - f));
      float rf;
      float gf;
      float bf;
      switch (sector) {
         case 0:
            rf = v;
            gf = t;
            bf = p;
            break;
         case 1:
            rf = q;
            gf = v;
            bf = p;
            break;
         case 2:
            rf = p;
            gf = v;
            bf = t;
            break;
         case 3:
            rf = p;
            gf = q;
            bf = v;
            break;
         case 4:
            rf = t;
            gf = p;
            bf = v;
            break;
         default:
            rf = v;
            gf = p;
            bf = q;
      }

      return Math.round(rf * 255.0F) << 16 | Math.round(gf * 255.0F) << 8 | Math.round(bf * 255.0F);
   }

   public static void flush(VertexConsumerProvider consumers) {
      int mask = drewLayersMask;
      drewLayersMask = 0;
      if (mask != 0 && consumers instanceof Immediate immediate) {
         try {
            if ((mask & LAYER_TEXT) != 0) {
               immediate.draw();
            } else {
               if ((mask & LAYER_DEBUG_QUADS) != 0) {
                  immediate.draw(RenderLayers.debugQuads());
               }
               if ((mask & LAYER_LINES) != 0) {
                  immediate.draw(RenderLayers.lines());
               }
               if ((mask & LAYER_LINES_TRANSLUCENT) != 0) {
                  immediate.draw(RenderLayers.linesTranslucent());
               }
               if ((mask & LAYER_LIGHTNING) != 0) {
                  immediate.draw(RenderLayers.lightning());
               }
               if ((mask & LAYER_TARGET_ESP_DEPTH) != 0) {
                  RenderLayer layer = TargetEspAtlas.getLayer(false);
                  if (layer != null) {
                     immediate.draw(layer);
                  }
               }
               if ((mask & LAYER_TARGET_ESP_SEETHROUGH) != 0) {
                  RenderLayer layer = TargetEspAtlas.getLayer(true);
                  if (layer != null) {
                     immediate.draw(layer);
                  }
               }
               if ((mask & LAYER_CUSTOM_CAPE) != 0) {
                  RenderLayer layer = CapeModule.getTexturedCapeLayer();
                  if (layer != null) {
                     immediate.draw(layer);
                  }
               }
               if ((mask & LAYER_TARGET_ESP_SQUARE_DEPTH) != 0) {
                  RenderLayer layer = TargetEspAtlas.getSquareLayer(false);
                  if (layer != null) {
                     immediate.draw(layer);
                  }
               }
               if ((mask & LAYER_TARGET_ESP_SQUARE_SEETHROUGH) != 0) {
                  RenderLayer layer = TargetEspAtlas.getSquareLayer(true);
                  if (layer != null) {
                     immediate.draw(layer);
                  }
               }
               if ((mask & LAYER_DEBUG_QUADS_SEETHROUGH) != 0 && layerDebugQuadsSeeThrough != null) {
                  immediate.draw(layerDebugQuadsSeeThrough);
               }
               if ((mask & LAYER_LINES_SEETHROUGH) != 0 && layerLinesSeeThrough != null) {
                  immediate.draw(layerLinesSeeThrough);
               }
               if ((mask & LAYER_LIGHTNING_SEETHROUGH) != 0 && layerLightningSeeThrough != null) {
                  immediate.draw(layerLightningSeeThrough);
               }
            }
         } catch (Throwable t) {
            t.printStackTrace();
         }
      }
   }

   static void emitQuad(
      VertexConsumer vc,
      Entry entry,
      float x1,
      float y1,
      float z1,
      int c1,
      float x2,
      float y2,
      float z2,
      int c2,
      float x3,
      float y3,
      float z3,
      int c3,
      float x4,
      float y4,
      float z4,
      int c4,
      boolean doubleSided
   ) {
      vc.vertex(entry, x1, y1, z1).color(c1);
      vc.vertex(entry, x2, y2, z2).color(c2);
      vc.vertex(entry, x3, y3, z3).color(c3);
      vc.vertex(entry, x4, y4, z4).color(c4);
      if (doubleSided) {
         vc.vertex(entry, x4, y4, z4).color(c4);
         vc.vertex(entry, x3, y3, z3).color(c3);
         vc.vertex(entry, x2, y2, z2).color(c2);
         vc.vertex(entry, x1, y1, z1).color(c1);
      }
   }

   public static void emitGlowingOrb(
      VertexConsumer vc, Entry entry, Render3DUtil.CameraBasis cam, float bx, float by, float bz, float radius, int color, float alpha
   ) {
      if (!(alpha <= 0.008F) && !(radius <= 0.001F)) {
         markDrewLightning();
         int coreCol = withAlpha(brighten(color, 0.72F), Math.min(1.0F, alpha));
         int edgeZero = withAlpha(color, 0.0F);
         float rx = cam.rx * radius;
         float ry = cam.ry * radius;
         float rz = cam.rz * radius;
         float ux = cam.ux * radius;
         float uy = cam.uy * radius;
         float uz = cam.uz * radius;

         for (int i = 0; i < ORB_SEGS; i++) {
            float c0 = ORB_COS[i];
            float s0 = ORB_SIN[i];
            float c1 = ORB_COS[i + 1];
            float s1 = ORB_SIN[i + 1];
            float x0 = bx + rx * c0 + ux * s0;
            float y0 = by + ry * c0 + uy * s0;
            float z0 = bz + rz * c0 + uz * s0;
            float x1 = bx + rx * c1 + ux * s1;
            float y1 = by + ry * c1 + uy * s1;
            float z1 = bz + rz * c1 + uz * s1;
            vc.vertex(entry, bx, by, bz).color(coreCol);
            vc.vertex(entry, x0, y0, z0).color(edgeZero);
            vc.vertex(entry, x1, y1, z1).color(edgeZero);
            vc.vertex(entry, bx, by, bz).color(coreCol);
         }
      }
   }

   public static void emitGlowingStar(
      VertexConsumer vc, Entry entry, Render3DUtil.CameraBasis cam, float bx, float by, float bz, float radius, float rotRad, int color, float alpha
   ) {
      if (!(alpha <= 0.008F) && !(radius <= 0.001F)) {
         markDrewLightning();
         float cos = rotRad == 0.0F ? 1.0F : (float)Math.cos(rotRad);
         float sin = rotRad == 0.0F ? 0.0F : (float)Math.sin(rotRad);
         float rrx = cam.rx * cos + cam.ux * sin;
         float rry = cam.ry * cos + cam.uy * sin;
         float rrz = cam.rz * cos + cam.uz * sin;
         float rux = -cam.rx * sin + cam.ux * cos;
         float ruy = -cam.ry * sin + cam.uy * cos;
         float ruz = -cam.rz * sin + cam.uz * cos;
         int centerCol = withAlpha(brighten(color, 0.8F), Math.min(1.0F, alpha));
         int tipCol = withAlpha(color, 0.0F);
         float armLen = radius * 1.25F;
         float armW = radius * 0.28F;
         float lx = rrx * armLen;
         float ly = rry * armLen;
         float lz = rrz * armLen;
         float wx = rux * armW;
         float wy = ruy * armW;
         float wz = ruz * armW;
         vc.vertex(entry, bx - lx, by - ly, bz - lz).color(tipCol);
         vc.vertex(entry, bx - wx, by - wy, bz - wz).color(centerCol);
         vc.vertex(entry, bx + lx, by + ly, bz + lz).color(tipCol);
         vc.vertex(entry, bx + wx, by + wy, bz + wz).color(centerCol);
         float vlx = rux * armLen;
         float vly = ruy * armLen;
         float vlz = ruz * armLen;
         float vwx = rrx * armW;
         float vwy = rry * armW;
         float vwz = rrz * armW;
         vc.vertex(entry, bx - vlx, by - vly, bz - vlz).color(tipCol);
         vc.vertex(entry, bx + vwx, by + vwy, bz + vwz).color(centerCol);
         vc.vertex(entry, bx + vlx, by + vly, bz + vlz).color(tipCol);
         vc.vertex(entry, bx - vwx, by - vwy, bz - vwz).color(centerCol);
      }
   }

   public static void drawGlowingOrb(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Camera camera,
      Vec3d camPos,
      double wx,
      double wy,
      double wz,
      float radius,
      int color,
      float alpha,
      boolean additive
   ) {
      if (!(alpha <= 0.008F) && !(radius <= 0.001F)) {
         SHARED_BASIS.update(camera);
         VertexConsumer vc = consumers.getBuffer(lightningLayer());
         emitGlowingOrb(
            vc,
            matrices.peek(),
            SHARED_BASIS,
            (float)(wx - camPos.x),
            (float)(wy - camPos.y),
            (float)(wz - camPos.z),
            radius,
            color,
            alpha
         );
      }
   }

   public static void drawGlowingStar(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Camera camera,
      Vec3d camPos,
      double wx,
      double wy,
      double wz,
      float radius,
      float rotationRad,
      int color,
      float alpha
   ) {
      if (!(alpha <= 0.008F) && !(radius <= 0.001F)) {
         SHARED_BASIS.update(camera);
         VertexConsumer vc = consumers.getBuffer(lightningLayer());
         Entry entry = matrices.peek();
         float bx = (float)(wx - camPos.x);
         float by = (float)(wy - camPos.y);
         float bz = (float)(wz - camPos.z);
         emitGlowingOrb(vc, entry, SHARED_BASIS, bx, by, bz, radius * 0.55F, color, alpha * 0.72F);
         emitGlowingStar(vc, entry, SHARED_BASIS, bx, by, bz, radius, rotationRad, color, alpha);
      }
   }

   public static void drawRibbonTrail(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      List<Vec3d> points,
      float startWidth,
      float endWidth,
      int color,
      float alpha,
      boolean additive
   ) {
      if (points != null && points.size() >= 2 && !(alpha <= 0.005F)) {
         Entry entry = matrices.peek();
         RenderLayer layer = additive ? lightningLayer() : debugQuadsLayer();
         VertexConsumer vc = consumers.getBuffer(layer);
         boolean doubleSided = additive;
         int n = points.size();
         float camX = (float)camPos.x;
         float camY = (float)camPos.y;
         float camZ = (float)camPos.z;
         int brightColor = brighten(color, 0.7F);
         float pLx = 0.0F, pLy = 0.0F, pLz = 0.0F;
         float pRx = 0.0F, pRy = 0.0F, pRz = 0.0F;
         float pcLx = 0.0F, pcLy = 0.0F, pcLz = 0.0F;
         float pcRx = 0.0F, pcRy = 0.0F, pcRz = 0.0F;
         int prevCol = 0;
         int prevCoreCol = 0;

         for (int i = 0; i < n; i++) {
            float t = (float)i / (n - 1);
            Vec3d p = points.get(i);
            Vec3d next = i < n - 1 ? points.get(i + 1) : p;
            Vec3d prev = i > 0 ? points.get(i - 1) : p;
            float tx = (float)(next.x - prev.x);
            float ty = (float)(next.y - prev.y);
            float tz = (float)(next.z - prev.z);
            if (tx * tx + ty * ty + tz * tz < 1.0E-8F) {
               tx = 0.0F;
               ty = 1.0F;
               tz = 0.0F;
            }

            float rx = (float)p.x - camX;
            float ry = (float)p.y - camY;
            float rz = (float)p.z - camZ;
            float sx = ty * -rz - tz * -ry;
            float sy = tz * -rx - tx * -rz;
            float sz = tx * -ry - ty * -rx;
            float sLenSq = sx * sx + sy * sy + sz * sz;
            if (sLenSq < 1.0E-8F) {
               sx = 1.0F;
               sy = 0.0F;
               sz = 0.0F;
            } else {
               float invLen = 1.0F / (float)Math.sqrt(sLenSq);
               sx *= invLen;
               sy *= invLen;
               sz *= invLen;
            }

            float halfW = (startWidth + (endWidth - startWidth) * t) * 0.5F;
            float segAlpha = alpha * (t * t);
            int col = withAlpha(color, segAlpha * 0.75F);
            int coreCol = withAlpha(brightColor, Math.min(1.0F, segAlpha * 1.05F));
            float ox = sx * halfW;
            float oy = sy * halfW;
            float oz = sz * halfW;
            float lx = rx - ox;
            float ly = ry - oy;
            float lz = rz - oz;
            float rrx = rx + ox;
            float rry = ry + oy;
            float rrz = rz + oz;
            float chW = halfW * 0.36F;
            float cox = sx * chW;
            float coy = sy * chW;
            float coz = sz * chW;
            float cLx = rx - cox;
            float cLy = ry - coy;
            float cLz = rz - coz;
            float cRx = rx + cox;
            float cRy = ry + coy;
            float cRz = rz + coz;
            if (i > 0) {
               emitQuad(vc, entry, pLx, pLy, pLz, prevCol, pRx, pRy, pRz, prevCol, rrx, rry, rrz, col, lx, ly, lz, col, doubleSided);
               emitQuad(vc, entry, pcLx, pcLy, pcLz, prevCoreCol, pcRx, pcRy, pcRz, prevCoreCol, cRx, cRy, cRz, coreCol, cLx, cLy, cLz, coreCol, doubleSided);
            }

            pLx = lx; pLy = ly; pLz = lz;
            pRx = rrx; pRy = rry; pRz = rrz;
            prevCol = col;
            pcLx = cLx; pcLy = cLy; pcLz = cLz;
            pcRx = cRx; pcRy = cRy; pcRz = cRz;
            prevCoreCol = coreCol;
         }
      }
   }

   public static void drawRibbonTrailRelative(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      float[] rxArr,
      float[] ryArr,
      float[] rzArr,
      int n,
      float startWidth,
      float endWidth,
      int color,
      float alpha,
      boolean additive
   ) {
      if (n >= 2 && !(alpha <= 0.005F)) {
         Entry entry = matrices.peek();
         RenderLayer layer = additive ? lightningLayer() : debugQuadsLayer();
         VertexConsumer vc = consumers.getBuffer(layer);
         boolean doubleSided = additive;
         int brightColor = brighten(color, 0.7F);
         float pLx = 0.0F, pLy = 0.0F, pLz = 0.0F;
         float pRx = 0.0F, pRy = 0.0F, pRz = 0.0F;
         float pcLx = 0.0F, pcLy = 0.0F, pcLz = 0.0F;
         float pcRx = 0.0F, pcRy = 0.0F, pcRz = 0.0F;
         int prevCol = 0;
         int prevCoreCol = 0;
         float invNm1 = 1.0F / (n - 1);

         for (int i = 0; i < n; i++) {
            float t = i * invNm1;
            int prevIdx = i > 0 ? i - 1 : i;
            int nextIdx = i < n - 1 ? i + 1 : i;
            float rx = rxArr[i];
            float ry = ryArr[i];
            float rz = rzArr[i];
            float tx = rxArr[nextIdx] - rxArr[prevIdx];
            float ty = ryArr[nextIdx] - ryArr[prevIdx];
            float tz = rzArr[nextIdx] - rzArr[prevIdx];
            if (tx * tx + ty * ty + tz * tz < 1.0E-8F) {
               tx = 0.0F;
               ty = 1.0F;
               tz = 0.0F;
            }

            float sx = ty * -rz - tz * -ry;
            float sy = tz * -rx - tx * -rz;
            float sz = tx * -ry - ty * -rx;
            float sLenSq = sx * sx + sy * sy + sz * sz;
            if (sLenSq < 1.0E-8F) {
               sx = 1.0F;
               sy = 0.0F;
               sz = 0.0F;
            } else {
               float invLen = 1.0F / (float)Math.sqrt(sLenSq);
               sx *= invLen;
               sy *= invLen;
               sz *= invLen;
            }

            float halfW = (startWidth + (endWidth - startWidth) * t) * 0.5F;
            float segAlpha = alpha * (t * t);
            int col = withAlpha(color, segAlpha * 0.75F);
            int coreCol = withAlpha(brightColor, Math.min(1.0F, segAlpha * 1.05F));
            float ox = sx * halfW;
            float oy = sy * halfW;
            float oz = sz * halfW;
            float lx = rx - ox;
            float ly = ry - oy;
            float lz = rz - oz;
            float rrx = rx + ox;
            float rry = ry + oy;
            float rrz = rz + oz;
            float chW = halfW * 0.36F;
            float cox = sx * chW;
            float coy = sy * chW;
            float coz = sz * chW;
            float cLx = rx - cox;
            float cLy = ry - coy;
            float cLz = rz - coz;
            float cRx = rx + cox;
            float cRy = ry + coy;
            float cRz = rz + coz;
            if (i > 0) {
               emitQuad(vc, entry, pLx, pLy, pLz, prevCol, pRx, pRy, pRz, prevCol, rrx, rry, rrz, col, lx, ly, lz, col, doubleSided);
               emitQuad(vc, entry, pcLx, pcLy, pcLz, prevCoreCol, pcRx, pcRy, pcRz, prevCoreCol, cRx, cRy, cRz, coreCol, cLx, cLy, cLz, coreCol, doubleSided);
            }

            pLx = lx; pLy = ly; pLz = lz;
            pRx = rrx; pRy = rry; pRz = rrz;
            prevCol = col;
            pcLx = cLx; pcLy = cLy; pcLz = cLz;
            pcRx = cRx; pcRy = cRy; pcRz = cRz;
            prevCoreCol = coreCol;
         }
      }
   }

   public static void drawPolygonRing(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double cx,
      double cy,
      double cz,
      float radius,
      float thickness,
      int sides,
      float rotationY,
      int color,
      float alpha,
      boolean additive
   ) {
      if (!(alpha <= 0.005F) && !(radius <= 0.001F) && sides >= 3) {
         markDrewLightning();
         int maxSides = dev.frostvisuals.core.RenderHooks.optimizerLowFpsActive ? 16 : 24;
         int effSides = sides > maxSides ? maxSides : sides;
         float bx = (float)(cx - camPos.x);
         float by = (float)(cy - camPos.y);
         float bz = (float)(cz - camPos.z);
         Entry entry = matrices.peek();
         float halfT = Math.max(0.01F, thickness * 0.5F);
         float rCore = radius;
         float rIn = Math.max(0.001F, radius - halfT * 1.55F);
         float rOut = radius + halfT * 1.55F;
         int coreCol = withAlpha(brighten(color, 0.55F), Math.min(1.0F, alpha));
         int zeroCol = withAlpha(color, 0.0F);
         VertexConsumer vc = consumers.getBuffer(lightningLayer());
         float step = TWO_PI / effSides;
         float cosStep = (float)Math.cos(step);
         float sinStep = (float)Math.sin(step);
         float cStart = (float)Math.cos(rotationY);
         float sStart = (float)Math.sin(rotationY);
         float cPrev = cStart;
         float sPrev = sStart;

         for (int i = 1; i <= effSides; i++) {
            float cCur;
            float sCur;
            if (i == effSides) {
               cCur = cStart;
               sCur = sStart;
            } else {
               cCur = cPrev * cosStep - sPrev * sinStep;
               sCur = sPrev * cosStep + cPrev * sinStep;
            }
            emitQuad(
               vc, entry,
               bx + cPrev * rIn, by, bz + sPrev * rIn, zeroCol,
               bx + cPrev * rCore, by, bz + sPrev * rCore, coreCol,
               bx + cCur * rCore, by, bz + sCur * rCore, coreCol,
               bx + cCur * rIn, by, bz + sCur * rIn, zeroCol,
               true
            );
            emitQuad(
               vc, entry,
               bx + cPrev * rCore, by, bz + sPrev * rCore, coreCol,
               bx + cPrev * rOut, by, bz + sPrev * rOut, zeroCol,
               bx + cCur * rOut, by, bz + sCur * rOut, zeroCol,
               bx + cCur * rCore, by, bz + sCur * rCore, coreCol,
               true
            );
            cPrev = cCur;
            sPrev = sCur;
         }
      }
   }

   public static void drawCylinderSkirt(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double cx,
      double cy,
      double cz,
      float radius,
      float height,
      int segments,
      int edgeColor,
      int fadeColor,
      boolean additive
   ) {
      if (!(Math.abs(height) < 1.0E-4F) && !(radius <= 0.001F)) {
         markDrewLightning();
         int effSegs = Math.min(segments, 24);
         float bx = (float)(cx - camPos.x);
         float by = (float)(cy - camPos.y);
         float bz = (float)(cz - camPos.z);
         Entry entry = matrices.peek();
         VertexConsumer vc = consumers.getBuffer(lightningLayer());
         float step = TWO_PI / effSegs;
         float cosStep = (float)Math.cos(step);
         float sinStep = (float)Math.sin(step);
         float c = 1.0F;
         float s = 0.0F;
         float x0 = bx + radius;
         float z0 = bz;

         for (int i = 1; i <= effSegs; i++) {
            float cn;
            float sn;
            if (i == effSegs) {
               cn = 1.0F;
               sn = 0.0F;
            } else {
               cn = c * cosStep - s * sinStep;
               sn = s * cosStep + c * sinStep;
            }
            float x1 = bx + cn * radius;
            float z1 = bz + sn * radius;
            emitQuad(vc, entry, x0, by, z0, edgeColor, x1, by, z1, edgeColor, x1, by + height, z1, fadeColor, x0, by + height, z0, fadeColor, true);
            c = cn;
            s = sn;
            x0 = x1;
            z0 = z1;
         }
      }
   }

   public static void drawGradientPolygonRing(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double cx,
      double cy,
      double cz,
      float radius,
      float thickness,
      int sides,
      float rotationY,
      int colorA,
      int colorB,
      float alpha
   ) {
      if (!(alpha <= 0.005F) && !(radius <= 0.001F) && sides >= 3) {
         markDrewLightning();
         int maxSides = dev.frostvisuals.core.RenderHooks.optimizerLowFpsActive ? 20 : 36;
         int effSides = sides > maxSides ? maxSides : sides;
         float bx = (float)(cx - camPos.x);
         float by = (float)(cy - camPos.y);
         float bz = (float)(cz - camPos.z);
         Entry entry = matrices.peek();
         float halfT = Math.max(0.01F, thickness * 0.5F);
         float rCore = radius;
         float rIn = Math.max(0.001F, radius - halfT * 1.6F);
         float rOut = radius + halfT * 1.6F;
         VertexConsumer vc = consumers.getBuffer(lightningLayer());
         float step = TWO_PI / effSides;
         float cosStep = (float)Math.cos(step);
         float sinStep = (float)Math.sin(step);
         float cStart = (float)Math.cos(rotationY);
         float sStart = (float)Math.sin(rotationY);
         float cPrev = cStart;
         float sPrev = sStart;
         float prevMix = 0.5F + 0.5F * cPrev;
         int prevBase = ThemeManager.INSTANCE.lerpColor(colorA, colorB, prevMix);
         int prevCore = withAlpha(brighten(prevBase, 0.52F), Math.min(1.0F, alpha));
         int prevZero = withAlpha(prevBase, 0.0F);

         for (int i = 1; i <= effSides; i++) {
            float cCur;
            float sCur;
            if (i == effSides) {
               cCur = cStart;
               sCur = sStart;
            } else {
               cCur = cPrev * cosStep - sPrev * sinStep;
               sCur = sPrev * cosStep + cPrev * sinStep;
            }
            float curMix = 0.5F + 0.5F * cCur;
            int curBase = ThemeManager.INSTANCE.lerpColor(colorA, colorB, curMix);
            int curCore = withAlpha(brighten(curBase, 0.52F), Math.min(1.0F, alpha));
            int curZero = withAlpha(curBase, 0.0F);
            emitQuad(
               vc, entry,
               bx + cPrev * rIn, by, bz + sPrev * rIn, prevZero,
               bx + cPrev * rCore, by, bz + sPrev * rCore, prevCore,
               bx + cCur * rCore, by, bz + sCur * rCore, curCore,
               bx + cCur * rIn, by, bz + sCur * rIn, curZero,
               true
            );
            emitQuad(
               vc, entry,
               bx + cPrev * rCore, by, bz + sPrev * rCore, prevCore,
               bx + cPrev * rOut, by, bz + sPrev * rOut, prevZero,
               bx + cCur * rOut, by, bz + sCur * rOut, curZero,
               bx + cCur * rCore, by, bz + sCur * rCore, curCore,
               true
            );
            cPrev = cCur;
            sPrev = sCur;
            prevCore = curCore;
            prevZero = curZero;
         }
      }
   }

   public static void drawGradientCylinderSkirt(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double cx,
      double cy,
      double cz,
      float radius,
      float height,
      int segments,
      float rotationY,
      int colorA,
      int colorB,
      float edgeAlpha
   ) {
      if (!(Math.abs(height) < 1.0E-4F) && !(radius <= 0.001F) && !(edgeAlpha <= 0.005F)) {
         markDrewLightning();
         int maxSegs = dev.frostvisuals.core.RenderHooks.optimizerLowFpsActive ? 20 : 36;
         int effSegs = Math.min(segments, maxSegs);
         float bx = (float)(cx - camPos.x);
         float by = (float)(cy - camPos.y);
         float bz = (float)(cz - camPos.z);
         Entry entry = matrices.peek();
         VertexConsumer vc = consumers.getBuffer(lightningLayer());
         float step = TWO_PI / effSegs;
         float cosStep = (float)Math.cos(step);
         float sinStep = (float)Math.sin(step);
         float cStart = (float)Math.cos(rotationY);
         float sStart = (float)Math.sin(rotationY);
         float c = cStart;
         float s = sStart;
         float x0 = bx + c * radius;
         float z0 = bz + s * radius;
         int prevBase = ThemeManager.INSTANCE.lerpColor(colorA, colorB, 0.5F + 0.5F * c);
         int prevEdge = withAlpha(prevBase, edgeAlpha);
         int prevFade = withAlpha(prevBase, 0.0F);

         for (int i = 1; i <= effSegs; i++) {
            float cn = i == effSegs ? cStart : c * cosStep - s * sinStep;
            float sn = i == effSegs ? sStart : s * cosStep + c * sinStep;
            float x1 = bx + cn * radius;
            float z1 = bz + sn * radius;
            int curBase = ThemeManager.INSTANCE.lerpColor(colorA, colorB, 0.5F + 0.5F * cn);
            int curEdge = withAlpha(curBase, edgeAlpha);
            int curFade = withAlpha(curBase, 0.0F);
            emitQuad(vc, entry, x0, by, z0, prevEdge, x1, by, z1, curEdge, x1, by + height, z1, curFade, x0, by + height, z0, prevFade, true);
            c = cn;
            s = sn;
            x0 = x1;
            z0 = z1;
            prevEdge = curEdge;
            prevFade = curFade;
         }
      }
   }

   public static void drawConicalHat(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double cx,
      double baseY,
      double cz,
      float radius,
      float height,
      int segments,
      int baseColor,
      int tipColor,
      float yawOffsetRad
   ) {
      markDrewLightning();
      int effSegs = Math.min(segments, 24);
      float bx = (float)(cx - camPos.x);
      float by = (float)(baseY - camPos.y);
      float bz = (float)(cz - camPos.z);
      Entry entry = matrices.peek();
      VertexConsumer vc = consumers.getBuffer(lightningLayer());
      float step = TWO_PI / effSegs;
      float cosStep = (float)Math.cos(step);
      float sinStep = (float)Math.sin(step);
      float cStart = (float)Math.cos(yawOffsetRad);
      float sStart = (float)Math.sin(yawOffsetRad);
      float c = cStart;
      float s = sStart;
      float x0 = bx + c * radius;
      float z0 = bz + s * radius;

      for (int i = 1; i <= effSegs; i++) {
         float cn = i == effSegs ? cStart : c * cosStep - s * sinStep;
         float sn = i == effSegs ? sStart : s * cosStep + c * sinStep;
         float x1 = bx + cn * radius;
         float z1 = bz + sn * radius;
         emitQuad(vc, entry, bx, by + height, bz, tipColor, x0, by, z0, baseColor, x1, by, z1, baseColor, bx, by + height, bz, tipColor, true);
         c = cn;
         s = sn;
         x0 = x1;
         z0 = z1;
      }
   }

   public static void drawLine(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      int color1,
      int color2,
      float width,
      boolean translucent
   ) {
      Render3DShapes.drawLine(matrices, consumers, camPos, x1, y1, z1, x2, y2, z2, color1, color2, width, translucent);
   }

   public static void drawOutlinedBox(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Box box, int fillColor, int lineColor, float lineWidth) {
      Render3DShapes.drawOutlinedBox(matrices, consumers, camPos, box, fillColor, lineColor, lineWidth);
   }

   public static void drawOutlinedBoxCoords(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double minX,
      double minY,
      double minZ,
      double maxX,
      double maxY,
      double maxZ,
      int fillColor,
      int lineColor,
      float lineWidth
   ) {
      Render3DShapes.drawOutlinedBoxCoords(matrices, consumers, camPos, minX, minY, minZ, maxX, maxY, maxZ, fillColor, lineColor, lineWidth);
   }

   public static void drawGlowBeam(
      MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Vec3d p1, Vec3d p2, float width, int color, float alpha, boolean additive
   ) {
      Render3DShapes.drawGlowBeam(matrices, consumers, camPos, p1, p2, width, color, alpha, additive);
   }

   public static void drawStarPolygon(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double cx,
      double cy,
      double cz,
      float radius,
      float beamWidth,
      int points,
      int step,
      float rotationY,
      int color,
      float alpha,
      boolean additive
   ) {
      Render3DShapes.drawStarPolygon(matrices, consumers, camPos, cx, cy, cz, radius, beamWidth, points, step, rotationY, color, alpha, additive);
   }

   public static void drawTiltedRing(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double cx,
      double cy,
      double cz,
      float radius,
      float thickness,
      int segments,
      float tiltXRad,
      float tiltZRad,
      float spinRad,
      int color,
      float alpha
   ) {
      Render3DShapes.drawTiltedRing(matrices, consumers, camPos, cx, cy, cz, radius, thickness, segments, tiltXRad, tiltZRad, spinRad, color, alpha);
   }

   public static void drawGlowingHeart(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Camera camera,
      Vec3d camPos,
      double wx,
      double wy,
      double wz,
      float size,
      float rotationRad,
      int color,
      float alpha
   ) {
      SHARED_BASIS.update(camera);
      Render3DShapes.emitGlowingHeart(
         consumers.getBuffer(lightningLayer()),
         matrices.peek(),
         SHARED_BASIS,
         (float)(wx - camPos.x),
         (float)(wy - camPos.y),
         (float)(wz - camPos.z),
         size,
         rotationRad,
         color,
         alpha
      );
   }

   public static void drawGlowingSnowflake(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Camera camera,
      Vec3d camPos,
      double wx,
      double wy,
      double wz,
      float radius,
      float rotationRad,
      int color,
      float alpha
   ) {
      SHARED_BASIS.update(camera);
      Render3DShapes.emitGlowingSnowflake(
         consumers.getBuffer(lightningLayer()),
         matrices.peek(),
         SHARED_BASIS,
         (float)(wx - camPos.x),
         (float)(wy - camPos.y),
         (float)(wz - camPos.z),
         radius,
         rotationRad,
         color,
         alpha
      );
   }

   public static void drawGlowingPetal(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Camera camera,
      Vec3d camPos,
      double wx,
      double wy,
      double wz,
      float width,
      float length,
      float rotationRad,
      int color,
      float alpha
   ) {
      SHARED_BASIS.update(camera);
      Render3DShapes.emitGlowingPetal(
         consumers.getBuffer(lightningLayer()),
         matrices.peek(),
         SHARED_BASIS,
         (float)(wx - camPos.x),
         (float)(wy - camPos.y),
         (float)(wz - camPos.z),
         width,
         length,
         rotationRad,
         color,
         alpha
      );
   }

   public static void drawBillboardText(
      MatrixStack matrices, VertexConsumerProvider consumers, Camera camera, Vec3d camPos, double wx, double wy, double wz, String text, int color, float scale
   ) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.textRenderer != null && text != null && !text.isEmpty()) {
         drewLayersMask |= LAYER_TEXT;
         matrices.push();
         matrices.translate(wx - camPos.x, wy - camPos.y, wz - camPos.z);
         matrices.multiply(camera.getRotation());
         matrices.scale(scale, -scale, scale);
         float xOffset = -mc.textRenderer.getWidth(text) * 0.5F;
         BILLBOARD_MAT.set(matrices.peek().getPositionMatrix());
         mc.textRenderer.draw(text, xOffset, 0.0F, color, true, BILLBOARD_MAT, consumers, TextLayerType.SEE_THROUGH, 1711276032, 15728880);
         matrices.pop();
      }
   }

   static {
      for (int i = 0; i <= ORB_SEGS; i++) {
         double a = TWO_PI * i / ORB_SEGS;
         ORB_COS[i] = (float)Math.cos(a);
         ORB_SIN[i] = (float)Math.sin(a);
      }

      for (int i = 0; i <= HEART_SEGS; i++) {
         double t = TWO_PI * i / HEART_SEGS;
         double s = Math.sin(t);
         HEART_X[i] = (float)(16.0 * s * s * s / 17.0);
         HEART_Y[i] = (float)((13.0 * Math.cos(t) - 5.0 * Math.cos(2.0 * t) - 2.0 * Math.cos(3.0 * t) - Math.cos(4.0 * t)) / 17.0);
      }
   }

   public static final class CameraBasis {
      public float rx;
      public float ry;
      public float rz;
      public float ux;
      public float uy;
      public float uz;
      public float fx;
      public float fy;
      public float fz;

      public void update(Camera camera) {
         Quaternionf q = camera.getRotation();
         float qx = q.x;
         float qy = q.y;
         float qz = q.z;
         float qw = q.w;
         float xx = qx * qx;
         float yy = qy * qy;
         float zz = qz * qz;
         float xy = qx * qy;
         float xz = qx * qz;
         float yz = qy * qz;
         float xw = qx * qw;
         float yw = qy * qw;
         float zw = qz * qw;
         this.rx = 1.0F - 2.0F * (yy + zz);
         this.ry = 2.0F * (xy + zw);
         this.rz = 2.0F * (xz - yw);
         this.ux = 2.0F * (xy - zw);
         this.uy = 1.0F - 2.0F * (xx + zz);
         this.uz = 2.0F * (yz + xw);
         this.fx = -2.0F * (xz + yw);
         this.fy = -2.0F * (yz - xw);
         this.fz = -(1.0F - 2.0F * (xx + yy));
      }

      public boolean isBehind(float dx, float dy, float dz, float margin) {
         return dx * this.fx + dy * this.fy + dz * this.fz < -margin;
      }
   }
}
