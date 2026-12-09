package dev.frostvisuals.mixin;

import dev.frostvisuals.core.CommandManager;
import dev.frostvisuals.modules.hud.ChatHudDragController;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {
   protected ChatScreenMixin(Text title) {
      super(title);
   }

   @Inject(method = "sendMessage", at = @At("HEAD"), cancellable = true)
   private void frost$onSendMessage(String chatText, boolean addToHistory, CallbackInfo ci) {
      if (chatText != null && chatText.trim().startsWith(".")) {
         if (addToHistory && this.client != null && this.client.inGameHud != null) {
            this.client.inGameHud.getChatHud().addToMessageHistory(chatText.trim());
         }

         CommandManager.INSTANCE.execute(chatText.trim());
         ci.cancel();
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void frost$onChatMouseClicked(Click click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
      if (ChatHudDragController.onChatMouseClicked(click.x(), click.y(), click.button())) {
         cir.setReturnValue(true);
      }
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void frost$onChatRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      ChatHudDragController.onChatRender(context, mouseX, mouseY, this.width, this.height);
   }

   @Inject(method = "close", at = @At("HEAD"))
   private void frost$onChatClose(CallbackInfo ci) {
      ChatHudDragController.cancelDrag();
   }
}
