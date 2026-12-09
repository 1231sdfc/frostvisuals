package dev.frostvisuals.gui;

import dev.frostvisuals.FrostVisualsClient;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.ModuleManager;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.visuals.ClickGuiModule;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public class LiquidFrostScreen extends Screen {
   private static final String[] TAB_LABELS = new String[]{"Visuals", "Cosmetics", "HUD", "World", "Macros", "Configs"};
   private static final int TAB_MACROS = 4;
   private static final int TAB_CONFIGS = 5;
   private static int activeTab = 0;
   private static Module selectedModule = null;
   private final InspectorPanelWidget inspectorWidget = new InspectorPanelWidget();
   private final ModuleListWidget moduleListWidget = new ModuleListWidget();
   private final PreviewWidget previewWidget = new PreviewWidget();
   private final ThemeAccentWidget themeAccentWidget = new ThemeAccentWidget();
   private final ConfigPanelWidget configPanelWidget = new ConfigPanelWidget();
   private final MacrosPanelWidget macrosPanelWidget = new MacrosPanelWidget();
   private long lastFrameNanos = System.nanoTime();
   private float openProgress = 0.0F;
   private float activeTabAnim = activeTab;
   private float cursorBlink = 0.0F;
   private String searchQuery = "";
   private boolean searchFocused = false;
   private int winX;
   private int winY;
   private int winW;
   private int winH;
   private int headerBarY;
   private int headerBarH;
   private int topBarY;
   private int topBarH;
   private int tabBarX;
   private int tabBarW;
   private int searchX;
   private int searchW;
   private int contentY;
   private int contentH;
   private int leftX;
   private int leftW;
   private int midX;
   private int midW;
   private int rightX;
   private int rightW;
   private final List<LiquidFrostScreen.ClickZone> topBarZones = new ArrayList<>();

   public LiquidFrostScreen() {
      super(Text.literal("FrostVisuals"));
      this.ensureValidSelection();
   }

   @Override
   protected void init() {
      super.init();
      this.lastFrameNanos = System.nanoTime();
      this.ensureValidSelection();
      if (activeTab == 5) {
         this.configPanelWidget.refresh();
      }
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      context.fill(0, 0, this.width, this.height, GuiRenderUtil.withAlpha(-16315888, 0.52F * GuiRenderUtil.easeOutCubic(this.openProgress)));
   }

   @Override
   public void close() {
      this.inspectorWidget.cancelKeybind();
      this.searchFocused = false;
      this.configPanelWidget.unfocus();
      this.macrosPanelWidget.unfocus();
      ConfigManager.INSTANCE.saveIfDirty();
      super.close();
   }

   private Category getActiveCategory() {
      return switch (activeTab) {
         case 0 -> Category.VISUALS;
         case 1 -> Category.COSMETICS;
         case 2 -> Category.HUD;
         case 3 -> Category.WORLD;
         default -> Category.VISUALS;
      };
   }

   private List<Module> getVisibleModules() {
      return !this.searchQuery.isBlank() ? ModuleManager.INSTANCE.search(this.searchQuery) : ModuleManager.INSTANCE.getByCategory(this.getActiveCategory());
   }

   private void ensureValidSelection() {
      if (activeTab != 5 && activeTab != 4) {
         List<Module> list = this.getVisibleModules();
         if (!list.isEmpty()) {
            if (selectedModule == null
               || !this.searchQuery.isBlank() && !list.contains(selectedModule)
               || this.searchQuery.isBlank() && selectedModule.getCategory() != this.getActiveCategory()) {
               if (activeTab == 0 && this.searchQuery.isBlank()) {
                  Module targetEsp = ModuleManager.INSTANCE.getByName("Target ESP");
                  selectedModule = targetEsp != null ? targetEsp : list.get(0);
               } else {
                  selectedModule = list.get(0);
               }

               this.inspectorWidget.resetScroll();
            }
         }
      }
   }

   private void computeLayout(float easedOpen) {
      int margin = Math.max(8, Math.min(20, this.width / 36));
      int availW = Math.max(260, this.width - margin * 2);
      int availH = Math.max(190, this.height - margin * 2);
      float scale = ClickGuiModule.getGuiScaleMultiplier();
      this.winW = Math.min(availW, Math.max(460, Math.round(Math.min(780, Math.round(this.width * 0.86F)) * scale)));
      this.winH = Math.min(availH, Math.max(290, Math.round(Math.min(460, Math.round(this.height * 0.86F)) * scale)));
      this.winX = (this.width - this.winW) / 2;
      int slideY = Math.round((1.0F - easedOpen) * 14.0F);
      this.winY = (this.height - this.winH) / 2 + slideY;
      int pad = Math.max(10, Math.min(16, this.winW / 44));
      int colGap = Math.max(8, Math.min(12, this.winW / 56));
      int innerW = this.winW - pad * 2;
      this.leftW = Math.max(115, Math.round((innerW - colGap * 2) * 0.365F));
      this.midW = Math.max(110, Math.round((innerW - colGap * 2) * 0.325F));
      this.rightW = Math.max(100, innerW - colGap * 2 - this.leftW - this.midW);
      this.leftX = this.winX + pad;
      this.midX = this.leftX + this.leftW + colGap;
      this.rightX = this.midX + this.midW + colGap;
      this.headerBarY = this.winY + Math.max(7, pad - 3);
      this.headerBarH = 16;
      this.topBarY = this.headerBarY + this.headerBarH + 6;
      this.topBarH = Math.max(22, Math.min(26, this.winH / 14));
      this.tabBarX = this.leftX;
      this.tabBarW = this.leftW + colGap + this.midW;
      this.searchX = this.rightX;
      this.searchW = this.rightW;
      int barGap = Math.max(9, Math.min(12, pad));
      this.contentY = this.topBarY + this.topBarH + barGap;
      this.contentH = Math.max(110, this.winY + this.winH - pad - this.contentY);
      int rightGap = Math.max(8, Math.min(10, colGap));
      int themeH = Math.max(58, Math.min(76, Math.round(this.contentH * 0.28F)));
      int previewH = Math.max(80, this.contentH - rightGap - themeH);
      this.inspectorWidget.setBounds(this.leftX, this.contentY, this.leftW, this.contentH);
      this.moduleListWidget.setBounds(this.midX, this.contentY, this.midW, this.contentH);
      this.previewWidget.setBounds(this.rightX, this.contentY, this.rightW, previewH);
      this.themeAccentWidget.setBounds(this.rightX, this.contentY + previewH + rightGap, this.rightW, themeH);
      this.configPanelWidget.setBounds(this.leftX, this.contentY, innerW, this.contentH);
      this.macrosPanelWidget.setBounds(this.leftX, this.contentY, innerW, this.contentH);
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      long now = System.nanoTime();
      float dt = Math.min(0.05F, Math.max(0.001F, (float)(now - this.lastFrameNanos) / 1.0E9F));
      this.lastFrameNanos = now;
      this.openProgress = Math.min(1.0F, this.openProgress + dt * 5.8F);
      float easedOpen = GuiRenderUtil.easeOutCubic(this.openProgress);
      this.cursorBlink += dt;
      ThemeManager.INSTANCE.tickAnimation(dt);
      this.activeTabAnim = this.activeTabAnim + (activeTab - this.activeTabAnim) * Math.min(1.0F, dt * 15.0F);
      this.ensureValidSelection();
      this.computeLayout(easedOpen);
      this.topBarZones.clear();
      int winRadius = Math.max(3, ClickGuiModule.getCornerRadius() + 2);
      float bgAlpha = easedOpen * ClickGuiModule.getGlassOpacity();
      GuiRenderUtil.drawRoundedGlow(context, this.winX, this.winY, this.winW, this.winH, winRadius + 1, -16777216, 7, 0.26F * easedOpen);
      GuiRenderUtil.drawGlassCard(
         context,
         this.winX,
         this.winY,
         this.winW,
         this.winH,
         winRadius,
         GuiRenderUtil.multiplyAlpha(-870044872, bgAlpha),
         GuiRenderUtil.multiplyAlpha(-703260124, bgAlpha),
         GuiRenderUtil.multiplyAlpha(1653514424, easedOpen),
         true
      );
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      this.renderBrandHeader(context, mouseX, mouseY, accent, easedOpen);
      this.renderTopBar(context, mouseX, mouseY, accent, easedOpen);
      if (activeTab == 5 && this.searchQuery.isBlank()) {
         this.configPanelWidget.render(context, this.textRenderer, mouseX, mouseY, dt, easedOpen);
      } else if (activeTab == 4 && this.searchQuery.isBlank()) {
         this.macrosPanelWidget.render(context, this.textRenderer, mouseX, mouseY, dt, easedOpen);
      } else {
         this.inspectorWidget.render(context, this.textRenderer, selectedModule, !this.searchQuery.isBlank(), this.winW, mouseX, mouseY, dt, accent, easedOpen);
         this.moduleListWidget
            .render(
               context,
               this.textRenderer,
               this.getVisibleModules(),
               selectedModule,
               activeTab == 2 && this.searchQuery.isBlank(),
               this::openHudEditor,
               mod -> {
                  if (selectedModule != mod) {
                     selectedModule = mod;
                     this.inspectorWidget.resetScroll();
                  }
               },
               this.winW,
               mouseX,
               mouseY,
               dt,
               accent,
               easedOpen
            );
         this.previewWidget.render(context, this.textRenderer, mouseX, mouseY, dt, easedOpen);
         this.themeAccentWidget.render(context, this.textRenderer, mouseX, mouseY, dt, easedOpen);
      }

      SmoothBatcher.flush(context);
   }

   private void renderBrandHeader(DrawContext ctx, int mouseX, int mouseY, int accent, float alpha) {
      int hx = this.leftX;
      int hy = this.headerBarY;
      int hh = this.headerBarH;
      int dotCx = hx + 5;
      int dotCy = hy + hh / 2;
      GuiRenderUtil.fillCircle(ctx, dotCx, dotCy, 5.0F, GuiRenderUtil.withAlpha(accent, 0.24F * alpha));
      GuiRenderUtil.fillCircle(ctx, dotCx, dotCy, 3.0F, GuiRenderUtil.multiplyAlpha(accent, alpha));
      String brand = "FROST VISUALS";
      float brandScale = this.winW < 460 ? 0.84F : 0.96F;
      int brandX = hx + 13;
      float brandY = hy + (hh - 8.0F * brandScale) * 0.5F + 0.5F;
      GuiRenderUtil.drawScaledText(ctx, this.textRenderer, brand, brandX, brandY, brandScale, GuiRenderUtil.multiplyAlpha(-854276, alpha), false);
      int verX = brandX + Math.round(this.textRenderer.getWidth(brand) * brandScale) + 6;
      int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
      String ver = "v4.0.2";
      float verScale = 0.7F;
      int verW = Math.round(this.textRenderer.getWidth(ver) * verScale) + 8;
      int verH = 11;
      int verY = hy + (hh - verH) / 2;
      dev.frostvisuals.modules.hud.HudRenderUtil.drawHorizontalGradientRounded(
         ctx, verX, verY, verW, verH, 5.0F, GuiRenderUtil.withAlpha(accent, 0.28F * alpha), GuiRenderUtil.withAlpha(secAccent, 0.28F * alpha)
      );
      GuiRenderUtil.drawRoundedBorder(ctx, verX, verY, verW, verH, 5, GuiRenderUtil.withAlpha(secAccent, 0.72F * alpha));
      GuiRenderUtil.drawScaledText(
         ctx, this.textRenderer, ver, verX + 4, verY + (verH - 8.0F * verScale) * 0.5F + 0.5F, verScale, GuiRenderUtil.multiplyAlpha(0xFFFFFFFF, alpha), false
      );
      int styleX = verX + verW + 6;
      String styleTxt = Lang.tr("UI: Frost");
      int styleW = Math.round(this.textRenderer.getWidth(styleTxt) * verScale) + 10;
      int styleH = 12;
      int styleY = hy + (hh - styleH) / 2;
      boolean styleHov = GuiRenderUtil.isPointInRect(mouseX, mouseY, styleX, styleY, styleW, styleH);
      GuiRenderUtil.fillRoundedRect(ctx, styleX, styleY, styleW, styleH, 6, GuiRenderUtil.withAlpha(accent, (styleHov ? 0.32F : 0.14F) * alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, styleX, styleY, styleW, styleH, 6, GuiRenderUtil.withAlpha(accent, (styleHov ? 0.9F : 0.48F) * alpha));
      GuiRenderUtil.drawScaledText(
         ctx,
         this.textRenderer,
         styleTxt,
         styleX + 5,
         styleY + (styleH - 8.0F * verScale) * 0.5F + 0.5F,
         verScale,
         GuiRenderUtil.multiplyAlpha(styleHov ? -1 : -854276, alpha),
         false
      );
      this.topBarZones.add(new LiquidFrostScreen.ClickZone(styleX, styleY, styleW, styleH, ClickGuiManager::toggleAndReopen));
      List<Module> all = ModuleManager.INSTANCE.getModules();
      int activeCount = 0;

      for (Module m : all) {
         if (m.isEnabled()) {
            activeCount++;
         }
      }

      String stats = activeCount + "/" + all.size() + " " + Lang.tr("Active");
      String profile = Lang.tr("Profile: ") + ConfigManager.INSTANCE.getActiveConfigName();
      float chipScale = 0.74F;
      int rightEdge = this.rightX + this.rightW;
      int profW = Math.round(this.textRenderer.getWidth(profile) * chipScale) + 10;
      int profH = 12;
      int profX = rightEdge - profW;
      int profY = hy + (hh - profH) / 2;
      GuiRenderUtil.fillRoundedRect(ctx, profX, profY, profW, profH, 6, GuiRenderUtil.multiplyAlpha(908341312, alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, profX, profY, profW, profH, 6, GuiRenderUtil.multiplyAlpha(1180923277, alpha));
      GuiRenderUtil.drawScaledText(
         ctx,
         this.textRenderer,
         profile,
         profX + 5,
         profY + (profH - 8.0F * chipScale) * 0.5F + 0.5F,
         chipScale,
         GuiRenderUtil.multiplyAlpha(-4668204, alpha),
         false
      );
      int statW = Math.round(this.textRenderer.getWidth(stats) * chipScale) + 10;
      int statX = profX - 6 - statW;
      if (statX > verX + verW + 8) {
         GuiRenderUtil.fillRoundedRect(ctx, statX, profY, statW, profH, 6, GuiRenderUtil.withAlpha(accent, 0.16F * alpha));
         GuiRenderUtil.drawRoundedBorder(ctx, statX, profY, statW, profH, 6, GuiRenderUtil.withAlpha(accent, 0.45F * alpha));
         GuiRenderUtil.drawScaledText(
            ctx,
            this.textRenderer,
            stats,
            statX + 5,
            profY + (profH - 8.0F * chipScale) * 0.5F + 0.5F,
            chipScale,
            GuiRenderUtil.multiplyAlpha(-854276, alpha),
            false
         );
      }
   }

   private void renderTopBar(DrawContext ctx, int mouseX, int mouseY, int accent, float alpha) {
      int tabR = this.topBarH / 2;
      GuiRenderUtil.fillRoundedRect(ctx, this.tabBarX, this.topBarY, this.tabBarW, this.topBarH, tabR, GuiRenderUtil.multiplyAlpha(-871229922, alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, this.tabBarX, this.topBarY, this.tabBarW, this.topBarH, tabR, GuiRenderUtil.multiplyAlpha(980188564, alpha));
      int tabCount = TAB_LABELS.length;
      float segW = (float)(this.tabBarW - 4) / tabCount;
      int pillX = Math.round(this.tabBarX + 2 + this.activeTabAnim * segW);
      int pillW = Math.max(24, Math.round(segW));
      int pillY = this.topBarY + 2;
      int pillH = this.topBarH - 4;
      int pillR = pillH / 2;
      int pillGlow = GuiRenderUtil.lerpColor(-1, accent, 0.42F);
      GuiRenderUtil.drawRoundedGlow(ctx, pillX, pillY, pillW, pillH, pillR, pillGlow, 4, 0.3F * alpha);
      GuiRenderUtil.fillRoundedRect(ctx, pillX, pillY, pillW, pillH, pillR, GuiRenderUtil.multiplyAlpha(-722691, alpha));

      for (int i = 0; i < tabCount; i++) {
         int idx = i;
         int sx = Math.round(this.tabBarX + 2 + i * segW);
         int sw = Math.round(segW);
         boolean hovered = GuiRenderUtil.isPointInRect(mouseX, mouseY, sx, this.topBarY, sw, this.topBarH);
         boolean active = i == activeTab;
         String label = Lang.tr(TAB_LABELS[i]);
         float scale = this.winW < 440 ? 0.85F : 0.96F;
         int rawW = this.textRenderer.getWidth(label);
         if (rawW * scale > sw - 6 && rawW > 0) {
            scale = Math.max(0.65F, (sw - 6.0F) / rawW);
         }

         float tx = sx + (sw - rawW * scale) * 0.5F;
         float ty = this.topBarY + (this.topBarH - 8.0F * scale) * 0.5F + 0.5F;
         int textCol = active ? -16052200 : (hovered ? -854276 : -4668204);
         GuiRenderUtil.drawScaledText(ctx, this.textRenderer, label, tx, ty, scale, GuiRenderUtil.multiplyAlpha(textCol, alpha), false);
         this.topBarZones.add(new LiquidFrostScreen.ClickZone(sx, this.topBarY, sw, this.topBarH, () -> {
            activeTab = idx;
            this.searchQuery = "";
            this.searchFocused = false;
            this.moduleListWidget.resetScroll();
            this.inspectorWidget.resetScroll();
            if (idx == 5) {
               this.macrosPanelWidget.unfocus();
               this.configPanelWidget.refresh();
            } else if (idx == 4) {
               this.configPanelWidget.unfocus();
               this.macrosPanelWidget.unfocus();
            } else {
               this.configPanelWidget.unfocus();
               this.macrosPanelWidget.unfocus();
               selectedModule = null;
               this.ensureValidSelection();
            }
         }));
      }

      boolean searchHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.searchX, this.topBarY, this.searchW, this.topBarH);
      int sBg = this.searchFocused ? 1916487257 : 1311980619;
      int sBorder = this.searchFocused ? GuiRenderUtil.withAlpha(accent, 0.82F) : (searchHover ? 2056958156 : 1652592549);
      GuiRenderUtil.fillRoundedRect(ctx, this.searchX, this.topBarY, this.searchW, this.topBarH, 6, GuiRenderUtil.multiplyAlpha(sBg, alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, this.searchX, this.topBarY, this.searchW, this.topBarH, 6, GuiRenderUtil.multiplyAlpha(sBorder, alpha));
      float iconSize = Math.max(7.0F, Math.min(9.5F, this.topBarH * 0.38F));
      GuiRenderUtil.drawSearchIcon(
         ctx,
         this.searchX + 8.0F,
         this.topBarY + (this.topBarH - iconSize) * 0.5F,
         iconSize,
         GuiRenderUtil.multiplyAlpha(this.searchFocused ? -854276 : -8549730, alpha)
      );
      int textStartX = this.searchX + Math.round(iconSize) + 13;
      int clearW = this.searchQuery.isEmpty() ? 0 : 14;
      int maxTextW = Math.max(16, this.searchX + this.searchW - 6 - clearW - textStartX);
      boolean empty = this.searchQuery.isEmpty();
      boolean showCaret = this.searchFocused && (int)(this.cursorBlink * 2.2F) % 2 == 0;
      String shown = empty && !this.searchFocused ? Lang.tr("Search...") : (showCaret ? this.searchQuery + "|" : this.searchQuery);
      int textCol = empty && !this.searchFocused ? -8549730 : -854276;
      float sScale = this.winW < 440 ? 0.85F : 0.94F;
      String trimmed = GuiTextUtil.trimToScaledWidth(this.textRenderer, shown, maxTextW, sScale);
      GuiRenderUtil.drawScaledText(
         ctx,
         this.textRenderer,
         trimmed,
         textStartX,
         this.topBarY + (this.topBarH - 8.0F * sScale) * 0.5F + 0.5F,
         sScale,
         GuiRenderUtil.multiplyAlpha(textCol, alpha),
         false
      );
      if (!this.searchQuery.isEmpty()) {
         int cx = this.searchX + this.searchW - 14;
         int cy = this.topBarY + (this.topBarH - 8) / 2;
         boolean clrHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, cx - 2, this.topBarY, 16, this.topBarH);
         ctx.drawText(this.textRenderer, "x", cx, cy, GuiRenderUtil.multiplyAlpha(clrHover ? -854276 : -8549730, alpha), false);
         this.topBarZones.add(new LiquidFrostScreen.ClickZone(cx - 2, this.topBarY, 16, this.topBarH, () -> {
            this.searchQuery = "";
            this.moduleListWidget.resetScroll();
            this.ensureValidSelection();
         }));
      }

      this.topBarZones.add(new LiquidFrostScreen.ClickZone(this.searchX, this.topBarY, this.searchW - clearW, this.topBarH, () -> {
         this.searchFocused = true;
         this.inspectorWidget.cancelKeybind();
         this.configPanelWidget.unfocus();
         this.macrosPanelWidget.unfocus();
      }));
   }

   private void openHudEditor() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null) {
         try {
            Class<?> clazz = Class.forName("dev.frostvisuals.modules.hud.HudEditorScreen");

            Screen hudScreen;
            try {
               Constructor<?> c = clazz.getDeclaredConstructor(Screen.class);
               hudScreen = (Screen)c.newInstance(this);
            } catch (NoSuchMethodException var6) {
               Constructor<?> cx = clazz.getDeclaredConstructor();
               hudScreen = (Screen)cx.newInstance();
            }

            if (hudScreen != null) {
               ConfigManager.INSTANCE.saveDefault();
               mc.setScreen(hudScreen);
            }
         } catch (Throwable var7) {
         }
      }
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      double mouseX = click.x();
      double mouseY = click.y();
      int button = click.button();
      if (button != 0) {
         if (this.inspectorWidget.mouseBindClicked(button, selectedModule)) {
            return true;
         } else if (activeTab == 4 && this.searchQuery.isBlank() && this.macrosPanelWidget.mouseBindClicked(button)) {
            return true;
         } else if (button == 1 && (activeTab != 5 && activeTab != 4 || !this.searchQuery.isBlank())) {
            this.searchFocused = false;
            if (this.inspectorWidget.mouseClicked(mouseX, mouseY, button)) {
               return true;
            }
            if (this.moduleListWidget.mouseClicked(mouseX, mouseY, button)) {
               this.inspectorWidget.cancelKeybind();
               return true;
            }
            return true;
         } else {
            return super.mouseClicked(click, doubled);
         }
      } else {
         if (!GuiRenderUtil.isPointInRect(mouseX, mouseY, this.searchX, this.topBarY, this.searchW, this.topBarH)) {
            this.searchFocused = false;
         }

         for (LiquidFrostScreen.ClickZone zone : this.topBarZones) {
            if (zone.contains(mouseX, mouseY)) {
               this.inspectorWidget.cancelKeybind();
               zone.action.run();
               return true;
            }
         }

         if (activeTab == 5 && this.searchQuery.isBlank()) {
            if (this.configPanelWidget.mouseClicked(mouseX, mouseY, button)) {
               return true;
            }
         } else if (activeTab == 4 && this.searchQuery.isBlank()) {
            if (this.macrosPanelWidget.mouseClicked(mouseX, mouseY, button)) {
               return true;
            }
         } else {
            if (this.inspectorWidget.mouseClicked(mouseX, mouseY, button)) {
               return true;
            }

            if (this.moduleListWidget.mouseClicked(mouseX, mouseY, button)) {
               this.inspectorWidget.cancelKeybind();
               return true;
            }

            if (this.themeAccentWidget.mouseClicked(mouseX, mouseY, button)) {
               this.inspectorWidget.cancelKeybind();
               return true;
            }

            if (this.previewWidget.mouseClicked(mouseX, mouseY, button)) {
               this.inspectorWidget.cancelKeybind();
               return true;
            }
         }

         this.inspectorWidget.cancelKeybind();
         return super.mouseClicked(click, doubled);
      }
   }

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      if (this.inspectorWidget.mouseDragged(click.x(), click.y())) {
         return true;
      } else if (this.themeAccentWidget.mouseDragged(click.x(), click.y(), click.button())) {
         return true;
      } else {
         return this.previewWidget.mouseDragged(click.x(), click.y(), click.button()) ? true : super.mouseDragged(click, offsetX, offsetY);
      }
   }

   @Override
   public boolean mouseReleased(Click click) {
      this.inspectorWidget.mouseReleased();
      this.themeAccentWidget.mouseReleased();
      this.previewWidget.mouseReleased();
      return super.mouseReleased(click);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (activeTab == 5 && this.searchQuery.isBlank()) {
         if (this.configPanelWidget.mouseScrolled(mouseX, mouseY, verticalAmount)) {
            return true;
         }
      } else if (activeTab == 4 && this.searchQuery.isBlank()) {
         if (this.macrosPanelWidget.mouseScrolled(mouseX, mouseY, verticalAmount)) {
            return true;
         }
      } else {
         if (this.inspectorWidget.mouseScrolled(mouseX, mouseY, verticalAmount)) {
            return true;
         }

         if (this.moduleListWidget.mouseScrolled(mouseX, mouseY, verticalAmount)) {
            return true;
         }
      }

      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      int keyCode = KeybindManager.resolveKey(input);
      if (this.inspectorWidget.keyPressed(keyCode, selectedModule)) {
         return true;
      } else if (this.searchFocused) {
         if (keyCode != 256 && keyCode != 257 && keyCode != 335) {
            if (keyCode == 259 && !this.searchQuery.isEmpty()) {
               this.searchQuery = this.searchQuery.substring(0, this.searchQuery.length() - 1);
               this.moduleListWidget.resetScroll();
               this.ensureValidSelection();
            }

            return true;
         } else {
            this.searchFocused = false;
            return true;
         }
      } else if (activeTab == 5 && this.searchQuery.isBlank() && this.configPanelWidget.isInputFocused() && this.configPanelWidget.keyPressed(keyCode)) {
         return true;
      } else if (activeTab == 4 && this.searchQuery.isBlank() && this.macrosPanelWidget.isCapturingInput() && this.macrosPanelWidget.keyPressed(keyCode)) {
         return true;
      } else if (keyCode != 256 && !FrostVisualsClient.isOpenGuiKey(input)) {
         return super.keyPressed(input);
      } else {
         this.close();
         return true;
      }
   }

   @Override
   public boolean charTyped(CharInput input) {
      if (!input.isValidChar()) {
         return false;
      } else {
         String s = input.asString();
         if (s != null && !s.isEmpty()) {
            char ch = s.charAt(0);
            if (this.inspectorWidget.isTextInputFocused() && this.inspectorWidget.charTyped(ch)) {
               return true;
            } else if (this.searchFocused) {
               if (this.searchQuery.length() < 28 && !Character.isISOControl(ch)) {
                  this.searchQuery = this.searchQuery + ch;
                  this.moduleListWidget.resetScroll();
                  this.ensureValidSelection();
               }

               return true;
            } else if (activeTab == 5 && this.searchQuery.isBlank() && this.configPanelWidget.isInputFocused() && this.configPanelWidget.charTyped(ch)) {
               return true;
            } else {
               return activeTab == 4 && this.searchQuery.isBlank() && this.macrosPanelWidget.isCapturingInput() && this.macrosPanelWidget.charTyped(ch)
                  ? true
                  : super.charTyped(input);
            }
         } else {
            return false;
         }
      }
   }

   private record ClickZone(int x, int y, int w, int h, Runnable action) {
      boolean contains(double mx, double my) {
         return GuiRenderUtil.isPointInRect(mx, my, this.x, this.y, this.w, this.h);
      }
   }
}
