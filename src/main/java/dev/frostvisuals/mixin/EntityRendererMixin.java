package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
   @Inject(method = "hasLabel", at = @At("HEAD"), cancellable = true)
   private void frost$onHasLabel(T entity, double squaredDistanceToCamera, CallbackInfoReturnable<Boolean> cir) {
      if (RenderHooks.customNameTags && entity instanceof PlayerEntity) {
         cir.setReturnValue(false);
      } else {
         if (RenderHooks.optimizerLabelCulling && !(entity instanceof PlayerEntity) && squaredDistanceToCamera > RenderHooks.optimizerLabelDistSq) {
            cir.setReturnValue(false);
         }
      }
   }

   @Inject(method = "updateShadow(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/entity/state/EntityRenderState;)V", at = @At("HEAD"), cancellable = true)
   private void frost$skipEntityShadowWork(T entity, S state, CallbackInfo ci) {
      if (RenderHooks.optimizerNoShadows) {
         if (state != null) {
            state.shadowPieces.clear();
         }

         ci.cancel();
      }
   }
}
