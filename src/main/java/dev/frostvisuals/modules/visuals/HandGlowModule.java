package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import java.util.List;
import net.minecraft.client.MinecraftClient;

public class HandGlowModule extends Module {
   public final ModeSetting target = this.addSetting(
      new ModeSetting("Target", "What gets highlighted in first person", "All", List.of("All", "Weapons", "Hands"))
   );
   public final ModeSetting effect = this.addSetting(
      new ModeSetting("Effect", "Animated glow visual effect", "Energy", List.of("Pulse", "Rainbow", "Wave", "Energy", "Aura"))
   );
   public final NumberSetting intensity = this.addSetting(new NumberSetting("Intensity", "Glow brightness and alpha", 75.0, 10.0, 100.0, 5.0, "%"));
   public final NumberSetting speed = this.addSetting(new NumberSetting("Speed", "Effect animation speed", 1.0, 0.2, 3.0, 0.1, "x"));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Hand & weapon glow color (syncs with theme accent)", -9505281, true));

   public HandGlowModule() {
      super("Hand Glow", "Luminous color-editable glow & energy effects on swords, items, and hands", Category.VISUALS, false);
   }

   @Override
   public void onEnable() {
      this.syncHooks();
   }

   @Override
   public void onDisable() {
      RenderHooks.handGlow = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.syncHooks();
   }

   private void syncHooks() {
      RenderHooks.handGlow = this.isEnabled();
      RenderHooks.handGlowTarget = this.target.getValue();
      RenderHooks.handGlowEffect = this.effect.getValue();
      RenderHooks.handGlowIntensity = this.intensity.getFloat() / 100.0F;
      RenderHooks.handGlowSpeed = this.speed.getFloat();
      RenderHooks.handGlowColor = this.color.getEffectiveColor();
   }
}
