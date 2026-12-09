package dev.frostvisuals.gui;

import net.minecraft.client.gui.DrawContext;

final class PreviewTargetEspRenderer {
   private static final float[] SCRATCH_X = new float[12];
   private static final float[] SCRATCH_Y = new float[12];
   private static final float[] CHAIN_TILTS = new float[]{0.48F, -0.52F, 0.15F};

   private PreviewTargetEspRenderer() {
   }

   static void renderLayer(
      DrawContext ctx,
      String mode,
      float cx,
      float cy,
      float feetY,
      float rx,
      float ry,
      int color,
      int color2,
      float animTime,
      float speed,
      float thickness,
      int density,
      float intensity,
      boolean frontPass
   ) {
      float t = animTime * Math.max(0.2F, speed);
      float th = Math.max(0.5F, Math.min(2.5F, thickness));
      int dn = Math.max(2, Math.min(8, density));
      switch (mode) {
         case "Bloom":
            renderBloomEsp(ctx, cx, cy, feetY, rx, ry, color, t, intensity, frontPass);
            break;
         case "Ghosts":
            renderGhostsEsp(ctx, cx, cy, rx, ry, color, t, th, dn, intensity, frontPass);
            break;
         case "Square":
            if (frontPass) {
               renderSquareEsp(ctx, cx, cy, rx * 0.78F, color, color2, t, th, dn, intensity);
            }
            break;
         case "Jello":
            renderJelloEsp(ctx, cx, cy, feetY, rx, ry, color, t, th, dn, intensity, frontPass);
            break;
         case "Souls":
            renderSoulsEsp(ctx, cx, cy, rx, ry, color, t, dn, intensity, frontPass);
            break;
         case "Marker":
            if (frontPass) {
               renderMarkerEsp(ctx, cx, cy, rx * 0.72F, color, color2, t, th, dn, intensity);
            }
            break;
         case "Quad":
            if (frontPass) {
               renderQuadEsp(ctx, cx, cy, rx * 0.78F, color, color2, t, dn, intensity);
            }
            break;
         case "Spiral":
            renderSpiralEsp(ctx, cx, cy, rx, ry, color, t, intensity, frontPass);
            break;
         case "Vortex":
            renderVortexEsp(ctx, cx, cy, rx, ry, color, t, dn, intensity, frontPass);
            break;
         case "Chains":
            renderChainsEsp(ctx, cx, cy, rx, ry, color, t, intensity, frontPass);
            break;
         case "Box":
            renderBoxEsp(ctx, cx, cy, rx, ry, color, t, intensity, frontPass);
            break;
         default:
            renderGhostsEsp(ctx, cx, cy, rx, ry, color, t, th, dn, intensity, frontPass);
      }
   }

   private static void renderBloomEsp(
      DrawContext ctx, float cx, float cy, float feetY, float rx, float ry, int color, float t, float intensity, boolean frontPass
   ) {
      float breathe = 1.0F + 0.08F * (float)Math.sin(t * 2.8F);
      if (!frontPass) {
         int colBot = GuiRenderUtil.withAlpha(color, 0.24F * intensity);
         int colTop = GuiRenderUtil.withAlpha(color, 0.02F * intensity);
         int hw = Math.round(rx * 0.95F * breathe);
         if (SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.fillSolidGradient(ctx, cx - hw, cy - ry * 1.9F, cx + hw, feetY, colTop, colBot, colBot, colTop);
         } else {
            ctx.fillGradient(Math.round(cx) - hw, Math.round(cy - ry * 1.9F), Math.round(cx) + hw, Math.round(feetY), colTop, colBot);
         }
         GuiRenderUtil.drawGlowingOrb(ctx, cx, cy, rx * 0.35F, rx * 1.25F * breathe, color, 0.36F * intensity);
         GuiRenderUtil.drawGlowingEllipseRing(ctx, cx, feetY - 1.0F, rx * 1.05F * breathe, ry * 0.65F, 1.8F, 4.5F, color, 0.78F * intensity);
      } else {
         float waveY = cy + (float)Math.sin(t * 2.2F) * ry * 0.85F;
         GuiRenderUtil.drawGlowingEllipseRing(ctx, cx, waveY, rx * 0.88F * breathe, ry * 0.48F, 1.5F, 4.0F, color, 0.65F * intensity);
      }
   }

   private static void renderGhostsEsp(DrawContext ctx, float cx, float cy, float rx, float ry, int color, float t, float thick, int density, float intensity, boolean frontPass) {
      int ghostCount = Math.max(3, Math.min(6, density));
      float szMul = 0.65F + 0.35F * thick;

      for (int g = 0; g < ghostCount; g++) {
         float headAngle = t * 2.1F + g * ((float) (Math.PI * 2) / ghostCount);

         for (int k = 0; k < 12; k++) {
            float frac = k / 12.0F;
            float a = headAngle - frac * 1.35F;
            float depth = (float)Math.sin(a);
            if (depth >= 0.0F == frontPass) {
               float px = cx + (float)Math.cos(a) * rx * 0.95F;
               float py = cy + (float)Math.sin(a * 2.0F + g) * ry * 0.9F + depth * ry * 0.4F;
               float fade = 1.0F - frac;
               float r = (1.1F + fade * 2.0F) * szMul;
               GuiRenderUtil.drawGlowingOrb(ctx, px, py, r, r * 2.6F, color, fade * (frontPass ? 0.92F : 0.42F) * intensity);
            }
         }
      }
   }

   private static void renderSoulsEsp(DrawContext ctx, float cx, float cy, float rx, float ry, int color, float t, int density, float intensity, boolean frontPass) {
      int soulCount = Math.max(3, Math.min(10, density + 2));

      for (int i = 0; i < soulCount; i++) {
         float phase = (t * 0.55F + (float)i / soulCount) % 1.0F;
         float angle = t * 1.6F + i * 1.35F + phase * 3.0F;
         float depth = (float)Math.sin(angle);
         if (depth >= 0.0F == frontPass) {
            float spread = rx * (0.72F + 0.3F * (float)Math.sin(phase * Math.PI));
            float px = cx + (float)Math.cos(angle) * spread;
            float py = cy + ry * 1.35F - phase * (ry * 2.8F);
            float lifeFade = (float)Math.sin(phase * Math.PI);
            GuiRenderUtil.drawGlowingOrb(ctx, px, py, 1.8F, 5.2F, color, lifeFade * (frontPass ? 0.95F : 0.45F) * intensity);
         }
      }
   }

   private static void renderSquareEsp(DrawContext ctx, float cx, float cy, float r, int color, int col2, float t, float thick, int density, float intensity) {
      float roll = t * 0.72F + (float)Math.sin(t * 2.15F) * 0.58F;
      float rad = r * (1.0F + 0.055F * (float)Math.sin(t * 3.8F));
      GuiRenderUtil.drawGlowingOrb(ctx, cx, cy, rad * 0.12F, rad * 0.85F, color, 0.24F * intensity);

      float cos = (float)Math.cos(roll);
      float sin = (float)Math.sin(roll);
      float arm = rad * 0.48F;
      float off = 0.6F + 0.45F * thick;
      for (int c = 0; c < 4; c++) {
         int cornerColor = (c % 2 == 0) ? color : col2;
         int col = GuiRenderUtil.withAlpha(cornerColor, 0.98F * intensity);
         int glowCol = GuiRenderUtil.withAlpha(cornerColor, 0.48F * intensity);
         float sx = (c == 0 || c == 3) ? -1.0F : 1.0F;
         float sy = (c < 2) ? -1.0F : 1.0F;
         float lx0 = sx * rad;
         float ly0 = sy * rad;
         float lx1 = lx0 - sx * arm;
         float ly1 = ly0;
         float lx2 = lx0;
         float ly2 = ly0 - sy * arm;
         float wx0 = cx + lx0 * cos - ly0 * sin;
         float wy0 = cy + lx0 * sin + ly0 * cos;
         float wx1 = cx + lx1 * cos - ly1 * sin;
         float wy1 = cy + lx1 * sin + ly1 * cos;
         float wx2 = cx + lx2 * cos - ly2 * sin;
         float wy2 = cy + lx2 * sin + ly2 * cos;
         GuiRenderUtil.drawLine(ctx, wx0, wy0, wx1, wy1, col);
         GuiRenderUtil.drawLine(ctx, wx0, wy0, wx2, wy2, col);
         GuiRenderUtil.drawLine(ctx, wx0 + off, wy0 + off, wx1 + off, wy1 + off, glowCol);
         GuiRenderUtil.drawLine(ctx, wx0 + off, wy0 + off, wx2 + off, wy2 + off, glowCol);
         GuiRenderUtil.drawGlowingOrb(ctx, wx0, wy0, 1.3F + 0.35F * thick, 4.0F + thick, cornerColor, 0.9F * intensity);
      }
      int sparks = Math.max(0, density - 2);
      for (int i = 0; i < sparks; i++) {
         float a = -roll * 1.15F + (float)((Math.PI * 2.0) * i / sparks);
         float sx = cx + (float)Math.cos(a) * rad * 1.15F;
         float sy = cy + (float)Math.sin(a) * rad * 1.15F;
         GuiRenderUtil.drawGlowingOrb(ctx, sx, sy, 1.1F, 3.0F, i % 2 == 0 ? color : col2, 0.72F * intensity);
      }
   }

   private static void renderQuadEsp(DrawContext ctx, float cx, float cy, float r, int color, int col2, float t, int density, float intensity) {
      float spin = t * 1.45F;
      float rad = r * (1.0F + 0.05F * (float)Math.sin(t * 3.6F));
      for (int q = 0; q < 4; q++) {
         int c = q % 2 == 0 ? color : col2;
         float base = spin + q * (float)(Math.PI * 0.5);
         for (int s = 0; s < 5; s++) {
            float a0 = base - 0.38F + s * 0.15F;
            float a1 = a0 + 0.15F;
            GuiRenderUtil.drawLine(
               ctx,
               cx + (float)Math.cos(a0) * rad, cy + (float)Math.sin(a0) * rad,
               cx + (float)Math.cos(a1) * rad, cy + (float)Math.sin(a1) * rad,
               GuiRenderUtil.withAlpha(c, 0.95F * intensity)
            );
         }
         float innerBase = -spin * 1.35F + 0.785F + q * (float)(Math.PI * 0.5);
         float rIn = rad * 0.62F;
         for (int s = 0; s < 4; s++) {
            float a0 = innerBase - 0.34F + s * 0.17F;
            float a1 = a0 + 0.17F;
            GuiRenderUtil.drawLine(
               ctx,
               cx + (float)Math.cos(a0) * rIn, cy + (float)Math.sin(a0) * rIn,
               cx + (float)Math.cos(a1) * rIn, cy + (float)Math.sin(a1) * rIn,
               GuiRenderUtil.withAlpha(col2, 0.82F * intensity)
            );
         }
      }
      int sparks = Math.max(0, density - 3);
      for (int i = 0; i < sparks; i++) {
         float a = spin * 1.4F + (float)((Math.PI * 2.0) * i / sparks);
         GuiRenderUtil.drawGlowingOrb(ctx, cx + (float)Math.cos(a) * rad * 1.12F, cy + (float)Math.sin(a) * rad * 1.12F, 1.1F, 3.0F, i % 2 == 0 ? color : col2, 0.75F * intensity);
      }
      GuiRenderUtil.drawGlowingOrb(ctx, cx, cy, 1.6F, 4.8F, color, 0.9F * intensity);
   }

   private static void renderJelloEsp(
      DrawContext ctx, float cx, float cy, float feetY, float rx, float ry, int color, float t, float thick, int density, float intensity, boolean frontPass
   ) {
      float phase = t * 2.4F;
      float norm = (float)(0.5 + 0.45 * Math.sin(phase));
      float dy = (float)Math.cos(phase);
      float topY = cy - ry * 1.7F;
      float ringY = feetY - norm * (feetY - topY);
      float skirtH = dy * 14.0F;
      if (!frontPass) {
         int edgeCol = GuiRenderUtil.withAlpha(color, 0.36F * intensity);
         int fadeCol = GuiRenderUtil.withAlpha(color, 0.02F * intensity);
         float yA = Math.min(ringY, ringY + skirtH);
         float yB = Math.max(ringY, ringY + skirtH);
         int cTop = skirtH < 0.0F ? fadeCol : edgeCol;
         int cBot = skirtH < 0.0F ? edgeCol : fadeCol;
         if (SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.fillSolidGradient(ctx, cx - rx * 0.96F, yA, cx + rx * 0.96F, yB, cTop, cBot, cBot, cTop);
         }
         GuiRenderUtil.drawGlowingEllipseRing(ctx, cx, ringY, rx * 1.02F, ry * 0.56F, 1.6F * thick, 5.2F, color, 0.72F * intensity);
      } else {
         GuiRenderUtil.drawGlowingEllipseRing(ctx, cx, ringY, rx * 1.02F, ry * 0.56F, 1.8F * thick, 4.6F, color, 0.95F * intensity);
         int motes = Math.max(2, Math.min(8, density));
         for (int i = 0; i < motes; i++) {
            float a = t * 2.5F + i * (float)(Math.PI * 2.0 / motes);
            if (Math.sin(a) >= 0.0F) {
               float mx = cx + (float)Math.cos(a) * rx * 1.02F;
               float my = ringY + (float)Math.sin(a) * ry * 0.56F;
               GuiRenderUtil.drawGlowingOrb(ctx, mx, my, 1.5F + 0.3F * thick, 4.4F, color, 0.92F * intensity);
            }
         }
      }
   }

   private static void renderMarkerEsp(DrawContext ctx, float cx, float cy, float r, int color, int col2, float t, float thick, int density, float intensity) {
      float spin = t * 1.35F;
      float rad = r * (1.0F + 0.08F * (float)Math.sin(t * 4.2F));
      int lineCol = GuiRenderUtil.withAlpha(color, 0.92F * intensity);
      float[] px = SCRATCH_X;
      float[] py = SCRATCH_Y;

      for (int i = 0; i < 4; i++) {
         float a = spin + i * (float) (Math.PI / 2);
         px[i] = cx + (float)Math.cos(a) * rad;
         py[i] = cy + (float)Math.sin(a) * rad;
      }

      for (int i = 0; i < 4; i++) {
         int j = (i + 1) % 4;
         GuiRenderUtil.drawLine(ctx, px[i], py[i], px[j], py[j], lineCol);
         GuiRenderUtil.drawGlowingOrb(ctx, px[i], py[i], 1.3F + 0.3F * thick, 3.8F, i % 2 == 0 ? color : col2, 0.9F * intensity);
      }

      int sparks = Math.max(0, density - 2);
      for (int i = 0; i < sparks; i++) {
         float a = -spin * 1.25F + (float)((Math.PI * 2.0) * i / sparks);
         GuiRenderUtil.drawGlowingOrb(ctx, cx + (float)Math.cos(a) * rad * 1.15F, cy + (float)Math.sin(a) * rad * 1.15F, 1.1F, 3.0F, i % 2 == 0 ? color : col2, 0.72F * intensity);
      }

      GuiRenderUtil.drawGlowingOrb(ctx, cx, cy, 2.0F, 5.2F, color, intensity);
   }

   private static void renderSpiralEsp(DrawContext ctx, float cx, float cy, float rx, float ry, int color, float t, float intensity, boolean frontPass) {
      int samples = 36;

      for (int s = 0; s < 2; s++) {
         float offset = s * (float) Math.PI;
         float prevX = 0.0F;
         float prevY = 0.0F;
         boolean hasPrev = false;

         for (int i = 0; i < samples; i++) {
            float frac = (float)i / (samples - 1);
            float angle = t * 2.8F + offset + frac * (float) Math.PI * 4.2F;
            float depth = (float)Math.sin(angle);
            boolean isFront = depth >= 0.0F;
            float px = cx + (float)Math.cos(angle) * rx * 0.92F;
            float py = cy + ry * 1.45F - frac * (ry * 2.95F) + depth * ry * 0.25F;
            if (isFront == frontPass && hasPrev) {
               GuiRenderUtil.drawLine(ctx, prevX, prevY, px, py, GuiRenderUtil.withAlpha(color, (frontPass ? 0.88F : 0.36F) * intensity));
            }

            if (isFront == frontPass && i == samples - 1) {
               GuiRenderUtil.drawGlowingOrb(ctx, px, py, 2.0F, 5.2F, color, (frontPass ? 0.95F : 0.45F) * intensity);
            }

            prevX = px;
            prevY = py;
            hasPrev = isFront == frontPass;
         }
      }
   }

   private static void renderVortexEsp(DrawContext ctx, float cx, float cy, float rx, float ry, int color, float t, int density, float intensity, boolean frontPass) {
      int arms = Math.max(3, Math.min(9, density + 1));
      int samples = 14;

      for (int a = 0; a < arms; a++) {
         float baseA = a * ((float) (Math.PI * 2) / arms);
         float prevX = 0.0F;
         float prevY = 0.0F;
         boolean hasPrev = false;

         for (int i = 0; i < samples; i++) {
            float frac = (float)i / (samples - 1);
            float angle = t * 3.4F + baseA + frac * 2.8F;
            float depth = (float)Math.sin(angle);
            boolean isFront = depth >= 0.0F;
            float r = rx * (0.45F + frac * 0.85F);
            float px = cx + (float)Math.cos(angle) * r;
            float py = cy + ry * 1.35F - frac * (ry * 2.6F) + depth * ry * 0.25F;
            if (isFront == frontPass && hasPrev) {
               GuiRenderUtil.drawLine(ctx, prevX, prevY, px, py, GuiRenderUtil.withAlpha(color, (frontPass ? 0.82F : 0.34F) * frac * intensity));
            }

            if (isFront == frontPass && i == samples - 1) {
               GuiRenderUtil.drawGlowingOrb(ctx, px, py, 1.8F, 4.6F, color, (frontPass ? 0.9F : 0.4F) * intensity);
            }

            prevX = px;
            prevY = py;
            hasPrev = isFront == frontPass;
         }
      }
   }

   private static void renderChainsEsp(DrawContext ctx, float cx, float cy, float rx, float ry, int color, float t, float intensity, boolean frontPass) {
      float[] tilts = CHAIN_TILTS;

      for (int ring = 0; ring < 3; ring++) {
         float tilt = tilts[ring];
         int samples = 28;
         float prevX = 0.0F;
         float prevY = 0.0F;
         boolean hasPrev = false;

         for (int i = 0; i <= samples; i++) {
            float a = (float)((Math.PI * 2) * i / samples) + t * (ring % 2 == 0 ? 1.5F : -1.8F);
            float depth = (float)Math.sin(a);
            boolean isFront = depth >= 0.0F;
            float px = cx + (float)Math.cos(a) * rx * 1.05F;
            float py = cy + depth * ry * 0.65F + (float)Math.cos(a) * rx * tilt;
            if (isFront == frontPass && hasPrev) {
               GuiRenderUtil.drawLine(ctx, prevX, prevY, px, py, GuiRenderUtil.withAlpha(color, (frontPass ? 0.84F : 0.35F) * intensity));
            }

            prevX = px;
            prevY = py;
            hasPrev = isFront == frontPass;
         }

         float nodeA = t * 2.4F + ring * 2.1F;
         if (Math.sin(nodeA) >= 0.0 == frontPass) {
            float nx = cx + (float)Math.cos(nodeA) * rx * 1.05F;
            float ny = cy + (float)Math.sin(nodeA) * ry * 0.65F + (float)Math.cos(nodeA) * rx * tilt;
            GuiRenderUtil.drawGlowingOrb(ctx, nx, ny, 2.0F, 5.0F, color, (frontPass ? 0.95F : 0.45F) * intensity);
         }
      }
   }

   private static void renderBoxEsp(DrawContext ctx, float cx, float cy, float rx, float ry, int color, float t, float intensity, boolean frontPass) {
      if (frontPass) {
         int x1 = Math.round(cx - rx * 0.72F);
         int y1 = Math.round(cy - ry * 1.65F);
         int w = Math.max(10, Math.round(rx * 1.44F));
         int h = Math.max(16, Math.round(ry * 3.1F));
         GuiRenderUtil.fillRoundedRect(ctx, x1, y1, w, h, 3, GuiRenderUtil.withAlpha(color, 0.14F * intensity));
         GuiRenderUtil.drawRoundedBorder(ctx, x1, y1, w, h, 3, GuiRenderUtil.withAlpha(color, 0.88F * intensity));
         float scanY = y1 + h * (0.5F + 0.44F * (float)Math.sin(t * 2.8F));
         GuiRenderUtil.drawLine(ctx, x1 + 2, scanY, x1 + w - 2, scanY, GuiRenderUtil.withAlpha(-1, 0.85F * intensity));
      }
   }
}
