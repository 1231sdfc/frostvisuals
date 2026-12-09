package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.math.Vec3d;

public class CombatEffectsModule extends Module {
   public final BooleanSetting swordSlashes = this.addSetting(new BooleanSetting("Sword Slashes", "Draws glowing 3D crescent slash arcs on melee hits", true));
   public final ModeSetting slashStyle = this.addSetting(
      new ModeSetting("Slash Style", "3D sword slash geometry style", "Frost Arc", List.of("Frost Arc", "Katana", "Cross Crit", "Plasma"))
   );
   public final NumberSetting slashScale = this.addSetting(new NumberSetting("Slash Scale", "Size of 3D slash arc", 1.15, 0.5, 2.2, 0.05, "x"));
   public final BooleanSetting hitTracers = this.addSetting(new BooleanSetting("Shot Tracers", "Draws neon fading ribbons behind fired arrows, tridents & pearls", true));
   public final NumberSetting tracerLife = this.addSetting(new NumberSetting("Tracer Life", "Fade duration of shot tracers", 0.9, 0.3, 2.5, 0.1, "s"));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Slash & tracer glow color (syncs with theme)", -9505281, true));

   private final List<SlashArc> slashes = new ArrayList<>(16);
   private final Int2ObjectOpenHashMap<ShotTracer> activeTracers = new Int2ObjectOpenHashMap<>();
   private final List<ShotTracer> fadingTracers = new ArrayList<>(16);
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();

   public CombatEffectsModule() {
      super("Combat Effects", "3D Sword Slash arcs on hits/crits & neon projectile shot tracers", Category.VISUALS, false);
      this.slashStyle.setVisibility(this.swordSlashes::isEnabled);
      this.slashScale.setVisibility(this.swordSlashes::isEnabled);
      this.tracerLife.setVisibility(this.hitTracers::isEnabled);
      TargetTracker.INSTANCE.addHitListener(this::onHitTarget);
   }

   @Override
   public void onDisable() {
      this.slashes.clear();
      this.activeTracers.clear();
      this.fadingTracers.clear();
   }

   private void onHitTarget(LivingEntity target, boolean crit) {
      if (!this.isEnabled() || !this.swordSlashes.isEnabled() || target == null) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.player == null) {
         return;
      }
      double cx = target.getX();
      double cy = target.getY() + target.getHeight() * 0.58;
      double cz = target.getZ();
      float yaw = (float)Math.atan2(cz - mc.player.getZ(), cx - mc.player.getX());
      ThreadLocalRandom rnd = ThreadLocalRandom.current();
      float tilt = (float)Math.toRadians(rnd.nextDouble(-42.0, 42.0));
      long now = System.currentTimeMillis();
      String style = this.slashStyle.getValue();
      int baseCol = this.color.getEffectiveColor();
      int col = crit ? ThemeManager.INSTANCE.lerpColor(baseCol, 0xFFFF4D6A, 0.48F) : baseCol;

      synchronized (this.slashes) {
         this.slashes.add(new SlashArc(cx, cy, cz, yaw, tilt, crit, now, 340L, col));
         if ((crit && !"Katana".equals(style)) || "Cross Crit".equals(style)) {
            this.slashes.add(new SlashArc(cx, cy, cz, yaw, -tilt + 0.78F, crit, now, 380L, Render3DUtil.brighten(col, 0.35F)));
         }
         while (this.slashes.size() > 24) {
            this.slashes.remove(0);
         }
      }
   }

   @Override
   public void onTick(MinecraftClient mc) {
      if (!this.isEnabled() || !this.hitTracers.isEnabled() || mc == null || mc.world == null || mc.player == null) {
         return;
      }
      long now = System.currentTimeMillis();
      long ttlMs = Math.round(this.tracerLife.getValue() * 1000.0);

      for (Entity e : mc.world.getEntities()) {
         if (!(e instanceof ProjectileEntity) || e.isRemoved()) {
            continue;
         }
         if (!(e instanceof PersistentProjectileEntity || e instanceof EnderPearlEntity || e instanceof TridentEntity)) {
            continue;
         }
         if (e.getVelocity().lengthSquared() < 0.01 || e.squaredDistanceTo(mc.player) > 4096.0) {
            continue;
         }
         int id = e.getId();
         ShotTracer tracer = this.activeTracers.get(id);
         if (tracer == null) {
            int col = e instanceof EnderPearlEntity ? 0xFFC864FF : (e instanceof TridentEntity ? 0xFF3CE6D2 : this.color.getEffectiveColor());
            tracer = new ShotTracer(col, now, ttlMs);
            this.activeTracers.put(id, tracer);
         }
         Vec3d p = e.getEntityPos();
         if (tracer.points.isEmpty() || tracer.points.get(tracer.points.size() - 1).squaredDistanceTo(p) > 0.04) {
            tracer.points.add(p);
            tracer.lastUpdateMs = now;
            if (tracer.points.size() > 48) {
               tracer.points.remove(0);
            }
         }
      }

      Iterator<Int2ObjectOpenHashMap.Entry<ShotTracer>> it = this.activeTracers.int2ObjectEntrySet().iterator();
      while (it.hasNext()) {
         Int2ObjectOpenHashMap.Entry<ShotTracer> entry = it.next();
         Entity ent = mc.world.getEntityById(entry.getIntKey());
         ShotTracer tr = entry.getValue();
         if (ent == null || ent.isRemoved() || ent.getVelocity().lengthSquared() < 0.005 || now - tr.lastUpdateMs > 250L) {
            it.remove();
            if (tr.points.size() >= 2) {
               tr.fadeStartMs = now;
               this.fadingTracers.add(tr);
            }
         }
      }

      for (int i = this.fadingTracers.size() - 1; i >= 0; i--) {
         ShotTracer tr = this.fadingTracers.get(i);
         if (now - tr.fadeStartMs >= tr.ttlMs) {
            this.fadingTracers.remove(i);
         }
      }
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      long now = System.currentTimeMillis();
      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);

      if (this.swordSlashes.isEnabled()) {
         synchronized (this.slashes) {
            if (!this.slashes.isEmpty()) {
               // Pass 1: Glowing 3D crescent ribbons
               VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
               Render3DUtil.markDrewLightning();
               Entry entry = matrices.peek();
               String style = this.slashStyle.getValue();
               float scale = this.slashScale.getFloat();

               for (int i = this.slashes.size() - 1; i >= 0; i--) {
                  SlashArc s = this.slashes.get(i);
                  float progress = (float)(now - s.startMs) / s.durationMs;
                  if (progress >= 1.0F) {
                     this.slashes.remove(i);
                     continue;
                  }
                  renderSlashArc(vc, entry, camPos, s, progress, scale, style);
               }

               // Pass 2: Sparkling additive star/glow burst along each slash tip
               MinecraftClient mc = MinecraftClient.getInstance();
               VertexConsumer spriteVc = mc != null ? TargetEspAtlas.getBuffer(consumers, false) : null;
               if (spriteVc != null && !this.slashes.isEmpty()) {
                  this.camBasis.update(mc.gameRenderer.getCamera());
                  for (SlashArc s : this.slashes) {
                     float progress = (float)(now - s.startMs) / s.durationMs;
                     float alpha = (float)Math.sin(Math.min(1.0F, progress) * Math.PI);
                     if (alpha <= 0.04F) {
                        continue;
                     }
                     float ease = 1.0F - (1.0F - progress) * (1.0F - progress);
                     float r = (0.76F + ease * 0.56F) * scale * (s.crit ? 1.16F : 1.0F);
                     float cosY = (float)Math.cos(s.yaw);
                     float sinY = (float)Math.sin(s.yaw);
                     float cosT = (float)Math.cos(s.tilt);
                     float sinT = (float)Math.sin(s.tilt);
                     float cx = (float)(s.x - camPos.x);
                     float cy = (float)(s.y - camPos.y);
                     float cz = (float)(s.z - camPos.z);
                     int bright = Render3DUtil.brighten(s.color, 0.65F);
                     for (int sp = 0; sp < (s.crit ? 5 : 3); sp++) {
                        float a = -0.85F + sp * 0.48F + ease * 0.6F;
                        float lx = (float)Math.cos(a) * r;
                        float lz = (float)Math.sin(a) * r;
                        float sx = cx + (lx * cosY - (lz * cosT) * sinY);
                        float sy = cy + lz * sinT;
                        float sz = cz + (lx * sinY + (lz * cosT) * cosY);
                        TargetEspAtlas.emitStarFlare(spriteVc, entry, this.camBasis, sx, sy, sz, (s.crit ? 0.24F : 0.16F) * alpha, progress * 5.0F + sp, bright, alpha * 0.92F);
                     }
                  }
               }
            }
         }
      }

      if (this.hitTracers.isEnabled()) {
         for (ShotTracer tr : this.activeTracers.values()) {
            if (tr.points.size() >= 2) {
               Render3DUtil.drawRibbonTrail(matrices, consumers, camPos, tr.points, 0.014F, 0.045F, tr.color, 0.82F, true);
            }
         }
         for (int i = this.fadingTracers.size() - 1; i >= 0; i--) {
            ShotTracer tr = this.fadingTracers.get(i);
            float fade = 1.0F - (float)(now - tr.fadeStartMs) / Math.max(1L, tr.ttlMs);
            if (fade > 0.02F && tr.points.size() >= 2) {
               Render3DUtil.drawRibbonTrail(matrices, consumers, camPos, tr.points, 0.012F, 0.042F * fade, tr.color, 0.78F * fade, true);
            }
         }
      }
   }

   private static void renderSlashArc(
      VertexConsumer vc, Entry entry, Vec3d camPos, SlashArc s, float progress, float userScale, String style
   ) {
      float ease = 1.0F - (1.0F - progress) * (1.0F - progress);
      float alpha = (float)Math.sin(Math.min(1.0F, progress) * Math.PI);
      if (alpha <= 0.02F) {
         return;
      }

      float radius = (0.72F + ease * 0.52F) * userScale * (s.crit ? 1.16F : 1.0F);
      float band = ("Katana".equals(style) ? 0.14F : ("Plasma".equals(style) ? 0.28F : 0.22F)) * userScale * (1.0F - progress * 0.45F);
      float sweepSpan = "Katana".equals(style) ? 2.45F : 2.05F;
      float startAng = -sweepSpan * 0.5F + ease * 0.55F;

      float cosY = (float)Math.cos(s.yaw);
      float sinY = (float)Math.sin(s.yaw);
      float cosT = (float)Math.cos(s.tilt);
      float sinT = (float)Math.sin(s.tilt);

      float cx = (float)(s.x - camPos.x);
      float cy = (float)(s.y - camPos.y);
      float cz = (float)(s.z - camPos.z);

      int coreCol = Render3DUtil.withAlpha(Render3DUtil.brighten(s.color, 0.65F), alpha * 0.95F);
      int outerCol = Render3DUtil.withAlpha(s.color, alpha * 0.72F);
      int tailCol = Render3DUtil.withAlpha(s.color, 0.0F);

      int segs = 16;
      for (int i = 0; i < segs; i++) {
         float f0 = (float)i / segs;
         float f1 = (float)(i + 1) / segs;
         float a0 = startAng + f0 * sweepSpan;
         float a1 = startAng + f1 * sweepSpan;

         float w0 = (float)Math.sin(f0 * Math.PI);
         float w1 = (float)Math.sin(f1 * Math.PI);
         float rOut0 = radius;
         float rIn0 = radius - band * w0;
         float rOut1 = radius;
         float rIn1 = radius - band * w1;

         int cOut0 = ThemeManager.INSTANCE.lerpColor(tailCol, coreCol, w0);
         int cIn0 = ThemeManager.INSTANCE.lerpColor(tailCol, outerCol, w0 * 0.65F);
         int cOut1 = ThemeManager.INSTANCE.lerpColor(tailCol, coreCol, w1);
         int cIn1 = ThemeManager.INSTANCE.lerpColor(tailCol, outerCol, w1 * 0.65F);

         // Local plane coords before tilt & yaw
         float lxO0 = (float)Math.cos(a0) * rOut0;
         float lzO0 = (float)Math.sin(a0) * rOut0;
         float lxI0 = (float)Math.cos(a0) * rIn0;
         float lzI0 = (float)Math.sin(a0) * rIn0;

         float lxO1 = (float)Math.cos(a1) * rOut1;
         float lzO1 = (float)Math.sin(a1) * rOut1;
         float lxI1 = (float)Math.cos(a1) * rIn1;
         float lzI1 = (float)Math.sin(a1) * rIn1;

         float ox0 = cx + (lxO0 * cosY - (lzO0 * cosT) * sinY);
         float oy0 = cy + lzO0 * sinT;
         float oz0 = cz + (lxO0 * sinY + (lzO0 * cosT) * cosY);

         float ix0 = cx + (lxI0 * cosY - (lzI0 * cosT) * sinY);
         float iy0 = cy + lzI0 * sinT;
         float iz0 = cz + (lxI0 * sinY + (lzI0 * cosT) * cosY);

         float ox1 = cx + (lxO1 * cosY - (lzO1 * cosT) * sinY);
         float oy1 = cy + lzO1 * sinT;
         float oz1 = cz + (lxO1 * sinY + (lzO1 * cosT) * cosY);

         float ix1 = cx + (lxI1 * cosY - (lzI1 * cosT) * sinY);
         float iy1 = cy + lzI1 * sinT;
         float iz1 = cz + (lxI1 * sinY + (lzI1 * cosT) * cosY);

         vc.vertex(entry, ix0, iy0, iz0).color(cIn0);
         vc.vertex(entry, ox0, oy0, oz0).color(cOut0);
         vc.vertex(entry, ox1, oy1, oz1).color(cOut1);
         vc.vertex(entry, ix1, iy1, iz1).color(cIn1);
         vc.vertex(entry, ix1, iy1, iz1).color(cIn1);
         vc.vertex(entry, ox1, oy1, oz1).color(cOut1);
         vc.vertex(entry, ox0, oy0, oz0).color(cOut0);
         vc.vertex(entry, ix0, iy0, iz0).color(cIn0);
      }
   }

   private record SlashArc(double x, double y, double z, float yaw, float tilt, boolean crit, long startMs, long durationMs, int color) {
   }

   private static final class ShotTracer {
      final List<Vec3d> points = new ArrayList<>(24);
      final int color;
      final long ttlMs;
      long lastUpdateMs;
      long fadeStartMs;

      ShotTracer(int color, long now, long ttlMs) {
         this.color = color;
         this.lastUpdateMs = now;
         this.ttlMs = ttlMs;
      }
   }
}
