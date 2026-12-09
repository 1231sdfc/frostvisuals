package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;

public class CustomFogModule extends Module {
   public final BooleanSetting disableFog = this.addSetting(new BooleanSetting("Clear Fog", "Completely removes distance fog", false));
   public final NumberSetting fogStart = this.addSetting(new NumberSetting("Fog Start", "Distance where fog begins", 12.0, 0.0, 128.0, 2.0));
   public final NumberSetting fogEnd = this.addSetting(new NumberSetting("Fog End", "Distance where fog reaches full density", 96.0, 16.0, 256.0, 4.0));
   public final ColorSetting color = this.addSetting(new ColorSetting("Fog Color", "Atmospheric fog tint (syncs with theme accent)", -9505281, true));

   public CustomFogModule() {
      super("Custom Fog", "Customizes atmospheric fog color and distance", Category.WORLD, false);
      this.fogStart.setVisibility(() -> !this.disableFog.isEnabled());
      this.fogEnd.setVisibility(() -> !this.disableFog.isEnabled());
      this.color.setVisibility(() -> !this.disableFog.isEnabled());
   }

   @Override
   public void onEnable() {
      this.syncHooks();
   }

   @Override
   public void onDisable() {
      RenderHooks.customFog = false;
      RenderHooks.disableFog = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.syncHooks();
   }

   private void syncHooks() {
      RenderHooks.customFog = this.isEnabled();
      RenderHooks.disableFog = this.disableFog.isEnabled();
      RenderHooks.fogColor = this.color.getEffectiveColor();
      float start = this.fogStart.getFloat();
      float end = Math.max(start + 4.0F, this.fogEnd.getFloat());
      RenderHooks.fogStart = start;
      RenderHooks.fogEnd = end;
   }
}
