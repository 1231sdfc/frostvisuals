package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin<S extends LivingEntityRenderState> {
   @Inject(method = "getMixColor", at = @At("HEAD"), cancellable = true)
   private void frost$onGetMixColor(S state, CallbackInfoReturnable<Integer> cir) {
      if (RenderHooks.customHitColor && state.hurt) {
         cir.setReturnValue(RenderHooks.hitColor);
      }
   }

   @Inject(method = "getOverlay", at = @At("HEAD"), cancellable = true)
   private static void frost$onGetOverlay(LivingEntityRenderState state, float whiteOverlayProgress, CallbackInfoReturnable<Integer> cir) {
      if (RenderHooks.customHitColor && RenderHooks.suppressVanillaHitFlash && state.hurt) {
         cir.setReturnValue(OverlayTexture.packUv(OverlayTexture.getU(whiteOverlayProgress), OverlayTexture.getV(false)));
      }
   }
}
