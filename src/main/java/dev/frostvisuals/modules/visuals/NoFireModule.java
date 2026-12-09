package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import java.util.List;
import net.minecraft.client.MinecraftClient;

public class NoFireModule extends Module {
   public final ModeSetting mode = this.addSetting(new ModeSetting("Fire Mode", "Hide fire completely or lower it cleanly", "Hide", List.of("Hide", "Low")));
   public final NumberSetting fireOffset = this.addSetting(
      new NumberSetting("Fire Offset", "How far downward to lower fire in Low mode", -0.35, -0.6, -0.05, 0.05)
   );
   public final BooleanSetting noInWall = this.addSetting(new BooleanSetting("No Wall Overlay", "Hides dark suffocation block texture inside blocks", false));

   public NoFireModule() {
      super("No Fire", "Hides or lowers full-screen fire overlay during PvP", Category.VISUALS, true);
      this.fireOffset.setVisibility(() -> "Low".equalsIgnoreCase(this.mode.getValue()));
   }

   @Override
   public void onEnable() {
      this.syncHooks();
   }

   @Override
   public void onDisable() {
      RenderHooks.noFire = false;
      RenderHooks.noInWallOverlay = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.syncHooks();
   }

   private void syncHooks() {
      boolean on = this.isEnabled();
      RenderHooks.noFire = on;
      RenderHooks.noFireHide = "Hide".equalsIgnoreCase(this.mode.getValue());
      RenderHooks.noFireOffset = this.fireOffset.getFloat();
      RenderHooks.noInWallOverlay = on && this.noInWall.isEnabled();
   }
}
