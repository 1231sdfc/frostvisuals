package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;

public class AspectRatioModule extends Module {
   public final NumberSetting ratio = this.addSetting(
      new NumberSetting("Ratio", "Custom projection aspect ratio (e.g. 1.78 = 16:9, 1.33 = 4:3)", 1.33, 0.5, 2.5, 0.05)
   );

   public AspectRatioModule() {
      super("Aspect Ratio", "Stretches or narrows the camera projection aspect ratio", Category.VISUALS, false);
   }

   @Override
   public void onEnable() {
      this.syncHooks();
   }

   @Override
   public void onDisable() {
      RenderHooks.customAspectRatio = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.syncHooks();
   }

   private void syncHooks() {
      RenderHooks.customAspectRatio = this.isEnabled();
      RenderHooks.aspectRatio = this.ratio.getFloat();
   }
}
