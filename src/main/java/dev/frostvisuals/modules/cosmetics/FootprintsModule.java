package dev.frostvisuals.modules.cosmetics;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.math.Vec3d;

public class FootprintsModule extends Module {
   public final NumberSetting lifetime = this.addSetting(new NumberSetting("Lifetime", "Seconds before footsteps fade out", 2.2, 0.6, 5.0, 0.2, "s"));
   public final NumberSetting size = this.addSetting(new NumberSetting("Scale", "Footprint ring/spark size", 1.0, 0.5, 2.0, 0.1, "x"));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Footprint glow color", -9505281, true));
   private final Deque<FootprintsModule.StepMark> steps = new ArrayDeque<>(48);
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();
   private double lastStepX = Double.NaN;
   private double lastStepZ = Double.NaN;
   private boolean leftFoot = true;

   public FootprintsModule() {
      super("Footprints", "Fading glowing ice/neon footsteps and rising frost sparks while running", Category.COSMETICS, false);
   }

   @Override
   public void onTick(MinecraftClient client) {
      if (this.isEnabled() && client.player != null && client.player.isOnGround()) {
         double px = client.player.getX();
         double py = client.player.getY();
         double pz = client.player.getZ();
         if (Double.isNaN(this.lastStepX) || Math.hypot(px - this.lastStepX, pz - this.lastStepZ) >= 0.72) {
            double yawRad = Math.toRadians(client.player.getYaw());
            double side = this.leftFoot ? 0.14 : -0.14;
            this.leftFoot = !this.leftFoot;
            double sx = px - Math.cos(yawRad) * side;
            double sz = pz - Math.sin(yawRad) * side;
            this.steps.addLast(new StepMark(sx, py + 0.03, sz, System.currentTimeMillis()));

            while (this.steps.size() > 36) {
               this.steps.removeFirst();
            }

            this.lastStepX = px;
            this.lastStepZ = pz;
         }
      }
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled() || this.steps.isEmpty()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null) {
         return;
      }
      long now = System.currentTimeMillis();
      float maxMs = this.lifetime.getFloat() * 1000.0F;
      float sc = this.size.getFloat();
      int col1 = this.color.getEffectiveColor();
      int col2 = this.color.isSyncTheme() ? ThemeManager.INSTANCE.getSecondaryAccentColor() : Render3DUtil.shiftHue(col1, 0.14F);
      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      Camera camera = mc.gameRenderer.getCamera();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      this.camBasis.update(camera);

      while (!this.steps.isEmpty() && (float)(now - this.steps.peekFirst().bornMs) / maxMs >= 1.0F) {
         this.steps.removeFirst();
      }
      if (this.steps.isEmpty()) {
         return;
      }

      // Pass 1: Dual-color gradient ripples
      for (StepMark m : this.steps) {
         float age = (float)(now - m.bornMs) / maxMs;
         if (age < 1.0F) {
            float fade = (1.0F - age) * (1.0F - age);
            float r = (0.14F + age * 0.12F) * sc;
            Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, m.x, m.y, m.z, r, 0.032F * sc, 16, age * 1.6F, col1, col2, fade * 0.88F);
         }
      }

      // Pass 2: Rising velvety frost wisps
      VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, false);
      if (spriteVc != null) {
         Entry entry = matrices.peek();
         for (StepMark m : this.steps) {
            float age = (float)(now - m.bornMs) / maxMs;
            if (age < 1.0F) {
               float fade = (1.0F - age) * (1.0F - age);
               TargetEspAtlas.emitWisp(
                  spriteVc, entry, this.camBasis,
                  (float)(m.x - camPos.x), (float)(m.y + 0.04 + age * 0.22 - camPos.y), (float)(m.z - camPos.z),
                  0.11F * sc * fade, Render3DUtil.brighten(col1, 0.45F), fade * 0.85F
               );
            }
         }
      }
   }

   private record StepMark(double x, double y, double z, long bornMs) {
   }
}
