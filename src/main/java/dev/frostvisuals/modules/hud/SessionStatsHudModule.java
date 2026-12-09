package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;

public class SessionStatsHudModule extends HudModule {
   public static SessionStatsHudModule INSTANCE;

   public final BooleanSetting showTimer = this.addSetting(new BooleanSetting("Session Timer", "Shows elapsed session duration", true));
   public final BooleanSetting showPops = this.addSetting(new BooleanSetting("Totem Pops", "Shows enemy totem pops count", true));
   public final ActionSetting resetBtn = this.addSetting(new ActionSetting("Reset Stats", "Reset Session", this::resetSession));

   private long sessionStartMs = System.currentTimeMillis();
   private int kills = 0;
   private int deaths = 0;
   private int streak = 0;
   private int bestStreak = 0;
   private int enemyPops = 0;
   private int selfPops = 0;
   private boolean wasSelfAlive = false;
   private final Int2BooleanOpenHashMap trackedPlayersAlive = new Int2BooleanOpenHashMap();

   public SessionStatsHudModule() {
      super("Session Stats", "Tracks live PvP Kills, Deaths, K/D, Killstreak, Totem Pops & session time", false, 12.0F, 310.0F, 136.0F, 72.0F);
      INSTANCE = this;
   }

   public void resetSession() {
      this.sessionStartMs = System.currentTimeMillis();
      this.kills = 0;
      this.deaths = 0;
      this.streak = 0;
      this.bestStreak = 0;
      this.enemyPops = 0;
      this.selfPops = 0;
      this.trackedPlayersAlive.clear();
   }

   public static void onEnemyTotemPop() {
      if (INSTANCE != null) {
         INSTANCE.enemyPops++;
      }
   }

   public static void onSelfTotemPop() {
      if (INSTANCE != null) {
         INSTANCE.selfPops++;
      }
   }

   @Override
   public void onTick(MinecraftClient mc) {
      if (mc == null || mc.player == null || mc.world == null) {
         this.wasSelfAlive = false;
         this.trackedPlayersAlive.clear();
         return;
      }

      boolean selfAlive = mc.player.isAlive() && mc.player.getHealth() > 0.0F;
      if (this.wasSelfAlive && !selfAlive) {
         this.deaths++;
         this.streak = 0;
      }
      this.wasSelfAlive = selfAlive;

      long now = System.currentTimeMillis();
      for (PlayerEntity p : mc.world.getPlayers()) {
         if (p == mc.player) {
            continue;
         }
         int id = p.getId();
         boolean alive = p.isAlive() && p.getHealth() > 0.0F;
         boolean had = this.trackedPlayersAlive.containsKey(id);
         boolean prevAlive = had && this.trackedPlayersAlive.get(id);
         this.trackedPlayersAlive.put(id, alive);
         if (prevAlive && !alive) {
            // Credit kill if we fought this player recently or they died right beside us
            boolean recentlyFought = p == TargetTracker.INSTANCE.getCurrentTarget(24.0)
               || (now - TargetTracker.INSTANCE.getLastAttackTime() < 6000L && mc.player.squaredDistanceTo(p) <= 225.0);
            if (recentlyFought) {
               this.kills++;
               this.streak++;
               if (this.streak > this.bestStreak) {
                  this.bestStreak = this.streak;
               }
            }
         }
      }
   }

   @Override
   public void renderHud(DrawContext ctx, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.textRenderer == null) {
         return;
      }
      TextRenderer tr = mc.textRenderer;
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();

      int k = previewMode && this.kills == 0 ? 7 : this.kills;
      int d = previewMode && this.deaths == 0 ? 2 : this.deaths;
      int st = previewMode && this.streak == 0 ? 4 : this.streak;
      int ep = previewMode && this.enemyPops == 0 ? 5 : this.enemyPops;
      String kd = d == 0 ? String.format(Locale.ROOT, "%.2f", (double)k) : String.format(Locale.ROOT, "%.2f", (double)k / d);

      int rowsCount = 3 + (this.showPops.isEnabled() ? 1 : 0);
      float pad = 7.0F;
      float headerH = 17.0F;
      float rowH = 12.5F;
      this.width = 136.0F;
      this.height = headerH + rowsCount * rowH + 6.0F;

      HudRenderUtil.drawFrostedPanel(ctx, 0.0F, 0.0F, this.width, this.height, 8.0F, accent, 0.94F);

      String title = Lang.tr("Session Stats");
      HudRenderUtil.drawScaledText(ctx, tr, title, pad, 5.0F, 0.82F, accent, true);

      if (this.showTimer.isEnabled()) {
         long elapsedSec = Math.max(0L, (System.currentTimeMillis() - this.sessionStartMs) / 1000L);
         long hrs = elapsedSec / 3600L;
         long mins = (elapsedSec % 3600L) / 60L;
         long secs = elapsedSec % 60L;
         String timeStr = hrs > 0
            ? String.format(Locale.ROOT, "%d:%02d:%02d", hrs, mins, secs)
            : String.format(Locale.ROOT, "%02d:%02d", mins, secs);
         float tw = HudRenderUtil.getScaledTextWidth(tr, timeStr, 0.72F);
         HudRenderUtil.drawScaledText(ctx, tr, timeStr, this.width - pad - tw, 5.5F, 0.72F, HudRenderUtil.TEXT_MUTED, false);
      }

      HudRenderUtil.drawHorizontalGradientRounded(
         ctx, pad, headerH - 1.5F, this.width - pad * 2.0F, 1.0F, 0.5F,
         HudRenderUtil.withAlpha(accent, 0.5F), HudRenderUtil.withAlpha(secAccent, 0.45F)
      );

      float y = headerH + 2.0F;
      drawStatRow(ctx, tr, pad, y, this.width, Lang.tr("Kills / Deaths"), k + " / " + d, 0xFF66F29A);
      y += rowH;
      drawStatRow(ctx, tr, pad, y, this.width, "K/D", kd, accent);
      y += rowH;
      drawStatRow(ctx, tr, pad, y, this.width, Lang.tr("Killstreak"), st + (this.bestStreak > st ? " (" + this.bestStreak + ")" : ""), 0xFFFFD15C);
      y += rowH;
      if (this.showPops.isEnabled()) {
         drawStatRow(ctx, tr, pad, y, this.width, Lang.tr("Totem Pops"), ep + (this.selfPops > 0 ? " / -" + this.selfPops : ""), 0xFFFF884D);
      }
   }

   private static void drawStatRow(DrawContext ctx, TextRenderer tr, float pad, float y, float w, String label, String value, int valCol) {
      HudRenderUtil.drawScaledText(ctx, tr, label, pad, y + 1.5F, 0.75F, HudRenderUtil.TEXT_MUTED, false);
      float vw = HudRenderUtil.getScaledTextWidth(tr, value, 0.78F);
      HudRenderUtil.drawScaledText(ctx, tr, value, w - pad - vw, y + 1.5F, 0.78F, valCol, true);
   }
}
