package dev.frostvisuals.modules.cosmetics;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.math.Vec3d;

public class JumpCirclesModule extends Module {
   public final ModeSetting mode = this.addSetting(new ModeSetting("Mode", "Circle geometry style", "Double", List.of("Ring", "Hexagon", "Double")));
   public final NumberSetting radius = this.addSetting(new NumberSetting("Radius", "Maximum expanded radius", 1.3, 0.5, 2.5, 0.05));
   public final NumberSetting fadeDuration = this.addSetting(new NumberSetting("Fade Duration", "Time until circle fades out", 1.15, 0.4, 2.5, 0.1, "s"));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Circle color (syncs with theme accent)", -9505281, true));
   private final List<JumpCirclesModule.JumpCircle> circles = new ArrayList<>(12);
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();

   public JumpCirclesModule() {
      super("Jump Circles", "Spawns dual-gradient shockwave rings & rising frost sparks when jumping", Category.COSMETICS, true);
      TargetTracker.INSTANCE.addJumpListener(this::onPlayerJump);
   }

   private void onPlayerJump(ClientPlayerEntity player) {
      if (this.isEnabled() && player != null) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (player == mc.player) {
            synchronized (this.circles) {
               if (this.circles.size() >= 12) {
                  this.circles.remove(0);
               }
               this.circles.add(new JumpCircle(player.getX(), player.getY() + 0.025, player.getZ(), System.currentTimeMillis()));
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
         synchronized (this.circles) {
            this.circles.clear();
         }
         return;
      }

      synchronized (this.circles) {
         if (this.circles.isEmpty()) {
            return;
         }
         long now = System.currentTimeMillis();
         long ttlMs = Math.round(this.fadeDuration.getValue() * 1000.0);
         float maxR = this.radius.getFloat();
         int col1 = this.color.getEffectiveColor();
         int col2 = this.color.isSyncTheme() ? ThemeManager.INSTANCE.getSecondaryAccentColor() : Render3DUtil.shiftHue(col1, 0.14F);
         String style = this.mode.getValue();
         MatrixStack matrices = ctx.matrices();
         VertexConsumerProvider consumers = ctx.consumers();
         Vec3d camPos = Render3DUtil.getCameraPos(ctx);

         for (int i = this.circles.size() - 1; i >= 0; i--) {
            if (now - this.circles.get(i).createdMs() >= ttlMs) {
               this.circles.remove(i);
            }
         }
         if (this.circles.isEmpty()) {
            return;
         }

         // Pass 1: Dual-color gradient expanding rings
         for (JumpCircle c : this.circles) {
            float t = (float)(now - c.createdMs()) / (float)ttlMs;
            float inv = 1.0F - t;
            float eased = 1.0F - inv * inv * inv;
            float r = 0.16F + (maxR - 0.16F) * eased;
            float alpha = inv * (float)Math.sqrt(inv) * 0.94F;
            float rot = t * 1.6F;

            if ("Hexagon".equalsIgnoreCase(style)) {
               Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, c.x(), c.y(), c.z(), r, 0.068F, 6, rot, col1, col2, alpha);
               Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, c.x(), c.y(), c.z(), r * 0.78F, 0.032F, 6, -rot * 0.7F, Render3DUtil.brighten(col2, 0.45F), col1, alpha * 0.62F);
            } else if ("Double".equalsIgnoreCase(style)) {
               Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, c.x(), c.y(), c.z(), r, 0.062F, 36, rot, col1, col2, alpha);
               float innerT = Math.max(0.0F, Math.min(1.0F, t * 1.15F - 0.08F));
               float innerInv = 1.0F - innerT;
               float innerR = 0.12F + (maxR * 0.68F - 0.12F) * (1.0F - innerInv * innerInv * innerInv);
               Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, c.x(), c.y() + 0.01, c.z(), innerR, 0.044F, 32, -rot * 1.2F, Render3DUtil.brighten(col2, 0.45F), col1, alpha * 0.78F);
            } else {
               Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, c.x(), c.y(), c.z(), r, 0.072F, 36, rot, col1, col2, alpha);
            }
         }

         // Pass 2: Soft additive bloom ring + rising frost sparks
         VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, false);
         if (spriteVc != null) {
            this.camBasis.update(mc.gameRenderer.getCamera());
            Entry entry = matrices.peek();
            for (JumpCircle c : this.circles) {
               float t = (float)(now - c.createdMs()) / (float)ttlMs;
               float inv = 1.0F - t;
               float eased = 1.0F - inv * inv * inv;
               float r = 0.16F + (maxR - 0.16F) * eased;
               float alpha = inv * (float)Math.sqrt(inv);
               float bx = (float)(c.x() - camPos.x);
               float by = (float)(c.y() + 0.01 - camPos.y);
               float bz = (float)(c.z() - camPos.z);

               int s1 = Render3DUtil.withAlpha(col1, alpha * 0.42F);
               int s2 = Render3DUtil.withAlpha(col2, alpha * 0.42F);
               TargetEspAtlas.emitHorizontalSprite(
                  spriteVc, entry, bx, by, bz, r * 1.32F, t * 1.4F, s1, s2, s1, s2,
                  TargetEspAtlas.RING_U1, TargetEspAtlas.RING_V1, TargetEspAtlas.RING_U2, TargetEspAtlas.RING_V2
               );

               for (int k = 0; k < 6; k++) {
                  double ang = t * 2.2 + (Math.PI * 2) * k / 6.0;
                  float sr = r * 0.92F;
                  float sy = by + 0.04F + eased * 0.55F + (k % 2) * 0.08F;
                  int sc = k % 2 == 0 ? Render3DUtil.brighten(col1, 0.45F) : Render3DUtil.brighten(col2, 0.45F);
                  TargetEspAtlas.emitWisp(spriteVc, entry, this.camBasis, bx + (float)Math.cos(ang) * sr, sy, bz + (float)Math.sin(ang) * sr, 0.11F * inv, sc, alpha * 0.85F);
               }
            }
         }
      }
   }

   private record JumpCircle(double x, double y, double z, long createdMs) {
   }
}
