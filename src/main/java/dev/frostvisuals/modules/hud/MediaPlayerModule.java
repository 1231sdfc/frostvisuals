package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.KeybindSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.OpenAlAudioEngine;
import dev.frostvisuals.core.StringSetting;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.core.UniversalAudioDecoder;
import dev.frostvisuals.gui.SmoothShapeRenderer;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.joml.Matrix3x2fStack;

public class MediaPlayerModule extends HudModule {
   public static MediaPlayerModule INSTANCE;
   public final ModeSetting hudStyle = this.addSetting(
      new ModeSetting("HUD Style", "Top Dynamic Island pill or draggable glass Card", "Dynamic Island", List.of("Dynamic Island", "Card"))
   );
   public final StringSetting trackPath = this.addSetting(new StringSetting("Track File", "MP3, WAV, OGG, FLAC, M4A, AAC, OPUS, WMA, MP4...", ""));
   public final ActionSetting pickTrackBtn = this.addSetting(new ActionSetting("Pick Music", "Choose Audio (MP3/FLAC/OGG/...)", this::openTrackPicker));
   public final KeybindSetting playKey = this.addSetting(new KeybindSetting("Play Key", "Hotkey to play/pause music (supports keyboard & mouse buttons)", 77));
   public final ActionSetting playPauseBtn = this.addSetting(new ActionSetting("Play / Pause", "Play / Pause", this::togglePlayPause));
   public final ActionSetting prevTrackBtn = this.addSetting(new ActionSetting("Prev Track", "Previous Track", () -> this.skipTrack(-1)));
   public final ActionSetting nextTrackBtn = this.addSetting(new ActionSetting("Next Track", "Next Track", () -> this.skipTrack(1)));
   public final ActionSetting stopBtn = this.addSetting(new ActionSetting("Stop", "Stop Playback", OpenAlAudioEngine.INSTANCE::stop));
   public final ActionSetting openFolderBtn = this.addSetting(new ActionSetting("Music Folder", "Open Music Folder", this::openMusicFolder));
   public final NumberSetting volume = this.addSetting(new NumberSetting("Volume", "Playback volume", 75.0, 5.0, 100.0, 5.0, "%"));
   public final NumberSetting startSec = this.addSetting(new NumberSetting("Start Sec", "Start timestamp in seconds", 0.0, 0.0, 300.0, 1.0, "s"));
   public final NumberSetting endSec = this.addSetting(new NumberSetting("End Sec", "End timestamp (0 = end of file)", 0.0, 0.0, 300.0, 1.0, "s"));
   public final NumberSetting repeats = this.addSetting(new NumberSetting("Repeats", "Number of times to play segment", 1.0, 1.0, 10.0, 1.0, "x"));
   public final BooleanSetting loopForever = this.addSetting(new BooleanSetting("Loop Forever", "Continuously repeat segment until stopped", false));
   public final BooleanSetting triggerLowHp = this.addSetting(new BooleanSetting("Trigger: Low HP", "Plays track when HP drops below threshold", true));
   public final NumberSetting lowHpThreshold = this.addSetting(new NumberSetting("Low HP Value", "HP threshold for Low HP trigger", 5.0, 1.0, 16.0, 0.5, " HP"));
   public final BooleanSetting triggerKill = this.addSetting(new BooleanSetting("Trigger: Kill", "Plays track when your PvP target dies", true));
   public final BooleanSetting triggerTotem = this.addSetting(new BooleanSetting("Trigger: Totem Pop", "Plays track when a Totem of Undying pops", true));
   public final BooleanSetting triggerCombat = this.addSetting(new BooleanSetting("Trigger: Combat", "Plays track when entering PvP combat", false));
   public final BooleanSetting triggerCrit = this.addSetting(new BooleanSetting("Trigger: Crit Hit", "Plays track when landing a critical hit", false));
   public final BooleanSetting triggerHeavyHit = this.addSetting(new BooleanSetting("Trigger: Heavy Hit", "Plays track when taking >= 4 HP damage", false));
   public final BooleanSetting triggerJump = this.addSetting(new BooleanSetting("Trigger: Jump", "Plays track when jumping", false));
   public final NumberSetting triggerCooldown = this.addSetting(
      new NumberSetting("Trigger Cooldown", "Minimum seconds between auto-triggers", 5.0, 1.0, 30.0, 1.0, "s")
   );
   private volatile boolean pickerBusy = false;
   private long lastTriggerMs = 0L;
   private boolean wasLowHp = false;
   private float prevHealth = 20.0F;
   private int prevTotemCount = -1;
   private LivingEntity watchedTarget = null;
   private long lastCombatTriggerMs = 0L;
   private int totemPollTick = 0;
   private float islandSlide = 0.0F;
   private long lastRenderNs = System.nanoTime();

   public MediaPlayerModule() {
      super("Media Player", "In-game music player with segment trim, repeats & PvP triggers (Low HP, Kill, Totem, etc.)", false, 12.0F, 154.0F, 184.0F, 40.0F);
      INSTANCE = this;
      KeybindManager.INSTANCE.registerAction(this.playKey, () -> this.isEnabled() || this.hasConfiguredTrack(), this::togglePlayPause);
      this.volume.onChange(v -> {
         if (v != null) {
            OpenAlAudioEngine.INSTANCE.setVolume(v.floatValue() / 100.0F);
         }
      });
      TargetTracker.INSTANCE.addHitListener((entity, crit) -> {
         if (this.isEnabled()) {
            this.watchedTarget = entity;
            if (crit && this.triggerCrit.isEnabled()) {
               this.fireTrigger("Crit Hit");
            }

            if (this.triggerCombat.isEnabled() && System.currentTimeMillis() - this.lastCombatTriggerMs > 15000L) {
               this.lastCombatTriggerMs = System.currentTimeMillis();
               this.fireTrigger("Combat");
            }
         }
      });
      TargetTracker.INSTANCE.addJumpListener(p -> {
         if (this.isEnabled() && this.triggerJump.isEnabled()) {
            this.fireTrigger("Jump");
         }
      });
   }

   @Override
   public void onEnable() {
      this.ensureMusicDir();
   }

   @Override
   public void onDisable() {
      OpenAlAudioEngine.INSTANCE.stop();
      this.wasLowHp = false;
      this.watchedTarget = null;
      this.prevTotemCount = -1;
   }

   public void onTotemPopped() {
      if (this.isEnabled() && this.triggerTotem.isEnabled()) {
         this.fireTrigger("Totem Pop");
      }
   }

   @Override
   public void onTick(MinecraftClient mc) {
      OpenAlAudioEngine.INSTANCE.tick();
      if (this.isEnabled() && mc != null && mc.player != null && mc.world != null) {
         float hp = mc.player.getHealth();
         float totalHp = hp + mc.player.getAbsorptionAmount();
         boolean nowLow = totalHp <= this.lowHpThreshold.getFloat() && hp > 0.0F;
         if (this.triggerLowHp.isEnabled() && nowLow && !this.wasLowHp) {
            this.fireTrigger("Low HP");
         }

         this.wasLowHp = nowLow;
         if (this.triggerHeavyHit.isEnabled() && this.prevHealth - hp >= 4.0F) {
            this.fireTrigger("Heavy Hit");
         }

         this.prevHealth = hp;
         if (this.watchedTarget != null) {
            if (this.watchedTarget.isAlive() && !(this.watchedTarget.getHealth() <= 0.0F)) {
               if (this.watchedTarget.isRemoved()) {
                  this.watchedTarget = null;
               }
            } else {
               if (this.triggerKill.isEnabled()) {
                  this.fireTrigger("Kill");
               }

               this.watchedTarget = null;
            }
         }

         if (this.triggerTotem.isEnabled()) {
            if (++this.totemPollTick >= 2) {
               this.totemPollTick = 0;
               int curTotems = countTotems(mc);
               if (this.prevTotemCount > 0 && curTotems < this.prevTotemCount && mc.player.hurtTime > 0) {
                  this.fireTrigger("Totem Pop");
               }
               this.prevTotemCount = curTotems;
            }
         } else {
            this.prevTotemCount = -1;
         }
      }
   }

   public void fireTrigger(String triggerName) {
      long now = System.currentTimeMillis();
      long cdMs = Math.round(this.triggerCooldown.getValue() * 1000.0);
      if (now - this.lastTriggerMs >= cdMs) {
         Path track = this.resolveEffectiveTrack();
         if (track != null) {
            this.lastTriggerMs = now;
            this.playResolved(track, triggerName);
         }
      }
   }

   public void playManual() {
      Path track = this.resolveEffectiveTrack();
      if (track != null) {
         this.playResolved(track, "Manual");
      }
   }

   private boolean hasConfiguredTrack() {
      String raw = this.trackPath.getValue();
      return raw != null && !raw.isBlank();
   }

   public void togglePlayPause() {
      if (OpenAlAudioEngine.INSTANCE.isActive()) {
         if (!this.isEnabled()) {
            this.setEnabled(true);
         }

         OpenAlAudioEngine.INSTANCE.togglePause();
      } else {
         Path track = this.resolveEffectiveTrack();
         if (track != null) {
            if (!this.isEnabled()) {
               this.setEnabled(true);
            }

            this.playResolved(track, "Manual");
         }
      }
   }

   public void skipTrack(int delta) {
      try {
         Path cur = this.resolveEffectiveTrack();
         Path dir = cur != null && cur.getParent() != null && Files.isDirectory(cur.getParent()) ? cur.getParent() : this.getMusicDir();
         if (dir == null || !Files.isDirectory(dir)) {
            return;
         }

         List<Path> tracks = new ArrayList<>();

         try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(x$0 -> Files.isRegularFile(x$0))
               .filter(
                  p -> {
                     String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                     return n.endsWith(".mp3")
                        || n.endsWith(".wav")
                        || n.endsWith(".ogg")
                        || n.endsWith(".flac")
                        || n.endsWith(".m4a")
                        || n.endsWith(".aac")
                        || n.endsWith(".opus")
                        || n.endsWith(".wma");
                  }
               )
               .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
               .forEach(tracks::add);
         }

         if (tracks.isEmpty()) {
            return;
         }

         int idx = 0;
         if (cur != null) {
            for (int i = 0; i < tracks.size(); i++) {
               if (tracks.get(i).toAbsolutePath().equals(cur.toAbsolutePath())) {
                  idx = i;
                  break;
               }
            }
         }

         int nextIdx = Math.floorMod(idx + delta, tracks.size());
         Path chosen = tracks.get(nextIdx);
         this.trackPath.setValue(chosen.toAbsolutePath().toString());
         if (!this.isEnabled()) {
            this.setEnabled(true);
         }

         this.playResolved(chosen, "Playlist");
      } catch (Throwable var10) {
      }
   }

   private void playResolved(Path track, String triggerLabel) {
      OpenAlAudioEngine.INSTANCE
         .playSegmentAsync(
            track,
            this.startSec.getFloat(),
            this.endSec.getFloat(),
            this.repeats.getInt(),
            this.loopForever.isEnabled(),
            this.volume.getFloat() / 100.0F,
            triggerLabel
         );
   }

   @Override
   public boolean isDraggable() {
      return !"Dynamic Island".equalsIgnoreCase(this.hudStyle.getValue());
   }

   @Override
   public void renderHud(DrawContext ctx, float tickDelta, boolean previewMode) {
      OpenAlAudioEngine audio = OpenAlAudioEngine.INSTANCE;
      long nowNs = System.nanoTime();
      float dt = Math.min(0.05F, Math.max(0.001F, (float)(nowNs - this.lastRenderNs) / 1.0E9F));
      this.lastRenderNs = nowNs;
      boolean active = previewMode || audio.isActive();
      float targetSlide = active ? 1.0F : 0.0F;
      this.islandSlide = this.islandSlide + (targetSlide - this.islandSlide) * Math.min(1.0F, dt * 12.0F);
      if (active || !(this.islandSlide < 0.02F)) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null) {
            TextRenderer tr = mc.textRenderer;
            int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
            String title = previewMode ? "Frost Combat Theme" : audio.getCurrentTrackName();
            String trig = previewMode ? "Low HP" : (audio.isDecoding() ? "Loading..." : audio.getActiveTriggerLabel());
            if (title.isEmpty()) {
               title = "No Track";
            }

            float elapsed = previewMode ? 14.0F : audio.getElapsedSec();
            float total = previewMode ? 80.0F : audio.getSegmentDurationSec();
            float prog = previewMode ? 0.18F : audio.getProgress();
            boolean anim = previewMode || audio.isPlaying();
            long ms = System.currentTimeMillis();
            if (!"Dynamic Island".equalsIgnoreCase(this.hudStyle.getValue())) {
               this.width = 188.0F;
               this.height = 42.0F;
               float alpha = 0.96F * this.islandSlide;
               HudRenderUtil.drawFrostedPanel(ctx, 0.0F, 0.0F, this.width, this.height, 7.0F, accent, alpha);

               for (int b = 0; b < 4; b++) {
                  float wave = anim ? 0.28F + 0.72F * Math.abs((float)Math.sin(ms * 0.0085 + b * 1.25)) : 0.25F;
                  int bh = Math.max(3, Math.round(14.0F * wave));
                  SmoothShapeRenderer.fillSolid(ctx, 8 + b * 3, 24 - bh, 2, bh, HudRenderUtil.withAlpha(accent, alpha));
               }

               String trimTitle = tr.trimToWidth(title, 108);
               HudRenderUtil.drawText(ctx, tr, trimTitle, 24.0F, 7.0F, HudRenderUtil.withAlpha(-722689, alpha), true);
               if (!trig.isEmpty()) {
                  float tw = HudRenderUtil.getScaledTextWidth(tr, trig, 0.78F);
                  float tx = this.width - 8.0F - tw;
                  if (tx > 24.0F + HudRenderUtil.getTextWidth(tr, trimTitle) + 4.0F) {
                     HudRenderUtil.drawRoundedRect(ctx, tx - 3.0F, 6.0F, tw + 6.0F, 10.0F, 4.0F, HudRenderUtil.withAlpha(accent, 0.22F * alpha));
                     HudRenderUtil.drawScaledText(ctx, tr, trig, tx, 7.2F, 0.78F, HudRenderUtil.withAlpha(accent, alpha), false);
                  }
               }

               String timeStr = formatTime(elapsed) + " / " + formatTime(total);
               HudRenderUtil.drawScaledText(ctx, tr, timeStr, 24.0F, 18.5F, 0.84F, HudRenderUtil.withAlpha(-6641476, alpha), false);
               int barX = 8;
               int barY = 32;
               int barW = Math.round(this.width) - 16;
               int barH = 3;
               HudStyleRenderer.drawProgressBar(
                  ctx,
                  barX,
                  barY,
                  barW,
                  barH,
                  1.5F,
                  prog,
                  HudRenderUtil.withAlpha(1428829254, alpha),
                  HudRenderUtil.withAlpha(accent, alpha),
                  HudRenderUtil.withAlpha(ThemeManager.INSTANCE.lerpColor(accent, -1, 0.3F), alpha),
                  0
               );
            } else {
               float sc = this.getHudScale();
               if (!previewMode && Math.abs(sc - 1.0F) > 0.01F) {
                  float cx = ctx.getScaledWindowWidth() * 0.5F;
                  Matrix3x2fStack m = ctx.getMatrices();
                  m.pushMatrix();
                  m.translate(cx, 0.0F);
                  m.scale(sc, sc);
                  m.translate(-cx, 0.0F);
                  this.renderDynamicIsland(ctx, tr, accent, title, trig, elapsed, total, prog, anim, ms, this.islandSlide, false);
                  m.popMatrix();
               } else {
                  this.renderDynamicIsland(ctx, tr, accent, title, trig, elapsed, total, prog, anim, ms, this.islandSlide, previewMode);
               }
            }
         }
      }
   }

   private void renderDynamicIsland(
      DrawContext ctx,
      TextRenderer tr,
      int accent,
      String title,
      String trig,
      float elapsed,
      float total,
      float prog,
      boolean anim,
      long ms,
      float slide,
      boolean previewMode
   ) {
      int sw = ctx.getScaledWindowWidth();
      String timeStr = formatTime(elapsed) + " / " + formatTime(total);
      String leftBadge = anim ? "▶" : "⏸";
      int titleW = Math.min(118, Math.round(HudRenderUtil.getTextWidth(tr, title)));
      int timeW = Math.round(HudRenderUtil.getScaledTextWidth(tr, timeStr, 0.86F));
      int trigW = trig.isEmpty() ? 0 : Math.round(HudRenderUtil.getScaledTextWidth(tr, trig, 0.78F)) + 12;
      int pillW = Math.max(190, Math.min(280, 44 + titleW + trigW + timeW + 18));
      int pillH = 28;
      int ix = previewMode ? 0 : (sw - pillW) / 2;
      int iy = previewMode ? 0 : Math.round(-pillH + (pillH + 8) * slide);
      this.width = pillW;
      this.height = pillH;
      float alpha = Math.max(0.05F, slide);
      HudStyleRenderer.drawDynamicIsland(ctx, ix, iy, pillW, pillH, accent, alpha);
      int eqBaseX = ix + 10;
      int eqBottomY = iy + 18;

      for (int b = 0; b < 5; b++) {
         float wave = anim ? 0.24F + 0.76F * Math.abs((float)Math.sin(ms * 0.0095 + b * 1.1)) : 0.25F;
         int bh = Math.max(3, Math.round(11.0F * wave));
         int col = ThemeManager.INSTANCE.lerpColor(accent, ThemeManager.INSTANCE.getSecondaryAccentColor(), b / 4.0F);
         SmoothShapeRenderer.fillSolid(ctx, eqBaseX + b * 3, eqBottomY - bh, 2, bh, HudRenderUtil.withAlpha(col, alpha));
      }

      int textX = ix + 29;
      String shownTitle = tr.trimToWidth(leftBadge + " " + title, Math.max(48, pillW - 44 - timeW - trigW));
      HudRenderUtil.drawText(ctx, tr, shownTitle, textX, iy + 7.0F, HudRenderUtil.withAlpha(-722689, alpha), true);
      int rightEdge = ix + pillW - 11;
      int timeX = rightEdge - timeW;
      HudRenderUtil.drawScaledText(ctx, tr, timeStr, timeX, iy + 7.5F, 0.86F, HudRenderUtil.withAlpha(-5325872, alpha), false);
      if (!trig.isEmpty()) {
         int chipW = Math.round(HudRenderUtil.getScaledTextWidth(tr, trig, 0.78F)) + 8;
         int chipX = timeX - chipW - 6;
         if (chipX > textX + HudRenderUtil.getTextWidth(tr, shownTitle) + 4.0F) {
            HudRenderUtil.drawRoundedRect(ctx, chipX, iy + 6, chipW, 11.0F, 5.0F, HudRenderUtil.withAlpha(accent, 0.22F * alpha));
            HudRenderUtil.drawScaledText(ctx, tr, trig, chipX + 4, iy + 7.5F, 0.78F, HudRenderUtil.withAlpha(accent, alpha), false);
         }
      }

      int barX = ix + 14;
      int barY = iy + pillH - 5;
      int barW = pillW - 28;
      HudStyleRenderer.drawProgressBar(
         ctx,
         barX,
         barY,
         barW,
         2.0F,
         1.0F,
         prog,
         HudRenderUtil.withAlpha(1211779168, alpha),
         HudRenderUtil.withAlpha(accent, alpha),
         HudRenderUtil.withAlpha(ThemeManager.INSTANCE.getSecondaryAccentColor(), alpha),
         HudRenderUtil.withAlpha(accent, 0.24F * alpha)
      );
   }

   private static String formatTime(float sec) {
      int s = Math.max(0, Math.round(sec));
      int m = s / 60;
      int rem = s % 60;
      return rem < 10 ? m + ":0" + rem : m + ":" + rem;
   }

   private static int countTotems(MinecraftClient mc) {
      int c = 0;
      PlayerInventory inv = mc.player.getInventory();

      for (int i = 0; i < inv.size(); i++) {
         ItemStack st = inv.getStack(i);
         if (!st.isEmpty() && st.isOf(Items.TOTEM_OF_UNDYING)) {
            c += st.getCount();
         }
      }

      return c;
   }

   public Path getMusicDir() {
      return ConfigManager.INSTANCE.getConfigDir().resolve("music");
   }

   private void ensureMusicDir() {
      try {
         Files.createDirectories(this.getMusicDir());
      } catch (Exception var2) {
      }
   }

   private Path resolveEffectiveTrack() {
      String raw = this.trackPath.getValue();
      if (raw != null && !raw.isBlank()) {
         Path p = Path.of(raw.trim());
         if (Files.isRegularFile(p)) {
            return p;
         }
      }

      try {
         Path var3;
         try (Stream<Path> stream = Files.list(this.getMusicDir())) {
            var3 = stream.filter(UniversalAudioDecoder::isSupportedAudioFile).findFirst().orElse(null);
         }

         return var3;
      } catch (Exception var7) {
         return null;
      }
   }

   private void openTrackPicker() {
      if (!this.pickerBusy) {
         this.pickerBusy = true;
         Thread t = new Thread(
            () -> {
               try {
                  this.ensureMusicDir();
                  String initDir = this.getMusicDir().toAbsolutePath().toString().replace("'", "''");
                  String safeFilter = "All Audio & Media (*.mp3;*.wav;*.ogg;*.flac;*.m4a;*.aac;*.opus;*.wma;*.aiff;*.weba;*.mka;*.mp4;*.webm;*.mkv;*.mov;*.avi)|*.mp3;*.wav;*.ogg;*.flac;*.m4a;*.aac;*.opus;*.wma;*.alac;*.aiff;*.aif;*.au;*.weba;*.mka;*.mp2;*.mpa;*.amr;*.ac3;*.ape;*.wv;*.mp4;*.webm;*.mkv;*.mov;*.avi;*.wmv;*.3gp;*.asf;*.adts|All Files (*.*)|*.*"
                     .replace("'", "''");
                  String script = "Add-Type -AssemblyName System.Windows.Forms; $d = New-Object System.Windows.Forms.OpenFileDialog; $d.Title = 'Choose Media Player Track (MP3, WAV, OGG, FLAC, M4A, OPUS, ...)'; $d.Filter = '"
                     + safeFilter
                     + "'; $d.InitialDirectory = '"
                     + initDir
                     + "'; $top = New-Object System.Windows.Forms.Form; $top.TopMost = $true; if ($d.ShowDialog($top) -eq [System.Windows.Forms.DialogResult]::OK) { Write-Output $d.FileName }";
                  Process proc = new ProcessBuilder("powershell.exe", "-NoProfile", "-STA", "-Command", script).redirectErrorStream(true).start();
                  String chosen = null;
                  BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8));

                  try {
                     while (true) {
                        String line;
                        if ((line = br.readLine()) == null) {
                           proc.waitFor();
                           break;
                        }

                        if (!line.isBlank()) {
                           chosen = line.trim();
                        }
                     }
                  } catch (Throwable var15) {
                     try {
                        br.close();
                     } catch (Throwable var14) {
                        var15.addSuppressed(var14);
                     }

                     throw var15;
                  }

                  br.close();
                  if (chosen != null && !chosen.isBlank()) {
                     String finalChosen = chosen;
                     MinecraftClient mc = MinecraftClient.getInstance();
                     if (mc != null) {
                        mc.execute(() -> {
                           this.trackPath.setValue(finalChosen);
                           if (!this.isEnabled()) {
                              this.setEnabled(true);
                           }

                           ConfigManager.INSTANCE.saveDefault();
                        });
                     }
                  }
               } catch (Exception var16) {
               } finally {
                  this.pickerBusy = false;
               }
            },
            "FrostVisuals-MusicPicker"
         );
         t.setDaemon(true);
         t.start();
      }
   }

   private void openMusicFolder() {
      this.ensureMusicDir();
      Thread t = new Thread(() -> {
         try {
            new ProcessBuilder("explorer.exe", this.getMusicDir().toAbsolutePath().toString()).start();
         } catch (Exception var2) {
         }
      }, "FrostVisuals-OpenMusicFolder");
      t.setDaemon(true);
      t.start();
   }
}
