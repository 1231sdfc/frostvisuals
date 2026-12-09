package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.RenderHooks;
import java.util.List;
import net.minecraft.client.MinecraftClient;

public class NoRenderModule extends Module {
   public final BooleanSetting noHurtCam = this.addSetting(new BooleanSetting("No Hurt Cam", "Disables camera shake when taking damage", true));
   public final BooleanSetting noBlindness = this.addSetting(new BooleanSetting("No Blindness", "Removes Blindness & Darkness fog and screen dimming", true));
   public final BooleanSetting noNausea = this.addSetting(new BooleanSetting("No Nausea", "Removes Nausea screen swirl and distortion", true));
   public final BooleanSetting noPumpkin = this.addSetting(new BooleanSetting("No Pumpkin", "Removes carved pumpkin head blur overlay", true));
   public final BooleanSetting noPortal = this.addSetting(new BooleanSetting("No Portal", "Removes nether portal purple screen overlay", true));
   public final BooleanSetting noPowderSnow = this.addSetting(new BooleanSetting("No Powder Snow", "Removes powder snow frost border & fog", true));
   public final BooleanSetting noUnderwater = this.addSetting(new BooleanSetting("No Underwater", "Removes underwater screen tint overlay", false));
   public final BooleanSetting noWeather = this.addSetting(new BooleanSetting("No Weather", "Hides rain and snow particles in the world", false));
   public final BooleanSetting noVignette = this.addSetting(new BooleanSetting("No Vignette", "Removes dark screen-edge vignette", true));
   public final BooleanSetting noBossBar = this.addSetting(new BooleanSetting("No Boss Bar", "Hides the top boss health bar", false));
   public final BooleanSetting noScoreboard = this.addSetting(new BooleanSetting("No Scoreboard", "Hides the right-side scoreboard sidebar", false));
   public final ModeSetting noArmor = this.addSetting(
      new ModeSetting("No Armor", "Hides vanilla armor layers so 3D cosmetics remain clean", "Off", List.of("Off", "Self Only", "All Players"))
   );

   public NoRenderModule() {
      super("No Render", "Hide hurt cam, blindness, nausea, weather, overlays & vanilla armor", Category.WORLD, false);
   }

   @Override
   public void onEnable() {
      this.sync();
   }

   @Override
   public void onDisable() {
      RenderHooks.noHurtCam = false;
      RenderHooks.noBlindness = false;
      RenderHooks.noNausea = false;
      RenderHooks.noPumpkinOverlay = false;
      RenderHooks.noPortalOverlay = false;
      RenderHooks.noPowderSnow = false;
      RenderHooks.noRenderUnderwater = false;
      RenderHooks.noWeather = false;
      RenderHooks.noVignette = false;
      RenderHooks.noBossBar = false;
      RenderHooks.noScoreboard = false;
      RenderHooks.noArmorMode = 0;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.sync();
      if (this.isEnabled() && this.noNausea.isEnabled() && client != null && client.player != null) {
         client.player.nauseaIntensity = 0.0F;
         client.player.lastNauseaIntensity = 0.0F;
      }
   }

   private void sync() {
      boolean on = this.isEnabled();
      RenderHooks.noHurtCam = on && this.noHurtCam.isEnabled();
      RenderHooks.noBlindness = on && this.noBlindness.isEnabled();
      RenderHooks.noNausea = on && this.noNausea.isEnabled();
      RenderHooks.noPumpkinOverlay = on && this.noPumpkin.isEnabled();
      RenderHooks.noPortalOverlay = on && this.noPortal.isEnabled();
      RenderHooks.noPowderSnow = on && this.noPowderSnow.isEnabled();
      RenderHooks.noRenderUnderwater = on && this.noUnderwater.isEnabled();
      RenderHooks.noWeather = on && this.noWeather.isEnabled();
      RenderHooks.noVignette = on && this.noVignette.isEnabled();
      RenderHooks.noBossBar = on && this.noBossBar.isEnabled();
      RenderHooks.noScoreboard = on && this.noScoreboard.isEnabled();
      if (!on) {
         RenderHooks.noArmorMode = 0;
      } else {
         String mode = this.noArmor.getValue();
         RenderHooks.noArmorMode = "All Players".equals(mode) ? 2 : ("Self Only".equals(mode) ? 1 : 0);
      }
   }
}
