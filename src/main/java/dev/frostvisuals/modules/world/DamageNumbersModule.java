package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.modules.hud.HudRenderUtil;
import dev.frostvisuals.render.Render3DUtil;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class DamageNumbersModule extends Module {
   public final NumberSetting scale = this.addSetting(new NumberSetting("Scale", "3D damage text size", 1.0, 0.5, 2.0, 0.1));
   public final NumberSetting riseHeight = this.addSetting(new NumberSetting("Rise Height", "How far numbers float upward", 1.15, 0.4, 2.5, 0.05));
   public final BooleanSetting highlightCrits = this.addSetting(new BooleanSetting("Golden Crits", "Colors critical hits in radiant gold", true));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Normal damage text color", -9505281, true));
   private static final long DISPLAY_DURATION_MS = 1500L;
   private final Matrix4f scratchMatrix = new Matrix4f();
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();

   public DamageNumbersModule() {
      super("Damage Numbers", "Displays floating 3D damage indicators above hit entities", Category.WORLD, true);
   }

   @Override
   public void onEnable() {
      RenderHooks.damageNumbersEnabled = true;
   }

   @Override
   public void onDisable() {
      RenderHooks.damageNumbersEnabled = false;
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world != null && mc.player != null) {
            List<TargetTracker.DamageEvent> events = TargetTracker.INSTANCE.getDamageEvents();
            if (!events.isEmpty()) {
               long now = System.currentTimeMillis();
               Camera camera = mc.gameRenderer.getCamera();
               this.camBasis.update(camera);
               Vec3d camPos = Render3DUtil.getCameraPos(ctx);
               MatrixStack matrices = ctx.matrices();
               VertexConsumerProvider consumers = ctx.consumers();
               TextRenderer tr = mc.textRenderer;
               float baseScale = 0.028F * this.scale.getFloat();
               float maxRise = this.riseHeight.getFloat();
               boolean goldCrits = this.highlightCrits.isEnabled();
               int effCol = this.color.getEffectiveColor();

               for (int i = 0; i < events.size(); i++) {
                  TargetTracker.DamageEvent ev = events.get(i);
                  long age = now - ev.timestamp();
                  if (age >= 0L && age <= 1500L) {
                     float t = (float)age / 1500.0F;
                     float inv = 1.0F - t;
                     float rise = (1.0F - inv * inv * inv) * maxRise;
                     float alpha = t < 0.65F ? 1.0F : Math.max(0.0F, 1.0F - (t - 0.65F) / 0.35F);
                     if (!(alpha <= 0.02F)) {
                        double driftX = Math.sin(ev.timestamp() * 0.017) * 0.22 * (1.0 - inv * inv);
                        double driftZ = Math.cos(ev.timestamp() * 0.013) * 0.22 * (1.0 - inv * inv);
                        double rx = ev.x() + driftX - camPos.x;
                        double ry = ev.y() + rise - camPos.y;
                        double rz = ev.z() + driftZ - camPos.z;
                        if (!this.camBasis.isBehind((float)rx, (float)ry, (float)rz, 0.5F)) {
                           float pop = t < 0.14F
                              ? 0.55F + 0.72F * (float)Math.sin((t / 0.14F) * Math.PI * 0.5)
                              : 1.27F - 0.27F * Math.min(1.0F, (t - 0.14F) / 0.22F);
                           float s = baseScale * pop * (ev.critical() ? 1.15F : 1.0F);
                           String text = formatDamage(ev.amount(), ev.critical());
                           int baseColor = ev.critical() && goldCrits ? 0xFFFFD84D : effCol;
                           int textCol = Render3DUtil.withAlpha(baseColor, alpha);
                           int bgPill = Render3DUtil.withAlpha(0xFF0E1420, alpha * 0.48F);
                           matrices.push();
                           matrices.translate(rx, ry, rz);
                           matrices.multiply(camera.getRotation());
                           matrices.scale(s, -s, s);
                           this.scratchMatrix.set(matrices.peek().getPositionMatrix());
                           float xOffset = -tr.getWidth(text) * 0.5F;
                           tr.draw(text, xOffset, 0.0F, textCol, true, this.scratchMatrix, consumers, TextLayerType.SEE_THROUGH, bgPill, 15728880);
                           Render3DUtil.markDrewText();
                           matrices.pop();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static String formatDamage(float amount, boolean crit) {
      String formatted = Math.abs(amount - Math.rint(amount)) < 0.08F ? "-" + Math.round(amount) : "-" + HudRenderUtil.formatTenths(amount);
      return crit ? formatted + " ★" : formatted;
   }
}
