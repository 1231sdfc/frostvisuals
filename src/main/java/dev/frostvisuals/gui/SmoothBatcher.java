package dev.frostvisuals.gui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fc;

public final class SmoothBatcher {
   private static final int FLOATS_PER_QUAD = 16;
   private static final int COLORS_PER_QUAD = 4;
   private static final int INITIAL_QUADS = 256;
   private static final int MAX_POOL_ELEMENTS = 64;

   private static float[] verts = new float[INITIAL_QUADS * FLOATS_PER_QUAD];
   private static int[] cols = new int[INITIAL_QUADS * COLORS_PER_QUAD];
   private static int quadCount = 0;

   private static GuiRenderState activeState = null;
   private static TextureSetup activeTexture = null;
   private static ScreenRect activeScissor = null;

   private static float minX = Float.POSITIVE_INFINITY;
   private static float minY = Float.POSITIVE_INFINITY;
   private static float maxX = Float.NEGATIVE_INFINITY;
   private static float maxY = Float.NEGATIVE_INFINITY;

   private static boolean flushing = false;

   private static final PooledBatchElement[] POOL = new PooledBatchElement[MAX_POOL_ELEMENTS];
   private static int poolIndex = 0;

   private SmoothBatcher() {
   }

   public static boolean hasPending() {
      return quadCount > 0 && !flushing;
   }

   public static void onFrameReset(GuiRenderState state) {
      boolean rebuild = SmoothShapeRenderer.isRebuildPending();
      if (state == activeState || rebuild) {
         quadCount = 0;
         activeState = null;
         activeTexture = null;
         activeScissor = null;
      }
      if (rebuild) {
         for (int i = 0; i < MAX_POOL_ELEMENTS; i++) {
            if (POOL[i] != null) {
               POOL[i].textureSetup = null;
            }
         }
         SmoothShapeRenderer.processPendingRebuild();
      }
      poolIndex = 0;
   }

   public static void flushForState(GuiRenderState state) {
      if (!flushing && quadCount > 0 && activeState == state) {
         flush();
      }
   }

   public static void flush(DrawContext ctx) {
      if (!flushing && quadCount > 0 && (ctx == null || activeState == ctx.state)) {
         flush();
      }
   }

   public static void flush() {
      if (flushing || quadCount == 0 || activeState == null || activeTexture == null) {
         quadCount = 0;
         return;
      }

      flushing = true;
      try {
         int bx1 = (int)Math.floor(minX);
         int by1 = (int)Math.floor(minY);
         int bx2 = (int)Math.ceil(maxX);
         int by2 = (int)Math.ceil(maxY);
         int bw = bx2 - bx1;
         int bh = by2 - by1;
         if (bw > 0 && bh > 0) {
            ScreenRect bounds = new ScreenRect(bx1, by1, bw, bh);
            if (activeScissor != null) {
               bounds = bounds.intersection(activeScissor);
            }

            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
               int floatLen = quadCount * FLOATS_PER_QUAD;
               int colLen = quadCount * COLORS_PER_QUAD;
               PooledBatchElement elem = acquireElement(floatLen, colLen);
               System.arraycopy(verts, 0, elem.verts, 0, floatLen);
               System.arraycopy(cols, 0, elem.cols, 0, colLen);
               elem.quadCount = quadCount;
               elem.textureSetup = activeTexture;
               elem.scissorArea = activeScissor;
               elem.bounds = bounds;
               activeState.addSimpleElement(elem);
            }
         }
      } finally {
         quadCount = 0;
         minX = Float.POSITIVE_INFINITY;
         minY = Float.POSITIVE_INFINITY;
         maxX = Float.NEGATIVE_INFINITY;
         maxY = Float.NEGATIVE_INFINITY;
         flushing = false;
      }
   }

   private static PooledBatchElement acquireElement(int floatLen, int colLen) {
      PooledBatchElement elem;
      if (poolIndex < MAX_POOL_ELEMENTS) {
         elem = POOL[poolIndex];
         if (elem == null) {
            elem = new PooledBatchElement(Math.max(256, floatLen), Math.max(64, colLen));
            POOL[poolIndex] = elem;
         } else {
            elem.ensureCapacity(floatLen, colLen);
         }
         poolIndex++;
      } else {
         elem = new PooledBatchElement(floatLen, colLen);
      }
      return elem;
   }

   private static void ensureBatch(DrawContext ctx, TextureSetup tex) {
      GuiRenderState state = ctx.state;
      ScreenRect scissor = ctx.scissorStack.peekLast();
      if (quadCount > 0 && (activeState != state || activeTexture != tex || !Objects.equals(activeScissor, scissor))) {
         flush();
      }
      activeState = state;
      activeTexture = tex;
      activeScissor = scissor;
   }

   private static void ensureQuadCapacity(int extraQuads) {
      int needed = quadCount + extraQuads;
      int neededFloats = needed * FLOATS_PER_QUAD;
      if (neededFloats > verts.length) {
         int newQuads = Math.max(needed, (verts.length / FLOATS_PER_QUAD) * 2);
         verts = Arrays.copyOf(verts, newQuads * FLOATS_PER_QUAD);
         cols = Arrays.copyOf(cols, newQuads * COLORS_PER_QUAD);
      }
   }

   public static void quad(
      DrawContext ctx,
      TextureSetup tex,
      float x1,
      float y1,
      float x2,
      float y2,
      float u1,
      float v1,
      float u2,
      float v2,
      int argb
   ) {
      if ((argb >>> 24) == 0 || x2 <= x1 || y2 <= y1) {
         return;
      }
      ensureBatch(ctx, tex);
      ensureQuadCapacity(1);

      Matrix3x2fc m = ctx.getMatrices();
      float m00 = m.m00();
      float m01 = m.m01();
      float m10 = m.m10();
      float m11 = m.m11();
      float m20 = m.m20();
      float m21 = m.m21();

      float sx0, sy0, sx1, sy1, sx2, sy2, sx3, sy3;
      if (m01 == 0.0F && m10 == 0.0F) {
         sx0 = x1 * m00 + m20;
         sy0 = y1 * m11 + m21;
         sx2 = x2 * m00 + m20;
         sy2 = y2 * m11 + m21;
         sx1 = sx0;
         sy1 = sy2;
         sx3 = sx2;
         sy3 = sy0;
         if (sx0 < minX) minX = sx0;
         if (sx2 < minX) minX = sx2;
         if (sx0 > maxX) maxX = sx0;
         if (sx2 > maxX) maxX = sx2;
         if (sy0 < minY) minY = sy0;
         if (sy2 < minY) minY = sy2;
         if (sy0 > maxY) maxY = sy0;
         if (sy2 > maxY) maxY = sy2;
      } else {
         sx0 = x1 * m00 + y1 * m10 + m20;
         sy0 = x1 * m01 + y1 * m11 + m21;
         sx1 = x1 * m00 + y2 * m10 + m20;
         sy1 = x1 * m01 + y2 * m11 + m21;
         sx2 = x2 * m00 + y2 * m10 + m20;
         sy2 = x2 * m01 + y2 * m11 + m21;
         sx3 = x2 * m00 + y1 * m10 + m20;
         sy3 = x2 * m01 + y1 * m11 + m21;
         updateBounds4(sx0, sy0, sx1, sy1, sx2, sy2, sx3, sy3);
      }

      int vi = quadCount * FLOATS_PER_QUAD;
      verts[vi] = sx0;
      verts[vi + 1] = sy0;
      verts[vi + 2] = u1;
      verts[vi + 3] = v1;

      verts[vi + 4] = sx1;
      verts[vi + 5] = sy1;
      verts[vi + 6] = u1;
      verts[vi + 7] = v2;

      verts[vi + 8] = sx2;
      verts[vi + 9] = sy2;
      verts[vi + 10] = u2;
      verts[vi + 11] = v2;

      verts[vi + 12] = sx3;
      verts[vi + 13] = sy3;
      verts[vi + 14] = u2;
      verts[vi + 15] = v1;

      int ci = quadCount * COLORS_PER_QUAD;
      cols[ci] = argb;
      cols[ci + 1] = argb;
      cols[ci + 2] = argb;
      cols[ci + 3] = argb;
      quadCount++;
   }

   public static void quadGradient(
      DrawContext ctx,
      TextureSetup tex,
      float x1,
      float y1,
      float x2,
      float y2,
      float u1,
      float v1,
      float u2,
      float v2,
      int cTL,
      int cBL,
      int cBR,
      int cTR
   ) {
      if (((cTL | cBL | cBR | cTR) >>> 24) == 0 || x2 <= x1 || y2 <= y1) {
         return;
      }
      ensureBatch(ctx, tex);
      ensureQuadCapacity(1);

      Matrix3x2fc m = ctx.getMatrices();
      float m00 = m.m00();
      float m01 = m.m01();
      float m10 = m.m10();
      float m11 = m.m11();
      float m20 = m.m20();
      float m21 = m.m21();

      float sx0 = x1 * m00 + y1 * m10 + m20;
      float sy0 = x1 * m01 + y1 * m11 + m21;
      float sx1 = x1 * m00 + y2 * m10 + m20;
      float sy1 = x1 * m01 + y2 * m11 + m21;
      float sx2 = x2 * m00 + y2 * m10 + m20;
      float sy2 = x2 * m01 + y2 * m11 + m21;
      float sx3 = x2 * m00 + y1 * m10 + m20;
      float sy3 = x2 * m01 + y1 * m11 + m21;
      updateBounds4(sx0, sy0, sx1, sy1, sx2, sy2, sx3, sy3);

      int vi = quadCount * FLOATS_PER_QUAD;
      verts[vi] = sx0;
      verts[vi + 1] = sy0;
      verts[vi + 2] = u1;
      verts[vi + 3] = v1;

      verts[vi + 4] = sx1;
      verts[vi + 5] = sy1;
      verts[vi + 6] = u1;
      verts[vi + 7] = v2;

      verts[vi + 8] = sx2;
      verts[vi + 9] = sy2;
      verts[vi + 10] = u2;
      verts[vi + 11] = v2;

      verts[vi + 12] = sx3;
      verts[vi + 13] = sy3;
      verts[vi + 14] = u2;
      verts[vi + 15] = v1;

      int ci = quadCount * COLORS_PER_QUAD;
      cols[ci] = cTL;
      cols[ci + 1] = cBL;
      cols[ci + 2] = cBR;
      cols[ci + 3] = cTR;
      quadCount++;
   }

   public static void arbitraryQuad(
      DrawContext ctx,
      TextureSetup tex,
      float x0,
      float y0,
      float x1,
      float y1,
      float x2,
      float y2,
      float x3,
      float y3,
      float u1,
      float v1,
      float u2,
      float v2,
      int argb
   ) {
      if ((argb >>> 24) == 0) {
         return;
      }
      ensureBatch(ctx, tex);
      ensureQuadCapacity(1);

      Matrix3x2fc m = ctx.getMatrices();
      float m00 = m.m00();
      float m01 = m.m01();
      float m10 = m.m10();
      float m11 = m.m11();
      float m20 = m.m20();
      float m21 = m.m21();

      float sx0 = x0 * m00 + y0 * m10 + m20;
      float sy0 = x0 * m01 + y0 * m11 + m21;
      float sx1 = x1 * m00 + y1 * m10 + m20;
      float sy1 = x1 * m01 + y1 * m11 + m21;
      float sx2 = x2 * m00 + y2 * m10 + m20;
      float sy2 = x2 * m01 + y2 * m11 + m21;
      float sx3 = x3 * m00 + y3 * m10 + m20;
      float sy3 = x3 * m01 + y3 * m11 + m21;
      updateBounds4(sx0, sy0, sx1, sy1, sx2, sy2, sx3, sy3);

      int vi = quadCount * FLOATS_PER_QUAD;
      verts[vi] = sx0;
      verts[vi + 1] = sy0;
      verts[vi + 2] = u1;
      verts[vi + 3] = v1;

      verts[vi + 4] = sx1;
      verts[vi + 5] = sy1;
      verts[vi + 6] = u1;
      verts[vi + 7] = v2;

      verts[vi + 8] = sx2;
      verts[vi + 9] = sy2;
      verts[vi + 10] = u2;
      verts[vi + 11] = v2;

      verts[vi + 12] = sx3;
      verts[vi + 13] = sy3;
      verts[vi + 14] = u2;
      verts[vi + 15] = v1;

      int ci = quadCount * COLORS_PER_QUAD;
      cols[ci] = argb;
      cols[ci + 1] = argb;
      cols[ci + 2] = argb;
      cols[ci + 3] = argb;
      quadCount++;
   }

   public static void rawScreenQuad(
      float sx0,
      float sy0,
      float sx2,
      float sy2,
      float u1,
      float v1,
      float u2,
      float v2,
      int argb
   ) {
      ensureQuadCapacity(1);
      if (sx0 < minX) minX = sx0;
      if (sx2 < minX) minX = sx2;
      if (sx0 > maxX) maxX = sx0;
      if (sx2 > maxX) maxX = sx2;
      if (sy0 < minY) minY = sy0;
      if (sy2 < minY) minY = sy2;
      if (sy0 > maxY) maxY = sy0;
      if (sy2 > maxY) maxY = sy2;

      int vi = quadCount * FLOATS_PER_QUAD;
      verts[vi] = sx0;
      verts[vi + 1] = sy0;
      verts[vi + 2] = u1;
      verts[vi + 3] = v1;

      verts[vi + 4] = sx0;
      verts[vi + 5] = sy2;
      verts[vi + 6] = u1;
      verts[vi + 7] = v2;

      verts[vi + 8] = sx2;
      verts[vi + 9] = sy2;
      verts[vi + 10] = u2;
      verts[vi + 11] = v2;

      verts[vi + 12] = sx2;
      verts[vi + 13] = sy0;
      verts[vi + 14] = u2;
      verts[vi + 15] = v1;

      int ci = quadCount * COLORS_PER_QUAD;
      cols[ci] = argb;
      cols[ci + 1] = argb;
      cols[ci + 2] = argb;
      cols[ci + 3] = argb;
      quadCount++;
   }

   public static void beginDirect(DrawContext ctx, TextureSetup tex, int reserveQuads) {
      ensureBatch(ctx, tex);
      ensureQuadCapacity(reserveQuads);
   }

   private static void updateBounds4(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3) {
      float lx = Math.min(Math.min(x0, x1), Math.min(x2, x3));
      float rx = Math.max(Math.max(x0, x1), Math.max(x2, x3));
      float ty = Math.min(Math.min(y0, y1), Math.min(y2, y3));
      float by = Math.max(Math.max(y0, y1), Math.max(y2, y3));
      if (lx < minX) minX = lx;
      if (rx > maxX) maxX = rx;
      if (ty < minY) minY = ty;
      if (by > maxY) maxY = by;
   }

   private static final class PooledBatchElement implements SimpleGuiElementRenderState {
      float[] verts;
      int[] cols;
      int quadCount;
      TextureSetup textureSetup;
      ScreenRect scissorArea;
      ScreenRect bounds;

      PooledBatchElement(int floatCap, int colCap) {
         this.verts = new float[floatCap];
         this.cols = new int[colCap];
      }

      void ensureCapacity(int floatLen, int colLen) {
         if (this.verts.length < floatLen) {
            this.verts = new float[Math.max(floatLen, this.verts.length * 2)];
         }
         if (this.cols.length < colLen) {
            this.cols = new int[Math.max(colLen, this.cols.length * 2)];
         }
      }

      @Override
      public void setupVertices(VertexConsumer vertices) {
         float[] v = this.verts;
         int[] c = this.cols;
         int n = this.quadCount;
         for (int q = 0; q < n; q++) {
            int vi = q << 4;
            int ci = q << 2;
            vertices.vertex(v[vi], v[vi + 1], 0.0F).texture(v[vi + 2], v[vi + 3]).color(c[ci]);
            vertices.vertex(v[vi + 4], v[vi + 5], 0.0F).texture(v[vi + 6], v[vi + 7]).color(c[ci + 1]);
            vertices.vertex(v[vi + 8], v[vi + 9], 0.0F).texture(v[vi + 10], v[vi + 11]).color(c[ci + 2]);
            vertices.vertex(v[vi + 12], v[vi + 13], 0.0F).texture(v[vi + 14], v[vi + 15]).color(c[ci + 3]);
         }
      }

      @Override
      public RenderPipeline pipeline() {
         return RenderPipelines.GUI_TEXTURED;
      }

      @Override
      public TextureSetup textureSetup() {
         return this.textureSetup;
      }

      @Override
      public ScreenRect scissorArea() {
         return this.scissorArea;
      }

      @Override
      public ScreenRect bounds() {
         return this.bounds;
      }
   }
}
