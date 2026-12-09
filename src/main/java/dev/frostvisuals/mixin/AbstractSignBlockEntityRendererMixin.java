package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.render.block.entity.AbstractSignBlockEntityRenderer;
import net.minecraft.client.render.block.entity.state.SignBlockEntityRenderState;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignBlockEntityRenderer.class)
public class AbstractSignBlockEntityRendererMixin {
   @Inject(method = "renderText", at = @At("HEAD"), cancellable = true)
   private void frost$cullDistantSignText(
      SignBlockEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, boolean front, CallbackInfo ci
   ) {
      if (RenderHooks.optimizerSignTextCulling && RenderHooks.camValid && state != null && state.pos != null) {
         BlockPos pos = state.pos;
         double dx = pos.getX() + 0.5 - RenderHooks.camX;
         double dy = pos.getY() + 0.5 - RenderHooks.camY;
         double dz = pos.getZ() + 0.5 - RenderHooks.camZ;
         if (dx * dx + dy * dy + dz * dz > RenderHooks.optimizerSignTextDistSq) {
            ci.cancel();
         }
      }
   }
}
