package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import java.util.List;
import net.minecraft.client.MinecraftClient;

public class SwingAnimationsModule extends Module {
   public final ModeSetting mode = this.addSetting(
      new ModeSetting("Mode", "First-person weapon swing animation style", "Smooth", List.of("Smooth", "Spin", "BlockHit", "Swipe", "Bonk", "Slide"))
   );
   public final NumberSetting speed = this.addSetting(new NumberSetting("Speed", "Animation speed multiplier", 1.0, 0.4, 2.2, 0.05, "x"));
   public final NumberSetting angle = this.addSetting(new NumberSetting("Angle", "Swing rotation intensity", 1.0, 0.4, 2.0, 0.05, "x"));

   public SwingAnimationsModule() {
      super("Swing Animations", "Smooth custom first-person sword swing animations", Category.VISUALS, false);
   }

   @Override
   public void onEnable() {
      this.sync();
   }

   @Override
   public void onDisable() {
      RenderHooks.swingAnimEnabled = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.sync();
   }

   private void sync() {
      RenderHooks.swingAnimEnabled = this.isEnabled();
      RenderHooks.swingAnimMode = this.mode.getValue();
      RenderHooks.swingAnimSpeed = this.speed.getFloat();
      RenderHooks.swingAnimAngle = this.angle.getFloat();
   }
}
