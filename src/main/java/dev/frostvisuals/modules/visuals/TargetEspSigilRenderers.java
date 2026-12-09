package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack.Entry;

final class TargetEspSigilRenderers {
   private TargetEspSigilRenderers() {
   }

   /**
    * Iconic CIS TargetESP Square rendered directly from the real bundled 512x512 square.png.
    * Uses style.markerOnTop() so the reticle always renders cleanly ON TOP of the target model (never clipped inside it)
    * while still respecting walls when Through Walls is disabled.
    */
   static void renderSquare(
      VertexConsumerProvider consumers,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float bx,
      float byBase,
      float bz,
      float radius,
      float height,
      float scaleVal,
      float intensity,
      double timeSec,
      float pulseFactor,
      float hitSpinRad,
      TargetEspOrbitalRenderers.EspStyle style,
      TargetEspOrbitalRenderers.ColorResolver colors
   ) {
      boolean onTop = style.markerOnTop();
      VertexConsumer squareVc = TargetEspAtlas.getSquareBuffer(consumers, onTop);
      float cx = bx;
      float cy = byBase + height * 0.52F;
      float cz = bz;
      float vol = style.volumeDepth();
      float thick = style.thickness();
      int density = style.density();

      // Smooth iconic CIS rotation (elastic oscillation + continuous drift + hit spin punch)
      float roll = (float)(Math.sin(timeSec * 2.15) * 0.58 + timeSec * 0.72) + hitSpinRad;
      float breathe = 1.0F + 0.055F * (float)Math.sin(timeSec * 3.8) + pulseFactor * 0.22F;
      float halfSize = Math.max(0.56F, radius * 1.18F) * breathe;

      float aMain = Math.min(1.0F, intensity);
      int col0 = colors.resolve(timeSec, 0.0F, pulseFactor);
      int col1 = colors.resolve(timeSec, 0.25F, pulseFactor);
      int col2 = colors.resolve(timeSec, 0.5F, pulseFactor);
      int col3 = colors.resolve(timeSec, 0.75F, pulseFactor);
      int c0 = Render3DUtil.withAlpha(col0, aMain);
      int c1 = Render3DUtil.withAlpha(col1, aMain);
      int c2 = Render3DUtil.withAlpha(col2, aMain);
      int c3 = Render3DUtil.withAlpha(col3, aMain);

      if (squareVc != null) {
         // 3D Volume depth echo layer
         if (vol > 0.65F) {
            float depthOff = 0.16F * (vol - 0.5F);
            float ex = cx + cam.fx * depthOff;
            float ey = cy + cam.fy * depthOff;
            float ez = cz + cam.fz * depthOff;
            float echoA = Math.min(0.42F, intensity * 0.22F * Math.min(1.8F, vol));
            int e0 = Render3DUtil.withAlpha(col2, echoA);
            int e1 = Render3DUtil.withAlpha(col3, echoA);
            int e2 = Render3DUtil.withAlpha(col0, echoA);
            int e3 = Render3DUtil.withAlpha(col1, echoA);
            TargetEspAtlas.emitBillboard(
               squareVc, entry, cam, ex, ey, ez, halfSize * (1.06F + 0.05F * vol), roll - 0.16F,
               e0, e1, e2, e3,
               0.0F, 0.0F, 1.0F, 1.0F
            );
         }

         // Primary crisp 512x512 PNG square
         TargetEspAtlas.emitBillboard(
            squareVc, entry, cam, cx, cy, cz, halfSize, roll,
            c0, c1, c2, c3,
            0.0F, 0.0F, 1.0F, 1.0F
         );

         // Thickness-reactive neon bloom pass
         float glowA = Math.min(0.75F, intensity * (0.22F + 0.14F * thick + pulseFactor * 0.42F));
         int g0 = Render3DUtil.withAlpha(Render3DUtil.brighten(col0, 0.45F), glowA);
         int g1 = Render3DUtil.withAlpha(Render3DUtil.brighten(col1, 0.45F), glowA);
         int g2 = Render3DUtil.withAlpha(Render3DUtil.brighten(col2, 0.45F), glowA);
         int g3 = Render3DUtil.withAlpha(Render3DUtil.brighten(col3, 0.45F), glowA);
         TargetEspAtlas.emitBillboard(
            squareVc, entry, cam, cx, cy, cz, halfSize * (1.015F + 0.038F * thick + pulseFactor * 0.08F), roll,
            g0, g1, g2, g3,
            0.0F, 0.0F, 1.0F, 1.0F
         );
      }

      // Pass 2: Ghosts-style plasma satellites orbiting the Square reticle (when density >= 3)
      VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, onTop);
      if (spriteVc != null) {
         if (squareVc == null) {
            TargetEspAtlas.emitBillboard(
               spriteVc, entry, cam, cx, cy, cz, halfSize, roll,
               c0, c1, c2, c3,
               TargetEspAtlas.SQUARE_U1, TargetEspAtlas.SQUARE_V1, TargetEspAtlas.SQUARE_U2, TargetEspAtlas.SQUARE_V2
            );
         }
         int orbiterCount = Math.max(0, Math.min(4, density - 2));
         if (orbiterCount > 0) {
            TargetEspOrbitalRenderers.emitGhostReticleOrbiters(
               spriteVc, entry, cam, cx, cy, cz, halfSize * (0.88F + 0.04F * vol), -roll * 1.15F, orbiterCount,
               scaleVal, intensity, timeSec, pulseFactor, style, colors
            );
         }
      }
   }

   /**
    * CIS Diamond-Chevron Marker rendered from real bundled 512x512 marker.png ON TOP of the target,
    * enriched with unified Ghosts-style plasma satellites & soft bloom.
    */
   static void renderMarker(
      VertexConsumer spriteVc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float bx,
      float byBase,
      float bz,
      float radius,
      float height,
      float scaleVal,
      float intensity,
      double timeSec,
      float pulseFactor,
      float hitSpinRad,
      TargetEspOrbitalRenderers.EspStyle style,
      TargetEspOrbitalRenderers.ColorResolver colors
   ) {
      float cx = bx;
      float cy = byBase + height * 0.53F;
      float cz = bz;
      float vol = style.volumeDepth();
      float thick = style.thickness();
      int density = style.density();

      float spin = (float)(Math.sin(timeSec * 2.35) * 0.65 + timeSec * 0.95) + hitSpinRad;
      float breathe = 1.0F + 0.06F * (float)Math.sin(timeSec * 4.0) + pulseFactor * 0.22F;
      float halfSize = Math.max(0.56F, radius * 1.18F) * breathe;

      float aMain = Math.min(1.0F, intensity);
      int col0 = colors.resolve(timeSec, 0.0F, pulseFactor);
      int col1 = colors.resolve(timeSec, 0.25F, pulseFactor);
      int col2 = colors.resolve(timeSec, 0.5F, pulseFactor);
      int col3 = colors.resolve(timeSec, 0.75F, pulseFactor);
      int c0 = Render3DUtil.withAlpha(col0, aMain);
      int c1 = Render3DUtil.withAlpha(col1, aMain);
      int c2 = Render3DUtil.withAlpha(col2, aMain);
      int c3 = Render3DUtil.withAlpha(col3, aMain);

      TargetEspAtlas.emitGlowOrb(
         spriteVc, entry, cam, cx, cy, cz,
         halfSize * (0.62F + 0.16F * Math.min(2.0F, vol)),
         colors.resolve(timeSec, 0.2F, pulseFactor),
         Math.min(0.42F, intensity * (0.18F + 0.08F * vol))
      );

      if (vol > 0.65F) {
         float depthOff = 0.16F * (vol - 0.5F);
         float echoA = Math.min(0.45F, intensity * 0.24F * Math.min(1.8F, vol));
         int e0 = Render3DUtil.withAlpha(col2, echoA);
         int e1 = Render3DUtil.withAlpha(col3, echoA);
         TargetEspAtlas.emitBillboard(
            spriteVc, entry, cam,
            cx + cam.fx * depthOff, cy + cam.fy * depthOff, cz + cam.fz * depthOff,
            halfSize * (1.08F + 0.04F * vol), spin - 0.22F,
            e0, e1, e0, e1,
            TargetEspAtlas.NURIK_U1, TargetEspAtlas.NURIK_V1, TargetEspAtlas.NURIK_U2, TargetEspAtlas.NURIK_V2
         );
      }

      TargetEspAtlas.emitBillboard(
         spriteVc, entry, cam, cx, cy, cz, halfSize, spin,
         c0, c1, c2, c3,
         TargetEspAtlas.NURIK_U1, TargetEspAtlas.NURIK_V1, TargetEspAtlas.NURIK_U2, TargetEspAtlas.NURIK_V2
      );

      if (thick > 0.85F) {
         float glowA = Math.min(0.55F, intensity * 0.24F * thick);
         int g0 = Render3DUtil.withAlpha(Render3DUtil.brighten(col0, 0.4F), glowA);
         int g1 = Render3DUtil.withAlpha(Render3DUtil.brighten(col2, 0.4F), glowA);
         TargetEspAtlas.emitBillboard(
            spriteVc, entry, cam, cx, cy, cz, halfSize * (1.02F + 0.032F * thick), spin,
            g0, g1, g0, g1,
            TargetEspAtlas.NURIK_U1, TargetEspAtlas.NURIK_V1, TargetEspAtlas.NURIK_U2, TargetEspAtlas.NURIK_V2
         );
      }

      int orbiterCount = Math.max(0, Math.min(4, density - 2));
      if (orbiterCount > 0) {
         TargetEspOrbitalRenderers.emitGhostReticleOrbiters(
            spriteVc, entry, cam, cx, cy, cz, halfSize * 0.92F, -spin * 1.25F, orbiterCount,
            scaleVal, intensity, timeSec, pulseFactor, style, colors
         );
      }

      if (pulseFactor > 0.04F) {
         TargetEspAtlas.emitStarFlare(
            spriteVc, entry, cam, cx, cy, cz,
            0.28F * scaleVal * Math.min(1.6F, 0.7F + 0.3F * thick) * (0.85F + pulseFactor * 0.65F),
            -spin * 1.5F,
            Render3DUtil.brighten(col0, 0.65F),
            Math.min(1.0F, intensity * (0.45F + pulseFactor * 0.55F))
         );
      }
   }

   /**
    * CIS Quad-Arcs Lock-On Reticle rendered from real bundled quadstapple.png ON TOP of the target,
    * enriched with unified Ghosts-style plasma satellites & luminous center wisp.
    */
   static void renderQuad(
      VertexConsumer spriteVc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float bx,
      float byBase,
      float bz,
      float radius,
      float height,
      float scaleVal,
      float intensity,
      double timeSec,
      float pulseFactor,
      float hitSpinRad,
      TargetEspOrbitalRenderers.EspStyle style,
      TargetEspOrbitalRenderers.ColorResolver colors
   ) {
      float cx = bx;
      float cy = byBase + height * 0.52F;
      float cz = bz;
      float vol = style.volumeDepth();
      float thick = style.thickness();
      int density = style.density();

      float spin = (float)(timeSec * 1.45) + hitSpinRad;
      float contract = 1.0F - pulseFactor * 0.14F + 0.05F * (float)Math.sin(timeSec * 3.6);
      float halfSize = Math.max(0.54F, radius * 1.15F) * contract;

      float aMain = Math.min(1.0F, intensity);
      int col0 = colors.resolve(timeSec, 0.0F, pulseFactor);
      int col1 = colors.resolve(timeSec, 0.25F, pulseFactor);
      int col2 = colors.resolve(timeSec, 0.5F, pulseFactor);
      int col3 = colors.resolve(timeSec, 0.75F, pulseFactor);
      int c0 = Render3DUtil.withAlpha(col0, aMain);
      int c1 = Render3DUtil.withAlpha(col1, aMain);
      int c2 = Render3DUtil.withAlpha(col2, aMain);
      int c3 = Render3DUtil.withAlpha(col3, aMain);

      if (vol > 0.65F) {
         float depthOff = 0.16F * (vol - 0.5F);
         float echoA = Math.min(0.42F, intensity * 0.22F * Math.min(1.8F, vol));
         int e0 = Render3DUtil.withAlpha(col2, echoA);
         int e1 = Render3DUtil.withAlpha(col0, echoA);
         TargetEspAtlas.emitBillboard(
            spriteVc, entry, cam,
            cx + cam.fx * depthOff, cy + cam.fy * depthOff, cz + cam.fz * depthOff,
            halfSize * (1.12F + 0.05F * vol), spin * 0.72F,
            e0, e1, e0, e1,
            TargetEspAtlas.QUAD_U1, TargetEspAtlas.QUAD_V1, TargetEspAtlas.QUAD_U2, TargetEspAtlas.QUAD_V2
         );
      }

      TargetEspAtlas.emitBillboard(
         spriteVc, entry, cam, cx, cy, cz, halfSize, spin,
         c0, c1, c2, c3,
         TargetEspAtlas.QUAD_U1, TargetEspAtlas.QUAD_V1, TargetEspAtlas.QUAD_U2, TargetEspAtlas.QUAD_V2
      );

      if (thick > 0.85F) {
         float gA = Math.min(0.55F, intensity * 0.24F * thick);
         int g0 = Render3DUtil.withAlpha(Render3DUtil.brighten(col0, 0.4F), gA);
         int g1 = Render3DUtil.withAlpha(Render3DUtil.brighten(col2, 0.4F), gA);
         TargetEspAtlas.emitBillboard(
            spriteVc, entry, cam, cx, cy, cz, halfSize * (1.02F + 0.032F * thick), spin,
            g0, g1, g0, g1,
            TargetEspAtlas.QUAD_U1, TargetEspAtlas.QUAD_V1, TargetEspAtlas.QUAD_U2, TargetEspAtlas.QUAD_V2
         );
      }

      int innerRings = density >= 6 ? 2 : 1;
      for (int r = 0; r < innerRings; r++) {
         float frac = r == 0 ? 0.62F : 0.36F;
         float innerA = Math.min(0.88F, intensity * (r == 0 ? 0.76F : 0.56F));
         int ic0 = Render3DUtil.withAlpha(Render3DUtil.brighten(colors.resolve(timeSec, 0.5F + r * 0.25F, pulseFactor), 0.3F), innerA);
         int ic1 = Render3DUtil.withAlpha(Render3DUtil.brighten(colors.resolve(timeSec, r * 0.25F, pulseFactor), 0.3F), innerA);
         TargetEspAtlas.emitBillboard(
            spriteVc, entry, cam, cx, cy, cz, halfSize * frac, ((r & 1) == 0 ? -1.35F : 1.75F) * spin + 0.785F,
            ic0, ic1, ic0, ic1,
            TargetEspAtlas.QUAD_U1, TargetEspAtlas.QUAD_V1, TargetEspAtlas.QUAD_U2, TargetEspAtlas.QUAD_V2
         );
      }

      int orbiterCount = Math.max(0, Math.min(4, density - 3));
      if (orbiterCount > 0) {
         TargetEspOrbitalRenderers.emitGhostReticleOrbiters(
            spriteVc, entry, cam, cx, cy, cz, halfSize * 0.96F, spin * 1.4F, orbiterCount,
            scaleVal, intensity, timeSec, pulseFactor, style, colors
         );
      }

      TargetEspOrbitalRenderers.emitGhostHead(
         spriteVc, entry, cam, cx, cy, cz,
         0.16F * scaleVal * Math.min(1.6F, 0.65F + 0.35F * thick),
         1.55F, col1, intensity * 0.85F, pulseFactor
      );
   }

   /**
    * Box rebuilt completely on the unified Ghosts plasma renderer:
    * All 12 wireframe edges woven from velvety glow.png plasma beads, 8 glowing wisp corners,
    * and gliding plasma scanner frames.
    */
   static void renderBox(
      VertexConsumer spriteVc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float bx,
      float byBase,
      float bz,
      float targetWidth,
      float targetHeight,
      float scaleVal,
      float intensity,
      double timeSec,
      float pulseFactor,
      TargetEspOrbitalRenderers.EspStyle style,
      TargetEspOrbitalRenderers.ColorResolver colors
   ) {
      float vol = style.volumeDepth();
      float thick = style.thickness();
      float hw = targetWidth * 0.56F * scaleVal * (1.0F + pulseFactor * 0.14F);
      float h = targetHeight * 1.03F;
      float breathe = 0.015F * (float)Math.sin(timeSec * 4.0);
      float rx = hw + breathe;
      float y0 = byBase;
      float y1 = byBase + h + breathe;

      int colA = colors.resolve(timeSec, 0.0F, pulseFactor);
      int colB = colors.resolve(timeSec, 0.5F, pulseFactor);

      float edgeOrbR = 0.115F * Math.min(1.65F, 0.62F + 0.38F * thick) * Math.min(1.35F, 0.8F + 0.2F * vol);
      float edgeAlpha = Math.min(0.68F, intensity * 0.46F);
      int horizSamples = style.lowDetail() ? 5 : 8;
      int vertSamples = style.lowDetail() ? 7 : 12;

      float x0 = bx - rx;
      float x1 = bx + rx;
      float z0 = bz - rx;
      float z1 = bz + rx;

      // Top & bottom square frames
      TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x0, y1, z0, x1, y1, z0, horizSamples, edgeOrbR, colA, colB, edgeAlpha);
      TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x1, y1, z0, x1, y1, z1, horizSamples, edgeOrbR, colB, colA, edgeAlpha);
      TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x1, y1, z1, x0, y1, z1, horizSamples, edgeOrbR, colA, colB, edgeAlpha);
      TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x0, y1, z1, x0, y1, z0, horizSamples, edgeOrbR, colB, colA, edgeAlpha);

      TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x0, y0, z0, x1, y0, z0, horizSamples, edgeOrbR, colB, colA, edgeAlpha);
      TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x1, y0, z0, x1, y0, z1, horizSamples, edgeOrbR, colA, colB, edgeAlpha);
      TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x1, y0, z1, x0, y0, z1, horizSamples, edgeOrbR, colB, colA, edgeAlpha);
      TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x0, y0, z1, x0, y0, z0, horizSamples, edgeOrbR, colA, colB, edgeAlpha);

      // 4 vertical pillars + 8 glowing Ghosts-style corner heads
      float headSize = 0.16F * scaleVal * Math.min(1.65F, 0.62F + 0.38F * thick);
      float outerHalo = 1.55F * Math.min(1.45F, 0.75F + 0.25F * vol);
      for (int sx = 0; sx < 2; sx++) {
         float cx = sx == 0 ? x0 : x1;
         for (int sz = 0; sz < 2; sz++) {
            float cz = sz == 0 ? z0 : z1;
            int cTop = ((sx + sz) & 1) == 0 ? colB : colA;
            int cBot = ((sx + sz) & 1) == 0 ? colA : colB;
            TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, cx, y0, cz, cx, y1, cz, vertSamples, edgeOrbR, cBot, cTop, edgeAlpha);
            TargetEspOrbitalRenderers.emitGhostHead(spriteVc, entry, cam, cx, y1, cz, headSize, outerHalo, cTop, intensity * 0.92F, pulseFactor);
            TargetEspOrbitalRenderers.emitGhostHead(spriteVc, entry, cam, cx, y0, cz, headSize * 0.82F, outerHalo * 0.9F, cBot, intensity * 0.76F, pulseFactor);
         }
      }

      // Gliding plasma scan frames inside the box
      int scanRings = Math.max(1, Math.min(2, style.density() / 3));
      int scanSamples = style.lowDetail() ? 5 : 7;
      for (int r = 0; r < scanRings; r++) {
         float scanFrac = (float)(0.5 + 0.45 * Math.sin(timeSec * 2.8 + r * Math.PI));
         float sy = byBase + h * scanFrac;
         int rColA = r == 0 ? Render3DUtil.brighten(colB, 0.32F) : colA;
         int rColB = r == 0 ? Render3DUtil.brighten(colA, 0.32F) : colB;
         float sAlpha = Math.min(0.84F, intensity * (r == 0 ? 0.72F : 0.48F));
         float sOrb = edgeOrbR * 1.18F;
         TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x0, sy, z0, x1, sy, z0, scanSamples, sOrb, rColA, rColB, sAlpha);
         TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x1, sy, z0, x1, sy, z1, scanSamples, sOrb, rColB, rColA, sAlpha);
         TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x1, sy, z1, x0, sy, z1, scanSamples, sOrb, rColA, rColB, sAlpha);
         TargetEspOrbitalRenderers.emitGhostSegment(spriteVc, entry, cam, x0, sy, z1, x0, sy, z0, scanSamples, sOrb, rColB, rColA, sAlpha);
      }
   }
}
