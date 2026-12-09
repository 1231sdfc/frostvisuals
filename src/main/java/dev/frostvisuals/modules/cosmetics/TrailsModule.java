package dev.frostvisuals.modules.cosmetics;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import java.util.ArrayDeque;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.math.Vec3d;

public class TrailsModule extends Module {
   public final ModeSetting mode = this.addSetting(new ModeSetting("Mode", "Trail visual style", "Ribbon", List.of("Ribbon", "Orbs")));
   public final NumberSetting length = this.addSetting(new NumberSetting("Length", "Trail fade duration", 1.15, 0.3, 3.0, 0.1, "s"));
   public final NumberSetting width = this.addSetting(new NumberSetting("Width", "Ribbon width or orb size", 0.24, 0.08, 0.55, 0.02));
   public final BooleanSetting firstPerson = this.addSetting(new BooleanSetting("First Person", "Show trail while in first person view", false));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Trail color (syncs with theme accent)", -9505281, true));
   private static final int MAX_NODES = 192;
   private final ArrayDeque<TrailsModule.TrailNode> nodes = new ArrayDeque<>(128);
   private final float[] relX = new float[MAX_NODES];
   private final float[] relY = new float[MAX_NODES];
   private final float[] relZ = new float[MAX_NODES];
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();

   public TrailsModule() {
      super("Trails", "Leaves a smooth dual-glow luminous ribbon or plasma orbs trail when moving", Category.COSMETICS, true);
   }

   @Override
   public void onDisable() {
      this.nodes.clear();
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || mc.world == null) {
         this.nodes.clear();
         return;
      }
      if (mc.options.getPerspective().isFirstPerson() && !this.firstPerson.isEnabled()) {
         if (!this.nodes.isEmpty()) {
            this.nodes.clear();
         }
         return;
      }

      long now = System.currentTimeMillis();
      long ttlMs = Math.round(this.length.getValue() * 1000.0);
      float tickDelta = Render3DUtil.getTickDelta();
      double px = mc.player.lastRenderX + (mc.player.getX() - mc.player.lastRenderX) * tickDelta;
      double py = mc.player.lastRenderY + (mc.player.getY() - mc.player.lastRenderY) * tickDelta + 0.16;
      double pz = mc.player.lastRenderZ + (mc.player.getZ() - mc.player.lastRenderZ) * tickDelta;
      TrailNode tail = this.nodes.peekLast();
      if (tail == null || distSq(tail.x, tail.y, tail.z, px, py, pz) > 0.0025) {
         if (this.nodes.size() >= MAX_NODES) {
            this.nodes.removeFirst();
         }
         this.nodes.addLast(new TrailNode(px, py, pz, now));
      }

      while (!this.nodes.isEmpty() && now - this.nodes.peekFirst().timeMs > ttlMs) {
         this.nodes.removeFirst();
      }

      int count = this.nodes.size();
      if (count < 2) {
         return;
      }

      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      Camera camera = mc.gameRenderer.getCamera();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      int col1 = this.color.getEffectiveColor();
      int col2 = this.color.isSyncTheme() ? ThemeManager.INSTANCE.getSecondaryAccentColor() : Render3DUtil.shiftHue(col1, 0.14F);
      float w = this.width.getFloat();

      if ("Orbs".equalsIgnoreCase(this.mode.getValue())) {
         this.camBasis.update(camera);
         VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, false);
         Entry entry = matrices.peek();
         int step = Math.max(1, count / 28);
         int idx = 0;
         for (TrailNode node : this.nodes) {
            if (idx % step == 0) {
               float ageFrac = (float)(now - node.timeMs) / (float)ttlMs;
               float life = Math.max(0.0F, 1.0F - ageFrac);
               int c = ThemeManager.INSTANCE.lerpColor(col2, col1, life);
               float bx = (float)(node.x - camPos.x);
               float by = (float)(node.y - camPos.y);
               float bz = (float)(node.z - camPos.z);
               if (spriteVc != null) {
                  TargetEspAtlas.emitGlowOrb(spriteVc, entry, this.camBasis, bx, by, bz, w * (0.55F + 0.75F * life), c, life * life * 0.72F);
                  TargetEspAtlas.emitWisp(spriteVc, entry, this.camBasis, bx, by, bz, w * (0.35F + 0.45F * life), Render3DUtil.brighten(c, 0.45F), life * 0.9F);
               }
            }
            idx++;
         }
      } else {
         int n = 0;
         for (TrailNode node : this.nodes) {
            if (n >= MAX_NODES) {
               break;
            }
            this.relX[n] = (float)(node.x - camPos.x);
            this.relY[n] = (float)(node.y - camPos.y);
            this.relZ[n] = (float)(node.z - camPos.z);
            n++;
         }

         // Dual-layer glowing ribbon: soft wide outer aura + bright crisp inner core spine
         Render3DUtil.drawRibbonTrailRelative(matrices, consumers, this.relX, this.relY, this.relZ, n, 0.03F, w * 1.45F, col2, 0.34F, true);
         Render3DUtil.drawRibbonTrailRelative(matrices, consumers, this.relX, this.relY, this.relZ, n, 0.015F, w * 0.78F, Render3DUtil.brighten(col1, 0.32F), 0.92F, true);

         // Subtle trailing glow motes along the ribbon
         VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, false);
         if (spriteVc != null && n > 6) {
            this.camBasis.update(camera);
            Entry entry = matrices.peek();
            int step = Math.max(4, n / 8);
            for (int i = step; i < n; i += step) {
               float frac = (float)i / (n - 1);
               int c = ThemeManager.INSTANCE.lerpColor(col2, col1, frac);
               TargetEspAtlas.emitWisp(spriteVc, entry, this.camBasis, this.relX[i], this.relY[i] + 0.04F, this.relZ[i], 0.09F * frac, Render3DUtil.brighten(c, 0.5F), frac * 0.85F);
            }
         }
      }
   }

   private static double distSq(double x1, double y1, double z1, double x2, double y2, double z2) {
      double dx = x1 - x2;
      double dy = y1 - y2;
      double dz = z1 - z2;
      return dx * dx + dy * dy + dz * dz;
   }

   private static final class TrailNode {
      final double x;
      final double y;
      final double z;
      final long timeMs;

      TrailNode(double x, double y, double z, long timeMs) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.timeMs = timeMs;
      }
   }
}
