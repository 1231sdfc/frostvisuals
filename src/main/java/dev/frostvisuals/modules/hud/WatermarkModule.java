package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.StringSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.SmoothShapeRenderer;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;

public class WatermarkModule extends HudModule {
   private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
   private final StringSetting customTitle = this.addSetting(new StringSetting("Title", "Custom client branding title", "FROST HUD"));
   private final BooleanSetting showFps = this.addSetting(new BooleanSetting("Show FPS", true));
   private final BooleanSetting showPing = this.addSetting(new BooleanSetting("Show Ping", true));
   private final BooleanSetting showCoords = this.addSetting(new BooleanSetting("Show Coords", true));
   private final BooleanSetting showTime = this.addSetting(new BooleanSetting("Show Time", false));
   private final BooleanSetting showServer = this.addSetting(new BooleanSetting("Show Server", false));
   private final List<String> cachedSegments = new ArrayList<>(5);
   private String cachedFpsText = "144 FPS";
   private String cachedPingText = "24 ms";
   private String cachedTimeText = "12:00";
   private String cachedCoordsText = "X: 142  Y: 71  Z: -308";
   private String cachedServerText = "";
   private float cachedTailWidth = 0.0F;
   private long lastRefreshMs = 0L;

   public WatermarkModule() {
      super("Watermark", "Sleek frosted glass pill showing client branding and live telemetry.", true, 12.0F, 12.0F, 210.0F, 22.0F);
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      TextRenderer tr = mc.textRenderer;
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      long now = System.currentTimeMillis();
      if (now - this.lastRefreshMs >= 180L || previewMode) {
         this.lastRefreshMs = now;
         this.rebuildTelemetry(mc, tr, previewMode);
      }

      if (HudStyleRenderer.isGlassStyle()) {
         this.renderGlassWatermark(context, tr, accent);
      } else {
         String rawTitle = this.customTitle.getValue();
         String cleanTitle = rawTitle != null && !rawTitle.isBlank() ? rawTitle.trim() : "FROST HUD";
         int spaceIdx = cleanTitle.indexOf(' ');
         String prefix = spaceIdx > 0 ? cleanTitle.substring(0, spaceIdx) : cleanTitle;
         String brand = spaceIdx > 0 ? cleanTitle.substring(spaceIdx + 1).trim() : "";
         float padX = 9.0F;
         float prefixW = HudRenderUtil.getTextWidth(tr, prefix);
         float brandW = brand.isEmpty() ? 0.0F : HudRenderUtil.getTextWidth(tr, brand);
         float brandGap = brand.isEmpty() ? 0.0F : 3.0F;
         this.width = padX * 2.0F + prefixW + brandGap + brandW + this.cachedTailWidth;
         this.height = 22.0F;
         HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 6.0F, accent, 1.0F);
         int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
         if (!HudStyleRenderer.isHardStyle()) {
            HudRenderUtil.drawRoundedRect(context, 4.0F, 5.5F, 2.2F, (this.height - 11.0F) * 0.52F, 1.1F, accent);
            HudRenderUtil.drawRoundedRect(context, 4.0F, 5.5F + (this.height - 11.0F) * 0.48F, 2.2F, (this.height - 11.0F) * 0.52F, 1.1F, secAccent);
         }

         float textY = (this.height - 8.0F) * 0.5F;
         float cursorX = padX + 2.0F;
         HudRenderUtil.drawText(context, tr, prefix, cursorX, textY, accent, true);
         cursorX += prefixW;
         if (!brand.isEmpty()) {
            cursorX += brandGap;
            HudRenderUtil.drawText(context, tr, brand, cursorX, textY, ThemeManager.INSTANCE.lerpColor(-722689, secAccent, 0.28F), true);
            cursorX += brandW;
         }
         float sepW = HudRenderUtil.getTextWidth(tr, "  |  ");
         float pipeOff = HudRenderUtil.getTextWidth(tr, "  ");

         for (int i = 0; i < this.cachedSegments.size(); i++) {
            HudRenderUtil.drawText(context, tr, "|", cursorX + pipeOff, textY, 1436595404, false);
            cursorX += sepW;
            String seg = this.cachedSegments.get(i);
            HudRenderUtil.drawText(context, tr, seg, cursorX, textY, -2497552, true);
            cursorX += HudRenderUtil.getTextWidth(tr, seg);
         }
      }
   }

   private void renderGlassWatermark(DrawContext ctx, TextRenderer tr, int accent) {
      float pillH = 22.0F;
      float padL = 6.0F;
      float padR = 7.0F;
      float logoSize = 11.0F;
      float gap = 5.0F;
      String rawTitle = this.customTitle.getValue();
      String title = rawTitle != null && !rawTitle.isBlank() ? rawTitle.trim() : "FROST HUD";
      float titleScale = 1.02F;
      float titleW = HudRenderUtil.getScaledTextWidth(tr, title, titleScale);
      float chipScale = 0.88F;
      float chipH = 14.0F;
      float chipY = (pillH - chipH) * 0.5F;
      float iconChipW = 14.0F;
      float fpsW = this.showFps.isEnabled() ? HudRenderUtil.getScaledTextWidth(tr, this.cachedFpsText, chipScale) + 10.0F : 0.0F;
      float pingW = this.showPing.isEnabled() ? HudRenderUtil.getScaledTextWidth(tr, this.cachedPingText, chipScale) + 10.0F : 0.0F;
      float timeW = this.showTime.isEnabled() ? HudRenderUtil.getScaledTextWidth(tr, this.cachedTimeText, chipScale) + 10.0F : 0.0F;
      float srvW = this.showServer.isEnabled() && !this.cachedServerText.isEmpty()
         ? HudRenderUtil.getScaledTextWidth(tr, this.cachedServerText, chipScale) + 10.0F
         : 0.0F;
      float pillW = padL + logoSize + gap + titleW + gap + iconChipW;
      if (fpsW > 0.0F) {
         pillW += 4.0F + fpsW;
      }

      if (pingW > 0.0F) {
         pillW += 4.0F + pingW;
      }

      if (timeW > 0.0F) {
         pillW += 4.0F + timeW;
      }

      if (srvW > 0.0F) {
         pillW += 4.0F + srvW;
      }

      pillW += padR;
      float coordsScale = 0.84F;
      float coordsW = this.showCoords.isEnabled() ? HudRenderUtil.getScaledTextWidth(tr, this.cachedCoordsText, coordsScale) + 6.0F : 0.0F;
      this.width = Math.max(pillW, coordsW);
      this.height = this.showCoords.isEnabled() ? pillH + 12.0F : pillH;
      HudRenderUtil.drawFrostedPanel(ctx, 0.0F, 0.0F, pillW, pillH, 7.0F, accent, 1.0F);
      int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
      float logoY = (pillH - logoSize) * 0.5F;
      HudRenderUtil.drawHorizontalGradientRounded(ctx, padL, logoY, logoSize, logoSize, 3.4F, HudRenderUtil.withAlpha(accent, 0.92F), HudRenderUtil.withAlpha(secAccent, 0.92F));
      if (SmoothShapeRenderer.ensureInitialized()) {
         SmoothShapeRenderer.drawGlossDome(ctx, padL + 0.5F, logoY + 0.5F, logoSize - 1.0F, logoSize * 0.58F, 2.6F, 1526726655);
      }
      int lcx = Math.round(padL + logoSize * 0.5F);
      int lcy = Math.round(logoY + logoSize * 0.5F);
      SmoothShapeRenderer.fillSolid(ctx, lcx, lcy - 3, 1, 7, 0xF0FFFFFF);
      SmoothShapeRenderer.fillSolid(ctx, lcx - 3, lcy, 7, 1, 0xF0FFFFFF);
      SmoothShapeRenderer.fillSolid(ctx, lcx - 2, lcy - 2, 1, 1, 0xB8FFFFFF);
      SmoothShapeRenderer.fillSolid(ctx, lcx + 2, lcy - 2, 1, 1, 0xB8FFFFFF);
      SmoothShapeRenderer.fillSolid(ctx, lcx - 2, lcy + 2, 1, 1, 0xB8FFFFFF);
      SmoothShapeRenderer.fillSolid(ctx, lcx + 2, lcy + 2, 1, 1, 0xB8FFFFFF);

      HudRenderUtil.drawRoundedOutline(ctx, padL, logoY, logoSize, logoSize, 3.4F, 0xB8FFFFFF);
      float cx = padL + (logoSize + gap);
      HudRenderUtil.drawScaledText(ctx, tr, title, cx, (pillH - 8.5F * titleScale) * 0.5F + 0.3F, titleScale, -459777, true);
      cx += titleW + gap;
      HudStyleRenderer.drawGlassSubPill(ctx, cx, chipY, iconChipW, chipH, 3.5F, 1.0F);
      int icx = Math.round(cx + iconChipW * 0.5F);
      int icy = Math.round(chipY + chipH * 0.5F);
      int iconCol = -353174785;
      SmoothShapeRenderer.fillSolid(ctx, icx - 3, icy - 1, 3, 1, iconCol);
      SmoothShapeRenderer.fillSolid(ctx, icx - 1, icy - 3, 1, 2, iconCol);
      SmoothShapeRenderer.fillSolid(ctx, icx + 1, icy - 1, 3, 1, iconCol);
      SmoothShapeRenderer.fillSolid(ctx, icx + 1, icy - 3, 1, 2, iconCol);
      SmoothShapeRenderer.fillSolid(ctx, icx - 3, icy + 1, 3, 1, iconCol);
      SmoothShapeRenderer.fillSolid(ctx, icx - 1, icy + 2, 1, 2, iconCol);
      SmoothShapeRenderer.fillSolid(ctx, icx + 1, icy + 1, 3, 1, iconCol);
      SmoothShapeRenderer.fillSolid(ctx, icx + 1, icy + 2, 1, 2, iconCol);
      cx += iconChipW;
      if (fpsW > 0.0F) {
         cx += 4.0F;
         HudStyleRenderer.drawGlassSubPill(ctx, cx, chipY, fpsW, chipH, 3.5F, 1.0F);
         float tw = HudRenderUtil.getScaledTextWidth(tr, this.cachedFpsText, chipScale);
         HudRenderUtil.drawScaledText(
            ctx, tr, this.cachedFpsText, cx + (fpsW - tw) * 0.5F, chipY + (chipH - 8.0F * chipScale) * 0.5F + 0.3F, chipScale, -722689, false
         );
         cx += fpsW;
      }

      if (pingW > 0.0F) {
         cx += 4.0F;
         HudStyleRenderer.drawGlassSubPill(ctx, cx, chipY, pingW, chipH, 3.5F, 1.0F);
         float tw = HudRenderUtil.getScaledTextWidth(tr, this.cachedPingText, chipScale);
         HudRenderUtil.drawScaledText(
            ctx, tr, this.cachedPingText, cx + (pingW - tw) * 0.5F, chipY + (chipH - 8.0F * chipScale) * 0.5F + 0.3F, chipScale, -722689, false
         );
         cx += pingW;
      }

      if (timeW > 0.0F) {
         cx += 4.0F;
         HudStyleRenderer.drawGlassSubPill(ctx, cx, chipY, timeW, chipH, 3.5F, 1.0F);
         float tw = HudRenderUtil.getScaledTextWidth(tr, this.cachedTimeText, chipScale);
         HudRenderUtil.drawScaledText(
            ctx, tr, this.cachedTimeText, cx + (timeW - tw) * 0.5F, chipY + (chipH - 8.0F * chipScale) * 0.5F + 0.3F, chipScale, -722689, false
         );
         cx += timeW;
      }

      if (srvW > 0.0F) {
         cx += 4.0F;
         HudStyleRenderer.drawGlassSubPill(ctx, cx, chipY, srvW, chipH, 3.5F, 1.0F);
         float tw = HudRenderUtil.getScaledTextWidth(tr, this.cachedServerText, chipScale);
         HudRenderUtil.drawScaledText(
            ctx, tr, this.cachedServerText, cx + (srvW - tw) * 0.5F, chipY + (chipH - 8.0F * chipScale) * 0.5F + 0.3F, chipScale, -1773830, false
         );
      }

      if (this.showCoords.isEnabled()) {
         HudRenderUtil.drawScaledText(ctx, tr, this.cachedCoordsText, 3.0F, pillH + 3.5F, coordsScale, -657153, true);
      }
   }

   private void rebuildTelemetry(MinecraftClient mc, TextRenderer tr, boolean previewMode) {
      int fps = mc.getCurrentFps();
      if (fps <= 0 && previewMode) {
         fps = 240;
      }

      this.cachedFpsText = fps + " FPS";
      this.cachedPingText = resolvePing(mc, previewMode) + " ms";
      this.cachedTimeText = LocalTime.now().format(CLOCK_FMT);
      int px = mc.player != null ? mc.player.getBlockX() : 142;
      int py = mc.player != null ? mc.player.getBlockY() : 71;
      int pz = mc.player != null ? mc.player.getBlockZ() : -308;
      this.cachedCoordsText = "X: " + px + "   Y: " + py + "   Z: " + pz;
      this.cachedServerText = resolveServer(mc);
      this.cachedSegments.clear();
      if (this.showFps.isEnabled()) {
         this.cachedSegments.add(this.cachedFpsText);
      }

      if (this.showPing.isEnabled()) {
         this.cachedSegments.add(this.cachedPingText);
      }

      if (this.showTime.isEnabled()) {
         this.cachedSegments.add(this.cachedTimeText);
      }

      if (this.showCoords.isEnabled()) {
         this.cachedSegments.add(px + " " + py + " " + pz);
      }

      if (this.showServer.isEnabled()) {
         this.cachedSegments.add(this.cachedServerText);
      }

      float sepW = HudRenderUtil.getTextWidth(tr, "  |  ");
      float total = 0.0F;

      for (int i = 0; i < this.cachedSegments.size(); i++) {
         total += sepW + HudRenderUtil.getTextWidth(tr, this.cachedSegments.get(i));
      }

      this.cachedTailWidth = total;
   }

   private static int resolvePing(MinecraftClient mc, boolean previewMode) {
      if (mc.player != null && mc.getNetworkHandler() != null) {
         PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
         if (entry != null) {
            return Math.max(0, entry.getLatency());
         }
      }

      return previewMode ? 16 : 0;
   }

   private static String resolveServer(MinecraftClient mc) {
      if (mc.getNetworkHandler() != null) {
         ServerInfo info = mc.getNetworkHandler().getServerInfo();
         if (info != null && info.address != null && !info.address.isEmpty()) {
            return info.address;
         }
      }

      return mc.isInSingleplayer() ? "Singleplayer" : "Offline";
   }
}
