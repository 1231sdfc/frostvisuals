package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.SoundSystem.PlayResult;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
public class SoundManagerMixin {
   @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;", at = @At("HEAD"), cancellable = true)
   private void frost$onPlaySound(SoundInstance sound, CallbackInfoReturnable<PlayResult> cir) {
      if (RenderHooks.customTotem && RenderHooks.customTotemMuteVanilla && sound != null) {
         Identifier id = sound.getId();
         if (id != null && "minecraft".equals(id.getNamespace()) && "item.totem.use".equals(id.getPath())) {
            cir.setReturnValue(PlayResult.NOT_STARTED);
         }
      }
   }
}
