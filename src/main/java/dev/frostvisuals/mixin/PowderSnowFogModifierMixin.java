package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.fog.PowderSnowFogModifier;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PowderSnowFogModifier.class)
public class PowderSnowFogModifierMixin {
   @Inject(method = "shouldApply", at = @At("HEAD"), cancellable = true)
   private void frost$onShouldApply(CameraSubmersionType submersionType, Entity cameraEntity, CallbackInfoReturnable<Boolean> cir) {
      if (RenderHooks.noPowderSnow) {
         cir.setReturnValue(false);
      }
   }
}
