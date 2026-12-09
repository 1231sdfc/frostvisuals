package dev.frostvisuals.mixin;

import dev.frostvisuals.core.KeybindManager;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
   @Shadow
   @Final
   private MinecraftClient client;

   @Inject(method = "onKey", at = @At("HEAD"))
   private void frost$onKey(long window, int action, KeyInput input, CallbackInfo ci) {
      if (this.client != null && this.client.getWindow() != null && window == this.client.getWindow().getHandle()) {
         if (action == 1 || action == 0) {
            int code = KeybindManager.resolveKey(input);
            if (KeybindManager.isValidCode(code)) {
               KeybindManager.INSTANCE.onPhysicalInput(this.client, code, action);
            }
         }
      }
   }
}
