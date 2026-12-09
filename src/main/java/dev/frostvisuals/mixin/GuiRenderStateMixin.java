package dev.frostvisuals.mixin;

import dev.frostvisuals.gui.SmoothBatcher;
import java.util.function.Consumer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.ItemGuiElementRenderState;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.gui.render.state.TextGuiElementRenderState;
import net.minecraft.client.gui.render.state.TexturedQuadGuiElementRenderState;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderState.class)
public class GuiRenderStateMixin {
   @Inject(method = "addSimpleElement", at = @At("HEAD"))
   private void frost$flushBeforeSimple(SimpleGuiElementRenderState elem, CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flushForState((GuiRenderState)(Object)this);
      }
   }

   @Inject(method = "addSimpleElementToCurrentLayer", at = @At("HEAD"))
   private void frost$flushBeforeCurrentLayer(TexturedQuadGuiElementRenderState elem, CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flushForState((GuiRenderState)(Object)this);
      }
   }

   @Inject(method = "addPreparedTextElement", at = @At("HEAD"))
   private void frost$flushBeforePreparedText(SimpleGuiElementRenderState elem, CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flushForState((GuiRenderState)(Object)this);
      }
   }

   @Inject(method = "addItem", at = @At("HEAD"))
   private void frost$flushBeforeItem(ItemGuiElementRenderState elem, CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flushForState((GuiRenderState)(Object)this);
      }
   }

   @Inject(method = "addText", at = @At("HEAD"))
   private void frost$flushBeforeText(TextGuiElementRenderState elem, CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flushForState((GuiRenderState)(Object)this);
      }
   }

   @Inject(method = "addSpecialElement", at = @At("HEAD"))
   private void frost$flushBeforeSpecial(SpecialGuiElementRenderState elem, CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flushForState((GuiRenderState)(Object)this);
      }
   }

   @Inject(method = "createNewRootLayer", at = @At("HEAD"))
   private void frost$flushBeforeRoot(CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flushForState((GuiRenderState)(Object)this);
      }
   }

   @Inject(method = "applyBlur", at = @At("HEAD"))
   private void frost$flushBeforeBlur(CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flushForState((GuiRenderState)(Object)this);
      }
   }

   @Inject(method = "goUpLayer", at = @At("HEAD"))
   private void frost$flushBeforeUpLayer(CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flushForState((GuiRenderState)(Object)this);
      }
   }

   @Inject(method = "forEachSimpleElement", at = @At("HEAD"))
   private void frost$flushBeforeIterate(Consumer<SimpleGuiElementRenderState> consumer, GuiRenderState.LayerFilter filter, CallbackInfo ci) {
      if (SmoothBatcher.hasPending()) {
         SmoothBatcher.flushForState((GuiRenderState)(Object)this);
      }
   }

   @Inject(method = "clear", at = @At("HEAD"))
   private void frost$onClear(CallbackInfo ci) {
      SmoothBatcher.onFrameReset((GuiRenderState)(Object)this);
   }
}
