package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.SynthSoundUtil;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DShapes;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

public class KillEffectsModule extends Module {
   public final ModeSetting style = this.addSetting(
      new ModeSetting("Style", "3D effect played when an enemy dies", "Lightning", List.of("Lightning", "Ice Burst", "Soul Spiral", "Shockwave", "Sakura"))
   );
   public final BooleanSetting playersOnly = this.addSetting(new BooleanSetting("Players Only", "Only trigger kill effects on players", true));
   public final BooleanSetting playSound = this.addSetting(new BooleanSetting("Kill Sound", "Plays a crisp OpenAL chime on kill", true));
   public final NumberSetting duration = this.addSetting(new NumberSetting("Duration", "Effect lifetime in seconds", 1.5, 0.6, 3.0, 0.1, "s"));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Effect color (syncs with theme)", -9505281, true));
   private final Int2BooleanOpenHashMap seenAlive = new Int2BooleanOpenHashMap();
   private final List<KillEffectsModule.KillBurst> bursts = new ArrayList<>();
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();

   public KillEffectsModule() {
      super("Kill Effects", "3D Lightning, Ice Burst, Soul Spiral, Shockwave or Sakura on enemy kill", Category.VISUALS, false);
   }

   @Override
   public void onTick(MinecraftClient client) {
      if (this.isEnabled() && client.world != null && client.player != null) {
         for (Entity e : this.playersOnly.isEnabled() ? client.world.getPlayers() : client.world.getEntities()) {
            if (e instanceof LivingEntity living && e != client.player && !(e.squaredDistanceTo(client.player) > 2304.0)) {
               int id = e.getId();
               boolean aliveNow = living.isAlive() && living.getHealth() > 0.0F;
               boolean hadPrev = this.seenAlive.containsKey(id);
               boolean wasAlive = hadPrev && this.seenAlive.get(id);
               this.seenAlive.put(id, aliveNow);
               if (wasAlive && !aliveNow) {
                  this.spawnBurst(e.getX(), e.getY(), e.getZ());
               }
            }
         }

         LivingEntity lastTarget = TargetTracker.INSTANCE.getCurrentTarget(20.0);
         if (lastTarget != null && (!lastTarget.isAlive() || lastTarget.getHealth() <= 0.0F)) {
            int id = lastTarget.getId();
            if (this.seenAlive.get(id)) {
               this.seenAlive.put(id, false);
               this.spawnBurst(lastTarget.getX(), lastTarget.getY(), lastTarget.getZ());
            }
         }

         if (this.seenAlive.size() > 160) {
            this.seenAlive.clear();
         }
      }
   }

   private void spawnBurst(double x, double y, double z) {
      this.bursts.add(new KillEffectsModule.KillBurst(x, y, z, this.duration.getFloat(), this.style.getValue()));
      if (this.bursts.size() > 8) {
         this.bursts.remove(0);
      }

      if (this.playSound.isEnabled()) {
         SynthSoundUtil.playPreset("Kill", 0.75F, 1.0F);
      }
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled() || this.bursts.isEmpty()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null) {
         return;
      }
      long now = System.currentTimeMillis();
      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      Camera camera = mc.gameRenderer.getCamera();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      this.camBasis.update(camera);
      Entry entry = matrices.peek();
      int baseCol = this.color.getEffectiveColor();
      int secCol = this.color.isSyncTheme() ? ThemeManager.INSTANCE.getSecondaryAccentColor() : Render3DUtil.shiftHue(baseCol, 0.14F);

      Iterator<KillEffectsModule.KillBurst> it = this.bursts.iterator();
      while (it.hasNext()) {
         KillBurst b = it.next();
         if ((float)(now - b.startMs) / b.durationMs >= 1.0F) {
            it.remove();
         }
      }
      if (this.bursts.isEmpty()) {
         return;
      }

      // Pass 1: Lightning geometry (bolts, shockwave rings, spiral ribbons)
      VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
      Render3DUtil.markDrewLightning();
      for (KillBurst b : this.bursts) {
         float prog = (float)(now - b.startMs) / b.durationMs;
         float fade = 1.0F - prog;
         float ease = 1.0F - fade * fade;
         float bx = (float)(b.x - camPos.x);
         float by = (float)(b.y - camPos.y);
         float bz = (float)(b.z - camPos.z);

         switch (b.style) {
            case "Lightning" -> this.renderLightningPass1(matrices, consumers, vc, entry, camPos, bx, by, bz, b, prog, ease, fade, baseCol, secCol);
            case "Shockwave" -> this.renderShockwavePass1(matrices, consumers, camPos, b, ease, fade, baseCol, secCol);
            case "Ice Burst" -> Render3DUtil.drawGradientPolygonRing(
               matrices, consumers, camPos, b.x, b.y + 0.08, b.z, 0.35F + ease * 2.8F, 0.09F * fade, 28, prog * 2.4F,
               this.color.isSyncTheme() ? 0xFF8EF0FF : baseCol, this.color.isSyncTheme() ? 0xFFFFFFFF : Render3DUtil.brighten(baseCol, 0.5F), fade * 0.85F
            );
            case "Sakura" -> Render3DUtil.drawGradientPolygonRing(
               matrices, consumers, camPos, b.x, b.y + 0.08, b.z, 0.35F + ease * 2.6F, 0.08F * fade, 28, -prog * 1.8F,
               this.color.isSyncTheme() ? 0xFFFF9AD2 : baseCol, this.color.isSyncTheme() ? 0xFFFFD8EC : Render3DUtil.brighten(secCol, 0.4F), fade * 0.8F
            );
            case "Soul Spiral" -> Render3DUtil.drawGradientPolygonRing(
               matrices, consumers, camPos, b.x, b.y + 0.08, b.z, 0.45F + ease * 1.5F, 0.075F * fade, 28, prog * 3.5F, baseCol, secCol, fade * 0.88F
            );
         }
      }

      // Pass 2: Textured additive HD sprites (snowflakes, stars, velvety glow orbs)
      VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, false);
      if (spriteVc != null) {
         for (KillBurst b : this.bursts) {
            float prog = (float)(now - b.startMs) / b.durationMs;
            float fade = 1.0F - prog;
            float ease = 1.0F - fade * fade;
            float bx = (float)(b.x - camPos.x);
            float by = (float)(b.y - camPos.y);
            float bz = (float)(b.z - camPos.z);

            switch (b.style) {
               case "Lightning" -> this.renderLightningSprites(spriteVc, entry, bx, by, bz, b.seed, prog, fade, baseCol);
               case "Ice Burst" -> this.renderIceBurstSprites(spriteVc, entry, bx, by + 0.85F, bz, b.seed, prog, ease, fade);
               case "Soul Spiral" -> this.renderSoulSpiralSprites(spriteVc, entry, bx, by, bz, prog, fade, baseCol, secCol);
               case "Shockwave" -> this.renderShockwaveSprites(spriteVc, entry, bx, by + 0.8F, bz, ease, fade, baseCol, secCol);
               case "Sakura" -> this.renderSakuraSprites(spriteVc, entry, bx, by + 1.0F, bz, b.seed, prog, ease, fade);
            }
         }
      }
   }

   private void renderLightningPass1(
      MatrixStack matrices, VertexConsumerProvider consumers, VertexConsumer vc, Entry entry, Vec3d camPos,
      float bx, float by, float bz, KillBurst b, float prog, float ease, float fade, int col, int col2
   ) {
      int boltCol = Render3DUtil.brighten(col, 0.65F);
      float px = bx;
      float py = by + 15.0F;
      float pz = bz;
      int segs = 12;

      for (int i = 1; i <= segs; i++) {
         float f = (float)i / segs;
         float jitter = i == segs ? 0.0F : (1.0F - f * 0.35F) * 0.68F;
         float nx = bx + (float)Math.sin(b.seed * 0.001 + i * 2.7) * jitter;
         float ny = by + 15.0F * (1.0F - f);
         float nz = bz + (float)Math.cos(b.seed * 0.001 + i * 3.1) * jitter;
         // Outer electric halo + bright white core bolt
         Render3DShapes.emitGlowBeam(vc, entry, px, py, pz, nx, ny, nz, 0.14F * fade, col, fade * 0.45F);
         Render3DShapes.emitGlowBeam(vc, entry, px, py, pz, nx, ny, nz, 0.055F * fade, boltCol, fade);
         // Forked sub-branches mid-bolt
         if (i == 4 || i == 7) {
            float fx = nx + (float)Math.cos(b.seed + i * 5.0) * 1.4F;
            float fy = ny - 2.2F;
            float fz = nz + (float)Math.sin(b.seed + i * 5.0) * 1.4F;
            Render3DShapes.emitGlowBeam(vc, entry, nx, ny, nz, fx, fy, fz, 0.035F * fade, col2, fade * 0.72F);
         }
         px = nx;
         py = ny;
         pz = nz;
      }

      Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, b.x, b.y + 0.08, b.z, 0.45F + ease * 3.4F, 0.11F * fade, 32, prog * 2.4F, col, col2, fade * 0.92F);
      Render3DUtil.drawPolygonRing(matrices, consumers, camPos, b.x, b.y + 0.12, b.z, 0.25F + ease * 2.0F, 0.06F * fade, 24, -prog * 3.0F, boltCol, fade * 0.75F, true);
   }

   private void renderLightningSprites(VertexConsumer vc, Entry entry, float bx, float by, float bz, long seed, float prog, float fade, int col) {
      int bright = Render3DUtil.brighten(col, 0.65F);
      TargetEspAtlas.emitGlowOrb(vc, entry, this.camBasis, bx, by + 0.55F, bz, 1.85F * fade, col, fade * 0.72F);
      TargetEspAtlas.emitStarFlare(vc, entry, this.camBasis, bx, by + 0.55F, bz, 1.25F * fade, prog * 3.2F, bright, fade * 0.95F);
      for (int i = 0; i < 12; i++) {
         double ang = (Math.PI * 2) * i / 12.0 + (seed & 63L) * 0.1;
         float dist = 0.4F + prog * 2.8F * (0.6F + (i % 4) * 0.14F);
         float sy = by + 0.25F + prog * 1.5F - prog * prog * 1.3F;
         TargetEspAtlas.emitWisp(vc, entry, this.camBasis, bx + (float)Math.cos(ang) * dist, sy, bz + (float)Math.sin(ang) * dist, 0.24F * fade, bright, fade * 0.9F);
      }
   }

   private void renderIceBurstSprites(VertexConsumer vc, Entry entry, float bx, float by, float bz, long seed, float prog, float ease, float fade) {
      TargetEspAtlas.emitGlowOrb(vc, entry, this.camBasis, bx, by, bz, 1.6F * fade, 0xFF7CE8FF, fade * 0.52F);
      for (int i = 0; i < 24; i++) {
         double ang = (Math.PI * 2) * i / 24.0 + (seed & 255L) * 0.02;
         double pitch = ((i * 73 % 100) - 42) * 0.014;
         float dist = 2.8F * ease * (0.58F + 0.42F * (i * 19 % 10) / 10.0F);
         float ox = bx + (float)(Math.cos(ang) * Math.cos(pitch) * dist);
         float oy = by + (float)(Math.sin(pitch) * dist + prog * 0.5F - prog * prog * 0.85F);
         float oz = bz + (float)(Math.sin(ang) * Math.cos(pitch) * dist);
         int c = (i % 2 == 0) ? 0xFF9DF2FF : 0xFFE6FAFF;
         if (i % 3 == 0) {
            TargetEspAtlas.emitSnowflake(vc, entry, this.camBasis, ox, oy, oz, 0.28F * fade, prog * 4.0F + i, c, fade * 0.95F);
         } else {
            TargetEspAtlas.emitWisp(vc, entry, this.camBasis, ox, oy, oz, 0.24F * fade, c, fade * 0.88F);
         }
      }
   }

   private void renderSoulSpiralSprites(VertexConsumer vc, Entry entry, float bx, float by, float bz, float prog, float fade, int col1, int col2) {
      for (int i = 0; i < 6; i++) {
         int c = (i % 2 == 0) ? col1 : col2;
         for (int t = 0; t < 6; t++) {
            float lag = t * 0.045F;
            float p = Math.max(0.0F, prog - lag);
            float tf = 1.0F - t / 6.0F;
            double ang = p * 9.5 + (Math.PI * 2) * i / 6.0;
            float r = 0.32F + p * 1.05F;
            float oy = by + 0.18F + p * 3.8F + (i % 2) * 0.22F;
            float ox = bx + (float)Math.cos(ang) * r;
            float oz = bz + (float)Math.sin(ang) * r;
            if (t == 0) {
               TargetEspAtlas.emitWisp(vc, entry, this.camBasis, ox, oy, oz, 0.34F * fade, Render3DUtil.brighten(c, 0.45F), fade);
            } else {
               TargetEspAtlas.emitGlowOrb(vc, entry, this.camBasis, ox, oy, oz, 0.28F * fade * tf, c, fade * tf * 0.62F);
            }
         }
      }
   }

   private void renderShockwavePass1(
      MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, KillBurst b, float ease, float fade, int col1, int col2
   ) {
      Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, b.x, b.y + 0.1, b.z, 0.35F + ease * 4.2F, 0.14F * fade, 36, ease * 2.5F, col1, col2, fade);
      Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, b.x, b.y + 0.45 + ease * 1.25, b.z, 0.25F + ease * 2.8F, 0.085F * fade, 28, -ease * 3.0F, col2, Render3DUtil.brighten(col1, 0.4F), fade * 0.82F);
      Render3DUtil.drawPolygonRing(matrices, consumers, camPos, b.x, b.y + 0.85 + ease * 2.0, b.z, 0.18F + ease * 1.6F, 0.055F * fade, 24, ease * 4.0F, Render3DUtil.brighten(col2, 0.5F), fade * 0.65F, true);
   }

   private void renderShockwaveSprites(VertexConsumer vc, Entry entry, float bx, float by, float bz, float ease, float fade, int col1, int col2) {
      TargetEspAtlas.emitGlowOrb(vc, entry, this.camBasis, bx, by, bz, (1.4F + ease * 1.6F) * fade, col1, fade * 0.58F);
      TargetEspAtlas.emitStarFlare(vc, entry, this.camBasis, bx, by, bz, (0.9F + ease * 0.8F) * fade, ease * 2.2F, Render3DUtil.brighten(col2, 0.55F), fade * 0.9F);
   }

   private void renderSakuraSprites(VertexConsumer vc, Entry entry, float bx, float by, float bz, long seed, float prog, float ease, float fade) {
      TargetEspAtlas.emitGlowOrb(vc, entry, this.camBasis, bx, by, bz, 1.5F * fade, 0xFFFF8EC6, fade * 0.45F);
      for (int i = 0; i < 26; i++) {
         double ang = (Math.PI * 2) * i / 26.0 + (seed & 255L) * 0.03 + prog * 1.6;
         double pitch = ((i * 61 % 100) - 35) * 0.015;
         float dist = 2.7F * ease * (0.55F + 0.45F * (i * 17 % 10) / 10.0F);
         float ox = bx + (float)(Math.cos(ang) * Math.cos(pitch) * dist);
         float oy = by + (float)(Math.sin(pitch) * dist + prog * 0.65F - prog * prog * 0.55F);
         float oz = bz + (float)(Math.sin(ang) * Math.cos(pitch) * dist);
         int c = (i % 2 == 0) ? 0xFFFF9BD2 : 0xFFFFE2F2;
         if (i % 3 == 0) {
            TargetEspAtlas.emitStarFlare(vc, entry, this.camBasis, ox, oy, oz, 0.26F * fade, prog * 3.5F + i, c, fade * 0.92F);
         } else {
            TargetEspAtlas.emitWisp(vc, entry, this.camBasis, ox, oy, oz, 0.22F * fade, c, fade * 0.86F);
         }
      }
   }

   private static final class KillBurst {
      final double x;
      final double y;
      final double z;
      final long startMs;
      final float durationMs;
      final String style;
      final long seed;

      KillBurst(double x, double y, double z, float durationSec, String style) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.startMs = System.currentTimeMillis();
         this.durationMs = durationSec * 1000.0F;
         this.style = style;
         this.seed = Double.doubleToLongBits(x * 31.0 + z * 17.0) ^ this.startMs;
      }
   }
}
