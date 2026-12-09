package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NavigationManager;
import dev.frostvisuals.core.WaypointsManager;
import dev.frostvisuals.render.Render3DShapes;
import dev.frostvisuals.render.Render3DUtil;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.math.Vec3d;

public class WaypointsModule extends Module {
   public final BooleanSetting showBeams = this.addSetting(new BooleanSetting("Sky Beams", "Renders vertical glowing beacons at each waypoint", true));
   public final BooleanSetting showLabels = this.addSetting(new BooleanSetting("3D Labels", "Shows waypoint name and distance in blocks", true));
   public final BooleanSetting deathWaypoint = this.addSetting(
      new BooleanSetting("Death Waypoint", "Automatically saves a red waypoint at your death coordinates", true)
   );
   public final BooleanSetting autoGpsDeath = this.addSetting(
      new BooleanSetting("Auto GPS on Death", "Automatically starts GPS navigation back to your death point", false)
   );
   public final ActionSetting quickAddBtn = this.addSetting(new ActionSetting("Add Here", "Save Current Position", this::saveCurrentPos));
   private boolean wasAlive = false;

   public WaypointsModule() {
      super("Waypoints", "Save named world beacons via .way add <name>, Death Waypoint & 3D beams", Category.WORLD, true);
   }

   @Override
   public void onTick(MinecraftClient mc) {
      if (!this.isEnabled() || mc == null || mc.player == null || mc.world == null) {
         this.wasAlive = false;
         return;
      }
      boolean aliveNow = mc.player.isAlive() && mc.player.getHealth() > 0.0F;
      if (this.wasAlive && !aliveNow && this.deathWaypoint.isEnabled()) {
         double dx = mc.player.getX();
         double dy = mc.player.getY();
         double dz = mc.player.getZ();
         String wpName = Lang.isRussian() ? "Смерть" : "Death";
         WaypointsManager.INSTANCE.addWithColor(wpName, dx, dy, dz, 0xFFFF465A, mc);
         if (this.autoGpsDeath.isEnabled()) {
            NavigationManager.INSTANCE.setTarget(dx, dy, dz, true, wpName);
         }
         int ix = (int)Math.floor(dx);
         int iy = (int)Math.floor(dy);
         int iz = (int)Math.floor(dz);
         String msg = Lang.isRussian()
            ? "§c[Смерть]§r Метка сохранена: §f" + ix + " " + iy + " " + iz + "§7 (GPS: §b.nav " + ix + " " + iz + "§7)"
            : "§c[Death]§r Waypoint saved at §f" + ix + " " + iy + " " + iz + "§7 (GPS: §b.nav " + ix + " " + iz + "§7)";
         NavigationManager.sendClientMsg(mc, msg);
      }
      this.wasAlive = aliveNow;
   }

   private void saveCurrentPos() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.player != null) {
         int idx = WaypointsManager.INSTANCE.getForCurrentWorld(mc).size() + 1;
         String name = (Lang.isRussian() ? "Точка_" : "Point_") + idx;
         WaypointsManager.INSTANCE.add(name, mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc);
         NavigationManager.sendClientMsg(mc, "§b[Waypoints]§r " + (Lang.isRussian() ? "Сохранено: §a" : "Saved: §a") + name);
      }
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && mc.world != null) {
            List<WaypointsManager.Waypoint> list = WaypointsManager.INSTANCE.getForCurrentWorld(mc);
            if (!list.isEmpty()) {
               MatrixStack matrices = ctx.matrices();
               VertexConsumerProvider consumers = ctx.consumers();
               Camera camera = mc.gameRenderer.getCamera();
               Vec3d camPos = Render3DUtil.getCameraPos(ctx);
               double t = System.currentTimeMillis() % 100000L / 1000.0;
               if (this.showBeams.isEnabled()) {
                  VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
                  Render3DUtil.markDrewLightning();
                  Entry entry = matrices.peek();

                  for (WaypointsManager.Waypoint w : list) {
                     float bx = (float)(w.x() - camPos.x);
                     float by = (float)(w.y() - camPos.y);
                     float bz = (float)(w.z() - camPos.z);
                     int bright = Render3DUtil.brighten(w.color(), 0.45F);
                     Render3DShapes.emitGlowBeam(vc, entry, bx, by, bz, bx, by + 72.0F, bz, 0.22F, w.color(), 0.3F);
                     Render3DShapes.emitGlowBeam(vc, entry, bx, by, bz, bx, by + 72.0F, bz, 0.09F, bright, 0.72F);
                     Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, w.x(), w.y() + 0.12, w.z(), 0.72F, 0.055F, 24, (float)t, w.color(), bright, 0.92F);
                     float pulseT = (float)(t * 0.7 % 1.0);
                     Render3DUtil.drawPolygonRing(matrices, consumers, camPos, w.x(), w.y() + 0.12, w.z(), 0.4F + pulseT * 1.1F, 0.032F, 20, (float)(-t), bright, (1.0F - pulseT) * 0.65F, true);
                  }
               }

               if (this.showLabels.isEnabled()) {
                  for (WaypointsManager.Waypoint w : list) {
                     double dist = Math.hypot(w.x() - mc.player.getX(), w.z() - mc.player.getZ());
                     double clampedDist = Math.min(dist, 90.0);
                     double ratio = dist > 0.1 ? clampedDist / dist : 1.0;
                     double lx = mc.player.getX() + (w.x() - mc.player.getX()) * ratio;
                     double ly = mc.player.getY() + (w.y() + 2.2 - mc.player.getY()) * ratio;
                     double lz = mc.player.getZ() + (w.z() - mc.player.getZ()) * ratio;
                     float textScale = (float)Math.max(0.025, Math.min(0.14, clampedDist * 0.0022));
                     Render3DUtil.drawBillboardText(
                        matrices, consumers, camera, camPos, lx, ly, lz, w.name() + " [" + Math.round(dist) + "m]", w.color(), textScale
                     );
                  }
               }
            }
         }
      }
   }
}
