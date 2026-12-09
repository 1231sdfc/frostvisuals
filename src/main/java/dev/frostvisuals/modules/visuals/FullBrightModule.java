package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;

public class FullBrightModule extends Module {
   public FullBrightModule() {
      super("FullBright", "Maximizes world lightmap brightness everywhere", Category.VISUALS, true);
   }

   @Override
   public void onEnable() {
      RenderHooks.fullBright = true;
   }

   @Override
   public void onDisable() {
      RenderHooks.fullBright = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      RenderHooks.fullBright = this.isEnabled();
   }
}
