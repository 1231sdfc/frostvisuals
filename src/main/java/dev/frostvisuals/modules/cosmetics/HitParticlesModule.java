package dev.frostvisuals.modules.cosmetics;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DShapes;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;

public class HitParticlesModule extends Module {
   public final ModeSetting style = this.addSetting(
      new ModeSetting("Style", "HD additive particle visual style", "Stars", List.of("Stars", "Orbs", "Snowflakes", "Sparks"))
   );
   public final NumberSetting count = this.addSetting(new NumberSetting("Count", "Particles spawned per hit", 16.0, 6.0, 32.0, 2.0));
   public final NumberSetting lifetime = this.addSetting(new NumberSetting("Lifetime", "Particle lifespan", 0.9, 0.3, 2.0, 0.1, "s"));
   public final NumberSetting scale = this.addSetting(new NumberSetting("Scale", "Particle size multiplier", 1.0, 0.4, 2.0, 0.1));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Particle color (syncs with theme accent)", -9505281, true));
   private static final int MAX_PARTICLES = 128;
   private final List<HitParticlesModule.Particle> particles = new ArrayList<>(MAX_PARTICLES);
   private int overwriteCursor = 0;
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();
   private final Mutable mutablePos = new Mutable();
   private long lastFrameNs = System.nanoTime();

   public HitParticlesModule() {
      super("Hit Particles", "Emits HD glowing physics particles (Stars, Orbs, Snowflakes, Sparks) on hit", Category.COSMETICS, true);
      TargetTracker.INSTANCE.addHitListener(this::onHit);
   }

   @Override
   public void onDisable() {
      synchronized (this.particles) {
         this.particles.clear();
         this.overwriteCursor = 0;
      }
   }

   private void onHit(LivingEntity target, boolean crit) {
      if (this.isEnabled() && target != null) {
         int amount = this.count.getInt() + (crit ? 6 : 0);
         long now = System.currentTimeMillis();
         long baseTtl = Math.round(this.lifetime.getValue() * 1000.0);
         float szMul = this.scale.getFloat();
         double cx = target.getX();
         double cy = target.getY() + target.getHeight() * 0.55;
         double cz = target.getZ();
         ThreadLocalRandom rng = ThreadLocalRandom.current();
         synchronized (this.particles) {
            for (int i = 0; i < amount; i++) {
               Particle p;
               if (this.particles.size() >= MAX_PARTICLES) {
                  int slot = this.overwriteCursor % this.particles.size();
                  this.overwriteCursor = (slot + 1) % MAX_PARTICLES;
                  p = this.particles.get(slot);
               } else {
                  p = new Particle();
                  this.particles.add(p);
               }

               double theta = rng.nextDouble(0.0, Math.PI * 2);
               double speedH = 1.6 + rng.nextDouble() * 3.0;
               p.x = cx + (rng.nextDouble() - 0.5) * 0.25;
               p.y = cy + (rng.nextDouble() - 0.5) * 0.35;
               p.z = cz + (rng.nextDouble() - 0.5) * 0.25;
               p.vx = Math.cos(theta) * speedH;
               p.vy = 1.3 + rng.nextDouble() * 2.7;
               p.vz = Math.sin(theta) * speedH;
               p.size = (0.13F + rng.nextFloat() * 0.09F) * szMul;
               p.rot = rng.nextFloat() * (float)(Math.PI * 2);
               p.rotSpeed = (rng.nextFloat() - 0.5F) * 7.5F;
               p.colorMix = rng.nextFloat();
               p.crit = crit;
               p.spawnMs = now;
               p.ttlMs = Math.round(baseTtl * (0.75 + rng.nextDouble() * 0.45));
               p.lastBlockY = Integer.MIN_VALUE;
               p.lastBlockSolid = false;
            }
         }
      }
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null) {
         synchronized (this.particles) {
            this.particles.clear();
         }
         return;
      }

      synchronized (this.particles) {
         if (this.particles.isEmpty()) {
            return;
         }
         long nowNs = System.nanoTime();
         float dt = Math.min(0.05F, Math.max(5.0E-4F, (float)(nowNs - this.lastFrameNs) / 1.0E9F));
         this.lastFrameNs = nowNs;
         long nowMs = System.currentTimeMillis();
         int col1 = this.color.getEffectiveColor();
         int col2 = this.color.isSyncTheme() ? ThemeManager.INSTANCE.getSecondaryAccentColor() : Render3DUtil.shiftHue(col1, 0.14F);
         int critCol = ThemeManager.INSTANCE.lerpColor(col1, 0xFFFFD84D, 0.52F);
         String particleStyle = this.style.getValue();
         boolean isOrbs = "Orbs".equalsIgnoreCase(particleStyle);
         boolean isSnow = "Snowflakes".equalsIgnoreCase(particleStyle);
         boolean isSparks = "Sparks".equalsIgnoreCase(particleStyle);
         this.camBasis.update(mc.gameRenderer.getCamera());
         Vec3d camPos = Render3DUtil.getCameraPos(ctx);
         double camX = camPos.x;
         double camY = camPos.y;
         double camZ = camPos.z;
         double drag = Math.pow(0.28, dt);
         Entry entry = ctx.matrices().peek();

         // Step physics & prune dead particles first
         for (int i = this.particles.size() - 1; i >= 0; i--) {
            Particle p = this.particles.get(i);
            if (nowMs - p.spawnMs >= p.ttlMs) {
               int last = this.particles.size() - 1;
               if (i != last) {
                  this.particles.set(i, this.particles.get(last));
               }
               this.particles.remove(last);
               continue;
            }
            p.vy -= 9.0 * dt;
            p.vx *= drag;
            p.vz *= drag;
            p.rot += p.rotSpeed * dt;
            double nx = p.x + p.vx * dt;
            double ny = p.y + p.vy * dt;
            double nz = p.z + p.vz * dt;
            if (p.vy < 0.0) {
               int bxi = (int)Math.floor(nx);
               int byi = (int)Math.floor(ny - 0.04);
               int bzi = (int)Math.floor(nz);
               if (bxi != p.lastBlockX || byi != p.lastBlockY || bzi != p.lastBlockZ) {
                  p.lastBlockX = bxi;
                  p.lastBlockY = byi;
                  p.lastBlockZ = bzi;
                  this.mutablePos.set(bxi, byi, bzi);
                  BlockState state = mc.world.getBlockState(this.mutablePos);
                  p.lastBlockSolid = !state.isAir() && state.blocksMovement();
               }
               if (p.lastBlockSolid) {
                  p.vy = -p.vy * 0.52;
                  p.vx *= 0.74;
                  p.vz *= 0.74;
                  ny = p.y;
               }
            }
            p.x = nx;
            p.y = ny;
            p.z = nz;
         }

         if (this.particles.isEmpty()) {
            return;
         }

         // Pass 1 (Sparks only): glowing velocity streak beams
         if (isSparks) {
            VertexConsumer vc = ctx.consumers().getBuffer(RenderLayers.lightning());
            Render3DUtil.markDrewLightning();
            for (int i = 0; i < this.particles.size(); i++) {
               Particle p = this.particles.get(i);
               float bx = (float)(p.x - camX);
               float by = (float)(p.y - camY);
               float bz = (float)(p.z - camZ);
               if (this.camBasis.isBehind(bx, by, bz, 0.35F)) {
                  continue;
               }
               float lifeFrac = (float)(nowMs - p.spawnMs) / (float)p.ttlMs;
               float alpha = (1.0F - lifeFrac) * (1.0F - lifeFrac * 0.35F);
               int pCol = p.crit ? critCol : ThemeManager.INSTANCE.lerpColor(col1, col2, p.colorMix);
               float tx = bx - (float)(p.vx * 0.055);
               float ty = by - (float)(p.vy * 0.055);
               float tz = bz - (float)(p.vz * 0.055);
               Render3DShapes.emitGlowBeam(vc, entry, tx, ty, tz, bx, by, bz, p.size * 0.24F, pCol, alpha);
            }
         }

         // Pass 2: HD textured additive sprites (star.png, snowflake.png, glow.png, wisp)
         VertexConsumer spriteVc = TargetEspAtlas.getBuffer(ctx.consumers(), false);
         VertexConsumer fallbackVc = spriteVc == null ? ctx.consumers().getBuffer(RenderLayers.lightning()) : null;
         if (fallbackVc != null) {
            Render3DUtil.markDrewLightning();
         }

         for (int i = 0; i < this.particles.size(); i++) {
            Particle p = this.particles.get(i);
            float bx = (float)(p.x - camX);
            float by = (float)(p.y - camY);
            float bz = (float)(p.z - camZ);
            if (this.camBasis.isBehind(bx, by, bz, 0.35F)) {
               continue;
            }
            float lifeFrac = (float)(nowMs - p.spawnMs) / (float)p.ttlMs;
            float pop = lifeFrac < 0.1F ? (0.65F + 0.35F * (lifeFrac / 0.1F)) : (1.0F - lifeFrac * 0.38F);
            float alpha = (1.0F - lifeFrac) * (1.0F - lifeFrac * 0.35F);
            int pCol = p.crit ? critCol : ThemeManager.INSTANCE.lerpColor(col1, col2, p.colorMix);
            float r = p.size * pop;

            if (spriteVc != null) {
               if (isOrbs) {
                  TargetEspAtlas.emitGlowOrb(spriteVc, entry, this.camBasis, bx, by, bz, r * 1.45F, pCol, alpha * 0.55F);
                  TargetEspAtlas.emitWisp(spriteVc, entry, this.camBasis, bx, by, bz, r * 0.95F, Render3DUtil.brighten(pCol, 0.45F), alpha);
               } else if (isSnow) {
                  TargetEspAtlas.emitSnowflake(spriteVc, entry, this.camBasis, bx, by, bz, r * 1.25F, p.rot, Render3DUtil.brighten(pCol, 0.35F), alpha);
               } else if (isSparks) {
                  TargetEspAtlas.emitWisp(spriteVc, entry, this.camBasis, bx, by, bz, r * 0.9F, Render3DUtil.brighten(pCol, 0.55F), alpha * 0.95F);
               } else {
                  TargetEspAtlas.emitStarFlare(spriteVc, entry, this.camBasis, bx, by, bz, r * 1.2F, p.rot, Render3DUtil.brighten(pCol, 0.32F), alpha);
               }
            } else {
               Render3DUtil.emitGlowingOrb(fallbackVc, entry, this.camBasis, bx, by, bz, r, pCol, alpha);
            }
         }
      }
   }

   private static final class Particle {
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;
      float size;
      float rot;
      float rotSpeed;
      float colorMix;
      boolean crit;
      long spawnMs;
      long ttlMs;
      int lastBlockX;
      int lastBlockY = Integer.MIN_VALUE;
      int lastBlockZ;
      boolean lastBlockSolid;
   }
}
