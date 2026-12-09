package dev.frostvisuals.modules.cosmetics;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.FriendsManager;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.render.Render3DShapes;
import dev.frostvisuals.render.Render3DUtil;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public class WingsModule extends Module {
   public final ModeSetting style = this.addSetting(
      new ModeSetting("Style", "3D wing silhouette & geometry style", "Ice Crystal", List.of("Angel", "Demon", "Ice Crystal", "Neon Cyber"))
   );
   public final NumberSetting scale = this.addSetting(new NumberSetting("Scale", "Wing span multiplier", 1.0, 0.5, 1.8, 0.05, "x"));
   public final NumberSetting flapSpeed = this.addSetting(new NumberSetting("Speed", "Wing flap animation speed", 1.0, 0.2, 2.5, 0.1, "x"));
   public final BooleanSetting firstPerson = this.addSetting(new BooleanSetting("First Person", "Show wing tips in first-person view", false));
   public final BooleanSetting showOnFriends = this.addSetting(new BooleanSetting("Show on Friends", "Also renders wings on players in your Friends list", false));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Wing glow color", -9505281, true));

   public WingsModule() {
      super("Wings", "Animated glowing 3D wings behind your back (Angel, Demon, Ice, Neon)", Category.COSMETICS, false);
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && mc.world != null) {
            float tickDelta = Render3DUtil.getTickDelta();
            Vec3d camPos = Render3DUtil.getCameraPos(ctx);
            double timeSec = System.currentTimeMillis() % 1000000L / 1000.0 * this.flapSpeed.getValue();
            if (this.firstPerson.isEnabled() || !mc.options.getPerspective().isFirstPerson()) {
               this.renderWingsForPlayer(ctx, mc.player, camPos, tickDelta, timeSec);
            }
            if (this.showOnFriends.isEnabled()) {
               for (PlayerEntity other : mc.world.getPlayers()) {
                  if (other != mc.player && other.isAlive() && !other.isRemoved()
                     && FriendsManager.INSTANCE.isFriend(other)
                     && mc.player.squaredDistanceTo(other) <= 2304.0) {
                     this.renderWingsForPlayer(ctx, other, camPos, tickDelta, timeSec);
                  }
               }
            }
         }
      }
   }

   private void renderWingsForPlayer(WorldRenderContext ctx, PlayerEntity player, Vec3d camPos, float tickDelta, double timeSec) {
      Vec3d pos = Render3DUtil.lerpPos(player, tickDelta);
      float bodyYawDeg = player.lastBodyYaw + (player.bodyYaw - player.lastBodyYaw) * tickDelta;
      double yawRad = Math.toRadians(bodyYawDeg);
      float fwdX = (float)(-Math.sin(yawRad));
      float fwdZ = (float)Math.cos(yawRad);
      float rightX = (float)(-Math.cos(yawRad));
      float rightZ = (float)(-Math.sin(yawRad));
      float airBoost = player.isOnGround() && !player.isGliding() ? 0.0F : 0.35F;
      float flap = (float)Math.sin(timeSec * (2.6 + airBoost * 4.5)) * (0.24F + airBoost * 0.22F);
      float s = this.scale.getFloat() * (1.0F + airBoost * 0.25F);
      float rootX = (float)(pos.x - camPos.x) - fwdX * 0.16F;
      float rootY = (float)(pos.y + player.getHeight() * 0.66 - camPos.y);
      float rootZ = (float)(pos.z - camPos.z) - fwdZ * 0.16F;
      int col = this.color.getEffectiveColor();
      String styleVal = this.style.getValue();

      int tipCol = switch (styleVal) {
         case "Angel" -> -1;
         case "Demon" -> -50596;
         case "Neon Cyber" -> Render3DUtil.shiftHue(col, 0.18F);
         default -> Render3DUtil.brighten(col, 0.55F);
      };
      VertexConsumerProvider consumers = ctx.consumers();
      VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
      Render3DUtil.markDrewLightning();
      Entry entry = ctx.matrices().peek();
      boolean isDemon = "Demon".equals(styleVal);
      boolean isNeon = "Neon Cyber".equals(styleVal);

      int feathers = switch (styleVal) {
         case "Angel" -> 7;
         case "Demon" -> 5;
         case "Neon Cyber" -> 4;
         default -> 6;
      };

      for (int side = -1; side <= 1; side += 2) {
         float sx = rootX + rightX * (side * 0.08F);
         float sy = rootY;
         float sz = rootZ + rightZ * (side * 0.08F);
         float prevTipX = sx;
         float prevTipY = rootY;
         float prevTipZ = sz;

         for (int f = 0; f < feathers; f++) {
            float frac = (float)f / Math.max(1, feathers - 1);
            float span = (0.38F + 0.78F * (float)Math.sin(frac * Math.PI * 0.85 + 0.25)) * s;
            float sweepBack = (0.28F + 0.45F * frac + flap * (0.4F + frac * 0.6F)) * s;
            float liftY = (0.48F - frac * 0.85F + flap * 0.18F) * s;
            if (isDemon && f == 0) {
               liftY += 0.28F * s;
            }

            if (isNeon) {
               span *= 1.15F - frac * 0.25F;
            }

            float tx = sx + rightX * (side * span) - fwdX * sweepBack;
            float ty = sy + liftY;
            float tz = sz + rightZ * (side * span) - fwdZ * sweepBack;
            if (f > 0) {
               int fillRoot = Render3DUtil.withAlpha(col, 0.42F);
               int fillTip = Render3DUtil.withAlpha(tipCol, 0.22F);
               emitDoubleQuad(
                  vc,
                  entry,
                  sx,
                  sy,
                  sz,
                  fillRoot,
                  prevTipX,
                  prevTipY,
                  prevTipZ,
                  fillTip,
                  tx,
                  ty,
                  tz,
                  fillTip,
                  sx,
                  sy - 0.14F * s,
                  sz,
                  Render3DUtil.withAlpha(col, 0.18F)
               );
            }

            Render3DShapes.emitGlowBeam(vc, entry, sx, sy, sz, tx, ty, tz, 0.024F * s, f == 0 ? tipCol : col, 0.88F);
            prevTipX = tx;
            prevTipY = ty;
            prevTipZ = tz;
         }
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
