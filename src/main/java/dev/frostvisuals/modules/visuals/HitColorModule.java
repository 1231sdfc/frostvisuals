package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;

public class HitColorModule extends Module {
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Entity hurt tint color", -9505281, true));
   public final NumberSetting alpha = this.addSetting(new NumberSetting("Opacity", "Hurt tint intensity", 55.0, 10.0, 100.0, 5.0, "%"));
   public final BooleanSetting suppressVanilla = this.addSetting(new BooleanSetting("Replace Vanilla Flash", "Suppresses the default red damage overlay", true));

   public HitColorModule() {
      super("Hit Color", "Customizes the damage tint color on hurt entities", Category.VISUALS, false);
   }

   @Override
   public void onEnable() {
      this.syncHooks();
   }

   @Override
   public void onDisable() {
      RenderHooks.customHitColor = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.syncHooks();
   }

   private void syncHooks() {
      RenderHooks.customHitColor = this.isEnabled();
      RenderHooks.hitColor = this.color.getEffectiveColor(this.alpha.getFloat() / 100.0F);
      RenderHooks.suppressVanillaHitFlash = this.suppressVanilla.isEnabled();
   }
}
