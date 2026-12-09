package dev.frostvisuals.gui;

import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.Module;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public final class ModuleListWidget {
   private int x;
   private int y;
   private int width;
   private int height;
   private float scroll = 0.0F;
   private float targetScroll = 0.0F;
   private float lastMaxScroll = 0.0F;
   private final Map<Object, Float> toggleAnims = new HashMap<>();
   private final List<ModuleListWidget.ClickZone> clickZones = new ArrayList<>();
   private final List<ModuleListWidget.ClickZone> rmbZones = new ArrayList<>();

   public void setBounds(int x, int y, int width, int height) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
   }

   public void resetScroll() {
      this.scroll = 0.0F;
      this.targetScroll = 0.0F;
      this.lastMaxScroll = 0.0F;
   }

   public void render(
      DrawContext ctx,
      TextRenderer tr,
      List<Module> modules,
      Module selectedModule,
      boolean showHudEditorBtn,
      Runnable onOpenHudEditor,
      Consumer<Module> onSelectModule,
      int winW,
      int mouseX,
      int mouseY,
      float dt,
      int accent,
      float alpha
   ) {
      this.clickZones.clear();
      this.rmbZones.clear();
      int cardGap = Math.max(6, Math.min(9, this.height / 34));
      int cardH = Math.max(28, Math.min(39, (this.height - cardGap * 4) / 5));
      int hudBtnH = showHudEditorBtn ? Math.max(24, Math.min(28, cardH - 6)) : 0;
      int listTop = this.y;
      if (showHudEditorBtn) {
         boolean btnHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.x, this.y, this.width, hudBtnH);
         GuiRenderUtil.drawRoundedGlow(ctx, this.x, this.y, this.width, hudBtnH, 8, accent, 3, (btnHover ? 0.34F : 0.22F) * alpha);
         int bg = btnHover ? GuiRenderUtil.lerpColor(accent, -1, 0.14F) : accent;
         GuiRenderUtil.fillRoundedRect(ctx, this.x, this.y, this.width, hudBtnH, 8, GuiRenderUtil.multiplyAlpha(bg, alpha));
         String btnLabel = Lang.tr("Open HUD Editor");
         float bScale = winW < 440 ? 0.86F : 0.94F;
         float tw = GuiRenderUtil.getScaledTextWidth(tr, btnLabel, bScale);
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            btnLabel,
            this.x + (this.width - tw) * 0.5F,
            this.y + (hudBtnH - 8.0F * bScale) * 0.5F + 0.5F,
            bScale,
            GuiRenderUtil.multiplyAlpha(GuiRenderUtil.getContrastTextColor(accent), alpha),
            false
         );
         this.clickZones.add(new ModuleListWidget.ClickZone(this.x, this.y, this.width, hudBtnH, onOpenHudEditor));
         listTop = this.y + hudBtnH + cardGap;
      }

      int listH = Math.max(30, this.y + this.height - listTop);
      int totalH = modules.isEmpty() ? 0 : modules.size() * cardH + (modules.size() - 1) * cardGap;
      float maxScroll = Math.max(0.0F, (float)(totalH - listH));
      this.lastMaxScroll = maxScroll;
      this.targetScroll = Math.max(0.0F, Math.min(maxScroll, this.targetScroll));
      this.scroll = this.scroll + (this.targetScroll - this.scroll) * Math.min(1.0F, dt * 16.0F);
      ctx.enableScissor(this.x - 5, listTop - 3, this.x + this.width + 5, listTop + listH + 3);
      int padX = Math.max(8, Math.min(12, this.width / 14));
      int toggleW = Math.max(30, Math.min(38, this.width / 4));
      int toggleH = Math.max(14, Math.min(17, Math.round(toggleW * 0.45F)));

      for (int i = 0; i < modules.size(); i++) {
         Module mod = modules.get(i);
         int cy = Math.round(listTop + i * (cardH + cardGap) - this.scroll);
         if (cy + cardH >= listTop - 4 && cy <= listTop + listH + 4) {
            boolean inClip = mouseY >= listTop && mouseY <= listTop + listH;
            boolean isSelected = mod == selectedModule;
            boolean cardHover = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, this.x, cy, this.width, cardH);
            int topCol = cardHover ? -434626772 : -502130912;
            int botCol = cardHover ? -267315680 : -334753769;
            int borderCol = isSelected ? GuiRenderUtil.lerpColor(2056958156, accent, 0.45F) : (cardHover ? 2056958156 : 1282243988);
            GuiRenderUtil.drawGlassCard(
               ctx,
               this.x,
               cy,
               this.width,
               cardH,
               8,
               GuiRenderUtil.multiplyAlpha(topCol, alpha),
               GuiRenderUtil.multiplyAlpha(botCol, alpha),
               GuiRenderUtil.multiplyAlpha(borderCol, alpha),
               true
            );
            if (mod.isEnabled()) {
               int barH = Math.max(10, cardH - 12);
               int barY = cy + (cardH - barH) / 2;
               GuiRenderUtil.fillRoundedRect(ctx, this.x + 3, barY, 2, barH, 1, GuiRenderUtil.multiplyAlpha(accent, alpha));
            }

            int toggleX = this.x + this.width - padX - toggleW;
            int toggleY = cy + (cardH - toggleH) / 2;
            int keyBadgeSpace = 0;
            if (KeybindManager.isValidCode(mod.getKeyCode())) {
               String kStr = GuiTextUtil.getKeyName(mod.getKeyCode());
               float kScale = 0.68F;
               int kW = Math.round(GuiRenderUtil.getScaledTextWidth(tr, kStr, kScale)) + 8;
               int kH = 11;
               int kX = toggleX - 5 - kW;
               int kY = cy + (cardH - kH) / 2;
               if (kX > this.x + padX + 44) {
                  GuiRenderUtil.fillRoundedRect(ctx, kX, kY, kW, kH, 4, GuiRenderUtil.multiplyAlpha(908275778, alpha));
                  GuiRenderUtil.drawRoundedBorder(ctx, kX, kY, kW, kH, 4, GuiRenderUtil.multiplyAlpha(1180858516, alpha));
                  GuiRenderUtil.drawScaledText(
                     ctx, tr, kStr, kX + 4, kY + (kH - 8.0F * kScale) * 0.5F + 0.5F, kScale, GuiRenderUtil.multiplyAlpha(-8549730, alpha), false
                  );
                  keyBadgeSpace = kW + 7;
               }
            }

            int starW = 12;
            int starX = this.x + padX + (mod.isEnabled() ? 3 : 0);
            int starY = cy + (cardH - 9) / 2;
            boolean starHover = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, starX - 2, starY - 2, starW + 2, 13);
            String starGlyph = mod.isFavorite() ? "★" : "☆";
            int starCol = mod.isFavorite() ? 0xFFFFD452 : (starHover ? accent : (cardHover ? 0x999EB4CF : 0x446E84A0));
            GuiRenderUtil.drawScaledText(ctx, tr, starGlyph, starX, starY + 0.5F, 0.88F, GuiRenderUtil.multiplyAlpha(starCol, alpha), false);

            float nameScale = winW < 440 ? 0.86F : 0.96F;
            int nameX = starX + starW;
            int maxNameW = Math.max(24, toggleX - keyBadgeSpace - nameX - 6);
            String label = GuiTextUtil.trimToScaledWidth(tr, Lang.moduleName(mod), maxNameW, nameScale);
            GuiRenderUtil.drawScaledText(
               ctx, tr, label, nameX, cy + (cardH - 8.0F * nameScale) * 0.5F + 0.5F, nameScale, GuiRenderUtil.multiplyAlpha(-854276, alpha), false
            );
            float anim = this.animateToggle(mod, mod.isEnabled(), dt);
            boolean toggleHover = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, toggleX, toggleY, toggleW, toggleH);
            GuiRenderUtil.drawToggleSwitch(ctx, tr, toggleX, toggleY, toggleW, toggleH, anim, GuiRenderUtil.multiplyAlpha(accent, alpha), toggleHover);
            this.addClippedClickZone(starX - 2, starY - 2, starW + 2, 13, listTop, listTop + listH, mod::toggleFavorite);
            this.addClippedClickZone(toggleX - 2, toggleY - 2, toggleW + 4, toggleH + 4, listTop, listTop + listH, mod::toggle);
            this.addClippedClickZone(this.x, cy, this.width, cardH, listTop, listTop + listH, () -> onSelectModule.accept(mod));
            this.addClippedRmbZone(this.x, cy, this.width, cardH, listTop, listTop + listH, () -> onSelectModule.accept(mod));
         }
      }

      ctx.disableScissor();
      if (maxScroll > 1.0F) {
         float barH = Math.max(18.0F, listH * ((float)listH / totalH));
         float barY = listTop + this.scroll / maxScroll * (listH - barH);
         GuiRenderUtil.fillRoundedRect(ctx, this.x + this.width + 2, Math.round(barY), 2, Math.round(barH), 1, GuiRenderUtil.withAlpha(-6639412, 0.36F * alpha));
      }
   }

   private void addClippedClickZone(int cx, int cy, int cw, int ch, int minY, int maxY, Runnable action) {
      int cy1 = Math.max(cy, minY);
      int cy2 = Math.min(cy + ch, maxY);
      if (cy2 > cy1 && cw > 0) {
         this.clickZones.add(new ModuleListWidget.ClickZone(cx, cy1, cw, cy2 - cy1, action));
      }
   }

   private void addClippedRmbZone(int cx, int cy, int cw, int ch, int minY, int maxY, Runnable action) {
      int cy1 = Math.max(cy, minY);
      int cy2 = Math.min(cy + ch, maxY);
      if (cy2 > cy1 && cw > 0) {
         this.rmbZones.add(new ModuleListWidget.ClickZone(cx, cy1, cw, cy2 - cy1, action));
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

   public boolean mouseClicked(double mouseX, double mouseY) {
      return this.mouseClicked(mouseX, mouseY, 0);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      List<ModuleListWidget.ClickZone> zones = button == 1 ? this.rmbZones : this.clickZones;
      for (ModuleListWidget.ClickZone zone : zones) {
         if (zone.contains(mouseX, mouseY)) {
            zone.action.run();
            return true;
         }
      }

      return false;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
      if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.x, this.y, this.width, this.height)) {
         this.targetScroll = Math.max(0.0F, Math.min(this.lastMaxScroll, this.targetScroll - (float)(verticalAmount * 20.0)));
         return true;
      } else {
         return false;
      }
   }

   private record ClickZone(int x, int y, int w, int h, Runnable action) {
      boolean contains(double mx, double my) {
         return GuiRenderUtil.isPointInRect(mx, my, this.x, this.y, this.w, this.h);
      }
   }
}
