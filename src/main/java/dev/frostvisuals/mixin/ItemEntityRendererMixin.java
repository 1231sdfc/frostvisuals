package dev.frostvisuals.mixin;

import dev.frostvisuals.core.ItemPhysicsState;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {
   @Shadow
   @Final
   private Random random;

   @Inject(method = "updateRenderState(Lnet/minecraft/entity/ItemEntity;Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
   private void frost$onUpdateRenderState(ItemEntity entity, ItemEntityRenderState state, float tickProgress, CallbackInfo ci) {
      if (state instanceof ItemPhysicsState ps) {
         ps.frost$setOnGround(entity.isOnGround());
         ps.frost$setBlockItem(entity.getStack().getItem() instanceof BlockItem);
         float restingYaw = entity.uniqueOffset * 360.0F % 360.0F;
         ps.frost$setGroundYaw(restingYaw);
      }
   }

   @Inject(
      method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void frost$onRenderItemPhysic(
      ItemEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState, CallbackInfo ci
   ) {
      if (RenderHooks.itemPhysics) {
         if (state.itemRenderState.isEmpty()) {
            ci.cancel();
         } else if (state instanceof ItemPhysicsState ps) {
            Box box = state.itemRenderState.getModelBoundingBox();
            float scale = RenderHooks.itemPhysicsScale;
            matrices.push();
            if (ps.frost$isOnGround()) {
               boolean flat = !ps.frost$isBlockItem() || RenderHooks.itemPhysicsFlatBlocks;
               if (flat) {
                  matrices.translate(0.0F, 0.028F * scale, 0.0F);
                  matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ps.frost$getGroundYaw()));
                  matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
               } else {
                  float yOff = (float)(-box.minY) * scale;
                  matrices.translate(0.0F, Math.max(0.02F, yOff), 0.0F);
                  matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ps.frost$getGroundYaw()));
               }
            } else {
               float spin = RenderHooks.itemPhysicsSpinSpeed;
               float age = state.age;
               matrices.translate(0.0F, 0.14F * scale, 0.0F);
               matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ps.frost$getGroundYaw() + age * 14.0F * spin));
               matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(age * 24.0F * spin));
               matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(age * 11.0F * spin));
            }

            if (scale != 1.0F) {
               matrices.scale(scale, scale, scale);
            }

            ItemEntityRenderer.render(matrices, queue, state.light, state, this.random, box);
            matrices.pop();
            ci.cancel();
         }
      }
   }
}
