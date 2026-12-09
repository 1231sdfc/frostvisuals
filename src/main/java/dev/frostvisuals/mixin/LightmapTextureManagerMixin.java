package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapTextureManager.class)
public class LightmapTextureManagerMixin {
   @Shadow
   private boolean dirty;
   @Unique
   private boolean frost$wasFullBright = false;

   @Inject(method = "update", at = @At("HEAD"))
   private void frost$onUpdateHead(float tickProgress, CallbackInfo ci) {
      if (RenderHooks.fullBright != this.frost$wasFullBright) {
         this.frost$wasFullBright = RenderHooks.fullBright;
         this.dirty = true;
      }
   }

   @Redirect(method = "update", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
   private float frost$overrideGamma(Double instance) {
      return RenderHooks.fullBright ? 16.0F : instance.floatValue();
   }
}
