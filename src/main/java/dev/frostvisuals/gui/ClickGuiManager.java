package dev.frostvisuals.gui;

import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.modules.visuals.ClickGuiModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

public final class ClickGuiManager {
   private static ClickGuiManager.GuiStyle style = ClickGuiManager.GuiStyle.LIQUID_FROST;

   private ClickGuiManager() {
   }

   public static ClickGuiManager.GuiStyle getStyle() {
      return style;
   }

   public static void setStyle(ClickGuiManager.GuiStyle newStyle) {
      if (newStyle != null) {
         style = newStyle;
         ClickGuiModule.syncGuiStyleSetting(style);
         ConfigManager.INSTANCE.markDirty();
      }
   }

   public static void setStyleSilent(ClickGuiManager.GuiStyle newStyle) {
      if (newStyle != null) {
         style = newStyle;
         ClickGuiModule.syncGuiStyleSetting(style);
      }
   }

   public static void toggleStyle() {
      style = style == ClickGuiManager.GuiStyle.LIQUID_FROST ? ClickGuiManager.GuiStyle.SIDEBAR_GRID : ClickGuiManager.GuiStyle.LIQUID_FROST;
      ClickGuiModule.syncGuiStyleSetting(style);
      ConfigManager.INSTANCE.markDirty();
   }

   public static void toggleAndReopen() {
      toggleStyle();
      ConfigManager.INSTANCE.saveDefault();
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null) {
         mc.setScreen(createScreen());
      }
   }

   public static Screen createScreen() {
      return (Screen)(style == ClickGuiManager.GuiStyle.SIDEBAR_GRID ? new SidebarGridScreen() : new LiquidFrostScreen());
   }

   public static enum GuiStyle {
      LIQUID_FROST("Liquid Frost"),
      SIDEBAR_GRID("Sidebar Grid");

      private final String displayName;

      private GuiStyle(String displayName) {
         this.displayName = displayName;
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public static ClickGuiManager.GuiStyle fromId(String id) {
         return id == null || !id.equalsIgnoreCase("SIDEBAR_GRID") && !id.equalsIgnoreCase("grid") ? LIQUID_FROST : SIDEBAR_GRID;
      }
   }
}
