package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.StringSetting;
import dev.frostvisuals.core.SynthSoundUtil;
import dev.frostvisuals.core.TargetTracker;
import java.util.List;

public class HitSoundModule extends Module {
   public final ModeSetting soundMode = this.addSetting(
      new ModeSetting("Sound", "Built-in hit chime or custom audio file", "Bell", List.of("Bell", "Click", "Glass", "Pop", "Custom File"))
   );
   public final NumberSetting volume = this.addSetting(new NumberSetting("Volume", "Hit sound loudness", 70.0, 10.0, 100.0, 5.0, "%"));
   public final NumberSetting pitch = this.addSetting(new NumberSetting("Pitch", "Base sound pitch", 1.0, 0.5, 1.8, 0.05, "x"));
   public final BooleanSetting critBoost = this.addSetting(
      new BooleanSetting("Crit Pitch Boost", "Raises pitch on critical hits for instant audio feedback", true)
   );
   public final StringSetting customFile = this.addSetting(new StringSetting("Audio File", "Custom MP3/WAV/OGG sound file for Custom File mode", ""));
   public final ActionSetting browseBtn = this.addSetting(new ActionSetting("Choose Sound", "Browse Hit Sound...", this::browseAudio));
   public final ActionSetting testBtn = this.addSetting(new ActionSetting("Test Hit", "Preview Sound", () -> this.playSound(false)));

   public HitSoundModule() {
      super("Hit Sound", "Custom OpenAL hit & crit chimes (Bell, Click, Glass, Pop or MP3/WAV)", Category.HUD, false);
      TargetTracker.INSTANCE.addHitListener((entity, crit) -> {
         if (this.isEnabled()) {
            this.playSound(crit);
         }
      });
   }

   private void playSound(boolean crit) {
      float vol = this.volume.getFloat() / 100.0F;
      float p = this.pitch.getFloat() * (crit && this.critBoost.isEnabled() ? 1.24F : 1.0F);
      if ("Custom File".equalsIgnoreCase(this.soundMode.getValue()) && !this.customFile.getValue().isBlank()) {
         SynthSoundUtil.playCustomFile(this.customFile.getValue(), vol, p);
      } else {
         SynthSoundUtil.playPreset(this.soundMode.getValue(), vol, p);
      }
   }

   private void browseAudio() {
      Thread t = new Thread(
         () -> {
            try {
               ProcessBuilder pb = new ProcessBuilder(
                  "powershell.exe",
                  "-NoProfile",
                  "-STA",
                  "-Command",
                  "Add-Type -AssemblyName System.Windows.Forms; $d = New-Object System.Windows.Forms.OpenFileDialog; $d.Filter = 'Audio (*.mp3;*.wav;*.ogg;*.flac;*.m4a)|*.mp3;*.wav;*.ogg;*.flac;*.m4a|All (*.*)|*.*'; if ($d.ShowDialog() -eq 'OK') { Write-Output $d.FileName }"
               );
               Process p = pb.start();
               String out = new String(p.getInputStream().readAllBytes()).trim();
               p.waitFor();
               if (!out.isEmpty()) {
                  this.customFile.setValue(out);
                  this.soundMode.setValue("Custom File");
               }
            } catch (Throwable var4) {
            }
         },
         "FrostVisuals-HitSoundPicker"
      );
      t.setDaemon(true);
      t.start();
   }
}
