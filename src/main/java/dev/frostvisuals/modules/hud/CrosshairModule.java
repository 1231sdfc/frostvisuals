package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.gui.GuiRenderUtil;
import dev.frostvisuals.gui.SmoothShapeRenderer;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;

public class CrosshairModule extends HudModule {
   private final ModeSetting shape = this.addSetting(
      new ModeSetting("Shape", "Crosshair geometry style", "Cross", List.of("Cross", "Dot", "Circle", "Corners"))
   );
   private final BooleanSetting hideVanilla = this.addSetting(new BooleanSetting("Hide Vanilla", true));
   private final BooleanSetting dynamic = this.addSetting(new BooleanSetting("Dynamic", true));
   private final BooleanSetting targetHighlight = this.addSetting(new BooleanSetting("Target Highlight", true));
   private final BooleanSetting centerDot = this.addSetting(new BooleanSetting("Center Dot", true));
   private final BooleanSetting cooldownIndicator = this.addSetting(new BooleanSetting("Cooldown Bar", true));
   private final NumberSetting gap = this.addSetting(new NumberSetting("Gap", 3.5, 0.0, 12.0, 0.5));
   private final NumberSetting length = this.addSetting(new NumberSetting("Length", 6.0, 2.0, 16.0, 0.5));
   private final NumberSetting thickness = this.addSetting(new NumberSetting("Thickness", 1.5, 1.0, 4.0, 0.5));
   private final BooleanSetting outline = this.addSetting(new BooleanSetting("Outline", true));
   private final ColorSetting color = this.addSetting(new ColorSetting("Color", -9505281, true));
   private final long[] lastFrameNanos = new long[1];
   private float dynamicSpread = 0.0F;
   private float aimLerp = 0.0F;

   public CrosshairModule() {
      super("Crosshair", "Smooth dynamic crosshair with shapes, enemy highlight & attack cooldown", false, 0.0F, 0.0F, 32.0F, 32.0F);
      this.hideVanilla.onChange(v -> this.syncHook());
      this.centerDot.setVisibility(() -> !this.shape.is("Dot"));
      this.gap.setVisibility(() -> !this.shape.is("Dot"));
      this.length.setVisibility(() -> this.shape.is("Cross") || this.shape.is("Corners"));
   }

   @Override
   public boolean isDraggable() {
      return false;
   }

   @Override
   public void onEnable() {
      this.syncHook();
   }

   @Override
   public void onDisable() {
      RenderHooks.customCrosshair = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.syncHook();
   }

   private void syncHook() {
      RenderHooks.customCrosshair = this.isEnabled() && this.hideVanilla.isEnabled();
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      float dt = frameDeltaSeconds(this.lastFrameNanos);
      float targetSpread = 0.0F;
      if (this.dynamic.isEnabled() && mc.player != null) {
         double speed = Math.hypot(mc.player.getVelocity().x, mc.player.getVelocity().z);
         targetSpread = (float)Math.min(5.0, speed * 14.0);
         if (!mc.player.isOnGround()) {
            targetSpread += 2.0F;
         }

         if (mc.player.isSneaking()) {
            targetSpread *= 0.45F;
         }

         float cd = 1.0F - mc.player.getAttackCooldownProgress(tickDelta);
         if (cd > 0.05F) {
            targetSpread += cd * 3.5F;
         }
      }

      this.dynamicSpread = this.dynamicSpread + (targetSpread - this.dynamicSpread) * Math.min(1.0F, dt * 16.0F);
      int sw = context.getScaledWindowWidth();
      int sh = context.getScaledWindowHeight();
      int cx = sw / 2;
      int cy = sh / 2;
      boolean aimingAtEnemy = this.targetHighlight.isEnabled() && mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity;
      this.aimLerp = this.aimLerp + ((aimingAtEnemy ? 1.0F : 0.0F) - this.aimLerp) * Math.min(1.0F, dt * 18.0F);
      int baseCol = this.color.getEffectiveColor();
      int mainColor = this.aimLerp > 0.01F
         ? dev.frostvisuals.core.ThemeManager.INSTANCE.lerpColor(baseCol, 0xFFFF3858, this.aimLerp)
         : baseCol;
      int outlineColor = -872019697;
      int thick = Math.max(1, Math.round(this.thickness.getFloat()));
      int len = Math.max(2, Math.round(this.length.getFloat()));
      int g = Math.max(0, Math.round(this.gap.getFloat() + this.dynamicSpread));
      int halfT = thick / 2;
      int endT = thick - halfT;
      String shapeVal = this.shape.getValue();
      switch (shapeVal) {
         case "Dot":
            float rx = Math.max(1.8F, this.thickness.getFloat() * 1.4F + this.dynamicSpread * 0.2F);
            if (this.outline.isEnabled()) {
               GuiRenderUtil.fillCircle(context, cx, cy, rx + 1.1F, outlineColor);
            }

            GuiRenderUtil.fillCircle(context, cx, cy, rx, mainColor);
            break;
         case "Circle":
            float r = Math.max(3.5F, this.gap.getFloat() + this.dynamicSpread + 2.0F);
            if (this.outline.isEnabled()) {
               GuiRenderUtil.drawCircleOutline(context, cx, cy, r, this.thickness.getFloat() + 1.6F, outlineColor);
            }

            GuiRenderUtil.drawCircleOutline(context, cx, cy, r, this.thickness.getFloat(), mainColor);
            if (this.centerDot.isEnabled()) {
               GuiRenderUtil.fillCircle(context, cx, cy, Math.max(1.2F, this.thickness.getFloat() * 0.7F), mainColor);
            }
            break;
         case "Corners":
            int s = g + Math.max(2, len / 2);
            int arm = Math.max(2, len / 2);
            this.drawArm(context, cx - s, cy - s, cx - s + arm, cy - s + thick, mainColor, outlineColor);
            this.drawArm(context, cx - s, cy - s, cx - s + thick, cy - s + arm, mainColor, outlineColor);
            this.drawArm(context, cx + s - arm, cy - s, cx + s, cy - s + thick, mainColor, outlineColor);
            this.drawArm(context, cx + s - thick, cy - s, cx + s, cy - s + arm, mainColor, outlineColor);
            this.drawArm(context, cx - s, cy + s - thick, cx - s + arm, cy + s, mainColor, outlineColor);
            this.drawArm(context, cx - s, cy + s - arm, cx - s + thick, cy + s, mainColor, outlineColor);
            this.drawArm(context, cx + s - arm, cy + s - thick, cx + s, cy + s, mainColor, outlineColor);
            this.drawArm(context, cx + s - thick, cy + s - arm, cx + s, cy + s, mainColor, outlineColor);
            if (this.centerDot.isEnabled()) {
               GuiRenderUtil.fillCircle(context, cx, cy, Math.max(1.2F, this.thickness.getFloat() * 0.7F), mainColor);
            }
            break;
         default:
            this.drawArm(context, cx - halfT, cy - g - len, cx + endT, cy - g, mainColor, outlineColor);
            this.drawArm(context, cx - halfT, cy + g, cx + endT, cy + g + len, mainColor, outlineColor);
            this.drawArm(context, cx - g - len, cy - halfT, cx - g, cy + endT, mainColor, outlineColor);
            this.drawArm(context, cx + g, cy - halfT, cx + g + len, cy + endT, mainColor, outlineColor);
            if (this.centerDot.isEnabled()) {
               GuiRenderUtil.fillCircle(context, cx, cy, Math.max(1.2F, this.thickness.getFloat() * 0.75F), mainColor);
            }
      }

      if (this.cooldownIndicator.isEnabled() && mc.player != null) {
         float progress = mc.player.getAttackCooldownProgress(tickDelta);
         if (progress < 0.999F || previewMode) {
            float shownProgress = progress < 0.999F ? progress : 0.72F;
            int barW = 22;
            int barH = 3;
            int barX = cx - barW / 2;
            int shapeRadius = switch (shapeVal) {
               case "Dot" -> Math.round(Math.max(2.0F, this.thickness.getFloat() * 1.4F + this.dynamicSpread * 0.2F));
               case "Circle" -> Math.round(Math.max(3.5F, this.gap.getFloat() + this.dynamicSpread + 2.0F) + this.thickness.getFloat());
               case "Corners" -> g + Math.max(2, len / 2);
               default -> g + len;
            };
            int barY = cy + shapeRadius + 6;
            int cdEnd = this.color.isSyncTheme()
               ? dev.frostvisuals.core.ThemeManager.INSTANCE.getSecondaryAccentColor()
               : dev.frostvisuals.render.Render3DUtil.shiftHue(mainColor, 0.14F);
            HudRenderUtil.drawProgressBar(
               context, barX, barY, barW, barH, 1.5F, shownProgress, -1156968938, mainColor, cdEnd, HudRenderUtil.withAlpha(mainColor, 0.28F)
            );
         }
      }
   }

   private void drawArm(DrawContext context, int x1, int y1, int x2, int y2, int fillColor, int outlineColor) {
      int w = Math.max(1, x2 - x1);
      int h = Math.max(1, y2 - y1);
      if (this.outline.isEnabled()) {
         SmoothShapeRenderer.fillSolid(context, x1 - 1, y1 - 1, w + 2, h + 2, outlineColor);
      }

      SmoothShapeRenderer.fillSolid(context, x1, y1, w, h, fillColor);
   }
}
