package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
   @Unique
   private final Vector4f frost$fogVec = new Vector4f();
   @Unique
   private final Vector4f frost$clearVec = new Vector4f();

   @ModifyArgs(
      method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/fog/FogRenderer;applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V")
   )
   private void frost$modifyFogArgs(Args args) {
      if (RenderHooks.customFog) {
         if (RenderHooks.disableFog) {
            args.set(3, 10000.0F);
            args.set(4, 10000.0F);
            args.set(5, 10000.0F);
            args.set(6, 10000.0F);
            args.set(7, 10000.0F);
            args.set(8, 10000.0F);
         } else {
            int c = RenderHooks.fogColor;
            float a = (c >>> 24 & 0xFF) / 255.0F;
            float r = (c >>> 16 & 0xFF) / 255.0F;
            float g = (c >>> 8 & 0xFF) / 255.0F;
            float b = (c & 0xFF) / 255.0F;
            args.set(2, this.frost$fogVec.set(r, g, b, Math.max(0.1F, a)));
            args.set(3, RenderHooks.fogStart);
            args.set(4, RenderHooks.fogEnd);
            args.set(5, RenderHooks.fogStart);
            args.set(6, RenderHooks.fogEnd);
         }
      } else {
         if (RenderHooks.optimizerDistantBlur) {
            float origEnd = (Float)args.get(4);
            if (origEnd > 24.0F) {
               float str = Math.max(0.1F, Math.min(1.0F, RenderHooks.optimizerBlurStrength));
               float softStart = Math.max(12.0F, origEnd * (0.68F - str * 0.42F));
               float softEnd = Math.max(softStart + 12.0F, origEnd * (0.98F - str * 0.14F));
               args.set(3, softStart);
               args.set(4, softEnd);
               args.set(5, softStart);
               args.set(6, softEnd);
            }
         }
      }
   }

   @Inject(
      method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
      at = @At("RETURN"),
      cancellable = true
   )
   private void frost$modifyFogClearColor(
      Camera camera, int viewDistanceChunks, RenderTickCounter tickCounter, float skyDarkness, ClientWorld world, CallbackInfoReturnable<Vector4f> cir
   ) {
      if (RenderHooks.customFog && !RenderHooks.disableFog) {
         int c = RenderHooks.fogColor;
         float r = (c >>> 16 & 0xFF) / 255.0F;
         float g = (c >>> 8 & 0xFF) / 255.0F;
         float b = (c & 0xFF) / 255.0F;
         cir.setReturnValue(this.frost$clearVec.set(r, g, b, 1.0F));
      }
   }
}
