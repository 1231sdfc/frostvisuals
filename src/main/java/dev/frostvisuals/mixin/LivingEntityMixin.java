package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.TargetTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
   @Inject(method = "jump", at = @At("TAIL"))
   private void frost$onJump(CallbackInfo ci) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player != null && (Object)this == mc.player) {
         TargetTracker.INSTANCE.onPlayerJump((ClientPlayerEntity)(Object)this);
      }
   }

   @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
   private void frost$onGetHandSwingDuration(CallbackInfoReturnable<Integer> cir) {
      if (RenderHooks.customHand && RenderHooks.swingSpeed != 1.0F) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && (Object)this == mc.player) {
            int scaled = Math.max(1, Math.round(((Integer)cir.getReturnValue()).intValue() / Math.max(0.1F, RenderHooks.swingSpeed)));
            cir.setReturnValue(scaled);
         }
      }
   }
}
