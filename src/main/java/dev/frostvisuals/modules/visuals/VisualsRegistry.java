package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.ModuleManager;
import dev.frostvisuals.core.NavigationManager;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.modules.cosmetics.CapeModule;
import dev.frostvisuals.modules.cosmetics.ChinaHatModule;
import dev.frostvisuals.modules.cosmetics.FootprintsModule;
import dev.frostvisuals.modules.cosmetics.HaloModule;
import dev.frostvisuals.modules.cosmetics.HitParticlesModule;
import dev.frostvisuals.modules.cosmetics.ItemPhysicModule;
import dev.frostvisuals.modules.cosmetics.JumpCirclesModule;
import dev.frostvisuals.modules.cosmetics.OrbitPetModule;
import dev.frostvisuals.modules.cosmetics.TrailsModule;
import dev.frostvisuals.modules.cosmetics.WingsModule;
import dev.frostvisuals.modules.world.CameraTweaksModule;
import dev.frostvisuals.modules.world.CustomFogModule;
import dev.frostvisuals.modules.world.CustomSkyModule;
import dev.frostvisuals.modules.world.CustomTimeModule;
import dev.frostvisuals.modules.world.DamageNumbersModule;
import dev.frostvisuals.modules.world.FakePlayerModule;
import dev.frostvisuals.modules.world.FreeLookModule;
import dev.frostvisuals.modules.world.LightVolumeModule;
import dev.frostvisuals.modules.world.NoRenderModule;
import dev.frostvisuals.modules.world.OptimizerModule;
import dev.frostvisuals.modules.world.ParticleWorldModule;
import dev.frostvisuals.modules.world.WaypointsModule;
import dev.frostvisuals.modules.world.ZoomModule;
import dev.frostvisuals.render.Render3DUtil;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;

public final class VisualsRegistry {
   private static TargetEspModule targetEsp;
   private static NameTagsModule nameTags;
   private static KillEffectsModule killEffects;
   private static TargetArrowsModule targetArrows;
   private static TotemPopChamsModule totemPopChams;
   private static BlockOverlayModule blockOverlay;
   private static HitboxCustomizerModule hitboxCustomizer;
   private static PredictionsModule predictions;
   private static MotionBlurModule motionBlur;
   private static CustomTotemModule customTotem;
   private static FtHelperModule ftHelper;
   private static QuickSwapModule quickSwap;
   private static MaceIndicatorModule maceIndicator;
   private static CombatEffectsModule combatEffects;
   private static BlastRadiusModule blastRadius;
   private static CameraTweaksModule cameraTweaks;
   private static WingsModule wings;
   private static CapeModule cape;
   private static OrbitPetModule orbitPet;
   private static FootprintsModule footprints;
   private static JumpCirclesModule jumpCircles;
   private static ChinaHatModule chinaHat;
   private static HitParticlesModule hitParticles;
   private static TrailsModule trails;
   private static HaloModule halo;
   private static CustomSkyModule customSky;
   private static ZoomModule zoom;
   private static FreeLookModule freeLook;
   private static WaypointsModule waypoints;
   private static DamageNumbersModule damageNumbers;
   private static ParticleWorldModule particleWorld;
   private static LightVolumeModule lightVolume;
   private static boolean eventsRegistered = false;
   private static long lastWorldErrMs = 0L;

   private static void logWorldError(Throwable t) {
      long now = System.currentTimeMillis();
      if (now - lastWorldErrMs >= 5000L) {
         lastWorldErrMs = now;
         t.printStackTrace();
      }
   }

   private VisualsRegistry() {
   }

   public static void registerAll() {
      ModuleManager mm = ModuleManager.INSTANCE;
      register(mm, new ClickGuiModule());
      targetEsp = register(mm, new TargetEspModule());
      nameTags = register(mm, new NameTagsModule());
      killEffects = register(mm, new KillEffectsModule());
      register(mm, new SwingAnimationsModule());
      targetArrows = register(mm, new TargetArrowsModule());
      totemPopChams = register(mm, new TotemPopChamsModule());
      ftHelper = register(mm, new FtHelperModule());
      quickSwap = register(mm, new QuickSwapModule());
      blockOverlay = register(mm, new BlockOverlayModule());
      register(mm, new HandGlowModule());
      register(mm, new NoFireModule());
      customTotem = register(mm, new CustomTotemModule());
      motionBlur = register(mm, new MotionBlurModule());
      hitboxCustomizer = register(mm, new HitboxCustomizerModule());
      predictions = register(mm, new PredictionsModule());
      maceIndicator = register(mm, new MaceIndicatorModule());
      combatEffects = register(mm, new CombatEffectsModule());
      blastRadius = register(mm, new BlastRadiusModule());
      register(mm, new FullBrightModule());
      register(mm, new CustomHandModule());
      register(mm, new AspectRatioModule());
      register(mm, new HitColorModule());
      wings = register(mm, new WingsModule());
      cape = register(mm, new CapeModule());
      orbitPet = register(mm, new OrbitPetModule());
      footprints = register(mm, new FootprintsModule());
      jumpCircles = register(mm, new JumpCirclesModule());
      register(mm, new ItemPhysicModule());
      chinaHat = register(mm, new ChinaHatModule());
      hitParticles = register(mm, new HitParticlesModule());
      trails = register(mm, new TrailsModule());
      halo = register(mm, new HaloModule());
      customSky = register(mm, new CustomSkyModule());
      register(mm, new NoRenderModule());
      zoom = register(mm, new ZoomModule());
      freeLook = register(mm, new FreeLookModule());
      cameraTweaks = register(mm, new CameraTweaksModule());
      waypoints = register(mm, new WaypointsModule());
      particleWorld = register(mm, new ParticleWorldModule());
      lightVolume = register(mm, new LightVolumeModule());
      register(mm, new OptimizerModule());
      register(mm, new FakePlayerModule());
      damageNumbers = register(mm, new DamageNumbersModule());
      register(mm, new CustomTimeModule());
      register(mm, new CustomFogModule());
   }

   private static <T extends Module> T register(ModuleManager mm, T module) {
      mm.register(module);
      return module;
   }

   public static void registerEvents() {
      if (!eventsRegistered) {
         eventsRegistered = true;
         WorldRenderEvents.END_MAIN.register(VisualsRegistry::onRenderWorld);
         HudRenderCallback.EVENT.register((HudRenderCallback)(drawContext, tickCounter) -> {
            if (motionBlur != null) {
               motionBlur.renderOverlay(drawContext);
            }

            if (customTotem != null) {
               customTotem.renderOverlay(drawContext);
            }

            if (targetArrows != null) {
               targetArrows.renderHud(drawContext);
            }

            if (ftHelper != null) {
               ftHelper.renderHudTimers(drawContext);
            }

            if (quickSwap != null) {
               quickSwap.renderToast(drawContext);
            }

            if (maceIndicator != null) {
               maceIndicator.renderHud(drawContext);
            }

            if (nameTags != null) {
               nameTags.renderHud(drawContext);
            }

            NavigationManager.INSTANCE.renderHud(drawContext);
            dev.frostvisuals.gui.SmoothBatcher.flush(drawContext);
         });
      }
   }

   public static void triggerQuickSwap() {
      if (quickSwap != null) {
         quickSwap.triggerManualSwap();
      }
   }

   private static void onRenderWorld(WorldRenderContext ctx) {
      if (ctx != null && ctx.matrices() != null && ctx.consumers() != null) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (zoom != null) {
            zoom.updateFrame(mc);
         }

         if (freeLook != null) {
            freeLook.updateFrame(mc);
         }

         if (cameraTweaks != null) {
            cameraTweaks.updateFrame(mc);
         }

         boolean skipFx = RenderHooks.optimizerSkipHeavyFx;
         Render3DUtil.resetDrawTracking();
         try {
            if (customSky != null && customSky.isEnabled()) {
               customSky.onRenderWorld(ctx);
            }

            if (!skipFx && lightVolume != null && lightVolume.isEnabled()) {
               lightVolume.onRenderWorld(ctx);
            }

            if (!skipFx && particleWorld != null && particleWorld.isEnabled()) {
               particleWorld.onRenderWorld(ctx);
            }

            if (targetEsp != null && targetEsp.isEnabled()) {
               try {
                  targetEsp.onRenderWorld(ctx);
               } catch (Throwable t) {
                  logWorldError(t);
               }
            }

            if (killEffects != null && killEffects.isEnabled()) {
               killEffects.onRenderWorld(ctx);
            }

            if (wings != null && wings.isEnabled()) {
               wings.onRenderWorld(ctx);
            }

            if (cape != null && cape.isEnabled()) {
               cape.onRenderWorld(ctx);
            }

            if (orbitPet != null && orbitPet.isEnabled()) {
               orbitPet.onRenderWorld(ctx);
            }

            if (footprints != null && footprints.isEnabled()) {
               footprints.onRenderWorld(ctx);
            }

            if (jumpCircles != null && jumpCircles.isEnabled()) {
               jumpCircles.onRenderWorld(ctx);
            }

            if (chinaHat != null && chinaHat.isEnabled()) {
               chinaHat.onRenderWorld(ctx);
            }

            if (hitParticles != null && hitParticles.isEnabled()) {
               hitParticles.onRenderWorld(ctx);
            }

            if (trails != null && trails.isEnabled()) {
               trails.onRenderWorld(ctx);
            }

            if (halo != null && halo.isEnabled()) {
               halo.onRenderWorld(ctx);
            }

            if (NavigationManager.INSTANCE.isActive()) {
               NavigationManager.INSTANCE.renderWorld(ctx);
            }

            if (totemPopChams != null && totemPopChams.isEnabled()) {
               totemPopChams.onRenderWorld(ctx);
            }

            if (waypoints != null && waypoints.isEnabled()) {
               waypoints.onRenderWorld(ctx);
            }

            if (blockOverlay != null && blockOverlay.isEnabled()) {
               blockOverlay.onRenderWorld(ctx);
            }

            if (ftHelper != null && ftHelper.isEnabled()) {
               ftHelper.onRenderWorld(ctx);
            }

            if (hitboxCustomizer != null && hitboxCustomizer.isEnabled()) {
               hitboxCustomizer.onRenderWorld(ctx);
            }

            if (predictions != null && predictions.isEnabled()) {
               predictions.onRenderWorld(ctx);
            }

            if (combatEffects != null && combatEffects.isEnabled()) {
               combatEffects.onRenderWorld(ctx);
            }

            if (blastRadius != null && blastRadius.isEnabled()) {
               blastRadius.onRenderWorld(ctx);
            }

            if (damageNumbers != null && damageNumbers.isEnabled()) {
               damageNumbers.onRenderWorld(ctx);
            }

            if (nameTags != null && nameTags.isEnabled()) {
               nameTags.onRenderWorld(ctx);
            }
         } catch (Throwable t) {
            logWorldError(t);
         }

         if (Render3DUtil.didDraw()) {
            Render3DUtil.flush(ctx.consumers());
         }
      }
   }
}
