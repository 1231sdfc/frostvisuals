package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.KeybindSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;

public class FreeLookModule extends Module {
   public final KeybindSetting holdKey = this.addSetting(
      new KeybindSetting("FreeLook Key", "Hold this key to orbit camera 360 degrees around your player", 342)
   );
   private boolean active = false;
   private Perspective savedPerspective = Perspective.FIRST_PERSON;

   public FreeLookModule() {
      super("FreeLook", "Hold Alt to look 360° around your character without turning", Category.WORLD, true);
   }

   @Override
   public void onDisable() {
      this.stopFreeLook(MinecraftClient.getInstance());
   }

   public void updateFrame(MinecraftClient mc) {
      if (this.isEnabled() && mc != null && mc.player != null && mc.getWindow() != null && this.holdKey.isBound()) {
         boolean holding = KeybindManager.INSTANCE.isHeld(mc, this.holdKey.getKeyCode());
         if (holding && !this.active) {
            this.active = true;
            this.savedPerspective = mc.options.getPerspective();
            RenderHooks.freeLookYaw = mc.player.getYaw();
            RenderHooks.freeLookPitch = mc.player.getPitch();
            RenderHooks.freeLookActive = true;
            if (this.savedPerspective == Perspective.FIRST_PERSON) {
               mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            }
         } else if (!holding && this.active) {
            this.stopFreeLook(mc);
         }
      } else {
         if (this.active) {
            this.stopFreeLook(mc);
         }
      }
   }

   private void stopFreeLook(MinecraftClient mc) {
      if (this.active) {
         this.active = false;
         RenderHooks.freeLookActive = false;
         if (mc != null && mc.options != null) {
            mc.options.setPerspective(this.savedPerspective);
         }
      }
   }
}
