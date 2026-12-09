package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.FriendsManager;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;

public class NearbyPlayersHudModule extends HudModule {
   private static final String[] ARROWS = new String[]{"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

   public final NumberSetting range = this.addSetting(new NumberSetting("Range", "Scan radius for nearby players", 64.0, 16.0, 160.0, 8.0, "m"));
   public final NumberSetting maxPlayers = this.addSetting(new NumberSetting("Max Rows", "Maximum players shown in list", 6.0, 3.0, 12.0, 1.0));
   public final BooleanSetting showHealth = this.addSetting(new BooleanSetting("Show Health", "Shows each player's live HP", true));
   public final BooleanSetting showArrows = this.addSetting(new BooleanSetting("Direction Arrows", "Shows relative direction arrow to each player", true));

   private final List<PlayerRow> rows = new ArrayList<>(16);
   private long lastRefreshMs = 0L;

   public NearbyPlayersHudModule() {
      super("Nearby Players", "Radar list of nearby players with HP, distance, friends & direction arrows", false, 12.0F, 220.0F, 146.0F, 76.0F);
   }

   @Override
   public void renderHud(DrawContext ctx, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.textRenderer == null) {
         return;
      }
      TextRenderer tr = mc.textRenderer;
      long now = System.currentTimeMillis();
      if (previewMode || now - this.lastRefreshMs >= 100L) {
         this.lastRefreshMs = now;
         this.rows.clear();

         if (mc.player != null && mc.world != null) {
            double maxR = this.range.getValue();
            double maxRSq = maxR * maxR;
            float playerYaw = mc.player.getYaw(tickDelta);

            for (PlayerEntity p : mc.world.getPlayers()) {
               if (p == mc.player || !p.isAlive() || p.isRemoved()) {
                  continue;
               }
               double dx = p.getX() - mc.player.getX();
               double dz = p.getZ() - mc.player.getZ();
               double dSq = dx * dx + dz * dz;
               if (dSq > maxRSq) {
                  continue;
               }
               double dist = Math.sqrt(dSq);
               double worldAng = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
               double rel = ((worldAng - playerYaw) % 360.0 + 360.0) % 360.0;
               int arrowIdx = (int)Math.round(rel / 45.0) % 8;
               boolean friend = FriendsManager.INSTANCE.isFriend(p);
               float hp = Math.max(0.0F, p.getHealth() + p.getAbsorptionAmount());
               this.rows.add(new PlayerRow(p.getName().getString(), hp, p.getMaxHealth(), dist, friend, ARROWS[arrowIdx]));
            }
            this.rows.sort(Comparator.comparingDouble(r -> r.dist));
         }

         int max = Math.max(1, this.maxPlayers.getInt());
         if (this.rows.size() > max) {
            this.rows.subList(max, this.rows.size()).clear();
         }

         if (this.rows.isEmpty() && previewMode) {
            this.rows.add(new PlayerRow("FrostAlly", 20.0F, 20.0F, 8.4, true, "↑"));
            this.rows.add(new PlayerRow("PvPTarget", 11.5F, 20.0F, 16.2, false, "↗"));
            this.rows.add(new PlayerRow("CrystalPro", 18.0F, 20.0F, 27.0, false, "←"));
         }
      }

      if (this.rows.isEmpty()) {
         return;
      }

      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
      float pad = 6.5F;
      float headerH = 16.0F;
      float rowH = 14.0F;
      float maxW = 132.0F;

      for (PlayerRow r : this.rows) {
         String namePart = (r.friend ? "★ " : "") + r.name;
         String rightPart = (this.showHealth.isEnabled() ? HudRenderUtil.formatTenths(r.hp) + "♥ " : "") + Math.round(r.dist) + "m";
         float w = pad * 2.0F + (this.showArrows.isEnabled() ? 12.0F : 0.0F) + HudRenderUtil.getScaledTextWidth(tr, namePart, 0.76F) + 10.0F + HudRenderUtil.getScaledTextWidth(tr, rightPart, 0.72F);
         maxW = Math.max(maxW, w);
      }

      this.width = maxW;
      this.height = headerH + this.rows.size() * rowH + 6.0F;
      HudRenderUtil.drawFrostedPanel(ctx, 0.0F, 0.0F, this.width, this.height, 8.0F, accent, 0.94F);

      String title = Lang.tr("Nearby Players");
      HudRenderUtil.drawScaledText(ctx, tr, title, pad, 4.5F, 0.8F, accent, true);
      String countBadge = String.valueOf(this.rows.size());
      float cw = HudRenderUtil.getScaledTextWidth(tr, countBadge, 0.74F);
      HudRenderUtil.drawScaledText(ctx, tr, countBadge, this.width - pad - cw, 4.5F, 0.74F, HudRenderUtil.TEXT_MUTED, false);
      HudRenderUtil.drawHorizontalGradientRounded(
         ctx, pad, headerH - 1.5F, this.width - pad * 2.0F, 1.0F, 0.5F,
         HudRenderUtil.withAlpha(accent, 0.5F), HudRenderUtil.withAlpha(secAccent, 0.45F)
      );

      float curY = headerH + 2.0F;
      for (PlayerRow r : this.rows) {
         float x = pad;
         if (this.showArrows.isEnabled()) {
            int arrowCol = r.friend ? 0xFF5CF2B8 : accent;
            HudRenderUtil.drawScaledText(ctx, tr, r.arrow, x, curY + 2.0F, 0.82F, arrowCol, true);
            x += 11.0F;
         }

         String nameStr = (r.friend ? "★ " : "") + r.name;
         if (nameStr.length() > 16) {
            nameStr = nameStr.substring(0, 15) + "…";
         }
         int nameCol = r.friend ? 0xFF6CF7C4 : HudRenderUtil.TEXT_PRIMARY;
         HudRenderUtil.drawScaledText(ctx, tr, nameStr, x, curY + 2.5F, 0.76F, nameCol, true);

         String distStr = Math.round(r.dist) + "m";
         float dw = HudRenderUtil.getScaledTextWidth(tr, distStr, 0.72F);
         float rx = this.width - pad - dw;
         HudRenderUtil.drawScaledText(ctx, tr, distStr, rx, curY + 2.5F, 0.72F, HudRenderUtil.TEXT_MUTED, false);

         if (this.showHealth.isEnabled()) {
            String hpStr = HudRenderUtil.formatTenths(r.hp);
            float ratio = r.hp / Math.max(1.0F, r.maxHp);
            int hpCol = ratio > 0.6F ? 0xFF66F29A : (ratio > 0.3F ? 0xFFFFD15C : 0xFFFF4D64);
            float hw = HudRenderUtil.getScaledTextWidth(tr, hpStr, 0.72F);
            HudRenderUtil.drawScaledText(ctx, tr, hpStr, rx - hw - 5.0F, curY + 2.5F, 0.72F, hpCol, true);
         }

         curY += rowH;
      }
   }

   private record PlayerRow(String name, float hp, float maxHp, double dist, boolean friend, String arrow) {
   }
}
