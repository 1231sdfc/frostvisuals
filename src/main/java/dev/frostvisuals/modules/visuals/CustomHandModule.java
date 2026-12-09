package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;

public class CustomHandModule extends Module {
   public final NumberSetting mainX = this.addSetting(new NumberSetting("Main X", "Mainhand X offset", 0.0, -1.0, 1.0, 0.05));
   public final NumberSetting mainY = this.addSetting(new NumberSetting("Main Y", "Mainhand Y offset", 0.0, -1.0, 1.0, 0.05));
   public final NumberSetting mainZ = this.addSetting(new NumberSetting("Main Z", "Mainhand Z offset", 0.0, -1.0, 1.0, 0.05));
   public final NumberSetting mainScale = this.addSetting(new NumberSetting("Main Scale", "Mainhand scale", 1.0, 0.3, 1.8, 0.05));
   public final NumberSetting offX = this.addSetting(new NumberSetting("Off X", "Offhand X offset", 0.0, -1.0, 1.0, 0.05));
   public final NumberSetting offY = this.addSetting(new NumberSetting("Off Y", "Offhand Y offset", 0.0, -1.0, 1.0, 0.05));
   public final NumberSetting offZ = this.addSetting(new NumberSetting("Off Z", "Offhand Z offset", 0.0, -1.0, 1.0, 0.05));
   public final NumberSetting offScale = this.addSetting(new NumberSetting("Off Scale", "Offhand scale", 1.0, 0.3, 1.8, 0.05));
   public final NumberSetting swingSpeed = this.addSetting(new NumberSetting("Swing Speed", "First-person swing speed multiplier", 1.0, 0.25, 2.5, 0.05));

   public CustomHandModule() {
      super("Custom Hand", "Adjusts first-person hand position, scale, and swing speed", Category.VISUALS, false);
   }

   @Override
   public void onEnable() {
      this.syncHooks();
   }

   @Override
   public void onDisable() {
      RenderHooks.customHand = false;
      RenderHooks.swingSpeed = 1.0F;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.syncHooks();
   }

   private void syncHooks() {
      RenderHooks.customHand = this.isEnabled();
      RenderHooks.mainHandX = this.mainX.getFloat();
      RenderHooks.mainHandY = this.mainY.getFloat();
      RenderHooks.mainHandZ = this.mainZ.getFloat();
      RenderHooks.mainHandScale = this.mainScale.getFloat();
      RenderHooks.offHandX = this.offX.getFloat();
      RenderHooks.offHandY = this.offY.getFloat();
      RenderHooks.offHandZ = this.offZ.getFloat();
      RenderHooks.offHandScale = this.offScale.getFloat();
      RenderHooks.swingSpeed = this.swingSpeed.getFloat();
   }
}
