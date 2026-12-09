package dev.frostvisuals.core;

import dev.frostvisuals.modules.hud.NotificationsModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.MinecraftClient;

public abstract class Module {
   private final String name;
   private final String description;
   private final Category category;
   private final boolean defaultEnabled;
   private boolean enabled;
   private int keyCode = -1;
   private boolean favorite = false;
   private final List<Setting<?>> settings = new ArrayList<>();

   protected Module(String name, String description, Category category) {
      this(name, description, category, false);
   }

   protected Module(String name, String description, Category category, boolean defaultEnabled) {
      this.name = name;
      this.description = description;
      this.category = category;
      this.defaultEnabled = defaultEnabled;
      this.enabled = defaultEnabled;
   }

   public boolean isDefaultEnabled() {
      return this.defaultEnabled;
   }

   public void resetToDefaults() {
      for (Setting<?> s : this.settings) {
         s.reset();
      }

      this.keyCode = -1;
      this.setEnabled(this.defaultEnabled);
   }

   public String getName() {
      return this.name;
   }

   public String getDescription() {
      return this.description;
   }

   public Category getCategory() {
      return this.category;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setEnabled(boolean enabled) {
      if (this.enabled != enabled) {
         this.enabled = enabled;
         if (enabled) {
            this.onEnable();
         } else {
            this.onDisable();
         }

         if (!ConfigManager.INSTANCE.isLoading()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.player != null && !"Notifications".equals(this.name)) {
               NotificationsModule.pushToggle(Lang.moduleName(this), enabled);
            }
         }

         ConfigManager.INSTANCE.markDirty();
      }
   }

   public void toggle() {
      this.setEnabled(!this.enabled);
   }

   public int getKeyCode() {
      return this.keyCode;
   }

   public void setKeyCode(int keyCode) {
      this.keyCode = keyCode;
      ConfigManager.INSTANCE.markDirty();
   }

   public boolean isFavorite() {
      return this.favorite;
   }

   public void setFavorite(boolean favorite) {
      if (this.favorite != favorite) {
         this.favorite = favorite;
         ConfigManager.INSTANCE.markDirty();
      }
   }

   public void setFavoriteSilent(boolean favorite) {
      this.favorite = favorite;
   }

   public void toggleFavorite() {
      this.setFavorite(!this.favorite);
   }

   public List<Setting<?>> getSettings() {
      return Collections.unmodifiableList(this.settings);
   }

   protected <T extends Setting<?>> T addSetting(T setting) {
      this.settings.add(setting);
      return setting;
   }

   public void onEnable() {
   }

   public void onDisable() {
   }

   public void onTick(MinecraftClient client) {
   }
}
