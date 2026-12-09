package dev.frostvisuals.modules.cosmetics;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.FriendsManager;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public class HaloModule extends Module {
   public final NumberSetting radius = this.addSetting(new NumberSetting("Radius", "Halo ring radius", 0.42, 0.2, 0.8, 0.02));
   public final NumberSetting heightOffset = this.addSetting(new NumberSetting("Height", "Height above player head", 0.24, 0.05, 0.6, 0.02));
   public final BooleanSetting showOnFriends = this.addSetting(new BooleanSetting("Show on Friends", "Also renders halo above friends in your Friends list", false));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Halo glow color (syncs with theme accent)", -9505281, true));
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();

   public HaloModule() {
      super("Halo", "Floats a glowing rotating halo above your head in 3rd person", Category.COSMETICS, false);
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || mc.world == null) {
         return;
      }
      float tickDelta = Render3DUtil.getTickDelta();
      double timeSec = System.currentTimeMillis() % 100000L / 1000.0;
      Camera camera = mc.gameRenderer.getCamera();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      this.camBasis.update(camera);

      if (!mc.options.getPerspective().isFirstPerson()) {
         this.renderHaloFor(ctx, mc.player, camPos, tickDelta, timeSec);
      }
      if (this.showOnFriends.isEnabled()) {
         for (PlayerEntity other : mc.world.getPlayers()) {
            if (other != mc.player && other.isAlive() && !other.isRemoved()
               && FriendsManager.INSTANCE.isFriend(other)
               && mc.player.squaredDistanceTo(other) <= 2304.0) {
               this.renderHaloFor(ctx, other, camPos, tickDelta, timeSec);
            }
         }
      }
   }

   private void renderHaloFor(WorldRenderContext ctx, PlayerEntity player, Vec3d camPos, float tickDelta, double timeSec) {
      Vec3d pos = Render3DUtil.lerpPos(player, tickDelta);
      double bob = Math.sin(timeSec * 2.5) * 0.035;
      double haloY = pos.y + player.getHeight() + this.heightOffset.getValue() + bob;
      float r = this.radius.getFloat();
      int col = this.color.getEffectiveColor();
      int col2 = this.color.isSyncTheme() ? ThemeManager.INSTANCE.getSecondaryAccentColor() : Render3DUtil.shiftHue(col, 0.14F);
      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, pos.x, haloY, pos.z, r, 0.048F, 32, (float)(timeSec * 1.2), col, col2, 0.96F);
      Render3DUtil.drawGradientPolygonRing(
         matrices, consumers, camPos, pos.x, haloY + 0.015, pos.z, r * 0.84F, 0.022F, 26, (float)(-timeSec * 1.6),
         Render3DUtil.brighten(col2, 0.55F), Render3DUtil.brighten(col, 0.45F), 0.72F
      );
      int orbCol = Render3DUtil.brighten(col, 0.5F);
      VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, false);
      if (spriteVc != null) {
         Entry entry = matrices.peek();
         float by = (float)(haloY - camPos.y);
         for (int i = 0; i < 4; i++) {
            double ang = timeSec * 2.4 + (Math.PI * 2) * i / 4.0;
            float ox = (float)(pos.x + Math.cos(ang) * r - camPos.x);
            float oz = (float)(pos.z + Math.sin(ang) * r - camPos.z);
            int c = i % 2 == 0 ? orbCol : Render3DUtil.brighten(col2, 0.5F);
            TargetEspAtlas.emitWisp(spriteVc, entry, this.camBasis, ox, by, oz, 0.14F, c, 0.94F);
            if (i % 2 == 0) {
               TargetEspAtlas.emitStarFlare(spriteVc, entry, this.camBasis, ox, by + 0.02F, oz, 0.12F, (float)(timeSec * 3.0 + i), 0xFFFFFFFF, 0.72F);
            }
         }
      }
   }
}
