package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer.CrumblingOverlayCommand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderManager.class)
public class BlockEntityRenderManagerMixin {
   @Shadow
   private Vec3d cameraPos;

   @Inject(method = "getRenderState", at = @At("HEAD"), cancellable = true)
   private <E extends BlockEntity, S extends BlockEntityRenderState> void frost$cullBlockEntity(
      E blockEntity, float tickProgress, CrumblingOverlayCommand crumblingOverlay, CallbackInfoReturnable<S> cir
   ) {
      if (RenderHooks.optimizerBlockEntityCulling && blockEntity != null && this.cameraPos != null) {
         if (!(blockEntity instanceof BeaconBlockEntity)) {
            BlockPos pos = blockEntity.getPos();
            double dx = pos.getX() + 0.5 - this.cameraPos.x;
            double dy = pos.getY() + 0.5 - this.cameraPos.y;
            double dz = pos.getZ() + 0.5 - this.cameraPos.z;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq > RenderHooks.optimizerBlockEntityDistSq) {
               cir.setReturnValue(null);
            } else if (distSq > 144.0 && RenderHooks.camValid) {
               double dot = dx * RenderHooks.camFwdX + dy * RenderHooks.camFwdY + dz * RenderHooks.camFwdZ;
               if (dot < -3.0) {
                  cir.setReturnValue(null);
               }
            }
         }
      }
   }
}
