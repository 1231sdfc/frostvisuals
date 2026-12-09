package dev.frostvisuals.mixin;

import dev.frostvisuals.gui.SmoothBatcher;
import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DrawContext.class)
public class DrawContextMixin {
   @Inject(method = "enableScissor", at = @At("HEAD"))
   private void frost$flushBeforeEnableScissor(int x1, int y1, int x2, int y2, CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flush((DrawContext)(Object)this);
      }
   }

   @Inject(method = "disableScissor", at = @At("HEAD"))
   private void frost$flushBeforeDisableScissor(CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flush((DrawContext)(Object)this);
      }
   }

   @Inject(method = "createNewRootLayer", at = @At("HEAD"))
   private void frost$flushBeforeNewRootLayer(CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flush((DrawContext)(Object)this);
      }
   }
}
