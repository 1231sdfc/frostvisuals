package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack.Entry;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class TargetEspOrbitalRenderers {
   private static final int LUT_MAX = 32;
   private static final float[] EASE_SIZE_LUT = new float[LUT_MAX + 1];
   private static final float[] EASE_ALPHA_LUT = new float[LUT_MAX + 1];
   private static final Quaternionf SCRATCH_QUAT = new Quaternionf();
   private static final Vector3f SCRATCH_VEC = new Vector3f();

   static {
      for (int i = 0; i <= LUT_MAX; i++) {
         float f = (float)i / LUT_MAX;
         EASE_SIZE_LUT[i] = 0.2F + 0.8F * (float)Math.pow(f, 0.72);
         EASE_ALPHA_LUT[i] = f * f * (0.24F + 0.48F * f);
      }
   }

   private TargetEspOrbitalRenderers() {
   }

   static float ghostEaseSize(float frac) {
      int idx = Math.max(0, Math.min(LUT_MAX, Math.round(frac * LUT_MAX)));
      return EASE_SIZE_LUT[idx];
   }

   static float ghostEaseAlpha(float frac) {
      int idx = Math.max(0, Math.min(LUT_MAX, Math.round(frac * LUT_MAX)));
      return EASE_ALPHA_LUT[idx];
   }

   /**
    * Signature Ghosts head: soft volumetric outer halo + white-hot wisp core.
    * Shared across every Target ESP mode so all modes share the exact same velvety plasma aesthetic.
    */
   static void emitGhostHead(
      VertexConsumer spriteVc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float x,
      float y,
      float z,
      float headSize,
      float outerHaloScale,
      int color,
      float intensity,
      float pulseFactor
   ) {
      TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, x, y, z, headSize * outerHaloScale, color, Math.min(0.62F, intensity * 0.44F));
      TargetEspAtlas.emitWisp(
         spriteVc,
         entry,
         cam,
         x,
         y,
         z,
         headSize * (1.06F + pulseFactor * 0.24F),
         Render3DUtil.brighten(color, 0.52F),
         Math.min(1.0F, intensity * 0.98F)
      );
   }

   /**
    * Emits a velvety Ghosts-style plasma bead line between two 3D points (camera-relative).
    */
   static void emitGhostSegment(
      VertexConsumer spriteVc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      int samples,
      float orbRadius,
      int colStart,
      int colEnd,
      float alpha
   ) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float dz = z2 - z1;
      float inv = samples > 1 ? 1.0F / (samples - 1) : 0.0F;
      for (int i = 0; i < samples; i++) {
         float frac = i * inv;
         float px = x1 + dx * frac;
         float py = y1 + dy * frac;
         float pz = z1 + dz * frac;
         int col = colStart == colEnd ? colStart : ThemeManager.INSTANCE.lerpColor(colStart, colEnd, frac);
         TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, px, py, pz, orbRadius, col, alpha);
      }
   }

   /**
    * Emits a horizontal ring woven completely out of velvety Ghosts-style glow.png plasma orbs.
    */
   static void emitGhostRing(
      VertexConsumer spriteVc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float cx,
      float cy,
      float cz,
      float radius,
      int samples,
      float rotRad,
      float orbRadius,
      int colA,
      int colB,
      float alpha
   ) {
      float step = (float)(Math.PI * 2.0 / samples);
      for (int i = 0; i < samples; i++) {
         float a = rotRad + i * step;
         float ox = cx + (float)Math.cos(a) * radius;
         float oz = cz + (float)Math.sin(a) * radius;
         float blend = 0.5F + 0.5F * (float)Math.sin(a * 2.0F);
         int col = ThemeManager.INSTANCE.lerpColor(colA, colB, blend);
         TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, ox, cy, oz, orbRadius, col, alpha);
      }
   }

   /**
    * Iconic CIS Ghosts: 3-6 inclined 3D orbital plasma ribbons made of velvety overlapping glow.png orbs
    * with luminous outer halo and white-hot wisp heads.
    */
   static void renderGhosts(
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
      EspStyle style,
      ColorResolver colors
   ) {
      int ghostCount = Math.max(3, Math.min(6, style.density()));
      int trailSamples = style.lowDetail() ? 14 : 24;
      float vol = style.volumeDepth();
      float thick = style.thickness();
      float by = byBase + height * 0.52F;
      float invMax = 1.0F / (trailSamples - 1);

      float headSize = 0.25F * scaleVal * Math.min(1.75F, 0.58F + 0.42F * thick);
      float outerHaloScale = 1.68F * Math.min(1.55F, 0.72F + 0.28F * vol);
      float vertSpan = height * 0.38F;

      for (int g = 0; g < ghostCount; g++) {
         double planeAzimuth = (Math.PI * 2.0) * g / ghostCount;
         double cosAz = Math.cos(planeAzimuth);
         double sinAz = Math.sin(planeAzimuth);
         float colorPhase = (float)g / ghostCount;
         int colHead = colors.resolve(timeSec, colorPhase, pulseFactor);
         int colTail = colors.resolve(timeSec, colorPhase + 0.45F, pulseFactor);
         int dir = (g & 1) == 0 ? 1 : -1;

         float hx = 0.0F;
         float hy = 0.0F;
         float hz = 0.0F;

         for (int s = 0; s < trailSamples; s++) {
            float frac = s * invMax;
            double t = timeSec - (1.0 - frac) * 0.62;
            double ang = dir * t * 3.3 + g * 2.094;
            double rMod = radius * (0.94 + 0.09 * Math.sin(t * 2.1 + g));
            double localX = Math.cos(ang) * rMod;
            double localZ = Math.sin(ang) * rMod;
            double localY = Math.sin(ang + 0.55 * g) * vertSpan;

            float gx = (float)(bx + localX * cosAz - localZ * sinAz);
            float gy = (float)(by + localY);
            float gz = (float)(bz + localX * sinAz + localZ * cosAz);

            int sampleCol = ThemeManager.INSTANCE.lerpColor(colTail, colHead, frac);
            float spriteR = headSize * ghostEaseSize(frac);
            float easeAlpha = ghostEaseAlpha(frac) * intensity;
            TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, gx, gy, gz, spriteR, sampleCol, Math.min(0.86F, easeAlpha));
            if (s == trailSamples - 1) {
               hx = gx;
               hy = gy;
               hz = gz;
            }
         }

         emitGhostHead(spriteVc, entry, cam, hx, hy, hz, headSize, outerHaloScale, colHead, intensity, pulseFactor);
      }
   }

   /**
    * Jello rebuilt on the unified Ghosts plasma renderer:
    * Smooth gliding ring woven from overlapping velvety glow.png orbs,
    * trailing multi-layer vertical ghost veil, and luminous orbiting wisp heads.
    */
   static void renderJello(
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
      EspStyle style,
      ColorResolver colors
   ) {
      double phase = timeSec * 2.45;
      float normY = (float)(0.5 + 0.45 * Math.sin(phase));
      float dy = (float)Math.cos(phase);
      float ringY = byBase + height * normY;
      float vol = style.volumeDepth();
      float thick = style.thickness();
      int c1 = colors.resolve(timeSec, 0.0F, pulseFactor);
      int c2 = colors.resolve(timeSec, 0.5F, pulseFactor);
      float rotY = (float)(timeSec * 1.45);

      float headSize = 0.21F * scaleVal * Math.min(1.7F, 0.58F + 0.42F * thick);
      float outerHaloScale = 1.62F * Math.min(1.55F, 0.72F + 0.28F * vol);
      int ringSamples = style.lowDetail() ? 18 : 28;
      int veilLayers = style.lowDetail() ? 3 : 5;
      float skirtH = -dy * Math.min(0.76F, height * 0.40F) * Math.min(1.55F, 0.72F + 0.28F * vol);

      // Trailing ghost plasma veil behind the gliding ring
      for (int layer = veilLayers; layer >= 1; layer--) {
         float t = (float)layer / veilLayers;
         float invT = 1.0F - t;
         float ly = ringY + skirtH * t;
         float lRadius = radius * (1.0F + 0.035F * t);
         float lOrbR = headSize * (0.52F + 0.46F * invT) * Math.min(1.45F, 0.78F + 0.22F * vol);
         float lAlpha = Math.min(0.68F, intensity * invT * invT * 0.54F);
         int la = ThemeManager.INSTANCE.lerpColor(c2, c1, invT);
         int lb = ThemeManager.INSTANCE.lerpColor(c1, c2, invT);
         emitGhostRing(spriteVc, entry, cam, bx, ly, bz, lRadius, Math.max(12, ringSamples - layer * 2), rotY - t * 0.28F, lOrbR, la, lb, lAlpha);
      }

      // Main luminous plasma ring core
      int bright1 = Render3DUtil.brighten(c1, 0.26F);
      int bright2 = Render3DUtil.brighten(c2, 0.26F);
      emitGhostRing(spriteVc, entry, cam, bx, ringY, bz, radius, ringSamples, rotY, headSize * 0.88F, bright1, bright2, Math.min(0.86F, intensity * 0.72F));

      // Orbiting ghost heads riding the Jello ring
      int motes = Math.max(2, Math.min(8, style.density()));
      for (int i = 0; i < motes; i++) {
         double a = timeSec * 2.65 + (Math.PI * 2.0) * i / motes;
         float mx = bx + (float)(Math.cos(a) * radius);
         float mz = bz + (float)(Math.sin(a) * radius);
         int mc = colors.resolve(timeSec, (float)i / motes, pulseFactor);
         emitGhostHead(spriteVc, entry, cam, mx, ringY, mz, headSize * 0.96F, outerHaloScale, mc, intensity, pulseFactor);
      }
   }

   /**
    * Souls on the unified Ghosts plasma renderer:
    * Spiraling rising luminous plasma wisps with full Ghosts-grade 18-orb velvety tails.
    */
   static void renderSouls(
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
      EspStyle style,
      ColorResolver colors
   ) {
      int soulCount = Math.max(3, Math.min(8, style.density() + 1));
      int tailSamples = style.lowDetail() ? 10 : 18;
      float vol = style.volumeDepth();
      float thick = style.thickness();
      float invMax = 1.0F / (tailSamples - 1);
      float outerHaloScale = 1.65F * Math.min(1.5F, 0.72F + 0.28F * vol);

      for (int i = 0; i < soulCount; i++) {
         double offset = (double)i / soulCount;
         int colHead = colors.resolve(timeSec, (float)i / soulCount, pulseFactor);
         int colTail = colors.resolve(timeSec, (float)i / soulCount + 0.4F, pulseFactor);
         double headProgress = (timeSec / 1.75 + offset) % 1.0;
         if (headProgress < 0.0) {
            headProgress++;
         }
         float alpha = Math.min(1.0F, intensity * (float)Math.sin(headProgress * Math.PI));
         if (alpha <= 0.015F) {
            continue;
         }

         float headSize = (0.21F + 0.035F * (float)Math.sin(timeSec * 5.8 + i)) * scaleVal * Math.min(1.65F, 0.58F + 0.42F * thick);
         float hx = 0.0F;
         float hy = 0.0F;
         float hz = 0.0F;

         for (int s = 0; s < tailSamples; s++) {
            float frac = s * invMax;
            double t = timeSec - (1.0 - frac) * 0.42;
            double progress = (t / 1.75 + offset) % 1.0;
            if (progress < 0.0) {
               progress++;
            }
            double angle = t * 2.45 + i * ((Math.PI * 2.0) / soulCount) + progress * 3.2;
            double r = radius * (0.76 + 0.28 * Math.sin(progress * Math.PI));
            float px = (float)(bx + Math.cos(angle) * r);
            float py = (float)(byBase + 0.08 + progress * (height + 0.36));
            float pz = (float)(bz + Math.sin(angle) * r);

            int sc = ThemeManager.INSTANCE.lerpColor(colTail, colHead, frac);
            float sz = headSize * ghostEaseSize(frac);
            float sa = Math.min(0.84F, alpha * ghostEaseAlpha(frac));
            TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, px, py, pz, sz, sc, sa);
            if (s == tailSamples - 1) {
               hx = px;
               hy = py;
               hz = pz;
            }
         }

         emitGhostHead(spriteVc, entry, cam, hx, hy, hz, headSize, outerHaloScale, colHead, alpha, pulseFactor);
         if (!style.lowDetail()) {
            TargetEspAtlas.emitStarFlare(
               spriteVc, entry, cam, hx, hy, hz, headSize * 0.92F, (float)(timeSec * 2.2 + i), Render3DUtil.brighten(colHead, 0.7F), alpha * 0.56F
            );
         }
      }
   }

   /**
    * Spiral rebuilt on the unified Ghosts plasma renderer:
    * 2-4 luminous DNA helices woven entirely from overlapping glow.png orbs + wisp heads at both ends.
    */
   static void renderSpiral(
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
      EspStyle style,
      ColorResolver colors
   ) {
      int strands = Math.max(2, Math.min(4, (style.density() + 1) / 2));
      int samples = style.lowDetail() ? 16 : 26;
      float vol = style.volumeDepth();
      float thick = style.thickness();
      float invMax = 1.0F / (samples - 1);
      float headSize = 0.23F * scaleVal * Math.min(1.7F, 0.58F + 0.42F * thick);
      float outerHaloScale = 1.65F * Math.min(1.55F, 0.72F + 0.28F * vol);

      for (int s = 0; s < strands; s++) {
         double strandPhase = (Math.PI * 2.0) * s / strands;
         int colBot = colors.resolve(timeSec, (float)s / strands + 0.45F, pulseFactor);
         int colTop = colors.resolve(timeSec, (float)s / strands, pulseFactor);

         float botX = 0.0F, botY = 0.0F, botZ = 0.0F;
         float topX = 0.0F, topY = 0.0F, topZ = 0.0F;

         for (int i = 0; i < samples; i++) {
            float frac = i * invMax;
            double angle = timeSec * 3.05 + strandPhase + frac * Math.PI * 2.0 * 2.35;
            double r = radius * (0.84 + 0.18 * Math.sin(frac * Math.PI));
            float px = (float)(bx + Math.cos(angle) * r);
            float py = (float)(byBase + 0.06 + frac * (height + 0.10));
            float pz = (float)(bz + Math.sin(angle) * r);

            int sampleCol = ThemeManager.INSTANCE.lerpColor(colBot, colTop, frac);
            float envelope = 0.48F + 0.52F * (float)Math.sin(frac * Math.PI);
            float orbR = headSize * (0.44F + 0.56F * envelope) * Math.min(1.4F, 0.78F + 0.22F * vol);
            float orbA = Math.min(0.84F, intensity * (0.36F + 0.44F * envelope));
            TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, px, py, pz, orbR, sampleCol, orbA);

            if (i == 0) {
               botX = px; botY = py; botZ = pz;
            } else if (i == samples - 1) {
               topX = px; topY = py; topZ = pz;
            }
         }

         emitGhostHead(spriteVc, entry, cam, topX, topY, topZ, headSize * 1.05F, outerHaloScale, colTop, intensity, pulseFactor);
         emitGhostHead(spriteVc, entry, cam, botX, botY, botZ, headSize * 0.85F, outerHaloScale * 0.9F, colBot, intensity * 0.86F, pulseFactor);
      }
   }

   /**
    * Vortex rebuilt on the unified Ghosts plasma renderer:
    * 3-8 spiraling tornado arms woven completely out of velvety glow.png orbs expanding upwards with wisp heads.
    */
   static void renderVortex(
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
      EspStyle style,
      ColorResolver colors
   ) {
      int arms = Math.max(3, Math.min(7, style.density() + 1));
      int samples = style.lowDetail() ? 11 : 18;
      float vol = style.volumeDepth();
      float thick = style.thickness();
      float invMax = 1.0F / (samples - 1);
      float headSize = 0.22F * scaleVal * Math.min(1.7F, 0.58F + 0.42F * thick);
      float outerHaloScale = 1.62F * Math.min(1.55F, 0.72F + 0.28F * vol);

      for (int aIdx = 0; aIdx < arms; aIdx++) {
         double baseAngle = (Math.PI * 2.0) * aIdx / arms;
         int colTip = colors.resolve(timeSec, (float)aIdx / arms, pulseFactor);
         int colCore = colors.resolve(timeSec, (float)aIdx / arms + 0.45F, pulseFactor);
         float tx = 0.0F, ty = 0.0F, tz = 0.0F;

         for (int i = 0; i < samples; i++) {
            float frac = i * invMax;
            double angle = timeSec * 3.6 + baseAngle + frac * 3.1;
            double r = radius * (0.44 + frac * 0.96);
            float px = (float)(bx + Math.cos(angle) * r);
            float py = (float)(byBase + 0.06 + frac * (height + 0.14));
            float pz = (float)(bz + Math.sin(angle) * r);

            int sampleCol = ThemeManager.INSTANCE.lerpColor(colCore, colTip, frac);
            float orbR = headSize * ghostEaseSize(frac) * Math.min(1.4F, 0.78F + 0.22F * vol);
            float orbA = Math.min(0.84F, intensity * ghostEaseAlpha(frac));
            TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, px, py, pz, orbR, sampleCol, orbA);
            if (i == samples - 1) {
               tx = px; ty = py; tz = pz;
            }
         }

         emitGhostHead(spriteVc, entry, cam, tx, ty, tz, headSize, outerHaloScale, colTip, intensity * 0.95F, pulseFactor);
      }
   }

   /**
    * Chains rebuilt on the unified Ghosts plasma renderer:
    * 2-5 tilted 3D gyroscopic orbits made of glowing plasma links with comet-tailed ghost heads racing along each orbit.
    */
   static void renderChains(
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
      EspStyle style,
      ColorResolver colors
   ) {
      float cy = byBase + height * 0.52F;
      float r = radius * 1.15F;
      float t = (float)timeSec;
      float vol = style.volumeDepth();
      float thick = style.thickness();
      int ringCount = Math.max(2, Math.min(5, style.density()));
      int linkSamples = style.lowDetail() ? 14 : 22;
      int cometSamples = style.lowDetail() ? 6 : 10;
      float headSize = 0.22F * scaleVal * Math.min(1.7F, 0.58F + 0.42F * thick);
      float outerHaloScale = 1.62F * Math.min(1.55F, 0.72F + 0.28F * vol);
      float linkStep = (float)(Math.PI * 2.0 / linkSamples);

      for (int i = 0; i < ringCount; i++) {
         int colHead = colors.resolve(timeSec, (float)i / ringCount, pulseFactor);
         int colTail = colors.resolve(timeSec, (float)i / ringCount + 0.42F, pulseFactor);
         float tiltX = (float)Math.sin(i * 1.9 + 0.6) * 0.85F + 0.15F * (float)Math.sin(t + i);
         float tiltZ = (float)Math.cos(i * 1.7 + 0.3) * 0.85F + 0.15F * (float)Math.cos(t + i);
         float spin = ((i & 1) == 0 ? 1.0F : -1.0F) * t * (1.35F + i * 0.22F);
         float ri = r * (0.94F + 0.08F * (i % 3));
         SCRATCH_QUAT.identity().rotationXYZ(tiltX, spin, tiltZ);

         // Orbit ring links as velvety glow orbs
         float linkOrbR = headSize * 0.62F * Math.min(1.4F, 0.76F + 0.24F * vol);
         float linkAlpha = Math.min(0.62F, intensity * 0.42F);
         for (int k = 0; k < linkSamples; k++) {
            float a = k * linkStep;
            SCRATCH_VEC.set((float)Math.cos(a) * ri, 0.0F, (float)Math.sin(a) * ri).rotate(SCRATCH_QUAT);
            float blend = 0.5F + 0.5F * (float)Math.sin(a * 2.0F);
            int lc = ThemeManager.INSTANCE.lerpColor(colTail, colHead, blend);
            TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, bx + SCRATCH_VEC.x, cy + SCRATCH_VEC.y, bz + SCRATCH_VEC.z, linkOrbR, lc, linkAlpha);
         }

         // Racing ghost comet riding along the tilted orbit
         float cometHeadA = t * 2.65F + i * 2.1F;
         float invComet = 1.0F / (cometSamples - 1);
         float hx = 0.0F, hy = 0.0F, hz = 0.0F;
         for (int s = 0; s < cometSamples; s++) {
            float frac = s * invComet;
            float a = cometHeadA - (1.0F - frac) * 1.15F;
            SCRATCH_VEC.set((float)Math.cos(a) * ri, 0.0F, (float)Math.sin(a) * ri).rotate(SCRATCH_QUAT);
            float px = bx + SCRATCH_VEC.x;
            float py = cy + SCRATCH_VEC.y;
            float pz = bz + SCRATCH_VEC.z;
            int sc = ThemeManager.INSTANCE.lerpColor(colTail, colHead, frac);
            TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, px, py, pz, headSize * ghostEaseSize(frac), sc, Math.min(0.86F, intensity * ghostEaseAlpha(frac)));
            if (s == cometSamples - 1) {
               hx = px; hy = py; hz = pz;
            }
         }
         emitGhostHead(spriteVc, entry, cam, hx, hy, hz, headSize, outerHaloScale, colHead, intensity, pulseFactor);
      }
   }

   /**
    * Reusable mini-ghost satellite trails orbiting Square / Marker / Quad reticles
    * so even the PNG reticles carry the cohesive Ghosts plasma look.
    */
   static void emitGhostReticleOrbiters(
      VertexConsumer spriteVc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float cx,
      float cy,
      float cz,
      float orbitR,
      float baseAngle,
      int count,
      float scaleVal,
      float intensity,
      double timeSec,
      float pulseFactor,
      EspStyle style,
      ColorResolver colors
   ) {
      if (count <= 0) {
         return;
      }
      int tailSamples = style.lowDetail() ? 5 : 8;
      float invMax = 1.0F / (tailSamples - 1);
      float thick = style.thickness();
      float headSize = 0.145F * scaleVal * Math.min(1.6F, 0.62F + 0.38F * thick);
      float outerHaloScale = 1.5F * Math.min(1.45F, 0.75F + 0.25F * style.volumeDepth());

      for (int i = 0; i < count; i++) {
         float phase = (float)((Math.PI * 2.0) * i / count);
         int colHead = colors.resolve(timeSec, (float)i / count, pulseFactor);
         int colTail = colors.resolve(timeSec, (float)i / count + 0.4F, pulseFactor);
         float hx = 0.0F, hy = 0.0F, hz = 0.0F;

         for (int s = 0; s < tailSamples; s++) {
            float frac = s * invMax;
            float a = baseAngle + phase - (1.0F - frac) * 0.72F;
            float ca = (float)Math.cos(a);
            float sa = (float)Math.sin(a);
            float px = cx + (cam.rx * ca + cam.ux * sa) * orbitR;
            float py = cy + (cam.ry * ca + cam.uy * sa) * orbitR;
            float pz = cz + (cam.rz * ca + cam.uz * sa) * orbitR;
            int sc = ThemeManager.INSTANCE.lerpColor(colTail, colHead, frac);
            TargetEspAtlas.emitGlowOrb(spriteVc, entry, cam, px, py, pz, headSize * ghostEaseSize(frac), sc, Math.min(0.8F, intensity * ghostEaseAlpha(frac)));
            if (s == tailSamples - 1) {
               hx = px; hy = py; hz = pz;
            }
         }

         emitGhostHead(spriteVc, entry, cam, hx, hy, hz, headSize, outerHaloScale, colHead, intensity * 0.9F, pulseFactor);
      }
   }

   @FunctionalInterface
   interface ColorResolver {
      int resolve(double d, float f, float g);
   }

   record EspStyle(float volumeDepth, float thickness, int density, boolean pulseWave, boolean throughWalls, boolean markerOnTop, boolean lowDetail) {
   }
}
