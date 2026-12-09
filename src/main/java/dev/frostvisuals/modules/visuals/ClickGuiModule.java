package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.gui.ClickGuiManager;
import dev.frostvisuals.gui.LiquidFrostScreen;
import dev.frostvisuals.gui.SidebarGridScreen;
import dev.frostvisuals.gui.SmoothFontRenderer;
import java.util.List;
import net.minecraft.client.MinecraftClient;

public class ClickGuiModule extends Module {
   public static ClickGuiModule INSTANCE;
   public static final int THEME_GLASS = 0;
   public static final int THEME_GLOSSY = 1;
   public static final int THEME_HARD = 2;
   public static final int THEME_MAXIMALISM = 3;
   private static volatile int cachedThemeId = 0;
   public static final List<String> HUD_THEMES = List.of("Glass", "Glossy", "Hard", "Maximalism");
   public final ModeSetting language = this.addSetting(
      new ModeSetting("Language", "Interface language (Russian / English)", "Русский", List.of("Русский", "English"))
   );
   public final ModeSetting guiStyle = this.addSetting(
      new ModeSetting("GUI Style", "Switch between Liquid Frost and Sidebar Grid layouts", "Liquid Frost", List.of("Liquid Frost", "Sidebar Grid"))
   );
   public final BooleanSetting smoothMode = this.addSetting(
      new BooleanSetting("Smooth Mode", "Disables pixel mode: smooth TrueType font & anti-aliased UI/HUD", true)
   );
   public final ModeSetting fontFamily = this.addSetting(
      new ModeSetting("Font Family", "Choose live smooth TrueType font style without restarting", "Modern", List.of("Modern", "Geometric", "Mono", "Bold"))
   );
   public final NumberSetting fontSize = this.addSetting(new NumberSetting("Font Size", "Global ClickGUI & HUD text size", 1.0, 0.75, 1.4, 0.05, "x"));
   public final NumberSetting guiScale = this.addSetting(new NumberSetting("GUI Scale", "ClickGUI window size multiplier", 1.0, 0.75, 1.25, 0.05, "x"));
   public final NumberSetting cornerRadius = this.addSetting(new NumberSetting("Corner Radius", "Panel roundness in ClickGUI & HUD", 9.0, 2.0, 14.0, 1.0, "px"));
   public final NumberSetting glassOpacity = this.addSetting(new NumberSetting("Glass Opacity", "Opacity of glass backgrounds", 94.0, 50.0, 100.0, 2.0, "%"));
   public final ModeSetting hudTheme = this.addSetting(
      new ModeSetting("HUD Theme", "Choose from 4 signature HUD designs: Glass, Glossy, Hard, Maximalism", "Glass", HUD_THEMES)
   );

   public ClickGuiModule() {
      super("Click GUI", "Smooth non-pixel mode, font size, GUI scale & 4 HUD styles", Category.VISUALS, true);
      INSTANCE = this;
      this.fontFamily.onChange(val -> {
         if (val != null) {
            SmoothFontRenderer.setFontStyle(val);
         }
      });
      this.hudTheme.onChange(val -> syncThemeIdCache());
      syncThemeIdCache();
      this.guiStyle
         .onChange(
            val -> {
               if (val != null) {
                  ClickGuiManager.GuiStyle target = "Sidebar Grid".equalsIgnoreCase(val)
                     ? ClickGuiManager.GuiStyle.SIDEBAR_GRID
                     : ClickGuiManager.GuiStyle.LIQUID_FROST;
                  if (ClickGuiManager.getStyle() != target) {
                     ClickGuiManager.setStyleSilent(target);
                     if (!ConfigManager.INSTANCE.isLoading()) {
                        MinecraftClient mc = MinecraftClient.getInstance();
                        if (mc != null && (mc.currentScreen instanceof LiquidFrostScreen || mc.currentScreen instanceof SidebarGridScreen)) {
                           mc.setScreen(ClickGuiManager.createScreen());
                        }
                     }
                  }
               }
            }
         );
   }

   public static boolean isRussian() {
      return INSTANCE == null || !"English".equalsIgnoreCase(INSTANCE.language.getValue());
   }

   public static boolean isSmoothMode() {
      return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.smoothMode.isEnabled();
   }

   public static float getFontSizeMultiplier() {
      return INSTANCE != null ? INSTANCE.fontSize.getFloat() : 1.0F;
   }

   public static float getGuiScaleMultiplier() {
      return INSTANCE != null ? INSTANCE.guiScale.getFloat() : 1.0F;
   }

   public static int getCornerRadius() {
      return INSTANCE != null ? INSTANCE.cornerRadius.getInt() : 9;
   }

   public static float getGlassOpacity() {
      return INSTANCE != null ? INSTANCE.glassOpacity.getFloat() / 100.0F : 0.94F;
   }

   public static String getActiveHudTheme() {
      return INSTANCE != null ? INSTANCE.hudTheme.getValue() : "Glass";
   }

   public static int getActiveHudThemeId() {
      return cachedThemeId;
   }

   public static void syncThemeIdCache() {
      String v = getActiveHudTheme();
      if ("Hard".equalsIgnoreCase(v)) {
         cachedThemeId = 2;
      } else if ("Maximalism".equalsIgnoreCase(v)) {
         cachedThemeId = 3;
      } else if ("Glossy".equalsIgnoreCase(v)) {
         cachedThemeId = 1;
      } else {
         cachedThemeId = 0;
      }
   }

   public static void syncGuiStyleSetting(ClickGuiManager.GuiStyle style) {
      if (INSTANCE != null && style != null) {
         String target = style == ClickGuiManager.GuiStyle.SIDEBAR_GRID ? "Sidebar Grid" : "Liquid Frost";
         if (!target.equalsIgnoreCase(INSTANCE.guiStyle.getValue())) {
            INSTANCE.guiStyle.setValue(target);
         }
      }
   }
}
