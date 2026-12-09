package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
   @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
      if (RenderHooks.customCrosshair) {
         ci.cancel();
      }
   }

   @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderHotbar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
      if (RenderHooks.customHotbar) {
         ci.cancel();
      }
   }

   @Inject(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderScoreboard(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
      if (RenderHooks.noScoreboard || RenderHooks.customScoreboard) {
         ci.cancel();
      }
   }

   @Inject(method = "renderBossBarHud", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderBossBar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
      if (RenderHooks.noBossBar) {
         ci.cancel();
      }
   }

   @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderVignette(DrawContext context, Entity entity, CallbackInfo ci) {
      if (RenderHooks.noVignette) {
         ci.cancel();
      }
   }

   @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderPortal(DrawContext context, float nauseaStrength, CallbackInfo ci) {
      if (RenderHooks.noPortalOverlay) {
         ci.cancel();
      }
   }

   @Inject(method = "renderNauseaOverlay", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderNausea(DrawContext context, float nauseaStrength, CallbackInfo ci) {
      if (RenderHooks.noNausea) {
         ci.cancel();
      }
   }

   @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true)
   private void frost$onRenderOverlay(DrawContext context, Identifier texture, float opacity, CallbackInfo ci) {
      if (texture != null) {
         String path = texture.getPath();
         if (RenderHooks.noPumpkinOverlay && path.contains("pumpkin")) {
            ci.cancel();
         } else if (RenderHooks.noPowderSnow && path.contains("powder_snow")) {
            ci.cancel();
         }
      }
   }
}
