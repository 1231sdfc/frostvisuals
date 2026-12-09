package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import java.util.List;
import net.minecraft.client.MinecraftClient;

public class CustomTimeModule extends Module {
   public final ModeSetting preset = this.addSetting(
      new ModeSetting("Preset", "Time of day preset", "Night", List.of("Day", "Sunset", "Night", "Midnight", "Custom"))
   );
   public final NumberSetting customTicks = this.addSetting(new NumberSetting("Custom Time", "Custom world time in ticks", 18000.0, 0.0, 24000.0, 250.0));

   public CustomTimeModule() {
      super("Custom Time", "Overrides client world time of day", Category.WORLD, false);
      this.customTicks.setVisibility(() -> this.preset.is("Custom"));
   }

   @Override
   public void onEnable() {
      this.syncHooks();
   }

   @Override
   public void onDisable() {
      RenderHooks.customTime = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.syncHooks();
   }

   private void syncHooks() {
      RenderHooks.customTime = this.isEnabled();
      String p = this.preset.getValue();
      if ("Day".equalsIgnoreCase(p)) {
         RenderHooks.customTimeOfDay = 6000L;
      } else if ("Sunset".equalsIgnoreCase(p)) {
         RenderHooks.customTimeOfDay = 12650L;
      } else if ("Night".equalsIgnoreCase(p)) {
         RenderHooks.customTimeOfDay = 18000L;
      } else if ("Midnight".equalsIgnoreCase(p)) {
         RenderHooks.customTimeOfDay = 21000L;
      } else {
         RenderHooks.customTimeOfDay = this.customTicks.getInt();
      }
   }
}
