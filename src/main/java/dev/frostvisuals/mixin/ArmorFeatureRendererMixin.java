package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmorFeatureRenderer.class)
public class ArmorFeatureRendererMixin<S extends BipedEntityRenderState> {
   @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V", at = @At("HEAD"), cancellable = true)
   private void frost$cullDistantArmor(
      MatrixStack matrices, OrderedRenderCommandQueue queue, int light, S state, float limbAngle, float limbDistance, CallbackInfo ci
   ) {
      if (state == null) {
         return;
      }
      if (RenderHooks.noArmorMode > 0 && state instanceof PlayerEntityRenderState ps) {
         if (RenderHooks.noArmorMode == 2) {
            ci.cancel();
            return;
         }
         if (RenderHooks.noArmorMode == 1) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.player != null && ps.id == mc.player.getId()) {
               ci.cancel();
               return;
            }
         }
      }
      if (RenderHooks.optimizerDistantArmorCull && state.squaredDistanceToCamera > RenderHooks.optimizerArmorCullDistSq) {
         ci.cancel();
      }
   }
}
