package dev.frostvisuals.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.client.render.FrameGraphBuilder;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.memory.ObjectAllocator;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
   @Shadow
   private DefaultFramebufferSet framebufferSet;

   @Inject(method = "render", at = @At("HEAD"))
   private void frost$captureMatrices(
      ObjectAllocator allocator,
      RenderTickCounter tickCounter,
      boolean renderBlockOutline,
      Camera camera,
      Matrix4f positionMatrix,
      Matrix4f projectionMatrix,
      Matrix4f frustumMatrix,
      GpuBufferSlice fogBuffer,
      Vector4f fogColor,
      boolean renderSky,
      CallbackInfo ci
   ) {
      if (positionMatrix != null && projectionMatrix != null) {
         RenderHooks.worldPosMatrix.set(positionMatrix);
         RenderHooks.worldProjMatrix.set(projectionMatrix);
         RenderHooks.worldMatricesValid = true;
      }
   }

   @Inject(method = "renderTargetBlockOutline", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderTargetBlockOutline(
      Immediate consumers, MatrixStack matrices, boolean renderBlockOutline, WorldRenderState worldState, CallbackInfo ci
   ) {
      if (RenderHooks.customBlockOverlay) {
         ci.cancel();
      }
   }

   @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderClouds(
      FrameGraphBuilder frameGraphBuilder, CloudRenderMode mode, Vec3d cameraPos, long time, float tickProgress, int color, float cloudHeight, CallbackInfo ci
   ) {
      if (RenderHooks.optimizerNoClouds && (this.framebufferSet == null || this.framebufferSet.cloudsFramebuffer == null)) {
         ci.cancel();
      }
   }

   @Inject(method = "renderWeather", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderWeather(FrameGraphBuilder frameGraphBuilder, GpuBufferSlice fogBuffer, CallbackInfo ci) {
      if ((RenderHooks.optimizerNoWeather || RenderHooks.noWeather) && (this.framebufferSet == null || this.framebufferSet.weatherFramebuffer == null)) {
         ci.cancel();
      }
   }

   @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderSky(FrameGraphBuilder frameGraphBuilder, Camera camera, GpuBufferSlice fogBuffer, CallbackInfo ci) {
      if (RenderHooks.optimizerNoSky) {
         ci.cancel();
      }
   }

   @Inject(method = "renderParticles", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderParticles(FrameGraphBuilder frameGraphBuilder, GpuBufferSlice fogBuffer, CallbackInfo ci) {
      if (RenderHooks.optimizerDisableAllParticles && (this.framebufferSet == null || this.framebufferSet.particlesFramebuffer == null)) {
         ci.cancel();
      }
   }
}
