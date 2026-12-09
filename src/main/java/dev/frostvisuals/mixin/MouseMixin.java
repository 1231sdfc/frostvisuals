package dev.frostvisuals.mixin;

import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
   @Shadow
   @Final
   private MinecraftClient client;

   @Inject(method = "onMouseButton", at = @At("HEAD"))
   private void frost$onMouseButton(long window, MouseInput input, int action, CallbackInfo ci) {
      if (this.client != null && this.client.getWindow() != null && window == this.client.getWindow().getHandle()) {
         if (action == 1 || action == 0) {
            int code = KeybindManager.fromMouseButton(input.button());
            if (KeybindManager.isValidCode(code)) {
               KeybindManager.INSTANCE.onPhysicalInput(this.client, code, action);
            }
         }
      }
   }

   @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
   private void frost$onMouseScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      if (RenderHooks.zoomActive
         && RenderHooks.onZoomScroll != null
         && this.client.currentScreen == null
         && window == this.client.getWindow().getHandle()) {
         RenderHooks.onZoomScroll.accept(vertical);
         ci.cancel();
      }
   }
}
