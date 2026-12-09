package dev.frostvisuals.mixin;

import dev.frostvisuals.gui.SmoothShapeRenderer;
import dev.frostvisuals.modules.cosmetics.CapeModule;
import dev.frostvisuals.render.TargetEspAtlas;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
   @Inject(method = "reloadResources()Ljava/util/concurrent/CompletableFuture;", at = @At("RETURN"))
   private void frost$onReloadResources(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
      CompletableFuture<Void> future = (CompletableFuture<Void>)cir.getReturnValue();
      if (future != null) {
         future.whenComplete((v, err) -> {
            SmoothShapeRenderer.invalidate();
            TargetEspAtlas.invalidate();
            CapeModule.invalidateTexture();
         });
      } else {
         SmoothShapeRenderer.invalidate();
         TargetEspAtlas.invalidate();
         CapeModule.invalidateTexture();
      }
   }
}
