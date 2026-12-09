package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.InactivityFpsLimiter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InactivityFpsLimiter.class)
public class InactivityFpsLimiterMixin {
   @Shadow
   @Final
   private MinecraftClient client;

   @Inject(method = "update", at = @At("RETURN"), cancellable = true)
   private void frost$limitUnfocusedFps(CallbackInfoReturnable<Integer> cir) {
      if (RenderHooks.optimizerDynamicFps && this.client != null && !this.client.isWindowFocused()) {
         int limit = Math.max(5, Math.min(60, RenderHooks.optimizerUnfocusedFps));
         if ((Integer)cir.getReturnValue() > limit) {
            cir.setReturnValue(limit);
         }
      }
   }
}
