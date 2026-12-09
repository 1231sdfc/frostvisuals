package dev.frostvisuals.core;

import dev.frostvisuals.modules.hud.HudRenderUtil;
import dev.frostvisuals.render.Render3DUtil;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

public final class NavigationManager {
   public static final NavigationManager INSTANCE = new NavigationManager();
   private boolean active = false;
   private double targetX;
   private double targetY;
   private double targetZ;
   private boolean explicitY = false;
   private double arriveRadius = 50.0;
   private String label = "Waypoint";
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();

   private NavigationManager() {
   }

   public boolean isActive() {
      return this.active;
   }

   public double getTargetX() {
      return this.targetX;
   }

   public double getTargetY() {
      return this.targetY;
   }

   public double getTargetZ() {
      return this.targetZ;
   }

   public String getLabel() {
      return this.label;
   }

   public double getArriveRadius() {
      return this.arriveRadius;
   }

   public void setArriveRadius(double radius) {
      this.arriveRadius = Math.max(5.0, Math.min(500.0, radius));
   }

   public void setTarget(double x, double y, double z, boolean explicitY, String label) {
      this.targetX = x;
      this.targetY = y;
      this.targetZ = z;
      this.explicitY = explicitY;
      this.label = label != null && !label.isBlank() ? label : "Navigation";
      this.active = true;
   }

   public void clear() {
      this.active = false;
   }

   public void tick(MinecraftClient mc) {
      if (this.active && mc != null && mc.player != null && mc.world != null) {
         double dx = this.targetX - mc.player.getX();
         double dz = this.targetZ - mc.player.getZ();
         double dist = this.explicitY ? Math.sqrt(dx * dx + Math.pow(this.targetY - mc.player.getY(), 2.0) + dz * dz) : Math.hypot(dx, dz);
         if (dist <= this.arriveRadius) {
            this.active = false;
            mc.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7F, 1.35F);
            sendClientMsg(mc, "§b[FrostVisuals]§r Вы прибыли к цели навигации (§a<" + Math.round(this.arriveRadius) + " блоков§r)!");
         }
      }
   }

   public void renderWorld(WorldRenderContext ctx) {
      if (this.active) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && mc.world != null) {
            Vec3d camPos = Render3DUtil.getCameraPos(ctx);
            double wy = this.explicitY ? this.targetY : mc.player.getY();
            double dx = this.targetX - camPos.x;
            double dy = wy - camPos.y;
            double dz = this.targetZ - camPos.z;
            double horizDist = Math.hypot(dx, dz);
            double renderDist = Math.min(horizDist, 96.0);
            double scaleRatio = horizDist > 1.0 ? renderDist / horizDist : 1.0;
            float bx = (float)(dx * scaleRatio);
            float by = (float)(dy * scaleRatio);
            float bz = (float)(dz * scaleRatio);
            this.camBasis.update(mc.gameRenderer.getCamera());
            if (!this.camBasis.isBehind(bx, by, bz, 6.0F)) {
               int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
               int coreCol = Render3DUtil.withAlpha(Render3DUtil.brighten(accent, 0.45F), 0.72F);
               int fadeCol = Render3DUtil.withAlpha(accent, 0.0F);
               VertexConsumer vc = ctx.consumers().getBuffer(RenderLayers.lightning());
               Render3DUtil.markDrewLightning();
               Entry entry = ctx.matrices().peek();
               float beamHalfW = (float)Math.max(0.22, Math.min(1.6, renderDist * 0.015));
               float rx = this.camBasis.rx * beamHalfW;
               float rz = this.camBasis.rz * beamHalfW;
               float yBot = by - 24.0F;
               float yTop = by + 95.0F;
               vc.vertex(entry, bx - rx, yBot, bz - rz).color(fadeCol);
               vc.vertex(entry, bx + rx, yBot, bz + rz).color(fadeCol);
               vc.vertex(entry, bx + rx, by + 6.0F, bz + rz).color(coreCol);
               vc.vertex(entry, bx - rx, by + 6.0F, bz - rz).color(coreCol);
               vc.vertex(entry, bx - rx, by + 6.0F, bz - rz).color(coreCol);
               vc.vertex(entry, bx + rx, by + 6.0F, bz + rz).color(coreCol);
               vc.vertex(entry, bx + rx * 1.4F, yTop, bz + rz * 1.4F).color(fadeCol);
               vc.vertex(entry, bx - rx * 1.4F, yTop, bz - rz * 1.4F).color(fadeCol);
               if (horizDist <= 120.0) {
                  float t = (float)(System.currentTimeMillis() % 2000L / 2000.0);
                  float ringR = 0.8F + t * 2.4F;
                  Render3DUtil.drawPolygonRing(
                     ctx.matrices(),
                     ctx.consumers(),
                     camPos,
                     this.targetX,
                     wy + 0.1,
                     this.targetZ,
                     ringR,
                     0.09F,
                     24,
                     t * 3.14F,
                     accent,
                     (1.0F - t) * 0.85F,
                     true
                  );
               }
            }
         }
      }
   }

   public void renderHud(DrawContext ctx) {
      if (this.active) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && mc.world != null && !mc.options.hudHidden) {
            int sw = ctx.getScaledWindowWidth();
            int sh = ctx.getScaledWindowHeight();
            TextRenderer tr = mc.textRenderer;
            int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
            double wy = this.explicitY ? this.targetY : mc.player.getY() + 1.5;
            double dx = this.targetX - mc.player.getX();
            double dy = wy - (mc.player.getY() + mc.player.getStandingEyeHeight());
            double dz = this.targetZ - mc.player.getZ();
            double horizDist = Math.hypot(dx, dz);
            double totalDist = this.explicitY ? Math.sqrt(dx * dx + dy * dy + dz * dz) : horizDist;
            int distInt = (int)Math.round(totalDist);
            Camera camera = mc.gameRenderer.getCamera();
            this.camBasis.update(camera);
            Vec3d camPos = camera.getCameraPos();
            float rx = (float)(this.targetX - camPos.x);
            float ry = (float)(wy - camPos.y);
            float rz = (float)(this.targetZ - camPos.z);
            float cx = rx * this.camBasis.rx + ry * this.camBasis.ry + rz * this.camBasis.rz;
            float cy = rx * this.camBasis.ux + ry * this.camBasis.uy + rz * this.camBasis.uz;
            float cz = rx * this.camBasis.fx + ry * this.camBasis.fy + rz * this.camBasis.fz;
            double fovDeg = mc.options.getFov().getValue().intValue();
            float tanHalfFov = (float)Math.tan(Math.toRadians(Math.max(30.0, Math.min(130.0, fovDeg)) * 0.5));
            float aspect = sw / Math.max(1.0F, (float)sh);
            boolean inFront = cz > 0.1F;
            float ndcX;
            float ndcY;
            if (inFront) {
               ndcX = cx / (cz * tanHalfFov * aspect);
               ndcY = cy / (cz * tanHalfFov);
            } else {
               float len = (float)Math.hypot(cx, cy);
               if (len < 0.001F) {
                  ndcX = 0.0F;
                  ndcY = -1.2F;
               } else {
                  ndcX = cx / len * 1.4F;
                  ndcY = -Math.abs(cy / len) - 0.6F;
               }
            }

            boolean onScreen = inFront && Math.abs(ndcX) <= 0.94F && Math.abs(ndcY) <= 0.9F;
            float screenX = sw * 0.5F + ndcX * (sw * 0.5F);
            float screenY = sh * 0.5F - ndcY * (sh * 0.5F);
            int marginX = 34;
            int marginY = 30;
            int pinX = Math.max(marginX, Math.min(sw - marginX, Math.round(screenX)));
            int pinY = Math.max(marginY, Math.min(sh - marginY, Math.round(screenY)));
            int bgCol = -871295454;
            int borderCol = HudRenderUtil.withAlpha(accent, 0.92F);
            String distText = distInt + "m";
            String dirIcon = onScreen ? "◆" : (pinX <= marginX + 2 ? "◀" : (pinX >= sw - marginX - 2 ? "▶" : (pinY <= marginY + 2 ? "▲" : "▼")));
            String pinLabel = dirIcon + " " + distText;
            int pw = tr.getWidth(pinLabel) + 12;
            int ph = 15;
            int bx = pinX - pw / 2;
            int by = pinY - ph / 2;
            HudRenderUtil.drawRoundedRect(ctx, bx, by, pw, ph, 5.0F, bgCol);
            HudRenderUtil.drawRoundedOutline(ctx, bx, by, pw, ph, 5.0F, borderCol);
            ctx.drawText(tr, pinLabel, bx + 6, by + 4, onScreen ? accent : -1, true);
            double targetYawDeg = Math.toDegrees(Math.atan2(-dx, dz));
            double relYaw = wrapDegrees(targetYawDeg - mc.player.getYaw());
            String compassArrow = relYaw < -28.0 ? "←" : (relYaw > 28.0 ? "→" : (Math.abs(relYaw) > 135.0 ? "↓" : "↑"));
            String coordStr = this.explicitY
               ? String.format("%d, %d, %d", Math.round(this.targetX), Math.round(this.targetY), Math.round(this.targetZ))
               : String.format("X:%d Z:%d", Math.round(this.targetX), Math.round(this.targetZ));
            String topText = compassArrow + " " + this.label + "  |  " + coordStr + "  |  " + distInt + "m";
            int topW = tr.getWidth(topText) + 18;
            int topH = 18;
            int topX = (sw - topW) / 2;
            int topY = 10;
            HudRenderUtil.drawFrostedPanel(ctx, topX, topY, topW, topH, 6.0F, accent, 0.95F);
            ctx.drawText(tr, topText, topX + 9, topY + 5, -854017, true);
         }
      }
   }

   private static double wrapDegrees(double deg) {
      double d = deg % 360.0;
      if (d >= 180.0) {
         d -= 360.0;
      }

      if (d < -180.0) {
         d += 360.0;
      }

      return d;
   }

   public static void sendClientMsg(MinecraftClient mc, String msg) {
      if (mc != null && mc.inGameHud != null && mc.inGameHud.getChatHud() != null) {
         mc.inGameHud.getChatHud().addMessage(Text.literal(msg));
      }
   }
}
