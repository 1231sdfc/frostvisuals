package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleManager.class)
public class ParticleManagerMixin {
   @Unique
   private int frost$spawnedThisTick = 0;

   @Inject(method = "tick", at = @At("HEAD"))
   private void frost$resetParticleBudget(CallbackInfo ci) {
      this.frost$spawnedThisTick = 0;
   }

   @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true)
   private void frost$cullParticle(
      ParticleEffect parameters, double x, double y, double z, double velocityX, double velocityY, double velocityZ, CallbackInfoReturnable<Particle> cir
   ) {
      if (RenderHooks.optimizerDisableAllParticles) {
         cir.setReturnValue(null);
         return;
      }

      if (RenderHooks.optimizerCullParticles) {
         ParticleType<?> type = parameters.getType();
         if (type != ParticleTypes.CRIT
            && type != ParticleTypes.ENCHANTED_HIT
            && type != ParticleTypes.DAMAGE_INDICATOR
            && type != ParticleTypes.TOTEM_OF_UNDYING
            && type != ParticleTypes.SWEEP_ATTACK) {
            if (RenderHooks.camValid) {
               double dx = x - RenderHooks.camX;
               double dy = y - RenderHooks.camY;
               double dz = z - RenderHooks.camZ;
               double distSq = dx * dx + dy * dy + dz * dz;
               if (distSq > RenderHooks.optimizerParticleDistSq) {
                  cir.setReturnValue(null);
                  return;
               }

               if (distSq > 64.0) {
                  double dot = dx * RenderHooks.camFwdX + dy * RenderHooks.camFwdY + dz * RenderHooks.camFwdZ;
                  if (dot < -2.0) {
                     cir.setReturnValue(null);
                     return;
                  }
               }
            }

            if (++this.frost$spawnedThisTick > RenderHooks.optimizerParticleBudget) {
               cir.setReturnValue(null);
            }
         }
      }
   }
}
