package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack.Entry;

final class TargetEspBloomRenderer {
   private TargetEspBloomRenderer() {
   }

   /**
    * Bloom mode rebuilt completely on the unified Ghosts plasma renderer:
    * Layered volumetric breathing plasma core + 2-4 floating velvety glow-orb rings
    * + ground aura sprite + orbiting luminous wisp heads.
    */
   static void renderBloomMode(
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
      float bloomPower,
      TargetEspOrbitalRenderers.EspStyle style,
      TargetEspOrbitalRenderers.ColorResolver colors
   ) {
      float vol = style.volumeDepth();
      float thick = style.thickness();
      float bMul = 0.35F + 0.9F * Math.max(0.0F, Math.min(1.0F, bloomPower));
      int c1 = colors.resolve(timeSec, 0.0F, pulseFactor);
      int c2 = colors.resolve(timeSec, 0.45F, pulseFactor);
      float breathe = 1.0F + 0.08F * (float)Math.sin(timeSec * 3.0) + pulseFactor * 0.16F;
      float rBase = radius * (1.06F + 0.1F * vol) * breathe;

      // Volumetric dual-layer breathing plasma core
      float outerR = radius * (1.45F + 0.3F * bMul + 0.22F * Math.min(1.5F, vol)) * breathe;
      float innerR = radius * (0.92F + 0.18F * bMul + 0.12F * Math.min(1.5F, vol)) * breathe;
      TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, bx, byBase + height * 0.52F, bz, outerR, c1, Math.min(0.62F, intensity * 0.34F * bMul));
      TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, bx, byBase + height * 0.52F, bz, innerR, Render3DUtil.brighten(c2, 0.28F), Math.min(0.74F, intensity * 0.42F * bMul));

      // Ground neon ring aura sprite
      int sc1 = Render3DUtil.withAlpha(c1, Math.min(0.8F, intensity * 0.52F * bMul));
      int sc2 = Render3DUtil.withAlpha(c2, Math.min(0.8F, intensity * 0.52F * bMul));
      TargetEspAtlas.emitHorizontalSprite(
         spriteVc, entry, bx, byBase + 0.04F, bz, rBase * 1.38F, (float)(timeSec * 0.8),
         sc1, sc2, sc1, sc2,
         TargetEspAtlas.RING_U1, TargetEspAtlas.RING_V1, TargetEspAtlas.RING_U2, TargetEspAtlas.RING_V2
      );

      // 2-4 floating ghost-orb plasma rings + riding wisp heads
      int rings = Math.max(2, Math.min(4, style.density() / 2));
      int ringSamples = style.lowDetail() ? 14 : 22;
      float headSize = 0.19F * scaleVal * Math.min(1.65F, 0.58F + 0.42F * thick);
      float outerHalo = 1.58F * Math.min(1.5F, 0.75F + 0.25F * vol);

      for (int i = 0; i < rings; i++) {
         float frac = rings == 1 ? 0.5F : (float)i / (rings - 1);
         float waveY = byBase + 0.08F + height * (0.12F + 0.72F * frac + 0.12F * (float)Math.sin(timeSec * 2.1 + i * 1.7));
         float ringR = rBase * (0.96F - 0.12F * frac);
         int rcA = colors.resolve(timeSec, frac * 0.5F, pulseFactor);
         int rcB = colors.resolve(timeSec, frac * 0.5F + 0.4F, pulseFactor);
         float rot = (float)(((i & 1) == 0 ? 1 : -1) * timeSec * (0.9 + i * 0.25));
         TargetEspOrbitalRenderers.emitGhostRing(
            spriteVc, entry, cam, bx, waveY, bz, ringR, ringSamples, rot,
            headSize * (0.78F - 0.1F * frac), rcA, rcB, Math.min(0.76F, intensity * (0.58F - 0.08F * frac))
         );
         float headA = rot * 2.2F + i * 2.094F;
         float hx = bx + (float)Math.cos(headA) * ringR;
         float hz = bz + (float)Math.sin(headA) * ringR;
         TargetEspOrbitalRenderers.emitGhostHead(spriteVc, entry, cam, hx, waveY, hz, headSize, outerHalo, rcA, intensity, pulseFactor);
      }

      if (style.pulseWave()) {
         renderPulseWave(spriteVc, entry, cam, bx, byBase, bz, radius, scaleVal, intensity, timeSec, thick, c2, style.lowDetail());
      }
   }

   /**
    * Single-batch overlay Bloom Aura & Ghosts-style Pulse Wave (reuses the already-open sprite buffer!).
    */
   static void renderOverlayBloomAndVolume(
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
      float bloomPower,
      TargetEspOrbitalRenderers.EspStyle style,
      TargetEspOrbitalRenderers.ColorResolver colors
   ) {
      if (spriteVc == null || (bloomPower <= 0.02F && !style.pulseWave())) {
         return;
      }
      float vol = style.volumeDepth();
      int col = colors.resolve(timeSec, 0.2F, pulseFactor);

      if (style.pulseWave()) {
         renderPulseWave(spriteVc, entry, cam, bx, byBase, bz, radius, scaleVal, intensity, timeSec, style.thickness(), col, style.lowDetail());
      }

      if (bloomPower > 0.02F) {
         float bAlpha = Math.min(0.45F, intensity * bloomPower * 0.36F);
         float haloR = radius * (1.3F + 0.24F * bloomPower * Math.min(1.5F, vol)) * (1.0F + pulseFactor * 0.14F);
         TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, bx, byBase + height * 0.5F, bz, haloR, col, bAlpha);
      }
   }

   private static void renderPulseWave(
      VertexConsumer spriteVc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float bx,
      float byBase,
      float bz,
      float radius,
      float scaleVal,
      float intensity,
      double timeSec,
      float thickness,
      int color,
      boolean lowDetail
   ) {
      float prog = (float)(timeSec * 0.72 % 1.0);
      float ease = 1.0F - (1.0F - prog) * (1.0F - prog);
      float waveR = radius * (0.72F + ease * 0.85F);
      float waveAlpha = intensity * (1.0F - prog) * (1.0F - prog) * 0.68F;
      if (waveAlpha > 0.02F) {
         int bright = Render3DUtil.brighten(color, 0.32F);
         int samples = lowDetail ? 14 : 22;
         float orbR = 0.14F * scaleVal * Math.min(1.5F, 0.65F + 0.35F * thickness) * (1.0F - prog * 0.35F);
         TargetEspOrbitalRenderers.emitGhostRing(
            spriteVc, entry, cam, bx, byBase + 0.06F + ease * 0.12F, bz, waveR, samples, (float)(timeSec * 0.6), orbR, color, bright, waveAlpha
         );
      }
   }
}
