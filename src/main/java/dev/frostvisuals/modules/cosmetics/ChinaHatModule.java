package dev.frostvisuals.modules.cosmetics;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.FriendsManager;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.render.Render3DUtil;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public class ChinaHatModule extends Module {
   public final NumberSetting radius = this.addSetting(new NumberSetting("Radius", "Cone brim radius", 0.56, 0.35, 0.9, 0.02));
   public final NumberSetting height = this.addSetting(new NumberSetting("Height", "Cone vertical height", 0.28, 0.15, 0.55, 0.02));
   public final NumberSetting opacity = this.addSetting(new NumberSetting("Opacity", "Hat translucency", 55.0, 15.0, 100.0, 5.0, "%"));
   public final BooleanSetting showOnFriends = this.addSetting(new BooleanSetting("Show on Friends", "Also renders hat on players in your Friends list", false));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Hat gradient color (syncs with theme accent)", -9505281, true));

   public ChinaHatModule() {
      super("China Hat", "Renders a glowing translucent conical hat above your head in 3rd person", Category.COSMETICS, false);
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
      float alpha = this.opacity.getFloat() / 100.0F;
      int col = this.color.getEffectiveColor();
      int col2 = this.color.isSyncTheme()
         ? dev.frostvisuals.core.ThemeManager.INSTANCE.getSecondaryAccentColor()
         : Render3DUtil.shiftHue(col, 0.14F);
      int baseCol = Render3DUtil.withAlpha(col, alpha * 0.85F);
      int tipCol = Render3DUtil.withAlpha(Render3DUtil.brighten(col2, 0.55F), alpha * 0.42F);
      float yawRad = (float)(System.currentTimeMillis() % 60000L / 1000.0 * 0.6);
      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);

      if (!mc.options.getPerspective().isFirstPerson()) {
         this.renderHatFor(matrices, consumers, camPos, mc.player, tickDelta, baseCol, tipCol, col, col2, alpha, yawRad);
      }
      if (this.showOnFriends.isEnabled()) {
         for (PlayerEntity other : mc.world.getPlayers()) {
            if (other != mc.player && other.isAlive() && !other.isRemoved()
               && FriendsManager.INSTANCE.isFriend(other)
               && mc.player.squaredDistanceTo(other) <= 2304.0) {
               this.renderHatFor(matrices, consumers, camPos, other, tickDelta, baseCol, tipCol, col, col2, alpha, yawRad);
            }
         }
      }
   }

   private void renderHatFor(
      MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, PlayerEntity player, float tickDelta,
      int baseCol, int tipCol, int col1, int col2, float alpha, float yawRad
   ) {
      Vec3d pos = Render3DUtil.lerpPos(player, tickDelta);
      double headTopY = pos.y + player.getHeight() + (player.isInSneakingPose() ? 0.01 : 0.04);
      float r = this.radius.getFloat();
      Render3DUtil.drawConicalHat(
         matrices, consumers, camPos, pos.x, headTopY, pos.z, r, this.height.getFloat(), 44, baseCol, tipCol, yawRad
      );
      Render3DUtil.drawGradientPolygonRing(
         matrices, consumers, camPos, pos.x, headTopY + 0.004, pos.z, r, 0.022F, 44, yawRad,
         Render3DUtil.brighten(col1, 0.35F), Render3DUtil.brighten(col2, 0.35F), Math.min(1.0F, alpha + 0.3F)
      );
   }
}
