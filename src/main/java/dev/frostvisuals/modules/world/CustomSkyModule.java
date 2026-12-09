package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.render.Render3DUtil;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack.Entry;

public class CustomSkyModule extends Module {
   public final ModeSetting style = this.addSetting(
      new ModeSetting("Sky Style", "Atmospheric sky theme", "Aurora", List.of("Aurora", "Cosmos", "Sunset", "Cyberpunk"))
   );
   public final NumberSetting intensity = this.addSetting(new NumberSetting("Intensity", "Sky glow brightness", 75.0, 20.0, 100.0, 5.0, "%"));
   public final ColorSetting color = this.addSetting(new ColorSetting("Tint", "Primary sky accent color", -9505281, true));
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();

   public CustomSkyModule() {
      super("Custom Sky", "Aurora northern lights, Cosmos nebula, Sunset or Cyberpunk sky", Category.WORLD, false);
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world != null && mc.player != null) {
            Camera camera = mc.gameRenderer.getCamera();
            this.camBasis.update(camera);
            VertexConsumerProvider consumers = ctx.consumers();
            VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
            Render3DUtil.markDrewLightning();
            Entry entry = ctx.matrices().peek();
            double t = System.currentTimeMillis() % 1000000L / 1000.0;
            float alpha = this.intensity.getFloat() / 100.0F;
            int accent = this.color.getEffectiveColor();
            String var11 = this.style.getValue();
            switch (var11) {
               case "Aurora":
                  this.renderAurora(vc, entry, t, alpha, accent);
                  break;
               case "Cosmos":
                  this.renderCosmos(vc, entry, t, alpha, accent);
                  break;
               case "Sunset":
                  int low = this.color.isSyncTheme() ? -37304 : accent;
                  int mid = this.color.isSyncTheme() ? -7717633 : Render3DUtil.shiftHue(accent, 0.14F);
                  this.renderHorizonBand(vc, entry, alpha, low, mid, -14151622);
                  break;
               case "Cyberpunk":
                  this.renderHorizonBand(vc, entry, alpha, -53613, accent, -16119770);
            }
         }
      }
   }

   private void renderAurora(VertexConsumer vc, Entry entry, double t, float alpha, int accent) {
      int colA = accent;
      int colB = -12386380;
      int colC = -6398721;
      float skyY = 58.0F;
      int segs = 28;
      float r = 92.0F;

      for (int ribbon = 0; ribbon < 2; ribbon++) {
         float yOff = skyY + ribbon * 12.0F;
         int baseC = ribbon == 0 ? colB : colC;

         for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2) * i / segs;
            double a1 = (Math.PI * 2) * (i + 1) / segs;
            float w0 = (float)Math.sin(a0 * 3.0 + t * 0.45 + ribbon * 2.0) * 14.0F;
            float w1 = (float)Math.sin(a1 * 3.0 + t * 0.45 + ribbon * 2.0) * 14.0F;
            float x0 = (float)Math.cos(a0) * (r + w0);
            float z0 = (float)Math.sin(a0) * (r + w0);
            float x1 = (float)Math.cos(a1) * (r + w1);
            float z1 = (float)Math.sin(a1) * (r + w1);
            int cBot = Render3DUtil.withAlpha(baseC, alpha * 0.34F);
            int cTop = Render3DUtil.withAlpha(colA, 0.0F);
            emitDoubleQuad(vc, entry, x0, yOff, z0, cBot, x1, yOff, z1, cBot, x1, yOff + 26.0F, z1, cTop, x0, yOff + 26.0F, z0, cTop);
         }
      }
   }

   private void renderCosmos(VertexConsumer vc, Entry entry, double t, float alpha, int accent) {
      int starCount = 48;

      for (int i = 0; i < starCount; i++) {
         double az = i * 2.3999632 + t * 0.015;
         double elev = 0.25 + i * 37 % 100 / 100.0 * 1.15;
         float dist = 85.0F;
         float sx = (float)(Math.cos(az) * Math.cos(elev) * dist);
         float sy = (float)(Math.sin(elev) * dist);
         float sz = (float)(Math.sin(az) * Math.cos(elev) * dist);
         if (!this.camBasis.isBehind(sx, sy, sz, 4.0F)) {
            float twinkle = 0.55F + 0.45F * (float)Math.sin(t * 2.5 + i * 1.7);
            int starCol = i % 4 == 0 ? accent : (i % 5 == 0 ? -3826689 : -1);
            Render3DUtil.emitGlowingOrb(vc, entry, this.camBasis, sx, sy, sz, 1.8F + i % 3 * 0.8F, starCol, alpha * twinkle * 0.85F);
         }
      }

      this.renderHorizonBand(vc, entry, alpha * 0.55F, -12706182, accent, -16120294);
   }

   private void renderHorizonBand(VertexConsumer vc, Entry entry, float alpha, int lowCol, int midCol, int highCol) {
      int segs = 24;
      float r = 98.0F;
      int cLow = Render3DUtil.withAlpha(lowCol, alpha * 0.34F);
      int cMid = Render3DUtil.withAlpha(midCol, alpha * 0.18F);
      int cHigh = Render3DUtil.withAlpha(highCol, 0.0F);
      double step = (Math.PI * 2) / segs;
      float cosS = (float)Math.cos(step);
      float sinS = (float)Math.sin(step);
      float c0 = 1.0F;
      float s0 = 0.0F;

      for (int i = 0; i < segs; i++) {
         float c1 = i + 1 == segs ? 1.0F : c0 * cosS - s0 * sinS;
         float s1 = i + 1 == segs ? 0.0F : s0 * cosS + c0 * sinS;
         float x0 = c0 * r;
         float z0 = s0 * r;
         float x1 = c1 * r;
         float z1 = s1 * r;
         emitDoubleQuad(vc, entry, x0, 2.0F, z0, cLow, x1, 2.0F, z1, cLow, x1, 34.0F, z1, cMid, x0, 34.0F, z0, cMid);
         emitDoubleQuad(vc, entry, x0, 34.0F, z0, cMid, x1, 34.0F, z1, cMid, x1, 78.0F, z1, cHigh, x0, 78.0F, z0, cHigh);
         c0 = c1;
         s0 = s1;
      }
   }

   private static void emitDoubleQuad(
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
      int c4
   ) {
      vc.vertex(entry, x1, y1, z1).color(c1);
      vc.vertex(entry, x2, y2, z2).color(c2);
      vc.vertex(entry, x3, y3, z3).color(c3);
      vc.vertex(entry, x4, y4, z4).color(c4);
      vc.vertex(entry, x4, y4, z4).color(c4);
      vc.vertex(entry, x3, y3, z3).color(c3);
      vc.vertex(entry, x2, y2, z2).color(c2);
      vc.vertex(entry, x1, y1, z1).color(c1);
   }
}
