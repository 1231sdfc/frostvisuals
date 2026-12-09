package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.ModuleManager;
import dev.frostvisuals.core.ThemeManager;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.render.RenderTickCounter;
import org.lwjgl.glfw.GLFW;

public final class HudRegistry {
   private static boolean registered = false;
   private static boolean eventsRegistered = false;
   private static KeystrokesModule keystrokesModule;
   private static HudModule[] cachedHudModules = new HudModule[0];
   private static boolean prevLeftDown = false;
   private static boolean prevRightDown = false;
   private static long lastFrameNanos = 0L;

   private HudRegistry() {
   }

   public static void registerAll() {
      if (!registered) {
         registered = true;
         ModuleManager.INSTANCE.register(new TargetHudModule());
         ModuleManager.INSTANCE.register(new WatermarkModule());
         ModuleManager.INSTANCE.register(new ArrayListHudModule());
         ModuleManager.INSTANCE.register(new ToggleSprintModule());
         ModuleManager.INSTANCE.register(new ScoreboardHudModule());
         ModuleManager.INSTANCE.register(new HotbarHudModule());
         ModuleManager.INSTANCE.register(new NotificationsModule());
         ModuleManager.INSTANCE.register(new PotionsHudModule());
         ModuleManager.INSTANCE.register(new ArmorHudModule());
         ModuleManager.INSTANCE.register(new CooldownsHudModule());
         ModuleManager.INSTANCE.register(new ConsumablesHudModule());
         ModuleManager.INSTANCE.register(new ComboGraphHudModule());
         ModuleManager.INSTANCE.register(new ArmorAlertModule());
         ModuleManager.INSTANCE.register(new HitSoundModule());
         ModuleManager.INSTANCE.register(new MediaPlayerModule());
         keystrokesModule = new KeystrokesModule();
         ModuleManager.INSTANCE.register(keystrokesModule);
         ModuleManager.INSTANCE.register(new CrosshairModule());
         ModuleManager.INSTANCE.register(new CompassHudModule());
         ModuleManager.INSTANCE.register(new KeybindsHudModule());
         ModuleManager.INSTANCE.register(new NearbyPlayersHudModule());
         ModuleManager.INSTANCE.register(new SessionStatsHudModule());
         ModuleManager.INSTANCE.register(new InventoryPeekModule());
         List<HudModule> huds = new ArrayList<>(16);

         for (Module mod : ModuleManager.INSTANCE.getModules()) {
            if (mod instanceof HudModule hm) {
               huds.add(hm);
            }
         }

         cachedHudModules = huds.toArray(new HudModule[0]);
      }
   }

   public static void registerEvents() {
      if (!eventsRegistered) {
         eventsRegistered = true;
         HudRenderCallback.EVENT.register(HudRegistry::onHudRender);
      }
   }

   private static void onHudRender(DrawContext context, RenderTickCounter tickCounter) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.player != null && mc.world != null) {
         long now = System.nanoTime();
         float dt = lastFrameNanos == 0L ? 0.016F : Math.min(0.05F, Math.max(0.001F, (float)(now - lastFrameNanos) / 1.0E9F));
         lastFrameNanos = now;
         ThemeManager.INSTANCE.tickAnimation(dt);
         HudStyleRenderer.beginFrame();
         pollMouseClicks(mc);
         if (!mc.options.hudHidden) {
            if (mc.currentScreen == null || mc.currentScreen instanceof ChatScreen) {
               float tickDelta = tickCounter.getTickProgress(false);
               int sw = context.getScaledWindowWidth();
               int sh = context.getScaledWindowHeight();
               HudModule[] huds = cachedHudModules;

               for (int i = 0; i < huds.length; i++) {
                  HudModule hud = huds[i];
                  if (hud.isEnabled()) {
                     hud.clampToScreen(sw, sh);
                     hud.renderPositioned(context, tickDelta, false);
                  }
               }

               dev.frostvisuals.gui.SmoothBatcher.flush(context);
            }
         }
      }
   }

   private static void pollMouseClicks(MinecraftClient mc) {
      boolean needClicks = keystrokesModule != null && keystrokesModule.isEnabled()
         || ComboGraphHudModule.INSTANCE != null && ComboGraphHudModule.INSTANCE.isEnabled();
      if (needClicks && mc.getWindow() != null) {
         if (mc.currentScreen != null) {
            prevLeftDown = false;
            prevRightDown = false;
         } else {
            long handle = mc.getWindow().getHandle();
            boolean leftDown = GLFW.glfwGetMouseButton(handle, 0) == 1;
            boolean rightDown = GLFW.glfwGetMouseButton(handle, 1) == 1;
            if (leftDown && !prevLeftDown) {
               keystrokesModule.recordLeftClick();
               if (ComboGraphHudModule.INSTANCE != null) {
                  ComboGraphHudModule.INSTANCE.recordClick();
               }
            }

            if (rightDown && !prevRightDown) {
               keystrokesModule.recordRightClick();
            }

            prevLeftDown = leftDown;
            prevRightDown = rightDown;
         }
      }
   }
}
