package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.FriendsManager;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DUtil;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public class HitboxCustomizerModule extends Module {
   public final ModeSetting targets = this.addSetting(
      new ModeSetting("Targets", "Which entities receive custom hitboxes", "Players", List.of("Players", "Living", "All"))
   );
   public final BooleanSetting includeSelf = this.addSetting(new BooleanSetting("Include Self", "Render custom hitbox around yourself in 3rd person", false));
   public final BooleanSetting eyeLine = this.addSetting(new BooleanSetting("Eye Line & Look", "Shows eye-height ring and crisp look direction ray", true));
   public final BooleanSetting hurtFlash = this.addSetting(new BooleanSetting("Hurt Flash", "Flashes hitbox crimson when an entity takes damage", true));
   public final NumberSetting lineWidth = this.addSetting(new NumberSetting("Line Width", "Hitbox wireframe thickness", 2.0, 0.5, 5.0, 0.5));
   public final NumberSetting fillAlpha = this.addSetting(new NumberSetting("Fill Alpha", "Translucent inner box opacity", 16.0, 0.0, 70.0, 2.0, "%"));
   public final NumberSetting lineAlpha = this.addSetting(new NumberSetting("Line Alpha", "Wireframe outline opacity", 92.0, 10.0, 100.0, 5.0, "%"));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Hitbox color (syncs with theme accent)", -9505281, true));
   private static final double MAX_RANGE_SQ = 4096.0;
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();

   public HitboxCustomizerModule() {
      super("Hitbox Customizer", "Crisp glowing hitboxes with eye-level line, look ray, friend & hurt tint", Category.VISUALS, false);
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null || mc.player == null) {
         return;
      }
      float tickDelta = Render3DUtil.getTickDelta();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      this.camBasis.update(mc.gameRenderer.getCamera());
      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      int defaultCol = this.color.getEffectiveColor();
      float fAlpha = this.fillAlpha.getFloat() / 100.0F;
      float lAlpha = this.lineAlpha.getFloat() / 100.0F;
      float width = this.lineWidth.getFloat();
      String filter = this.targets.getValue();
      boolean playersOnly = "Players".equalsIgnoreCase(filter);
      boolean livingOnly = "Living".equalsIgnoreCase(filter);
      boolean allowSelf = this.includeSelf.isEnabled() && !mc.options.getPerspective().isFirstPerson();
      Iterable<? extends Entity> source = playersOnly ? mc.world.getPlayers() : mc.world.getEntities();

      for (Entity entity : source) {
         if (entity.isAlive()
            && !entity.isRemoved()
            && (entity != mc.player || allowSelf)
            && (!livingOnly || entity instanceof LivingEntity)
            && (!playersOnly || entity instanceof PlayerEntity)) {
            double lx = entity.lastRenderX + (entity.getX() - entity.lastRenderX) * tickDelta;
            double ly = entity.lastRenderY + (entity.getY() - entity.lastRenderY) * tickDelta;
            double lz = entity.lastRenderZ + (entity.getZ() - entity.lastRenderZ) * tickDelta;
            double dx = lx - camPos.x;
            double dy = ly - camPos.y;
            double dz = lz - camPos.z;
            if (dx * dx + dy * dy + dz * dz > MAX_RANGE_SQ || this.camBasis.isBehind((float)dx, (float)(dy + entity.getHeight() * 0.5), (float)dz, 1.5F)) {
               continue;
            }

            int baseCol = (entity instanceof PlayerEntity && FriendsManager.INSTANCE.isFriend(entity)) ? 0xFF5CF2B8 : defaultCol;
            if (this.hurtFlash.isEnabled() && entity instanceof LivingEntity liv && liv.hurtTime > 0) {
               float ht = Math.min(1.0F, liv.hurtTime / 10.0F);
               baseCol = ThemeManager.INSTANCE.lerpColor(baseCol, 0xFFFF2A48, ht * 0.9F);
            }

            int fillCol = Render3DUtil.withAlpha(baseCol, fAlpha);
            int lineCol = Render3DUtil.withAlpha(Render3DUtil.brighten(baseCol, 0.28F), lAlpha);
            Box box = entity.getBoundingBox();
            double ox = lx - entity.getX();
            double oy = ly - entity.getY();
            double oz = lz - entity.getZ();
            double minX = box.minX + ox;
            double minY = box.minY + oy;
            double minZ = box.minZ + oz;
            double maxX = box.maxX + ox;
            double maxY = box.maxY + oy;
            double maxZ = box.maxZ + oz;

            Render3DUtil.drawOutlinedBoxCoords(matrices, consumers, camPos, minX, minY, minZ, maxX, maxY, maxZ, fillCol, lineCol, width);

            if (this.eyeLine.isEnabled() && entity instanceof LivingEntity) {
               double eyeY = ly + entity.getStandingEyeHeight();
               int eyeCol = Render3DUtil.withAlpha(0xFFFF4D6A, lAlpha * 0.9F);
               Render3DUtil.drawLine(matrices, consumers, camPos, minX, eyeY, minZ, maxX, eyeY, minZ, eyeCol, eyeCol, Math.max(1.2F, width * 0.75F), false);
               Render3DUtil.drawLine(matrices, consumers, camPos, maxX, eyeY, minZ, maxX, eyeY, maxZ, eyeCol, eyeCol, Math.max(1.2F, width * 0.75F), false);
               Render3DUtil.drawLine(matrices, consumers, camPos, maxX, eyeY, maxZ, minX, eyeY, maxZ, eyeCol, eyeCol, Math.max(1.2F, width * 0.75F), false);
               Render3DUtil.drawLine(matrices, consumers, camPos, minX, eyeY, maxZ, minX, eyeY, minZ, eyeCol, eyeCol, Math.max(1.2F, width * 0.75F), false);

               Vec3d look = entity.getRotationVec(tickDelta);
               int rayCol = Render3DUtil.withAlpha(Render3DUtil.brighten(baseCol, 0.45F), lAlpha);
               Render3DUtil.drawLine(
                  matrices, consumers, camPos,
                  lx, eyeY, lz,
                  lx + look.x * 1.85, eyeY + look.y * 1.85, lz + look.z * 1.85,
                  rayCol, Render3DUtil.withAlpha(baseCol, 0.15F), Math.max(1.4F, width * 0.85F), false
               );
            }
         }
      }
   }
}
