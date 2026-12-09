package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
   @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
   private static void frost$onRenderFireHead(MatrixStack matrices, VertexConsumerProvider vertexConsumers, Sprite sprite, CallbackInfo ci) {
      if (RenderHooks.noFire) {
         if (RenderHooks.noFireHide) {
            ci.cancel();
         } else {
            matrices.push();
            matrices.translate(0.0F, RenderHooks.noFireOffset, 0.0F);
         }
      }
   }

   @Inject(method = "renderFireOverlay", at = @At("RETURN"))
   private static void frost$onRenderFireReturn(MatrixStack matrices, VertexConsumerProvider vertexConsumers, Sprite sprite, CallbackInfo ci) {
      if (RenderHooks.noFire && !RenderHooks.noFireHide) {
         matrices.pop();
      }
   }

   @Inject(method = "renderInWallOverlay", at = @At("HEAD"), cancellable = true)
   private static void frost$onRenderInWall(Sprite sprite, MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
      if (RenderHooks.noInWallOverlay) {
         ci.cancel();
      }
   }

   @Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true)
   private static void frost$onRenderUnderwater(MinecraftClient client, MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
      if (RenderHooks.noRenderUnderwater) {
         ci.cancel();
      }
   }
}
