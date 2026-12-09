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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public class SidebarGridScreen extends Screen {
   private static final String[] TAB_LABELS = new String[]{"Visuals", "Cosmetics", "HUD", "World", "Macros", "Configs"};
   private static final String[] TAB_ICONS = new String[]{"◉", "✦", "▣", "❄", "⚡", "⚙"};
   private static final int TAB_MACROS = 4;
   private static final int TAB_CONFIGS = 5;
   private static final int BG_WINDOW = -233565154;
   private static final int BG_SIDEBAR = -133099238;
   private static final int BG_CARD = -350676700;
   private static final int BG_CARD_HOVER = -232775634;
   private static final int BORDER_SUBTLE = 1211249226;
   private static final int BORDER_DIVIDER = 1076241978;
   private static final int CHIP_BG = -870638808;
   private static int activeTab = 0;
   private final InspectorPanelWidget inspectorDrawer = new InspectorPanelWidget();
   private final ConfigPanelWidget configPanelWidget = new ConfigPanelWidget();
   private final MacrosPanelWidget macrosPanelWidget = new MacrosPanelWidget();
   private Module drawerModule = null;
   private float drawerAnim = 0.0F;
   private long lastFrameNanos = System.nanoTime();
   private float openProgress = 0.0F;
   private float cursorBlink = 0.0F;
   private float gridScroll = 0.0F;
   private float gridTargetScroll = 0.0F;
   private String searchQuery = "";
   private boolean searchFocused = false;
   private final Map<Object, Float> toggleAnims = new HashMap<>();
   private int winX;
   private int winY;
   private int winW;
   private int winH;
   private int sideW;
   private int mainX;
   private int mainW;
   private int headerH;
   private int bodyY;
   private int bodyH;
   private int searchX;
   private int searchY;
   private int searchW;
   private int searchH;
   private int drawerX;
   private int drawerW;
   private float lastGridMaxScroll = 0.0F;
   private final List<SidebarGridScreen.ClickZone> clickZones = new ArrayList<>();
   private final List<SidebarGridScreen.CardZone> cardZones = new ArrayList<>();

   public SidebarGridScreen() {
      super(Text.literal("FrostVisuals"));
   }

   @Override
   protected void init() {
      super.init();
      this.lastFrameNanos = System.nanoTime();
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
      context.fill(0, 0, this.width, this.height, GuiRenderUtil.withAlpha(-16316401, 0.5F * GuiRenderUtil.easeOutCubic(this.openProgress)));
   }

   @Override
   public void close() {
      this.inspectorDrawer.cancelKeybind();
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

   private void computeLayout(float easedOpen) {
      int margin = Math.max(8, Math.min(20, this.width / 36));
      int availW = Math.max(280, this.width - margin * 2);
      int availH = Math.max(200, this.height - margin * 2);
      float scale = ClickGuiModule.getGuiScaleMultiplier();
      this.winW = Math.min(availW, Math.max(460, Math.round(Math.min(760, Math.round(this.width * 0.84F)) * scale)));
      this.winH = Math.min(availH, Math.max(290, Math.round(Math.min(450, Math.round(this.height * 0.84F)) * scale)));
      this.winX = (this.width - this.winW) / 2;
      this.winY = (this.height - this.winH) / 2 + Math.round((1.0F - easedOpen) * 12.0F);
      this.sideW = Math.max(118, Math.min(156, Math.round(this.winW * 0.225F)));
      this.mainX = this.winX + this.sideW;
      this.mainW = this.winW - this.sideW;
      this.headerH = 38;
      this.bodyY = this.winY + this.headerH;
      this.bodyH = this.winH - this.headerH;
      this.searchW = Math.max(92, Math.min(148, this.mainW / 4));
      this.searchH = 20;
      this.searchX = this.winX + this.winW - 14 - this.searchW;
      this.searchY = this.winY + (this.headerH - this.searchH) / 2;
      int panelPad = 12;
      this.configPanelWidget.setBounds(this.mainX + panelPad, this.bodyY + panelPad, this.mainW - panelPad * 2, this.bodyH - panelPad * 2);
      this.macrosPanelWidget.setBounds(this.mainX + panelPad, this.bodyY + panelPad, this.mainW - panelPad * 2, this.bodyH - panelPad * 2);
      this.drawerW = Math.max(180, Math.min(248, Math.round(this.mainW * 0.44F)));
      int slideOff = Math.round((1.0F - this.drawerAnim) * (this.drawerW + 16));
      this.drawerX = this.winX + this.winW - this.drawerW - 10 + slideOff;
      this.inspectorDrawer.setBounds(this.drawerX, this.bodyY + 10, this.drawerW, this.bodyH - 20);
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      long now = System.nanoTime();
      float dt = Math.min(0.05F, Math.max(0.001F, (float)(now - this.lastFrameNanos) / 1.0E9F));
      this.lastFrameNanos = now;
      this.openProgress = Math.min(1.0F, this.openProgress + dt * 6.0F);
      float easedOpen = GuiRenderUtil.easeOutCubic(this.openProgress);
      this.cursorBlink += dt;
      ThemeManager.INSTANCE.tickAnimation(dt);
      float targetDrawer = this.drawerModule != null ? 1.0F : 0.0F;
      this.drawerAnim = this.drawerAnim + (targetDrawer - this.drawerAnim) * Math.min(1.0F, dt * 16.0F);
      if (Math.abs(targetDrawer - this.drawerAnim) < 0.005F) {
         this.drawerAnim = targetDrawer;
      }

      this.computeLayout(easedOpen);
      this.clickZones.clear();
      this.cardZones.clear();
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      int winR = Math.max(3, ClickGuiModule.getCornerRadius() + 1);
      float bgAlpha = easedOpen * ClickGuiModule.getGlassOpacity();
      GuiRenderUtil.drawRoundedGlow(context, this.winX, this.winY, this.winW, this.winH, winR, -16777216, 6, 0.3F * easedOpen);
      GuiRenderUtil.fillRoundedRect(context, this.winX, this.winY, this.winW, this.winH, winR, GuiRenderUtil.multiplyAlpha(-233565154, bgAlpha));
      GuiRenderUtil.fillRoundedRect(context, this.winX, this.winY, this.sideW, this.winH, winR, GuiRenderUtil.multiplyAlpha(-133099238, bgAlpha));
      SmoothShapeRenderer.fillSolid(context, this.mainX - 8, this.winY + 1, 8, this.winH - 2, GuiRenderUtil.multiplyAlpha(-133099238, bgAlpha));
      SmoothShapeRenderer.fillSolid(context, this.mainX, this.winY + 1, 1, this.winH - 2, GuiRenderUtil.multiplyAlpha(1076241978, easedOpen));
      SmoothShapeRenderer.fillSolid(context, this.mainX + 1, this.bodyY, this.winX + this.winW - 1 - (this.mainX + 1), 1, GuiRenderUtil.multiplyAlpha(1076241978, easedOpen));
      GuiRenderUtil.drawRoundedBorder(context, this.winX, this.winY, this.winW, this.winH, winR, GuiRenderUtil.multiplyAlpha(1211249226, easedOpen));
      this.renderSidebar(context, mouseX, mouseY, accent, easedOpen);
      this.renderTopHeader(context, mouseX, mouseY, accent, easedOpen);
      if (activeTab == 5 && this.searchQuery.isBlank()) {
         this.configPanelWidget.render(context, this.textRenderer, mouseX, mouseY, dt, easedOpen);
      } else if (activeTab == 4 && this.searchQuery.isBlank()) {
         this.macrosPanelWidget.render(context, this.textRenderer, mouseX, mouseY, dt, easedOpen);
      } else {
         this.renderTwoColumnModuleGrid(context, mouseX, mouseY, dt, accent, easedOpen);
         if (this.drawerModule != null || this.drawerAnim > 0.02F) {
            SmoothShapeRenderer.fillSolid(
               context,
               this.mainX + 1,
               this.bodyY + 1,
               this.winX + this.winW - 1 - (this.mainX + 1),
               this.winY + this.winH - 1 - (this.bodyY + 1),
               GuiRenderUtil.withAlpha(-16250864, 0.45F * this.drawerAnim * easedOpen)
            );
            context.enableScissor(this.mainX + 1, this.bodyY + 1, this.winX + this.winW - 1, this.winY + this.winH - 1);
            this.inspectorDrawer
               .render(
                  context, this.textRenderer, this.drawerModule, false, this.winW, mouseX, mouseY, dt, accent, easedOpen * Math.max(0.15F, this.drawerAnim)
               );
            context.disableScissor();
         }
      }

      SmoothBatcher.flush(context);
   }

   private void renderSidebar(DrawContext ctx, int mouseX, int mouseY, int accent, float alpha) {
      int brandY = this.winY + 18;
      String mark = "❄";
      String brand = "frostvisuals";
      float bScale = 1.08F;
      int totalBrandW = Math.round((this.textRenderer.getWidth(mark + " ") + this.textRenderer.getWidth(brand)) * bScale);
      int bx = this.winX + (this.sideW - totalBrandW) / 2;
      GuiRenderUtil.drawScaledText(ctx, this.textRenderer, mark, bx, brandY, bScale, GuiRenderUtil.multiplyAlpha(accent, alpha), false);
      GuiRenderUtil.drawScaledText(
         ctx,
         this.textRenderer,
         brand,
         bx + Math.round(this.textRenderer.getWidth(mark + " ") * bScale),
         brandY,
         bScale,
         GuiRenderUtil.multiplyAlpha(-657409, alpha),
         false
      );
      int navY = this.winY + 52;
      int itemH = 26;
      int itemGap = 4;
      int padX = 10;

      for (int i = 0; i < TAB_LABELS.length; i++) {
         int idx = i;
         int iy = navY + i * (itemH + itemGap);
         int ix = this.winX + padX;
         int iw = this.sideW - padX * 2;
         boolean active = i == activeTab;
         boolean hov = GuiRenderUtil.isPointInRect(mouseX, mouseY, ix, iy, iw, itemH);
         if (active) {
            GuiRenderUtil.fillRoundedRect(ctx, ix, iy, iw, itemH, 6, GuiRenderUtil.withAlpha(accent, 0.14F * alpha));
            GuiRenderUtil.drawRoundedBorder(ctx, ix, iy, iw, itemH, 6, GuiRenderUtil.withAlpha(accent, 0.58F * alpha));
         } else if (hov) {
            GuiRenderUtil.fillRoundedRect(ctx, ix, iy, iw, itemH, 6, GuiRenderUtil.multiplyAlpha(808069698, alpha));
         }

         int iconCol = active ? accent : (hov ? -2300683 : -7564118);
         int txtCol = active ? GuiRenderUtil.lerpColor(accent, -1, 0.35F) : (hov ? -854529 : -6379844);
         GuiRenderUtil.drawScaledText(ctx, this.textRenderer, TAB_ICONS[i], ix + 9, iy + 8.5F, 0.96F, GuiRenderUtil.multiplyAlpha(iconCol, alpha), false);
         GuiRenderUtil.drawScaledText(
            ctx, this.textRenderer, Lang.tr(TAB_LABELS[i]), ix + 24, iy + 9.0F, 0.94F, GuiRenderUtil.multiplyAlpha(txtCol, alpha), false
         );
         this.clickZones.add(new SidebarGridScreen.ClickZone(ix, iy, iw, itemH, () -> {
            activeTab = idx;
            this.drawerModule = null;
            this.searchQuery = "";
            this.searchFocused = false;
            this.gridScroll = 0.0F;
            this.gridTargetScroll = 0.0F;
            if (idx == 5) {
               this.macrosPanelWidget.unfocus();
               this.configPanelWidget.refresh();
            } else {
               this.configPanelWidget.unfocus();
               this.macrosPanelWidget.unfocus();
            }
         }));
      }

      int cardH = 38;
      int cardX = this.winX + 8;
      int cardY = this.winY + this.winH - cardH - 8;
      int cardW = this.sideW - 16;
      GuiRenderUtil.fillRoundedRect(ctx, cardX, cardY, cardW, cardH, 7, GuiRenderUtil.multiplyAlpha(-870836188, alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, cardX, cardY, cardW, cardH, 7, GuiRenderUtil.multiplyAlpha(1211249226, alpha));
      int avCx = cardX + 14;
      int avCy = cardY + cardH / 2;
      int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
      GuiRenderUtil.fillCircle(ctx, avCx, avCy, 9.5F, GuiRenderUtil.withAlpha(accent, 0.24F * alpha));
      GuiRenderUtil.fillCircle(ctx, avCx, avCy, 8.5F, GuiRenderUtil.multiplyAlpha(-15855848, alpha));
      GuiRenderUtil.drawScaledText(ctx, this.textRenderer, "❄", avCx - 3.5F, avCy - 4.0F, 0.9F, GuiRenderUtil.multiplyAlpha(accent, alpha), false);
      GuiRenderUtil.fillCircle(ctx, avCx + 6.5F, avCy + 6.5F, 2.5F, GuiRenderUtil.multiplyAlpha(-12982900, alpha));
      MinecraftClient mc = MinecraftClient.getInstance();
      String user = mc != null && mc.getSession() != null ? mc.getSession().getUsername() : "Player";
      int textMaxW = Math.max(30, cardW - 52);
      String trimmedUser = GuiTextUtil.trimToScaledWidth(this.textRenderer, user, textMaxW, 0.82F);
      GuiRenderUtil.drawScaledText(ctx, this.textRenderer, trimmedUser, cardX + 27, cardY + 9, 0.82F, GuiRenderUtil.multiplyAlpha(-985857, alpha), false);
      int verCol = ThemeManager.INSTANCE.lerpColor(accent, secAccent, 0.5F);
      GuiRenderUtil.drawScaledText(ctx, this.textRenderer, "v4.0.2", cardX + 27, cardY + 21, 0.72F, GuiRenderUtil.multiplyAlpha(verCol, alpha), false);
      int btnSize = 18;
      int btnX = cardX + cardW - btnSize - 6;
      int btnY = cardY + (cardH - btnSize) / 2;
      boolean dotHov = GuiRenderUtil.isPointInRect(mouseX, mouseY, btnX, btnY, btnSize, btnSize);
      GuiRenderUtil.fillRoundedRect(ctx, btnX, btnY, btnSize, btnSize, 5, GuiRenderUtil.multiplyAlpha(dotHov ? 1614297174 : 1159864884, alpha));
      GuiRenderUtil.drawRoundedBorder(
         ctx, btnX, btnY, btnSize, btnSize, 5, GuiRenderUtil.multiplyAlpha(dotHov ? GuiRenderUtil.withAlpha(accent, 0.8F) : 1211249226, alpha)
      );
      GuiRenderUtil.fillCircle(ctx, btnX + btnSize * 0.5F, btnY + btnSize * 0.5F, 3.2F, GuiRenderUtil.multiplyAlpha(accent, alpha));
      this.clickZones.add(new SidebarGridScreen.ClickZone(btnX, btnY, btnSize, btnSize, () -> {
         int count = ThemeManager.INSTANCE.getPresets().length;
         int next = (ThemeManager.INSTANCE.getAccentIndex() + 1) % Math.max(1, count);
         ThemeManager.INSTANCE.setAccentIndex(next);
         ConfigManager.INSTANCE.markDirty();
      }));
   }

   private void renderTopHeader(DrawContext ctx, int mouseX, int mouseY, int accent, float alpha) {
      String catTitle = this.searchQuery.isBlank() ? Lang.tr(TAB_LABELS[activeTab]) : Lang.tr("Search");
      int titleX = this.mainX + 16;
      int titleY = this.winY + (this.headerH - 8) / 2;
      GuiRenderUtil.drawScaledText(ctx, this.textRenderer, catTitle, titleX, titleY, 1.0F, GuiRenderUtil.multiplyAlpha(-788737, alpha), false);
      int chipX = titleX + this.textRenderer.getWidth(catTitle) + 12;
      int styleBtnW = 62;
      int styleBtnX = this.searchX - 8 - styleBtnW;
      if (activeTab < 4 && this.searchQuery.isBlank()) {
         List<Module> list = this.getVisibleModules();
         int shown = 0;

         for (Module m : list) {
            if (m.isEnabled() && shown < 3) {
               String chipTxt = Lang.moduleName(m).toLowerCase();
               float cScale = 0.74F;
               int cw = Math.round(this.textRenderer.getWidth(chipTxt) * cScale) + 12;
               if (chipX + cw > styleBtnX - 8) {
                  break;
               }

               int ch = 15;
               int cy = this.winY + (this.headerH - ch) / 2;
               boolean cHov = GuiRenderUtil.isPointInRect(mouseX, mouseY, chipX, cy, cw, ch);
               GuiRenderUtil.fillRoundedRect(ctx, chipX, cy, cw, ch, 4, GuiRenderUtil.multiplyAlpha(cHov ? -668588486 : -870638808, alpha));
               GuiRenderUtil.drawRoundedBorder(
                  ctx, chipX, cy, cw, ch, 4, GuiRenderUtil.multiplyAlpha(cHov ? GuiRenderUtil.withAlpha(accent, 0.7F) : 1211249226, alpha)
               );
               GuiRenderUtil.drawScaledText(
                  ctx, this.textRenderer, chipTxt, chipX + 6, cy + 4.5F, cScale, GuiRenderUtil.multiplyAlpha(cHov ? -1 : -6379844, alpha), false
               );
               this.clickZones.add(new SidebarGridScreen.ClickZone(chipX, cy, cw, ch, () -> {
                  this.drawerModule = m;
                  this.inspectorDrawer.resetScroll();
               }));
               chipX += cw + 5;
               shown++;
            }
         }
      }

      int sbY = this.searchY;
      boolean sbHov = GuiRenderUtil.isPointInRect(mouseX, mouseY, styleBtnX, sbY, styleBtnW, this.searchH);
      GuiRenderUtil.fillRoundedRect(ctx, styleBtnX, sbY, styleBtnW, this.searchH, 5, GuiRenderUtil.withAlpha(accent, (sbHov ? 0.28F : 0.14F) * alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, styleBtnX, sbY, styleBtnW, this.searchH, 5, GuiRenderUtil.withAlpha(accent, (sbHov ? 0.85F : 0.45F) * alpha));
      String sbLbl = Lang.tr("UI: Grid");
      float sbScale = 0.76F;
      float sbTw = this.textRenderer.getWidth(sbLbl) * sbScale;
      GuiRenderUtil.drawScaledText(
         ctx,
         this.textRenderer,
         sbLbl,
         styleBtnX + (styleBtnW - sbTw) * 0.5F,
         sbY + (this.searchH - 8.0F * sbScale) * 0.5F + 0.5F,
         sbScale,
         GuiRenderUtil.multiplyAlpha(sbHov ? -1 : accent, alpha),
         false
      );
      this.clickZones.add(new SidebarGridScreen.ClickZone(styleBtnX, sbY, styleBtnW, this.searchH, ClickGuiManager::toggleAndReopen));
      boolean sHov = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.searchX, this.searchY, this.searchW, this.searchH);
      int sBorder = this.searchFocused ? GuiRenderUtil.withAlpha(accent, 0.8F) : (sHov ? 1884706424 : 1211249226);
      GuiRenderUtil.fillRoundedRect(ctx, this.searchX, this.searchY, this.searchW, this.searchH, 5, GuiRenderUtil.multiplyAlpha(-669575390, alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, this.searchX, this.searchY, this.searchW, this.searchH, 5, GuiRenderUtil.multiplyAlpha(sBorder, alpha));
      GuiRenderUtil.drawSearchIcon(ctx, this.searchX + 6.0F, this.searchY + 6.0F, 8.0F, GuiRenderUtil.multiplyAlpha(this.searchFocused ? -1 : -8551013, alpha));
      boolean empty = this.searchQuery.isEmpty();
      boolean showCaret = this.searchFocused && (int)(this.cursorBlink * 2.2F) % 2 == 0;
      String shownStr = empty && !this.searchFocused ? Lang.tr("Search") : (showCaret ? this.searchQuery + "|" : this.searchQuery);
      String trimmed = GuiTextUtil.trimToScaledWidth(this.textRenderer, shownStr, this.searchW - 24, 0.84F);
      GuiRenderUtil.drawScaledText(
         ctx,
         this.textRenderer,
         trimmed,
         this.searchX + 18,
         this.searchY + 6.5F,
         0.84F,
         GuiRenderUtil.multiplyAlpha(empty && !this.searchFocused ? -8551013 : -854529, alpha),
         false
      );
      this.clickZones.add(new SidebarGridScreen.ClickZone(this.searchX, this.searchY, this.searchW, this.searchH, () -> {
         this.searchFocused = true;
         this.drawerModule = null;
      }));
   }

   private void renderTwoColumnModuleGrid(DrawContext ctx, int mouseX, int mouseY, float dt, int accent, float alpha) {
      List<Module> modules = this.getVisibleModules();
      boolean showHudBtn = activeTab == 2 && this.searchQuery.isBlank();
      int pad = 14;
      int colGap = 10;
      int rowGap = 10;
      int cardW = (this.mainW - pad * 2 - colGap) / 2;
      int cardH = 62;
      int hudBtnH = showHudBtn ? 24 : 0;
      int listTop = this.bodyY + pad;
      if (showHudBtn) {
         int bx = this.mainX + pad;
         int bw = this.mainW - pad * 2;
         boolean hov = this.drawerModule == null && GuiRenderUtil.isPointInRect(mouseX, mouseY, bx, listTop, bw, hudBtnH);
         GuiRenderUtil.fillRoundedRect(
            ctx, bx, listTop, bw, hudBtnH, 6, GuiRenderUtil.multiplyAlpha(hov ? GuiRenderUtil.lerpColor(accent, -1, 0.14F) : accent, alpha)
         );
         String lbl = Lang.tr("Open HUD Editor");
         float tw = this.textRenderer.getWidth(lbl) * 0.9F;
         GuiRenderUtil.drawScaledText(
            ctx,
            this.textRenderer,
            lbl,
            bx + (bw - tw) * 0.5F,
            listTop + 8.0F,
            0.9F,
            GuiRenderUtil.multiplyAlpha(GuiRenderUtil.getContrastTextColor(accent), alpha),
            false
         );
         if (this.drawerModule == null) {
            this.clickZones.add(new SidebarGridScreen.ClickZone(bx, listTop, bw, hudBtnH, this::openHudEditor));
         }

         listTop += hudBtnH + rowGap;
      }

      int listH = Math.max(40, this.winY + this.winH - pad - listTop);
      int rows = (modules.size() + 1) / 2;
      int totalH = rows == 0 ? 0 : rows * cardH + (rows - 1) * rowGap;
      float maxScroll = Math.max(0.0F, (float)(totalH - listH));
      this.lastGridMaxScroll = maxScroll;
      this.gridTargetScroll = Math.max(0.0F, Math.min(maxScroll, this.gridTargetScroll));
      this.gridScroll = this.gridScroll + (this.gridTargetScroll - this.gridScroll) * Math.min(1.0F, dt * 16.0F);
      ctx.enableScissor(this.mainX + 2, listTop - 2, this.winX + this.winW - 2, listTop + listH + 2);

      for (int i = 0; i < modules.size(); i++) {
         Module mod = modules.get(i);
         int col = i % 2;
         int row = i / 2;
         int cx = this.mainX + pad + col * (cardW + colGap);
         int cy = Math.round(listTop + row * (cardH + rowGap) - this.gridScroll);
         if (cy + cardH >= listTop - 4 && cy <= listTop + listH + 4) {
            boolean inClip = this.drawerModule == null && mouseY >= listTop && mouseY <= listTop + listH;
            boolean hov = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, cx, cy, cardW, cardH);
            int bg = hov ? -232775634 : -350676700;
            int border = mod.isEnabled() ? GuiRenderUtil.lerpColor(1211249226, GuiRenderUtil.withAlpha(accent, 0.72F), 0.55F) : (hov ? 1750093936 : 1211249226);
            GuiRenderUtil.fillRoundedRect(ctx, cx, cy, cardW, cardH, 7, GuiRenderUtil.multiplyAlpha(bg, alpha));
            GuiRenderUtil.drawRoundedBorder(ctx, cx, cy, cardW, cardH, 7, GuiRenderUtil.multiplyAlpha(border, alpha));
            int starX = cx + cardW - 26;
            int starY = cy + 9;
            boolean starHov = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, starX - 2, starY - 2, 12, 12);
            int starCol = mod.isFavorite() ? 0xFFFFD452 : (starHov ? accent : (hov ? 0xAA9EB4CF : 0x556E84A0));
            String title = GuiTextUtil.trimToScaledWidth(this.textRenderer, Lang.moduleName(mod), cardW - 38, 0.98F);
            GuiRenderUtil.drawScaledText(ctx, this.textRenderer, title, cx + 11, cy + 10, 0.98F, GuiRenderUtil.multiplyAlpha(-788737, alpha), false);
            GuiRenderUtil.drawScaledText(
               ctx, this.textRenderer, mod.isFavorite() ? "★" : "☆", starX, starY, 0.88F, GuiRenderUtil.multiplyAlpha(starCol, alpha), false
            );
            GuiRenderUtil.drawScaledText(
               ctx, this.textRenderer, "⋮", cx + cardW - 14, cy + 10, 0.9F, GuiRenderUtil.multiplyAlpha(hov ? accent : -9735542, alpha), false
            );
            int togW = 30;
            int togH = 15;
            int togX = cx + cardW - 11 - togW;
            int togY = cy + cardH - 25;
            GuiRenderUtil.drawScaledText(
               ctx,
               this.textRenderer,
               mod.isEnabled() ? Lang.tr("Enabled") : Lang.tr("Disabled"),
               cx + 11,
               cy + 31,
               0.8F,
               GuiRenderUtil.multiplyAlpha(mod.isEnabled() ? -2300161 : -6379844, alpha),
               false
            );
            String rawDesc = Lang.moduleDesc(mod);
            String desc = rawDesc != null && !rawDesc.isBlank() ? rawDesc : (Lang.isRussian() ? "Нажмите для настройки" : "Click to configure");
            String trimDesc = GuiTextUtil.trimToScaledWidth(this.textRenderer, desc, togX - (cx + 11) - 8, 0.72F);
            GuiRenderUtil.drawScaledText(ctx, this.textRenderer, trimDesc, cx + 11, cy + 43, 0.72F, GuiRenderUtil.multiplyAlpha(-9669752, alpha), false);
            float anim = this.animateToggle(mod, mod.isEnabled(), dt);
            boolean togHov = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, togX, togY, togW, togH);
            GuiRenderUtil.drawToggleSwitch(ctx, this.textRenderer, togX, togY, togW, togH, anim, GuiRenderUtil.multiplyAlpha(accent, alpha), togHov);
            int cy1 = Math.max(cy, listTop);
            int cy2 = Math.min(cy + cardH, listTop + listH);
            if (cy2 > cy1) {
               this.cardZones.add(new SidebarGridScreen.CardZone(cx, cy1, cardW, cy2 - cy1, mod));
               if (this.drawerModule == null) {
                  int sy1 = Math.max(cy + 7, listTop);
                  int sy2 = Math.min(cy + 21, listTop + listH);
                  if (sy2 > sy1) {
                     this.clickZones.add(new SidebarGridScreen.ClickZone(cx + cardW - 28, sy1, 13, sy2 - sy1, mod::toggleFavorite));
                  }

                  int ty1 = Math.max(togY - 3, listTop);
                  int ty2 = Math.min(togY + togH + 3, listTop + listH);
                  if (ty2 > ty1) {
                     this.clickZones.add(new SidebarGridScreen.ClickZone(togX - 3, ty1, togW + 6, ty2 - ty1, mod::toggle));
                  }

                  this.clickZones.add(new SidebarGridScreen.ClickZone(cx, cy1, cardW, cy2 - cy1, () -> {
                     this.drawerModule = mod;
                     this.inspectorDrawer.resetScroll();
                  }));
               }
            }
         }
      }

      ctx.disableScissor();
      if (maxScroll > 1.0F) {
         float barH = Math.max(20.0F, listH * ((float)listH / totalH));
         float barY = listTop + this.gridScroll / maxScroll * (listH - barH);
         GuiRenderUtil.fillRoundedRect(
            ctx, this.winX + this.winW - 5, Math.round(barY), 2, Math.round(barH), 1, GuiRenderUtil.withAlpha(-7563592, 0.4F * alpha)
         );
      }
   }

   private float animateToggle(Object key, boolean enabled, float dt) {
      float target = enabled ? 1.0F : 0.0F;
      float cur = this.toggleAnims.getOrDefault(key, target);
      cur += (target - cur) * Math.min(1.0F, dt * 16.0F);
      if (Math.abs(target - cur) < 0.004F) {
         cur = target;
      }

      this.toggleAnims.put(key, cur);
      return cur;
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
      double mx = click.x();
      double my = click.y();
      int button = click.button();
      if (button != 0) {
         if (this.drawerModule != null && this.inspectorDrawer.mouseBindClicked(button, this.drawerModule)) {
            return true;
         } else if (activeTab == 4 && this.searchQuery.isBlank() && this.macrosPanelWidget.mouseBindClicked(button)) {
            return true;
         } else if (button == 1) {
            this.searchFocused = false;
            if (this.drawerModule != null && GuiRenderUtil.isPointInRect(mx, my, this.drawerX, this.bodyY + 10, this.drawerW, this.bodyH - 20)) {
               this.inspectorDrawer.mouseClicked(mx, my, button);
               return true;
            }

            for (SidebarGridScreen.CardZone cz : this.cardZones) {
               if (cz.contains(mx, my)) {
                  if (this.drawerModule == cz.module) {
                     this.drawerModule = null;
                     this.inspectorDrawer.cancelKeybind();
                  } else {
                     this.drawerModule = cz.module;
                     this.inspectorDrawer.resetScroll();
                  }
                  return true;
               }
            }

            if (this.drawerModule != null) {
               this.drawerModule = null;
               this.inspectorDrawer.cancelKeybind();
               return true;
            }
            return true;
         } else {
            return super.mouseClicked(click, doubled);
         }
      } else {
         if (!GuiRenderUtil.isPointInRect(mx, my, this.searchX, this.searchY, this.searchW, this.searchH)) {
            this.searchFocused = false;
         }

         if (this.drawerModule != null) {
            if (GuiRenderUtil.isPointInRect(mx, my, this.drawerX, this.bodyY + 10, this.drawerW, this.bodyH - 20)) {
               this.inspectorDrawer.mouseClicked(mx, my, button);
               return true;
            } else {
               for (SidebarGridScreen.ClickZone zone : this.clickZones) {
                  if (zone.contains(mx, my)) {
                     zone.action.run();
                     return true;
                  }
               }

               this.drawerModule = null;
               this.inspectorDrawer.cancelKeybind();
               return true;
            }
         } else {
            for (SidebarGridScreen.ClickZone zonex : this.clickZones) {
               if (zonex.contains(mx, my)) {
                  zonex.action.run();
                  return true;
               }
            }

            if (activeTab == 5 && this.searchQuery.isBlank()) {
               if (this.configPanelWidget.mouseClicked(mx, my, button)) {
                  return true;
               }
            } else if (activeTab == 4 && this.searchQuery.isBlank() && this.macrosPanelWidget.mouseClicked(mx, my, button)) {
               return true;
            }

            return super.mouseClicked(click, doubled);
         }
      }
   }

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      return this.drawerModule != null && this.inspectorDrawer.mouseDragged(click.x(), click.y()) ? true : super.mouseDragged(click, offsetX, offsetY);
   }

   @Override
   public boolean mouseReleased(Click click) {
      this.inspectorDrawer.mouseReleased();
      return super.mouseReleased(click);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (this.drawerModule != null && this.inspectorDrawer.mouseScrolled(mouseX, mouseY, verticalAmount)) {
         return true;
      } else {
         if (activeTab == 5 && this.searchQuery.isBlank()) {
            if (this.configPanelWidget.mouseScrolled(mouseX, mouseY, verticalAmount)) {
               return true;
            }
         } else if (activeTab == 4 && this.searchQuery.isBlank()) {
            if (this.macrosPanelWidget.mouseScrolled(mouseX, mouseY, verticalAmount)) {
               return true;
            }
         } else if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.mainX, this.bodyY, this.mainW, this.bodyH)) {
            this.gridTargetScroll = Math.max(0.0F, Math.min(this.lastGridMaxScroll, this.gridTargetScroll - (float)(verticalAmount * 24.0)));
            return true;
         }

         return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
      }
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      int keyCode = KeybindManager.resolveKey(input);
      if (this.drawerModule != null && this.inspectorDrawer.keyPressed(keyCode, this.drawerModule)) {
         return true;
      } else if (this.searchFocused) {
         if (keyCode != 256 && keyCode != 257 && keyCode != 335) {
            if (keyCode == 259 && !this.searchQuery.isEmpty()) {
               this.searchQuery = this.searchQuery.substring(0, this.searchQuery.length() - 1);
               this.gridScroll = 0.0F;
               this.gridTargetScroll = 0.0F;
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
      } else if (keyCode == 256 && this.drawerModule != null) {
         this.drawerModule = null;
         this.inspectorDrawer.cancelKeybind();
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
            if (this.drawerModule != null && this.inspectorDrawer.isTextInputFocused() && this.inspectorDrawer.charTyped(ch)) {
               return true;
            } else if (this.searchFocused) {
               if (this.searchQuery.length() < 28 && !Character.isISOControl(ch)) {
                  this.searchQuery = this.searchQuery + ch;
                  this.gridScroll = 0.0F;
                  this.gridTargetScroll = 0.0F;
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

   private record CardZone(int x, int y, int w, int h, Module module) {
      boolean contains(double mx, double my) {
         return GuiRenderUtil.isPointInRect(mx, my, this.x, this.y, this.w, this.h);
      }
   }
}
