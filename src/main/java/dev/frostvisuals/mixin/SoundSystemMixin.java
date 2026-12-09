package dev.frostvisuals.mixin;

import net.minecraft.client.option.GameOptions;
import net.minecraft.client.sound.SoundSystem;
import net.minecraft.sound.SoundCategory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundSystem.class)
public abstract class SoundSystemMixin {
   @Shadow
   private boolean started;
   @Shadow
   @Final
   private GameOptions options;
   @Unique
   private long frost$lastRecoveryAttemptMs = 0L;

   @Shadow
   public abstract void reloadSounds();

   @Inject(method = "tick(Z)V", at = @At("TAIL"))
   private void frost$onSoundSystemTick(boolean paused, CallbackInfo ci) {
      if (!this.started && this.options != null && this.options.getSoundVolume(SoundCategory.MASTER) > 0.0F) {
         long now = System.currentTimeMillis();
         if (now - this.frost$lastRecoveryAttemptMs >= 3000L) {
            this.frost$lastRecoveryAttemptMs = now;

            try {
               this.reloadSounds();
            } catch (Throwable var6) {
            }
         }
      }
   }
}
