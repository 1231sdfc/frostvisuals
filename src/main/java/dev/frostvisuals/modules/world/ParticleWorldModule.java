package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.render.Render3DShapes;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.math.Vec3d;

public class ParticleWorldModule extends Module {
   public final ModeSetting style = this.addSetting(
      new ModeSetting("Style", "Ambient world particle shape", "Mixed", List.of("Snowflakes", "Hearts", "Stars", "Sakura", "Fireflies", "Crystals", "Mixed"))
   );
   public final NumberSetting amount = this.addSetting(new NumberSetting("Amount", "Active ambient particles around you", 70.0, 20.0, 160.0, 5.0));
   public final NumberSetting radius = this.addSetting(new NumberSetting("Radius", "Spawn sphere radius around player", 18.0, 8.0, 30.0, 1.0));
   public final NumberSetting size = this.addSetting(new NumberSetting("Size", "Particle visual size", 1.0, 0.4, 2.2, 0.1, "x"));
   public final NumberSetting speed = this.addSetting(new NumberSetting("Speed", "Wind and drift speed", 1.0, 0.2, 2.5, 0.1, "x"));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Custom particle tint (syncs with theme accent)", -9505281, true));
   private final List<ParticleWorldModule.WorldParticle> particles = new ArrayList<>(160);
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();
   private long lastFrameNs = System.nanoTime();

   public ParticleWorldModule() {
      super("Particle World", "HD ambient 3D snowflakes, hearts, sakura petals, stars & fireflies", Category.WORLD, false);
   }

   @Override
   public void onDisable() {
      this.particles.clear();
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || mc.world == null) {
         this.particles.clear();
         return;
      }
      long nowNs = System.nanoTime();
      float dt = Math.min(0.05F, Math.max(0.001F, (float)(nowNs - this.lastFrameNs) / 1.0E9F));
      this.lastFrameNs = nowNs;
      long nowMs = System.currentTimeMillis();
      int targetCount = this.amount.getInt();
      double rad = this.radius.getValue();
      double maxDist = rad + 6.0;
      double maxDistSq = maxDist * maxDist;
      float invFadeDist = 1.0F / (float)(rad + 4.0);
      float spd = this.speed.getFloat();
      float dtSpd = dt * spd;
      float szMul = this.size.getFloat();
      int styleCode = parseStyleCode(this.style.getValue());
      Vec3d playerPos = Render3DUtil.lerpPos(mc.player, Render3DUtil.getTickDelta());
      int toSpawn = Math.min(10, targetCount - this.particles.size());

      for (int i = 0; i < toSpawn; i++) {
         WorldParticle p = new WorldParticle();
         resetParticle(p, playerPos.x, playerPos.y, playerPos.z, rad, styleCode, nowMs);
         this.particles.add(p);
      }
      while (this.particles.size() > targetCount) {
         this.particles.remove(this.particles.size() - 1);
      }

      Camera camera = mc.gameRenderer.getCamera();
      this.camBasis.update(camera);
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      double camX = camPos.x;
      double camY = camPos.y;
      double camZ = camPos.z;
      Entry entry = ctx.matrices().peek();
      int themeCol = this.color.getEffectiveColor();
      boolean syncTheme = this.color.isSyncTheme();
      double timeSec = nowMs % 1000000L / 1000.0;
      int n = this.particles.size();

      // Update positions & precompute alpha/screen-relative coords
      for (int i = 0; i < n; i++) {
         WorldParticle p = this.particles.get(i);
         long age = nowMs - p.spawnMs;
         double dx = p.x - playerPos.x;
         double dy = p.y - playerPos.y;
         double dz = p.z - playerPos.z;
         double distSq = dx * dx + dy * dy + dz * dz;
         if (age >= p.ttlMs || distSq > maxDistSq) {
            resetParticle(p, playerPos.x, playerPos.y, playerPos.z, rad, styleCode, nowMs);
            p.alphaCache = 0.0F;
            continue;
         }
         double swayX = Math.sin(timeSec * 1.1 + p.phase) * 0.45;
         double swayZ = Math.cos(timeSec * 0.9 + p.phase * 1.3) * 0.45;
         p.x += (p.vx + swayX) * dtSpd;
         p.y += p.vy * dtSpd;
         p.z += (p.vz + swayZ) * dtSpd;
         p.rot += p.rotSpeed * dtSpd;
         p.bx = (float)(p.x - camX);
         p.by = (float)(p.y - camY);
         p.bz = (float)(p.z - camZ);
         if (this.camBasis.isBehind(p.bx, p.by, p.bz, 0.45F)) {
            p.alphaCache = 0.0F;
            continue;
         }
         float lifeFrac = (float)age / (float)p.ttlMs;
         float fade = lifeFrac < 0.15F ? lifeFrac / 0.15F : (lifeFrac > 0.78F ? Math.max(0.0F, (1.0F - lifeFrac) / 0.22F) : 1.0F);
         float distFade = Math.max(0.0F, 1.0F - (float)Math.sqrt(distSq) * invFadeDist);
         p.alphaCache = Math.min(1.0F, fade * (0.45F + 0.55F * distFade) * 0.92F);
      }

      // Pass 1: Geometric shapes (Hearts, Sakura petals, Crystals) on lightning buffer
      boolean needGeom = styleCode < 0 || styleCode == 1 || styleCode == 3 || styleCode == 5;
      if (needGeom) {
         VertexConsumer vc = ctx.consumers().getBuffer(RenderLayers.lightning());
         Render3DUtil.markDrewLightning();
         for (int i = 0; i < n; i++) {
            WorldParticle p = this.particles.get(i);
            if (p.alphaCache <= 0.02F) {
               continue;
            }
            int variant = styleCode >= 0 ? styleCode : p.variant % 6;
            if (variant != 1 && variant != 3 && variant != 5) {
               continue;
            }
            int pCol = resolveColor(variant, themeCol, syncTheme);
            float finalSize = p.size * szMul;
            if (variant == 1) {
               Render3DShapes.emitGlowingHeart(vc, entry, this.camBasis, p.bx, p.by, p.bz, finalSize * 1.15F, (float)Math.sin(timeSec * 2.0 + p.phase) * 0.25F, pCol, p.alphaCache);
            } else if (variant == 3) {
               Render3DShapes.emitGlowingPetal(vc, entry, this.camBasis, p.bx, p.by, p.bz, finalSize * 0.55F, finalSize * 1.18F, p.rot, pCol, p.alphaCache);
            } else {
               Render3DShapes.emitGlowingPetal(vc, entry, this.camBasis, p.bx, p.by, p.bz, finalSize * 0.45F, finalSize * 1.48F, p.rot, pCol, p.alphaCache);
            }
         }
      }

      // Pass 2: HD textured additive sprites (Snowflakes, Stars, Fireflies) on TargetEspAtlas
      boolean needSprites = styleCode < 0 || styleCode == 0 || styleCode == 2 || styleCode == 4;
      if (needSprites) {
         VertexConsumer spriteVc = TargetEspAtlas.getBuffer(ctx.consumers(), false);
         if (spriteVc != null) {
            for (int i = 0; i < n; i++) {
               WorldParticle p = this.particles.get(i);
               if (p.alphaCache <= 0.02F) {
                  continue;
               }
               int variant = styleCode >= 0 ? styleCode : p.variant % 6;
               if (variant != 0 && variant != 2 && variant != 4) {
                  continue;
               }
               int pCol = resolveColor(variant, themeCol, syncTheme);
               float finalSize = p.size * szMul;
               if (variant == 0) {
                  TargetEspAtlas.emitSnowflake(spriteVc, entry, this.camBasis, p.bx, p.by, p.bz, finalSize * 1.35F, p.rot, pCol, p.alphaCache);
               } else if (variant == 2) {
                  TargetEspAtlas.emitStarFlare(spriteVc, entry, this.camBasis, p.bx, p.by, p.bz, finalSize * 1.28F, p.rot, pCol, p.alphaCache);
               } else {
                  float blink = 0.42F + 0.58F * (float)Math.sin(timeSec * 4.5 + p.phase);
                  TargetEspAtlas.emitGlowOrb(spriteVc, entry, this.camBasis, p.bx, p.by, p.bz, finalSize * 1.7F, pCol, p.alphaCache * blink * 0.58F);
                  TargetEspAtlas.emitWisp(spriteVc, entry, this.camBasis, p.bx, p.by, p.bz, finalSize * 0.95F, Render3DUtil.brighten(pCol, 0.5F), p.alphaCache * blink);
               }
            }
         }
      }
   }

   private static int parseStyleCode(String style) {
      return switch (style) {
         case "Snowflakes" -> 0;
         case "Hearts" -> 1;
         case "Stars" -> 2;
         case "Sakura" -> 3;
         case "Fireflies" -> 4;
         case "Crystals" -> 5;
         default -> -1;
      };
   }

   private static int resolveColor(int variant, int themeColor, boolean syncTheme) {
      if (!syncTheme) {
         return themeColor;
      }
      return switch (variant) {
         case 0 -> -2558209;
         case 1 -> -37987;
         case 2 -> -6776;
         case 3 -> -18475;
         case 4 -> -3801237;
         default -> themeColor;
      };
   }

   private static void resetParticle(WorldParticle p, double cx, double cy, double cz, double radius, int styleCode, long nowMs) {
      ThreadLocalRandom rng = ThreadLocalRandom.current();
      double angle = rng.nextDouble(0.0, Math.PI * 2);
      double dist = Math.sqrt(rng.nextDouble()) * radius;
      p.x = cx + Math.cos(angle) * dist;
      p.z = cz + Math.sin(angle) * dist;
      p.variant = rng.nextInt(6);
      int effVar = styleCode >= 0 ? styleCode : p.variant;
      if (effVar != 1 && effVar != 4) {
         p.y = cy + rng.nextDouble(0.5, 11.0);
         p.vy = -rng.nextDouble(0.35, 1.05);
      } else {
         p.y = cy + rng.nextDouble(-3.0, 7.0);
         p.vy = rng.nextDouble(0.28, 0.72);
      }

      p.vx = rng.nextDouble(-0.35, 0.35);
      p.vz = rng.nextDouble(-0.35, 0.35);
      p.size = (float)rng.nextDouble(0.11, 0.21);
      p.rot = (float)rng.nextDouble(0.0, Math.PI * 2);
      p.rotSpeed = (float)rng.nextDouble(-1.8, 1.8);
      p.phase = (float)rng.nextDouble(0.0, Math.PI * 2);
      p.spawnMs = nowMs;
      p.ttlMs = rng.nextLong(5500L, 11500L);
   }

   private static final class WorldParticle {
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;
      float size;
      float rot;
      float rotSpeed;
      float phase;
      int variant;
      long spawnMs;
      long ttlMs;
      float bx;
      float by;
      float bz;
      float alphaCache;
   }
}
