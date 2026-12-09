package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.SmoothShapeRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;

public class HotbarHudModule extends HudModule {
   private final BooleanSetting smoothSlide = this.addSetting(new BooleanSetting("Smooth Slide", "Animates the selected slot highlight smoothly", true));
   private final BooleanSetting showOffhand = this.addSetting(new BooleanSetting("Show Offhand", "Shows a matching glass pill for the offhand slot", true));
   private final BooleanSetting showAttackBar = this.addSetting(
      new BooleanSetting("Cooldown Bar", "Shows subtle attack cooldown progress above the hotbar", true)
   );
   private float smoothSlot = 0.0F;
   private final long[] lastFrameNanos = new long[1];

   public HotbarHudModule() {
      super("Hotbar", "Sleek frosted glass hotbar replacement with smooth sliding slot selection.", false, 0.0F, 0.0F, 186.0F, 24.0F);
   }

   @Override
   public boolean isDraggable() {
      return false;
   }

   @Override
   public void onEnable() {
      RenderHooks.customHotbar = true;
   }

   @Override
   public void onDisable() {
      RenderHooks.customHotbar = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      RenderHooks.customHotbar = this.isEnabled();
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      RenderHooks.customHotbar = this.isEnabled();
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.player != null) {
         PlayerEntity player = mc.player;
         float dt = frameDeltaSeconds(this.lastFrameNanos);
         int selected = player.getInventory().getSelectedSlot();
         if (this.smoothSlide.isEnabled()) {
            this.smoothSlot = this.smoothSlot + (selected - this.smoothSlot) * Math.min(1.0F, dt * 22.0F);
         } else {
            this.smoothSlot = selected;
         }

         int sw = context.getScaledWindowWidth();
         int sh = context.getScaledWindowHeight();
         int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
         boolean glass = HudStyleRenderer.isGlassStyle();
         boolean hard = HudStyleRenderer.isHardStyle();
         float slotStep = 20.0F;
         float padX = 4.0F;
         float barW = slotStep * 9.0F + padX * 2.0F;
         float barH = 24.0F;
         float sc = Math.max(0.6F, Math.min(1.6F, this.getHudScale()));
         float scaledW = barW * sc;
         float scaledH = barH * sc;
         float baseX = (sw - scaledW) * 0.5F;
         float baseY = sh - scaledH - 4.0F;
         context.getMatrices().pushMatrix();
         context.getMatrices().translate(baseX, baseY);
         context.getMatrices().scale(sc, sc);
         HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, barW, barH, hard ? 0.0F : 7.0F, accent, 1.0F);

         for (int i = 1; i < 9; i++) {
            int dx = Math.round(padX + i * slotStep);
            SmoothShapeRenderer.fillSolid(context, dx, 5, 1, Math.round(barH - 10.0F), 518714623);
         }

         float selX = padX + this.smoothSlot * slotStep;
         float selR = hard ? 0.0F : 5.0F;
         int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
         int selFill = glass ? ThemeManager.INSTANCE.lerpColor(1223228159, accent, 0.35F) : HudRenderUtil.withAlpha(accent, 0.32F);
         int selRim = glass ? ThemeManager.INSTANCE.lerpColor(-386465793, accent, 0.45F) : HudRenderUtil.withAlpha(accent, 0.92F);
         if (!hard && SmoothShapeRenderer.ensureInitialized()) {
            SmoothShapeRenderer.drawSoftGlow(context, selX + 1.0F, 2.0F, slotStep - 2.0F, barH - 4.0F, selR, 3.6F, HudRenderUtil.withAlpha(accent, 0.38F));
         }

         HudRenderUtil.drawRoundedRect(context, selX + 1.0F, 2.0F, slotStep - 2.0F, barH - 4.0F, selR, selFill);
         HudRenderUtil.drawRoundedOutline(context, selX + 1.0F, 2.0F, slotStep - 2.0F, barH - 4.0F, selR, selRim);
         HudRenderUtil.drawHorizontalGradientRounded(context, selX + 4.5F, barH - 2.2F, slotStep - 9.0F, 1.6F, 0.8F, accent, secAccent);

         ItemStack offhand = player.getOffHandStack();
         boolean drawOffhand = this.showOffhand.isEnabled() && (!offhand.isEmpty() || previewMode);
         float offW = 24.0F;
         float offX = player.getMainArm() == Arm.RIGHT ? -offW - 6.0F : barW + 6.0F;
         if (drawOffhand) {
            HudRenderUtil.drawFrostedPanel(context, offX, 0.0F, offW, barH, hard ? 0.0F : 7.0F, accent, 1.0F);
         }

         if (this.showAttackBar.isEnabled()) {
            float cd = player.getAttackCooldownProgress(tickDelta);
            if (cd > 0.01F && cd < 0.995F) {
               float cbW = 58.0F;
               float cbX = (barW - cbW) * 0.5F;
               HudRenderUtil.drawProgressBar(
                  context,
                  cbX,
                  -6.0F,
                  cbW,
                  3.2F,
                  1.6F,
                  cd,
                  1880102434,
                  accent,
                  secAccent,
                  HudRenderUtil.withAlpha(accent, 0.28F)
               );
            }
         }

         dev.frostvisuals.gui.SmoothBatcher.flush(context);
         for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty()) {
               int ix = Math.round(padX + i * slotStep + 2.0F);
               context.drawItem(stack, ix, 4);
               context.drawStackOverlay(mc.textRenderer, stack, ix, 4);
            }
         }

         if (drawOffhand && !offhand.isEmpty()) {
            int ox = Math.round(offX + 4.0F);
            context.drawItem(offhand, ox, 4);
            context.drawStackOverlay(mc.textRenderer, offhand, ox, 4);
         }

         context.getMatrices().popMatrix();
      }
   }
}
