package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.TargetTracker;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {
   @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
   private void frost$onAttackEntity(PlayerEntity player, Entity target, CallbackInfo ci) {
      if (RenderHooks.fakePlayerAttackInterceptor != null && RenderHooks.fakePlayerAttackInterceptor.test(target)) {
         TargetTracker.INSTANCE.onAttack(target);
         ci.cancel();
      } else {
         TargetTracker.INSTANCE.onAttack(target);
      }
   }
}
