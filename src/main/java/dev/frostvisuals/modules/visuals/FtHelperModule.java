package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.hud.HudRenderUtil;
import dev.frostvisuals.render.Render3DUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class FtHelperModule extends Module {
   public final BooleanSetting showZones = this.addSetting(new BooleanSetting("3D Zone Preview", "Shows 3D box/radius preview for held FunTime items", true));
   public final BooleanSetting trapBox = this.addSetting(new BooleanSetting("Trap Box", "5x5 / 7x7 bounding box preview for Traps", true));
   public final BooleanSetting plastWall = this.addSetting(new BooleanSetting("Plast Preview", "5x5 vertical wall or horizontal floor preview", true));
   public final BooleanSetting radiusRings = this.addSetting(
      new BooleanSetting("Radius Rings", "Glowing 10-block radius preview for Desorientation & Dust", true)
   );
   public final BooleanSetting drillPreview = this.addSetting(new BooleanSetting("Drill 3x3", "Highlights 3x3 mining area under crosshair", true));
   public final BooleanSetting allPickaxes = this.addSetting(new BooleanSetting("All Pickaxes", "Show 3x3 drill preview for any pickaxe", false));
   public final BooleanSetting timersHud = this.addSetting(new BooleanSetting("Timers HUD", "Displays active zone countdown bars on screen", true));
   public final BooleanSetting worldTimers = this.addSetting(new BooleanSetting("3D Timers", "Displays floating countdown above triggered zones in 3D", true));
   public final BooleanSetting naturalColors = this.addSetting(new BooleanSetting("Item Colors", "Uses distinct colors per item (off = Theme accent)", true));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Custom zone color when Item Colors is off", -9505281, true));
   public final ActionSetting testTimerBtn = this.addSetting(new ActionSetting("Preview Timer", "Test Zone Timer", this::spawnTestTimer));
   private final List<FtHelperModule.ActiveZoneTimer> activeTimers = new ArrayList<>(8);
   private final Matrix4f scratchMat = new Matrix4f();
   private FtHelperZones.FtItemKind prevMainKind = FtHelperZones.FtItemKind.NONE;
   private int prevMainCount = 0;
   private FtHelperZones.FtItemKind prevOffKind = FtHelperZones.FtItemKind.NONE;
   private int prevOffCount = 0;

   public FtHelperModule() {
      super("FT Helper", "Visual 3D zone previews (Traps, Plast, Desorientation, 3x3 Drill) & countdown timers", Category.VISUALS, false);
   }

   @Override
   public void onDisable() {
      this.activeTimers.clear();
   }

   @Override
   public void onTick(MinecraftClient mc) {
      if (this.isEnabled() && mc != null && mc.player != null && mc.world != null) {
         long now = System.currentTimeMillis();
         for (int i = this.activeTimers.size() - 1; i >= 0; i--) {
            FtHelperModule.ActiveZoneTimer t = this.activeTimers.get(i);
            if (now - t.startMs >= t.durationMs) {
               this.activeTimers.remove(i);
            }
         }
         boolean using = mc.options.useKey.isPressed();
         ItemStack main = mc.player.getMainHandStack();
         ItemStack off = mc.player.getOffHandStack();
         FtHelperZones.FtItemKind curMainKind = FtHelperZones.identify(main, false);
         int curMainCount = main.getCount();
         if (using
            && this.prevMainKind != FtHelperZones.FtItemKind.NONE
            && this.prevMainKind.durationSec > 0
            && (curMainKind != this.prevMainKind || curMainCount < this.prevMainCount)) {
            this.triggerZoneTimer(mc, this.prevMainKind);
         }

         this.prevMainKind = curMainKind;
         this.prevMainCount = curMainCount;
         FtHelperZones.FtItemKind curOffKind = FtHelperZones.identify(off, false);
         int curOffCount = off.getCount();
         if (using
            && this.prevOffKind != FtHelperZones.FtItemKind.NONE
            && this.prevOffKind.durationSec > 0
            && (curOffKind != this.prevOffKind || curOffCount < this.prevOffCount)) {
            this.triggerZoneTimer(mc, this.prevOffKind);
         }

         this.prevOffKind = curOffKind;
         this.prevOffCount = curOffCount;
      }
   }

   private void triggerZoneTimer(MinecraftClient mc, FtHelperZones.FtItemKind kind) {
      if (mc != null && mc.player != null && kind.durationSec > 0) {
         long now = System.currentTimeMillis();
         int col = this.naturalColors.isEnabled() ? kind.accentColor : this.color.getEffectiveColor();
         if (this.activeTimers.size() >= 6) {
            this.activeTimers.remove(0);
         }

         this.activeTimers
            .add(
               new FtHelperModule.ActiveZoneTimer(
                  kind.displayName, mc.player.getX(), mc.player.getY(), mc.player.getZ(), kind.radius, col, now, kind.durationSec * 1000L
               )
            );
      }
   }

   private void spawnTestTimer() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.player != null) {
         this.triggerZoneTimer(mc, FtHelperZones.FtItemKind.TRAP);
      }
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && mc.world != null) {
            MatrixStack matrices = ctx.matrices();
            VertexConsumerProvider consumers = ctx.consumers();
            Vec3d camPos = Render3DUtil.getCameraPos(ctx);
            if (this.showZones.isEnabled()) {
               FtHelperZones.FtItemKind kind = FtHelperZones.identify(mc.player.getMainHandStack(), this.allPickaxes.isEnabled());
               if (kind == FtHelperZones.FtItemKind.NONE) {
                  kind = FtHelperZones.identify(mc.player.getOffHandStack(), false);
               }

               if (kind != FtHelperZones.FtItemKind.NONE) {
                  FtHelperZones.renderZonePreview(
                     matrices,
                     consumers,
                     camPos,
                     mc,
                     kind,
                     this.color.getEffectiveColor(),
                     this.naturalColors.isEnabled(),
                     this.trapBox.isEnabled(),
                     this.plastWall.isEnabled(),
                     this.radiusRings.isEnabled(),
                     this.drillPreview.isEnabled()
                  );
               }
            }

            if (this.worldTimers.isEnabled() && !this.activeTimers.isEmpty()) {
               long now = System.currentTimeMillis();
               Camera camera = mc.gameRenderer.getCamera();
               TextRenderer tr = mc.textRenderer;

               for (int i = 0; i < this.activeTimers.size(); i++) {
                  FtHelperModule.ActiveZoneTimer t = this.activeTimers.get(i);
                  long remMs = t.durationMs - (now - t.startMs);
                  if (remMs > 0L) {
                     String text = t.label + "  " + HudRenderUtil.formatTenths(remMs / 1000.0F) + "s";
                     matrices.push();
                     matrices.translate(t.x - camPos.x, t.y + 2.35 - camPos.y, t.z - camPos.z);
                     matrices.multiply(camera.getRotation());
                     float s = 0.026F;
                     matrices.scale(s, -s, s);
                     this.scratchMat.set(matrices.peek().getPositionMatrix());
                     float xOff = -tr.getWidth(text) * 0.5F;
                     tr.draw(text, xOff, 0.0F, t.color, true, this.scratchMat, consumers, TextLayerType.SEE_THROUGH, -2012409574, 15728880);
                     Render3DUtil.markDrewText();
                     matrices.pop();
                  }
               }
            }
         }
      }
   }

   public void renderHudTimers(DrawContext ctx) {
      if (this.isEnabled() && this.timersHud.isEnabled() && !this.activeTimers.isEmpty()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null && mc.player != null && !mc.options.hudHidden) {
            long now = System.currentTimeMillis();
            TextRenderer tr = mc.textRenderer;
            int sw = ctx.getScaledWindowWidth();
            int y = 38;

            for (int i = 0; i < this.activeTimers.size(); i++) {
               FtHelperModule.ActiveZoneTimer t = this.activeTimers.get(i);
               long remMs = t.durationMs - (now - t.startMs);
               if (remMs > 0L) {
                  float frac = Math.max(0.0F, Math.min(1.0F, (float)remMs / (float)t.durationMs));
                  String timeStr = String.format(Locale.ROOT, "%.1fs", remMs / 1000.0);
                  float labelW = HudRenderUtil.getTextWidth(tr, t.label);
                  float timeW = HudRenderUtil.getTextWidth(tr, timeStr);
                  int w = Math.max(118, Math.round(labelW + timeW + 24));
                  int h = 22;
                  int x = (sw - w) / 2;
                  int endCol = ThemeManager.INSTANCE.lerpColor(t.color, 0xFFFFFFFF, 0.35F);
                  HudRenderUtil.drawFrostedPanel(ctx, x, y, w, h, 7.0F, t.color, 0.94F);
                  HudRenderUtil.drawText(ctx, tr, t.label, x + 7.0F, y + 4.5F, -788225, false);
                  HudRenderUtil.drawText(ctx, tr, timeStr, x + w - 7.0F - timeW, y + 4.5F, t.color, false);
                  HudRenderUtil.drawProgressBar(
                     ctx, x + 6.0F, y + h - 5.0F, w - 12.0F, 2.5F, 1.25F, frac,
                     0x55121824, t.color, endCol, HudRenderUtil.withAlpha(t.color, 0.35F)
                  );
                  y += h + 4;
               }
            }
         }
      }
   }

   private static final class ActiveZoneTimer {
      final String label;
      final double x;
      final double y;
      final double z;
      final float radius;
      final int color;
      final long startMs;
      final long durationMs;

      ActiveZoneTimer(String label, double x, double y, double z, float radius, int color, long startMs, long durationMs) {
         this.label = label;
         this.x = x;
         this.y = y;
         this.z = z;
         this.radius = radius;
         this.color = color;
         this.startMs = startMs;
         this.durationMs = durationMs;
      }
   }
}
