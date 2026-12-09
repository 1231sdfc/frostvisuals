package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.GuiRenderUtil;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class ComboGraphHudModule extends HudModule {
   public static ComboGraphHudModule INSTANCE;
   public final ModeSetting graphSource = this.addSetting(
      new ModeSetting("Graph Source", "Live metric plotted on the sparkline graph", "FPS", List.of("FPS", "CPS"))
   );
   public final BooleanSetting showCombo = this.addSetting(new BooleanSetting("Show Combo", "Displays current PvP hit combo count", true));
   public final BooleanSetting showReach = this.addSetting(new BooleanSetting("Show Reach", "Displays distance of your last landed hit", true));
   private static final int SAMPLES = 28;
   private final float[] history = new float[28];
   private int head = 0;
   private long lastSampleMs = 0L;
   private int comboCount = 0;
   private int lastTargetId = -1;
   private long lastHitMs = 0L;
   private double lastReach = 0.0;
   private int clickCountWindow = 0;
   private long lastCpsResetMs = System.currentTimeMillis();
   private float recentCps = 0.0F;

   public ComboGraphHudModule() {
      super("Combo & Graph", "Live smooth FPS/CPS line graph, PvP combo counter & hit reach", false, 12.0F, 178.0F, 134.0F, 52.0F);
      INSTANCE = this;
      TargetTracker.INSTANCE.addHitListener((entity, crit) -> {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (entity != null && mc != null && mc.player != null) {
            long now = System.currentTimeMillis();
            if (entity.getId() == this.lastTargetId && now - this.lastHitMs <= 2800L) {
               this.comboCount++;
            } else {
               this.comboCount = 1;
               this.lastTargetId = entity.getId();
            }

            this.lastHitMs = now;
            this.lastReach = mc.player.getEyePos().distanceTo(entity.getBoundingBox().getCenter());
         }
      });
   }

   public void recordClick() {
      this.clickCountWindow++;
   }

   @Override
   public void renderHud(DrawContext ctx, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      TextRenderer tr = mc.textRenderer;
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      long now = System.currentTimeMillis();
      if (now - this.lastCpsResetMs >= 500L) {
         this.recentCps = this.clickCountWindow * 2.0F;
         this.clickCountWindow = 0;
         this.lastCpsResetMs = now;
      }

      if (now - this.lastHitMs > 3200L) {
         this.comboCount = 0;
      }

      if (now - this.lastSampleMs >= 100L) {
         this.lastSampleMs = now;
         boolean isCps = "CPS".equalsIgnoreCase(this.graphSource.getValue());
         float val = isCps ? this.recentCps : Math.max(1.0F, (float)mc.getCurrentFps());
         this.history[this.head] = val;
         this.head = (this.head + 1) % 28;
      }

      this.width = 136.0F;
      this.height = 54.0F;
      HudRenderUtil.drawFrostedPanel(ctx, 0.0F, 0.0F, this.width, this.height, 6.0F, accent, 0.96F);
      boolean isCps = "CPS".equalsIgnoreCase(this.graphSource.getValue());
      float curVal = isCps ? this.recentCps : mc.getCurrentFps();
      String topLeft = isCps ? Math.round(curVal) + " CPS" : Math.round(curVal) + " FPS";
      HudRenderUtil.drawScaledText(ctx, tr, topLeft, 7.0F, 5.0F, 0.84F, accent, true);
      StringBuilder rightMeta = new StringBuilder();
      if (this.showCombo.isEnabled()) {
         int c = this.comboCount == 0 && previewMode ? 4 : this.comboCount;
         if (c > 0) {
            rightMeta.append(c).append("x");
         }
      }

      if (this.showReach.isEnabled()) {
         double r = this.lastReach <= 0.01 && previewMode ? 2.86 : this.lastReach;
         if (r > 0.01) {
            if (!rightMeta.isEmpty()) {
               rightMeta.append(" | ");
            }

            rightMeta.append(HudRenderUtil.formatHundredths((float)r)).append('m');
         }
      }

      if (!rightMeta.isEmpty()) {
         String rs = rightMeta.toString();
         float rw = HudRenderUtil.getScaledTextWidth(tr, rs, 0.76F);
         HudRenderUtil.drawScaledText(ctx, tr, rs, this.width - rw - 7.0F, 5.5F, 0.76F, -722689, true);
      }

      float gx = 6.0F;
      float gy = 18.0F;
      float gw = this.width - 12.0F;
      float gh = this.height - 24.0F;
      HudRenderUtil.drawRoundedRect(ctx, gx, gy, gw, gh, 3.0F, 1426590740);
      float maxVal = isCps ? 16.0F : 60.0F;

      for (float v : this.history) {
         if (v > maxVal) {
            maxVal = v;
         }
      }

      maxVal *= 1.12F;
      float prevX = 0.0F;
      float prevY = 0.0F;
      int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
      float baseBottom = gy + gh - 2.0F;

      for (int i = 0; i < 28; i++) {
         float vx = this.history[(this.head + i) % 28];
         if (previewMode && vx <= 0.01F) {
            vx = maxVal * (0.45F + 0.25F * (float)Math.sin(i * 0.35));
         }

         float t = i / 27.0F;
         float norm = Math.max(0.05F, Math.min(1.0F, vx / maxVal));
         float px = gx + 2.0F + (gw - 4.0F) * t;
         float py = baseBottom - norm * (gh - 4.5F);
         int segCol = ThemeManager.INSTANCE.lerpColor(accent, secAccent, t);
         if (i > 0) {
            int colW = Math.max(1, Math.round(px - prevX));
            int colH = Math.max(1, Math.round(baseBottom - Math.min(prevY, py)));
            dev.frostvisuals.gui.SmoothShapeRenderer.fillSolid(
               ctx, Math.round(prevX), Math.round(Math.min(prevY, py)), colW, colH, HudRenderUtil.withAlpha(segCol, 0.16F)
            );
            GuiRenderUtil.drawLine(ctx, prevX, prevY + 1.0F, px, py + 1.0F, HudRenderUtil.withAlpha(segCol, 0.32F));
            GuiRenderUtil.drawLine(ctx, prevX, prevY, px, py, segCol);
         }

         prevX = px;
         prevY = py;
      }

      GuiRenderUtil.fillCircle(ctx, prevX, prevY, 2.8F, HudRenderUtil.withAlpha(secAccent, 0.38F));
      GuiRenderUtil.fillCircle(ctx, prevX, prevY, 1.6F, 0xFFFFFFFF);
   }
}
