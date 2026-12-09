package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NavigationManager;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.particle.ParticlesMode;

public class OptimizerModule extends Module {
   public final ModeSetting preset = this.addSetting(
      new ModeSetting("Preset", "Quick FPS optimization profile", "PvP", List.of("Balanced", "PvP", "Max FPS", "Ultra", "Custom"))
   );
   public final BooleanSetting autoLowFpsGuard = this.addSetting(
      new BooleanSetting("Auto Low-FPS Guard", "Automatically trims heavy FX, HUD glow & clutter if FPS drops below threshold", true)
   );
   public final NumberSetting minFpsTarget = this.addSetting(
      new NumberSetting("Min FPS", "FPS threshold for Auto Low-FPS Guard", 60.0, 25.0, 144.0, 5.0, " FPS")
   );
   public final BooleanSetting cullParticles = this.addSetting(
      new BooleanSetting("Cull Particles", "Distance-culls & rate-limits non-PvP particle spam (huge FPS gain)", true)
   );
   public final NumberSetting particleRange = this.addSetting(
      new NumberSetting("Particle Range", "Max render distance for non-PvP particles", 20.0, 8.0, 48.0, 2.0, "m")
   );
   public final BooleanSetting entityClutterCull = this.addSetting(
      new BooleanSetting("Entity Clutter Cull", "Culls faraway dropped items, XP orbs, frames, arrows & display holograms", true)
   );
   public final NumberSetting clutterRange = this.addSetting(
      new NumberSetting("Clutter Range", "Max render distance for clutter entities", 18.0, 6.0, 48.0, 2.0, "m")
   );
   public final BooleanSetting blockEntityCull = this.addSetting(
      new BooleanSetting("Block Entity Cull", "Culls distant chests, signs, banners & skulls (huge spawn/base boost)", true)
   );
   public final NumberSetting blockEntityRange = this.addSetting(
      new NumberSetting("Block Entity Range", "Max render distance for chests/signs/banners", 26.0, 10.0, 64.0, 2.0, "m")
   );
   public final BooleanSetting signTextCull = this.addSetting(
      new BooleanSetting("Sign Text Cull", "Skips rendering 3D text on faraway signs (huge hub/shop FPS boost)", true)
   );
   public final BooleanSetting labelCull = this.addSetting(
      new BooleanSetting("Hologram / Label Cull", "Culls distant floating armor-stand hologram & mob nametags", true)
   );
   public final BooleanSetting distantArmorCull = this.addSetting(
      new BooleanSetting("Distant Armor Cull", "Skips 4-layer armor models on distant players (>32m) in big lobbies", true)
   );
   public final BooleanSetting mobDistCull = this.addSetting(
      new BooleanSetting("Mob Distance Cull", "Culls faraway non-player mobs beyond range (never players)", false)
   );
   public final NumberSetting mobRange = this.addSetting(new NumberSetting("Mob Range", "Max render distance for non-player mobs", 32.0, 12.0, 64.0, 4.0, "m"));
   public final BooleanSetting playerDistCull = this.addSetting(
      new BooleanSetting("Player Distance Cull", "Culls very distant players in crowded hubs/spawns for massive FPS", false)
   );
   public final NumberSetting playerRange = this.addSetting(
      new NumberSetting("Player Range", "Max render distance for distant players when enabled", 48.0, 20.0, 96.0, 4.0, "m")
   );
   public final BooleanSetting disableAllParticles = this.addSetting(
      new BooleanSetting("Disable All Particles", "Skips the entire particle render pass (Ultra FPS)", false)
   );
   public final BooleanSetting dynamicBackgroundFps = this.addSetting(
      new BooleanSetting("Unfocused FPS Limit", "Limits FPS to 15 when Alt-Tabbed to save CPU/GPU & heat", true)
   );
   public final BooleanSetting disableWeather = this.addSetting(
      new BooleanSetting("Disable Weather", "Completely cancels rain & snow rendering for instant FPS boost", true)
   );
   public final BooleanSetting disableSky = this.addSetting(
      new BooleanSetting("Disable Sky", "Skips vanilla sky/sun/moon/stars pass for maximum GPU FPS (Ultra mode)", false)
   );
   public final BooleanSetting noClouds = this.addSetting(new BooleanSetting("No Clouds", "Completely disables cloud rendering for higher FPS", true));
   public final BooleanSetting noEntityShadows = this.addSetting(
      new BooleanSetting("No Entity Shadows", "Disables entity ground shadows (big boost in PvP crowds)", true)
   );
   public final BooleanSetting minimalParticles = this.addSetting(new BooleanSetting("Minimal Particles", "Forces Minecraft particles to Minimal", true));
   public final BooleanSetting noBiomeBlend = this.addSetting(
      new BooleanSetting("No Biome Blend", "Sets Biome Blend to 0 to eliminate chunk rebuild lag spikes", true)
   );
   public final NumberSetting entityDistance = this.addSetting(
      new NumberSetting("Entity Distance", "Entity render distance scaling (lower = more FPS in lobbies)", 60.0, 50.0, 100.0, 5.0, "%")
   );
   public final BooleanSetting fastLeaves = this.addSetting(new BooleanSetting("Fast Leaves", "Simplifies leaf rendering to opaque fast leaves", true));
   public final BooleanSetting lowWeather = this.addSetting(new BooleanSetting("Low Weather", "Shrinks rain & snow render radius to minimum", true));
   public final BooleanSetting fastLighting = this.addSetting(new BooleanSetting("Fast Lighting", "Disables Smooth Lighting (AO) for maximum GPU FPS", false));
   public final BooleanSetting skipHeavyFx = this.addSetting(
      new BooleanSetting("Skip Heavy FX", "Pauses heavy ambient Particle World & Volumetric Light while enabled", true)
   );
   public final BooleanSetting distantBlur = this.addSetting(
      new BooleanSetting("Distant Chunk Blur", "Softly haze-fades faraway chunks into the horizon", false)
   );
   public final NumberSetting blurStrength = this.addSetting(
      new NumberSetting("Blur Strength", "How strongly distant chunks fade/soften", 55.0, 10.0, 100.0, 5.0, "%")
   );
   public final ActionSetting cleanRamBtn = this.addSetting(new ActionSetting("Clean RAM", "Free Unused RAM", this::cleanMemory));
   private Boolean savedCutoutLeaves = null;
   private CloudRenderMode savedClouds = null;
   private ParticlesMode savedParticles = null;
   private Boolean savedEntityShadows = null;
   private Integer savedBiomeBlend = null;
   private Double savedEntityDistance = null;
   private Integer savedWeatherRadius = null;
   private Boolean savedAo = null;
   private boolean applied = false;
   private boolean optionsDirty = false;
   private boolean lowFpsEngaged = false;

   public OptimizerModule() {
      super("Optimizer", "Real FPS boost: presets, auto low-FPS guard, shadows, clouds, particles & weather", Category.WORLD, false);
      this.preset.onChange(this::applyPreset);
      this.minFpsTarget.setVisibility(this.autoLowFpsGuard::isEnabled);
      this.cullParticles.setVisibility(() -> !this.disableAllParticles.isEnabled());
      this.minimalParticles.setVisibility(() -> !this.disableAllParticles.isEnabled());
      this.particleRange.setVisibility(() -> this.cullParticles.isEnabled() && !this.disableAllParticles.isEnabled());
      this.clutterRange.setVisibility(this.entityClutterCull::isEnabled);
      this.blockEntityRange.setVisibility(this.blockEntityCull::isEnabled);
      this.mobRange.setVisibility(this.mobDistCull::isEnabled);
      this.playerRange.setVisibility(this.playerDistCull::isEnabled);
      this.lowWeather.setVisibility(() -> !this.disableWeather.isEnabled());
      this.blurStrength.setVisibility(this.distantBlur::isEnabled);
      this.fastLeaves.onChange(v -> this.optionsDirty = true);
      this.noClouds.onChange(v -> this.optionsDirty = true);
      this.noEntityShadows.onChange(v -> this.optionsDirty = true);
      this.minimalParticles.onChange(v -> this.optionsDirty = true);
      this.noBiomeBlend.onChange(v -> this.optionsDirty = true);
      this.entityDistance.onChange(v -> this.optionsDirty = true);
      this.lowWeather.onChange(v -> this.optionsDirty = true);
      this.fastLighting.onChange(v -> this.optionsDirty = true);
   }

   private void applyPreset(String val) {
      if (!ConfigManager.INSTANCE.isLoading()) {
         if (val != null && !"Custom".equalsIgnoreCase(val)) {
            if ("Balanced".equalsIgnoreCase(val)) {
               this.cullParticles.setValue(true);
               this.particleRange.setValue(28.0);
               this.disableAllParticles.setValue(false);
               this.entityClutterCull.setValue(true);
               this.clutterRange.setValue(28.0);
               this.blockEntityCull.setValue(true);
               this.blockEntityRange.setValue(36.0);
               this.signTextCull.setValue(true);
               this.labelCull.setValue(true);
               this.distantArmorCull.setValue(false);
               this.mobDistCull.setValue(false);
               this.playerDistCull.setValue(false);
               this.dynamicBackgroundFps.setValue(true);
               this.disableWeather.setValue(false);
               this.disableSky.setValue(false);
               this.noClouds.setValue(true);
               this.noEntityShadows.setValue(true);
               this.minimalParticles.setValue(false);
               this.noBiomeBlend.setValue(true);
               this.entityDistance.setValue(75.0);
               this.fastLeaves.setValue(false);
               this.lowWeather.setValue(true);
               this.fastLighting.setValue(false);
               this.skipHeavyFx.setValue(false);
            } else if ("PvP".equalsIgnoreCase(val)) {
               this.cullParticles.setValue(true);
               this.particleRange.setValue(20.0);
               this.disableAllParticles.setValue(false);
               this.entityClutterCull.setValue(true);
               this.clutterRange.setValue(18.0);
               this.blockEntityCull.setValue(true);
               this.blockEntityRange.setValue(26.0);
               this.signTextCull.setValue(true);
               this.labelCull.setValue(true);
               this.distantArmorCull.setValue(true);
               this.mobDistCull.setValue(false);
               this.playerDistCull.setValue(false);
               this.dynamicBackgroundFps.setValue(true);
               this.disableWeather.setValue(true);
               this.disableSky.setValue(false);
               this.noClouds.setValue(true);
               this.noEntityShadows.setValue(true);
               this.minimalParticles.setValue(true);
               this.noBiomeBlend.setValue(true);
               this.entityDistance.setValue(65.0);
               this.fastLeaves.setValue(true);
               this.lowWeather.setValue(true);
               this.fastLighting.setValue(false);
               this.skipHeavyFx.setValue(true);
            } else if ("Max FPS".equalsIgnoreCase(val)) {
               this.cullParticles.setValue(true);
               this.particleRange.setValue(14.0);
               this.disableAllParticles.setValue(false);
               this.entityClutterCull.setValue(true);
               this.clutterRange.setValue(14.0);
               this.blockEntityCull.setValue(true);
               this.blockEntityRange.setValue(18.0);
               this.signTextCull.setValue(true);
               this.labelCull.setValue(true);
               this.distantArmorCull.setValue(true);
               this.mobDistCull.setValue(true);
               this.mobRange.setValue(32.0);
               this.playerDistCull.setValue(false);
               this.dynamicBackgroundFps.setValue(true);
               this.disableWeather.setValue(true);
               this.disableSky.setValue(false);
               this.noClouds.setValue(true);
               this.noEntityShadows.setValue(true);
               this.minimalParticles.setValue(true);
               this.noBiomeBlend.setValue(true);
               this.entityDistance.setValue(50.0);
               this.fastLeaves.setValue(true);
               this.lowWeather.setValue(true);
               this.fastLighting.setValue(true);
               this.skipHeavyFx.setValue(true);
            } else if ("Ultra".equalsIgnoreCase(val)) {
               this.cullParticles.setValue(true);
               this.particleRange.setValue(8.0);
               this.disableAllParticles.setValue(true);
               this.entityClutterCull.setValue(true);
               this.clutterRange.setValue(8.0);
               this.blockEntityCull.setValue(true);
               this.blockEntityRange.setValue(12.0);
               this.signTextCull.setValue(true);
               this.labelCull.setValue(true);
               this.distantArmorCull.setValue(true);
               this.mobDistCull.setValue(true);
               this.mobRange.setValue(20.0);
               this.playerDistCull.setValue(true);
               this.playerRange.setValue(44.0);
               this.dynamicBackgroundFps.setValue(true);
               this.disableWeather.setValue(true);
               this.disableSky.setValue(true);
               this.noClouds.setValue(true);
               this.noEntityShadows.setValue(true);
               this.minimalParticles.setValue(true);
               this.noBiomeBlend.setValue(true);
               this.entityDistance.setValue(50.0);
               this.fastLeaves.setValue(true);
               this.lowWeather.setValue(true);
               this.fastLighting.setValue(true);
               this.skipHeavyFx.setValue(true);
            }

            this.optionsDirty = true;
         }
      }
   }

   @Override
   public void onEnable() {
      this.optionsDirty = true;
      this.lowFpsEngaged = false;
      this.syncRenderHooks(MinecraftClient.getInstance());
   }

   @Override
   public void onDisable() {
      this.optionsDirty = false;
      this.lowFpsEngaged = false;
      RenderHooks.optimizerDistantBlur = false;
      RenderHooks.optimizerSkipHeavyFx = false;
      RenderHooks.optimizerLowFpsActive = false;
      RenderHooks.optimizerCullParticles = false;
      RenderHooks.optimizerDisableAllParticles = false;
      RenderHooks.optimizerEntityCulling = false;
      RenderHooks.optimizerMobDistCulling = false;
      RenderHooks.optimizerPlayerDistCulling = false;
      RenderHooks.optimizerBlockEntityCulling = false;
      RenderHooks.optimizerSignTextCulling = false;
      RenderHooks.optimizerNoShadows = false;
      RenderHooks.optimizerLabelCulling = false;
      RenderHooks.optimizerDistantArmorCull = false;
      RenderHooks.optimizerNoClouds = false;
      RenderHooks.optimizerNoWeather = false;
      RenderHooks.optimizerNoSky = false;
      RenderHooks.optimizerDynamicFps = false;
      this.restoreOptions(MinecraftClient.getInstance());
   }

   @Override
   public void onTick(MinecraftClient client) {
      if (this.isEnabled()) {
         this.syncRenderHooks(client);
         if (this.optionsDirty) {
            this.optionsDirty = false;
            this.applyOptions(client);
         }
      }
   }

   private void syncRenderHooks(MinecraftClient client) {
      boolean on = this.isEnabled();
      boolean ultra = "Ultra".equalsIgnoreCase(this.preset.getValue());
      RenderHooks.optimizerDistantBlur = on && this.distantBlur.isEnabled();
      RenderHooks.optimizerBlurStrength = this.blurStrength.getFloat() / 100.0F;
      if (on && this.autoLowFpsGuard.isEnabled() && client != null) {
         int curFps = client.getCurrentFps();
         int target = this.minFpsTarget.getInt();
         if (!client.isWindowFocused()) {
            this.lowFpsEngaged = true;
         } else if (curFps > 0) {
            if (!this.lowFpsEngaged && curFps < target) {
               this.lowFpsEngaged = true;
            } else if (this.lowFpsEngaged && curFps >= target + 8) {
               this.lowFpsEngaged = false;
            }
         }
      } else {
         this.lowFpsEngaged = false;
      }

      boolean lowFps = on && this.lowFpsEngaged;
      RenderHooks.optimizerLowFpsActive = lowFps;
      RenderHooks.optimizerSkipHeavyFx = on && (this.skipHeavyFx.isEnabled() || lowFps);
      RenderHooks.optimizerCullParticles = on && (this.cullParticles.isEnabled() || lowFps);
      RenderHooks.optimizerDisableAllParticles = on && this.disableAllParticles.isEnabled();
      double pr = this.particleRange.getValue() * (lowFps ? 0.65 : 1.0);
      RenderHooks.optimizerParticleDistSq = pr * pr;
      RenderHooks.optimizerParticleBudget = ultra ? 8 : (lowFps ? 12 : 24);
      RenderHooks.optimizerEntityCulling = on && (this.entityClutterCull.isEnabled() || lowFps);
      double cr = this.clutterRange.getValue() * (lowFps ? 0.72 : 1.0);
      RenderHooks.optimizerClutterDistSq = cr * cr;
      RenderHooks.optimizerMaxItemsPerFrame = ultra ? 14 : (lowFps ? 20 : 38);
      RenderHooks.optimizerMaxXpPerFrame = ultra ? 6 : (lowFps ? 10 : 16);
      RenderHooks.optimizerMobDistCulling = on && this.mobDistCull.isEnabled();
      double mr = this.mobRange.getValue();
      RenderHooks.optimizerMobDistSq = mr * mr;
      RenderHooks.optimizerPlayerDistCulling = on && this.playerDistCull.isEnabled();
      double plr = this.playerRange.getValue();
      RenderHooks.optimizerPlayerDistSq = plr * plr;
      RenderHooks.optimizerBlockEntityCulling = on && (this.blockEntityCull.isEnabled() || lowFps);
      double br = this.blockEntityRange.getValue() * (lowFps ? 0.75 : 1.0);
      RenderHooks.optimizerBlockEntityDistSq = br * br;
      RenderHooks.optimizerSignTextCulling = on && (this.signTextCull.isEnabled() || lowFps);
      double sr = ultra ? 8.0 : (lowFps ? 10.0 : 14.0);
      RenderHooks.optimizerSignTextDistSq = sr * sr;
      RenderHooks.optimizerNoShadows = on && (this.noEntityShadows.isEnabled() || lowFps);
      RenderHooks.optimizerLabelCulling = on && (this.labelCull.isEnabled() || lowFps);
      double lr = ultra ? 14.0 : (lowFps ? 16.0 : 22.0);
      RenderHooks.optimizerLabelDistSq = lr * lr;
      RenderHooks.optimizerDistantArmorCull = on && (this.distantArmorCull.isEnabled() || lowFps);
      double ar = ultra ? 20.0 : (lowFps ? 24.0 : 32.0);
      RenderHooks.optimizerArmorCullDistSq = ar * ar;
      RenderHooks.optimizerNoClouds = on && this.noClouds.isEnabled();
      RenderHooks.optimizerNoWeather = on && this.disableWeather.isEnabled();
      RenderHooks.optimizerNoSky = on && this.disableSky.isEnabled();
      RenderHooks.optimizerDynamicFps = on && this.dynamicBackgroundFps.isEnabled();
   }

   private void cleanMemory() {
      Runtime rt = Runtime.getRuntime();
      long beforeMb = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
      System.gc();
      long afterMb = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
      long freed = Math.max(0L, beforeMb - afterMb);
      MinecraftClient mc = MinecraftClient.getInstance();
      String msg = Lang.isRussian()
         ? "§b[Оптимизация]§r Очищено RAM: §a" + freed + " МБ §7(" + beforeMb + " → " + afterMb + " МБ)"
         : "§b[Optimizer]§r Freed RAM: §a" + freed + " MB §7(" + beforeMb + " → " + afterMb + " MB)";
      NavigationManager.sendClientMsg(mc, msg);
   }

   private static <T> void safeSet(SimpleOption<T> opt, T val) {
      if (opt != null && val != null) {
         try {
            opt.setValue(val);
         } catch (Throwable var3) {
         }
      }
   }

   private void applyOptions(MinecraftClient mc) {
      this.syncRenderHooks(mc);
      if (mc != null && mc.options != null) {
         GameOptions opts = mc.options;
         try {
            if (!this.applied) {
               this.savedCutoutLeaves = opts.getCutoutLeaves().getValue();
               this.savedClouds = opts.getCloudRenderMode().getValue();
               this.savedParticles = opts.getParticles().getValue();
               this.savedEntityShadows = opts.getEntityShadows().getValue();
               this.savedBiomeBlend = opts.getBiomeBlendRadius().getValue();
               this.savedEntityDistance = opts.getEntityDistanceScaling().getValue();
               this.savedWeatherRadius = opts.getWeatherRadius().getValue();
               this.savedAo = opts.getAo().getValue();
               this.applied = true;
            }

            if (this.fastLeaves.isEnabled()) {
               if (Boolean.TRUE.equals(opts.getCutoutLeaves().getValue())) {
                  safeSet(opts.getCutoutLeaves(), false);
               }
            } else if (this.savedCutoutLeaves != null && !this.savedCutoutLeaves.equals(opts.getCutoutLeaves().getValue())) {
               safeSet(opts.getCutoutLeaves(), this.savedCutoutLeaves);
            }

            if (this.noClouds.isEnabled()) {
               if (opts.getCloudRenderMode().getValue() != CloudRenderMode.OFF) {
                  safeSet(opts.getCloudRenderMode(), CloudRenderMode.OFF);
               }
            } else if (this.savedClouds != null && opts.getCloudRenderMode().getValue() != this.savedClouds) {
               safeSet(opts.getCloudRenderMode(), this.savedClouds);
            }

            if (this.noEntityShadows.isEnabled()) {
               if (Boolean.TRUE.equals(opts.getEntityShadows().getValue())) {
                  safeSet(opts.getEntityShadows(), false);
               }
            } else if (this.savedEntityShadows != null && !this.savedEntityShadows.equals(opts.getEntityShadows().getValue())) {
               safeSet(opts.getEntityShadows(), this.savedEntityShadows);
            }

            if (this.minimalParticles.isEnabled()) {
               if (opts.getParticles().getValue() != ParticlesMode.MINIMAL) {
                  safeSet(opts.getParticles(), ParticlesMode.MINIMAL);
               }
            } else if (this.savedParticles != null && opts.getParticles().getValue() != this.savedParticles) {
               safeSet(opts.getParticles(), this.savedParticles);
            }

            if (this.noBiomeBlend.isEnabled()) {
               if (opts.getBiomeBlendRadius().getValue() != 0) {
                  safeSet(opts.getBiomeBlendRadius(), 0);
               }
            } else if (this.savedBiomeBlend != null && !this.savedBiomeBlend.equals(opts.getBiomeBlendRadius().getValue())) {
               safeSet(opts.getBiomeBlendRadius(), this.savedBiomeBlend);
            }

            double targetEntDist = Math.max(0.5, Math.min(1.0, this.entityDistance.getValue() / 100.0));
            if (Math.abs(opts.getEntityDistanceScaling().getValue() - targetEntDist) > 0.01) {
               safeSet(opts.getEntityDistanceScaling(), targetEntDist);
            }

            if (this.lowWeather.isEnabled()) {
               if (opts.getWeatherRadius().getValue() > 3) {
                  safeSet(opts.getWeatherRadius(), 3);
               }
            } else if (this.savedWeatherRadius != null && !this.savedWeatherRadius.equals(opts.getWeatherRadius().getValue())) {
               safeSet(opts.getWeatherRadius(), this.savedWeatherRadius);
            }

            if (this.fastLighting.isEnabled()) {
               if (Boolean.TRUE.equals(opts.getAo().getValue())) {
                  safeSet(opts.getAo(), false);
               }
            } else if (this.savedAo != null && !this.savedAo.equals(opts.getAo().getValue())) {
               safeSet(opts.getAo(), this.savedAo);
            }
         } catch (Throwable var5) {
         }
      }
   }

   private void restoreOptions(MinecraftClient mc) {
      if (this.applied && mc != null && mc.options != null) {
         GameOptions opts = mc.options;
         try {
            if (this.savedCutoutLeaves != null && !this.savedCutoutLeaves.equals(opts.getCutoutLeaves().getValue())) {
               safeSet(opts.getCutoutLeaves(), this.savedCutoutLeaves);
            }

            if (this.savedClouds != null) {
               safeSet(opts.getCloudRenderMode(), this.savedClouds);
            }

            if (this.savedParticles != null) {
               safeSet(opts.getParticles(), this.savedParticles);
            }

            if (this.savedEntityShadows != null) {
               safeSet(opts.getEntityShadows(), this.savedEntityShadows);
            }

            if (this.savedBiomeBlend != null && !this.savedBiomeBlend.equals(opts.getBiomeBlendRadius().getValue())) {
               safeSet(opts.getBiomeBlendRadius(), this.savedBiomeBlend);
            }

            if (this.savedEntityDistance != null) {
               safeSet(opts.getEntityDistanceScaling(), this.savedEntityDistance);
            }

            if (this.savedWeatherRadius != null) {
               safeSet(opts.getWeatherRadius(), this.savedWeatherRadius);
            }

            if (this.savedAo != null && !this.savedAo.equals(opts.getAo().getValue())) {
               safeSet(opts.getAo(), this.savedAo);
            }
         } catch (Throwable var4) {
         }

         this.savedCutoutLeaves = null;
         this.savedClouds = null;
         this.savedParticles = null;
         this.savedEntityShadows = null;
         this.savedBiomeBlend = null;
         this.savedEntityDistance = null;
         this.savedWeatherRadius = null;
         this.savedAo = null;
         this.applied = false;
      } else {
         this.applied = false;
      }
   }
}
