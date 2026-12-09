package dev.frostvisuals;

import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.FriendsManager;
import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.MacroManager;
import dev.frostvisuals.core.ModuleManager;
import dev.frostvisuals.core.NavigationManager;
import dev.frostvisuals.core.WaypointsManager;
import dev.frostvisuals.gui.ClickGuiManager;
import dev.frostvisuals.modules.hud.HudRegistry;
import dev.frostvisuals.modules.visuals.VisualsRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.KeyBinding.Category;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.util.Identifier;

public class FrostVisualsClient implements ClientModInitializer {
   public static final String MOD_ID = "frostvisuals";
   public static final Category KEY_CATEGORY = Category.create(Identifier.of("frostvisuals", "general"));
   private static KeyBinding openGuiKey;

   public void onInitializeClient() {
      openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.frostvisuals.open_gui", Type.KEYSYM, 344, KEY_CATEGORY));
      VisualsRegistry.registerAll();
      VisualsRegistry.registerEvents();
      HudRegistry.registerAll();
      HudRegistry.registerEvents();
      ConfigManager.INSTANCE.loadDefault();
      ConfigManager.INSTANCE.loadServerProfiles();
      MacroManager.INSTANCE.load();
      WaypointsManager.INSTANCE.load();
      FriendsManager.INSTANCE.load();
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         if (openGuiKey.wasPressed() && client.currentScreen == null) {
            client.setScreen(ClickGuiManager.createScreen());
         }

         ConfigManager.INSTANCE.tickServerAutoProfile(client);
         KeybindManager.INSTANCE.tick(client);
         ModuleManager.INSTANCE.onTick(client);
         NavigationManager.INSTANCE.tick(client);
      });
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> {
         ConfigManager.INSTANCE.flushSync();
         MacroManager.INSTANCE.save();
         WaypointsManager.INSTANCE.save();
         FriendsManager.INSTANCE.save();
      });
   }

   public static boolean isOpenGuiKey(KeyInput input) {
      if (input == null) {
         return false;
      } else {
         return openGuiKey != null && openGuiKey.matchesKey(input) ? true : KeybindManager.resolveKey(input) == 344;
      }
   }
}
