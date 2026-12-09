package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.StringSetting;
import dev.frostvisuals.core.ThemeManager;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix3x2fStack;

public class CustomTotemModule extends Module {
   public final ModeSetting animation = this.addSetting(
      new ModeSetting("Animation", "Pop animation style", "Bounce", List.of("Classic", "Spin", "Bounce", "Zoom"))
   );
   public final NumberSetting scale = this.addSetting(new NumberSetting("Scale", "Totem image size multiplier", 1.0, 0.4, 2.2, 0.1, "x"));
   public final NumberSetting duration = this.addSetting(new NumberSetting("Duration", "How long the pop animation stays on screen", 1.6, 0.5, 4.0, 0.1, "s"));
   public final NumberSetting volume = this.addSetting(new NumberSetting("Sound Volume", "Custom totem audio volume", 85.0, 0.0, 100.0, 5.0, "%"));
   public final BooleanSetting muteVanilla = this.addSetting(new BooleanSetting("Mute Vanilla", "Mutes the default Minecraft totem pop sound", true));
   public final StringSetting imagePath = this.addSetting(new StringSetting("Image Path", "Custom .png/.jpg file path", ""));
   public final StringSetting soundPath = this.addSetting(new StringSetting("Sound Path", "Custom .wav/.ogg file path", ""));
   private final TotemMediaLoader media = new TotemMediaLoader();
   private volatile boolean textureDirty = true;
   private volatile boolean soundCheckDirty = true;
   private boolean cachedHasSound = false;
   private volatile long popStartMs = 0L;
   public final ActionSetting pickImageBtn = this.addSetting(new ActionSetting("Pick Image", "Choose Image (.png/.jpg)", this::openImageFilePicker));
   public final ActionSetting pickSoundBtn = this.addSetting(new ActionSetting("Pick Sound", "Choose Sound (MP3/WAV/OGG/...)", this::openSoundFilePicker));
   public final ActionSetting openFolderBtn = this.addSetting(new ActionSetting("Totem Folder", "Open Totem Folder", () -> this.media.openTotemFolderAsync()));
   public final ActionSetting testPopBtn = this.addSetting(new ActionSetting("Test Pop", "Test Totem Pop", this::triggerPop));

   public CustomTotemModule() {
      super("Custom Totem", "Use your own photo (.png/.jpg) and sound (.wav/.ogg) on Totem pop", Category.VISUALS, false);
      this.imagePath.onChange(p -> this.textureDirty = true);
      this.soundPath.onChange(p -> this.soundCheckDirty = true);
      RenderHooks.onTotemPopCallback = this::triggerPop;
   }

   @Override
   public void onEnable() {
      this.media.ensureTotemDir();
      this.soundCheckDirty = true;
      this.syncHooks();
      this.textureDirty = true;
   }

   @Override
   public void onDisable() {
      RenderHooks.customTotem = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.media.tickCleanupOpenAl();
      this.syncHooks();
      if (this.textureDirty && client != null && client.getTextureManager() != null) {
         this.textureDirty = false;
         this.media.reloadTexture(client, this.imagePath.getValue());
      }
   }

   private void syncHooks() {
      if (this.soundCheckDirty) {
         this.soundCheckDirty = false;
         this.cachedHasSound = this.media.resolveEffectiveSoundPath(this.soundPath.getValue()) != null;
      }

      RenderHooks.customTotem = this.isEnabled();
      RenderHooks.customTotemMuteVanilla = this.muteVanilla.isEnabled() && this.cachedHasSound;
      RenderHooks.customTotemHideVanillaAnim = true;
      RenderHooks.onTotemPopCallback = this::triggerPop;
   }

   public void triggerPop() {
      if (!this.isEnabled()) {
         this.setEnabled(true);
      }
      this.popStartMs = System.currentTimeMillis();
      this.textureDirty = true;
      this.media.playSoundAsync(this.soundPath.getValue(), this.volume.getFloat() / 100.0F);
   }

   private void openImageFilePicker() {
      this.media.openFilePickerAsync("Choose Custom Totem Image", "Images (*.png;*.jpg;*.jpeg)|*.png;*.jpg;*.jpeg|All Files (*.*)|*.*", chosen -> {
         this.imagePath.setValue(chosen);
         this.textureDirty = true;
         ConfigManager.INSTANCE.saveDefault();
      });
   }

   private void openSoundFilePicker() {
      this.media
         .openFilePickerAsync(
            "Choose Custom Totem Sound (MP3, WAV, OGG, FLAC, M4A, ...)",
            "All Audio & Media (*.mp3;*.wav;*.ogg;*.flac;*.m4a;*.aac;*.opus;*.wma;*.aiff;*.weba;*.mka;*.mp4;*.webm;*.mkv;*.mov;*.avi)|*.mp3;*.wav;*.ogg;*.flac;*.m4a;*.aac;*.opus;*.wma;*.alac;*.aiff;*.aif;*.au;*.weba;*.mka;*.mp2;*.mpa;*.amr;*.ac3;*.ape;*.wv;*.mp4;*.webm;*.mkv;*.mov;*.avi;*.wmv;*.3gp;*.asf;*.adts|All Files (*.*)|*.*",
            chosen -> {
               this.soundPath.setValue(chosen);
               ConfigManager.INSTANCE.saveDefault();
            }
         );
   }

   public void renderOverlay(DrawContext ctx) {
      if (this.isEnabled() && this.popStartMs != 0L) {
         long totalMs = Math.round(this.duration.getValue() * 1000.0);
         long elapsed = System.currentTimeMillis() - this.popStartMs;
         if (elapsed >= 0L && elapsed < totalMs) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (this.textureDirty && mc != null) {
               this.textureDirty = false;
               this.media.reloadTexture(mc, this.imagePath.getValue());
            }

            float t = (float)elapsed / (float)totalMs;
            float alpha = t < 0.12F ? t / 0.12F : (t > 0.72F ? Math.max(0.0F, 1.0F - (t - 0.72F) / 0.28F) : 1.0F);
            float animScale = this.scale.getFloat();
            float rotDeg = 0.0F;
            float offsetY = 0.0F;
            String style = this.animation.getValue();
            if ("Spin".equalsIgnoreCase(style)) {
               float ease = 1.0F - (float)Math.pow(1.0F - Math.min(1.0F, t * 2.5F), 3.0);
               animScale *= 0.35F + 0.85F * ease;
               rotDeg = (1.0F - ease) * 360.0F;
            } else if ("Bounce".equalsIgnoreCase(style)) {
               float bounce = (float)Math.sin(Math.min(1.0F, t * 2.8F) * Math.PI * 0.65F);
               animScale *= 0.4F + 0.82F * bounce;
               offsetY = (float)Math.sin(t * Math.PI * 3.0) * -8.0F * (1.0F - t);
            } else if ("Zoom".equalsIgnoreCase(style)) {
               animScale *= 0.25F + 1.15F * t;
            } else {
               float f = (float)Math.sin(Math.min(1.0F, t * 2.2F) * Math.PI * 0.5);
               animScale *= 0.5F + 0.65F * f;
               rotDeg = (float)Math.sin(t * Math.PI * 2.0) * 14.0F;
            }

            int sw = ctx.getScaledWindowWidth();
            int sh = ctx.getScaledWindowHeight();
            float baseSize = Math.min(sw, sh) * 0.36F * animScale;
            int texW = this.media.getTexWidth();
            int texH = this.media.getTexHeight();
            float aspect = texH > 0 ? (float)texW / texH : 1.0F;
            int drawW = Math.max(16, Math.round(aspect >= 1.0F ? baseSize : baseSize * aspect));
            int drawH = Math.max(16, Math.round(aspect >= 1.0F ? baseSize / aspect : baseSize));
            Matrix3x2fStack matrices = ctx.getMatrices();
            matrices.pushMatrix();
            matrices.translate(sw * 0.5F, sh * 0.5F + offsetY);
            if (rotDeg != 0.0F) {
               matrices.rotate((float)Math.toRadians(rotDeg));
            }

            int tint = ThemeManager.INSTANCE.withAlpha(-1, alpha);
            if (this.media.isTextureReady()) {
               ctx.drawTexture(
                  RenderPipelines.GUI_TEXTURED, TotemMediaLoader.CUSTOM_TOTEM_TEX_ID, -drawW / 2, -drawH / 2, 0.0F, 0.0F, drawW, drawH, drawW, drawH, tint
               );
            } else {
               int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
               int bw = Math.max(110, drawW);
               int bh = 46;
               ctx.fill(-bw / 2, -bh / 2, bw / 2, bh / 2, ThemeManager.INSTANCE.withAlpha(-15723233, 0.85F * alpha));
               ctx.fill(-bw / 2, -bh / 2, bw / 2, -bh / 2 + 2, ThemeManager.INSTANCE.withAlpha(accent, alpha));
               if (mc != null && mc.textRenderer != null) {
                  String msg = "TOTEM POP!";
                  String hint = "Pick Image in ClickGUI";
                  ctx.drawText(mc.textRenderer, msg, -mc.textRenderer.getWidth(msg) / 2, -10, ThemeManager.INSTANCE.withAlpha(accent, alpha), true);
                  ctx.drawText(mc.textRenderer, hint, -mc.textRenderer.getWidth(hint) / 2, 4, ThemeManager.INSTANCE.withAlpha(-3418655, alpha), false);
               }
            }

            matrices.popMatrix();
         } else {
            this.popStartMs = 0L;
         }
      }
   }
}
