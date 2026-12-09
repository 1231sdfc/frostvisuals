package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.StringSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.SmoothShapeRenderer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;

public class ScoreboardHudModule extends HudModule {
   private static final Comparator<ScoreboardEntry> ENTRY_COMPARATOR = Comparator.comparingInt(ScoreboardEntry::value)
      .reversed()
      .thenComparing(ScoreboardEntry::owner, String.CASE_INSENSITIVE_ORDER);
   private final BooleanSetting hideNumbers = this.addSetting(new BooleanSetting("Hide Numbers", "Hides red vanilla score numbers on the right side", true));
   private final StringSetting customTitle = this.addSetting(new StringSetting("Custom Title", "Leave empty to show server scoreboard title", ""));
   private final List<ScoreboardHudModule.LineEntry> lines = new ArrayList<>(16);
   private final List<ScoreboardEntry> sortBuf = new ArrayList<>(16);
   private String cachedTitle = "Scoreboard";
   private float cachedTitleW = 50.0F;
   private float cachedMaxRowW = 60.0F;
   private long lastRebuildMs = 0L;

   public ScoreboardHudModule() {
      super("Scoreboard", "Custom frosted glass scoreboard with resizing and red-number removal.", false, 1200.0F, 165.0F, 118.0F, 96.0F);
   }

   @Override
   public void onEnable() {
      RenderHooks.customScoreboard = true;
   }

   @Override
   public void onDisable() {
      RenderHooks.customScoreboard = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      RenderHooks.customScoreboard = this.isEnabled();
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      RenderHooks.customScoreboard = this.isEnabled();
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.textRenderer != null) {
         TextRenderer tr = mc.textRenderer;
         long now = System.currentTimeMillis();
         if (previewMode || now - this.lastRebuildMs >= 200L) {
            this.lastRebuildMs = now;
            this.rebuildScoreboard(mc, tr, previewMode);
         }

         if (!this.lines.isEmpty()) {
            float padX = 8.0F;
            float padY = 6.0F;
            float titleH = 12.0F;
            float rowH = 10.5F;
            this.width = Math.max(82.0F, this.cachedMaxRowW + padX * 2.0F);
            this.height = padY * 2.0F + titleH + 4.0F + this.lines.size() * rowH;
            int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
            int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
            HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 7.0F, accent, 1.0F);
            HudRenderUtil.drawScaledText(context, tr, this.cachedTitle, (this.width - this.cachedTitleW) * 0.5F, padY, 0.94F, accent, true);
            float sepY = padY + titleH + 1.0F;
            HudRenderUtil.drawHorizontalGradientRounded(
               context,
               padX,
               sepY,
               Math.max(8.0F, this.width - padX * 2.0F),
               1.2F,
               0.6F,
               HudRenderUtil.withAlpha(accent, 0.55F),
               HudRenderUtil.withAlpha(secAccent, 0.55F)
            );
            float ry = padY + titleH + 4.0F;

            for (int i = 0; i < this.lines.size(); i++) {
               ScoreboardHudModule.LineEntry le = this.lines.get(i);
               HudRenderUtil.drawScaledText(context, tr, le.text, padX, ry, 0.86F, -722689, true);
               if (!le.scoreText.isEmpty()) {
                  HudRenderUtil.drawScaledText(context, tr, le.scoreText, this.width - padX - le.scoreW, ry + 0.2F, 0.82F, -37250, false);
               }

               ry += rowH;
            }
         }
      }
   }

   private void rebuildScoreboard(MinecraftClient mc, TextRenderer tr, boolean previewMode) {
      this.lines.clear();
      String title = this.customTitle.getValue() != null && !this.customTitle.getValue().isBlank() ? this.customTitle.getValue().trim() : null;
      if (mc.world != null) {
         Scoreboard sb = mc.world.getScoreboard();
         ScoreboardObjective obj = sb.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
         if (obj != null) {
            if (title == null) {
               title = obj.getDisplayName().getString();
            }

            Collection<ScoreboardEntry> raw = sb.getScoreboardEntries(obj);
            this.sortBuf.clear();

            for (ScoreboardEntry e : raw) {
               if (!e.hidden()) {
                  this.sortBuf.add(e);
               }
            }

            this.sortBuf.sort(ENTRY_COMPARATOR);
            int maxRows = Math.min(15, this.sortBuf.size());

            for (int i = 0; i < maxRows; i++) {
               ScoreboardEntry entry = this.sortBuf.get(i);
               Team team = sb.getScoreHolderTeam(entry.owner());
               Text formatted = Team.decorateName(team, entry.name());
               ScoreboardHudModule.LineEntry le = new ScoreboardHudModule.LineEntry();
               le.text = formatted.getString();
               le.scoreText = this.hideNumbers.isEnabled() ? "" : String.valueOf(entry.value());
               le.textW = HudRenderUtil.getScaledTextWidth(tr, le.text, 0.86F);
               le.scoreW = le.scoreText.isEmpty() ? 0.0F : HudRenderUtil.getScaledTextWidth(tr, le.scoreText, 0.82F);
               this.lines.add(le);
            }
         }
      }

      if (this.lines.isEmpty() && previewMode) {
         if (title == null) {
            title = "FROST PVP";
         }

         this.addSample(tr, "Online: 1,240", "4");
         this.addSample(tr, "Ping: 16 ms", "3");
         this.addSample(tr, "Kills: 42", "2");
         this.addSample(tr, "frostvisuals.gg", "1");
      }

      this.cachedTitle = title != null ? title : "Scoreboard";
      this.cachedTitleW = HudRenderUtil.getScaledTextWidth(tr, this.cachedTitle, 0.94F);
      float maxW = this.cachedTitleW;

      for (int i = 0; i < this.lines.size(); i++) {
         ScoreboardHudModule.LineEntry le = this.lines.get(i);
         float rw = le.textW + (le.scoreW > 0.0F ? 10.0F + le.scoreW : 0.0F);
         if (rw > maxW) {
            maxW = rw;
         }
      }

      this.cachedMaxRowW = maxW;
   }

   private void addSample(TextRenderer tr, String text, String score) {
      ScoreboardHudModule.LineEntry le = new ScoreboardHudModule.LineEntry();
      le.text = text;
      le.scoreText = this.hideNumbers.isEnabled() ? "" : score;
      le.textW = HudRenderUtil.getScaledTextWidth(tr, le.text, 0.86F);
      le.scoreW = le.scoreText.isEmpty() ? 0.0F : HudRenderUtil.getScaledTextWidth(tr, le.scoreText, 0.82F);
      this.lines.add(le);
   }

   private static final class LineEntry {
      String text;
      String scoreText;
      float textW;
      float scoreW;
   }
}
