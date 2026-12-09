package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.modules.hud.InventoryPeekModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public class HandledScreenMixin {
   @Shadow
   protected Slot focusedSlot;

   @Inject(method = "drawMouseoverTooltip", at = @At("TAIL"))
   private void frost$onDrawMouseoverTooltip(DrawContext context, int x, int y, CallbackInfo ci) {
      if (RenderHooks.shulkerPeekEnabled && this.focusedSlot != null && this.focusedSlot.hasStack()) {
         InventoryPeekModule.renderPeekOverlay(context, this.focusedSlot.getStack(), x, y);
      }
   }
}
