package dev.frostvisuals.gui;

import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.KeybindSetting;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.Setting;
import dev.frostvisuals.core.StringSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

public final class InspectorPanelWidget {
   private int x;
   private int y;
   private int width;
   private int height;
   private int settingsY;
   private int settingsH;
   private float scroll = 0.0F;
   private float targetScroll = 0.0F;
   private float lastMaxScroll = 0.0F;
   private float cursorBlink = 0.0F;
   private final Map<Object, Float> toggleAnims = new HashMap<>();
   private final Map<ModeSetting, Float> modeAnims = new HashMap<>();
   private NumberSetting draggingSlider = null;
   private int draggingSliderX;
   private int draggingSliderW;
   private ColorSetting draggingHue = null;
   private int draggingHueX;
   private int draggingHueW;
   private boolean draggingScrollbar = false;
   private float scrollbarGrabOffset = 0.0F;
   private float lastBarH = 18.0F;
   private boolean listeningForKeybind = false;
   private KeybindSetting listeningKeybindSetting = null;
   private StringSetting focusedStringSetting = null;
   private final List<InspectorPanelWidget.ClickZone> clickZones = new ArrayList<>();
   private final List<Setting<?>> visibleSettingsBuf = new ArrayList<>(24);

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
      this.draggingSlider = null;
      this.draggingHue = null;
      this.draggingScrollbar = false;
      this.listeningForKeybind = false;
      this.listeningKeybindSetting = null;
      this.focusedStringSetting = null;
      this.clickZones.clear();
   }

   public boolean isListeningForKeybind() {
      return this.listeningForKeybind || this.listeningKeybindSetting != null;
   }

   public boolean isTextInputFocused() {
      return this.focusedStringSetting != null;
   }

   public void cancelKeybind() {
      this.listeningForKeybind = false;
      this.listeningKeybindSetting = null;
      this.focusedStringSetting = null;
   }

   public void render(DrawContext ctx, TextRenderer tr, Module mod, boolean hasSearchQuery, int winW, int mouseX, int mouseY, float dt, int accent, float alpha) {
      this.clickZones.clear();
      this.cursorBlink += dt;
      GuiRenderUtil.drawRoundedGlow(ctx, this.x, this.y, this.width, this.height, 9, -1378561, 2, 0.14F * alpha);
      GuiRenderUtil.drawGlassCard(
         ctx,
         this.x,
         this.y,
         this.width,
         this.height,
         9,
         GuiRenderUtil.multiplyAlpha(-368176357, alpha),
         GuiRenderUtil.multiplyAlpha(-234222317, alpha),
         GuiRenderUtil.multiplyAlpha(-588712705, alpha),
         true
      );
      int pad = Math.max(9, Math.min(13, this.width / 15));
      if (mod == null) {
         String msg = hasSearchQuery ? Lang.tr("No matching modules") : Lang.tr("No modules in category");
         float tw = GuiRenderUtil.getScaledTextWidth(tr, msg, 0.92F);
         GuiRenderUtil.drawScaledText(
            ctx, tr, msg, this.x + (this.width - tw) * 0.5F, this.y + this.height * 0.5F - 4.0F, 0.92F, GuiRenderUtil.multiplyAlpha(-8549730, alpha), false
         );
         this.settingsY = this.y;
         this.settingsH = this.height;
         this.lastMaxScroll = 0.0F;
      } else {
         int toggleW = Math.max(32, Math.min(40, this.width / 5));
         int toggleH = Math.max(15, Math.min(18, Math.round(toggleW * 0.46F)));
         int headerY = this.y + pad;
         int toggleX = this.x + this.width - pad - toggleW;
         float titleScale = winW < 440 ? 0.94F : 1.05F;
         int maxTitleW = Math.max(30, toggleX - (this.x + pad) - 6);
         String modTitle = GuiTextUtil.trimToScaledWidth(tr, Lang.moduleName(mod), maxTitleW, titleScale);
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            modTitle,
            this.x + pad,
            headerY + (toggleH - 8.0F * titleScale) * 0.5F + 0.5F,
            titleScale,
            GuiRenderUtil.multiplyAlpha(-854276, alpha),
            false
         );
         float modAnim = this.animateToggle(mod, mod.isEnabled(), dt);
         boolean toggleHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, toggleX, headerY, toggleW, toggleH);
         GuiRenderUtil.drawToggleSwitch(ctx, tr, toggleX, headerY, toggleW, toggleH, modAnim, GuiRenderUtil.multiplyAlpha(accent, alpha), toggleHover);
         this.clickZones.add(new InspectorPanelWidget.ClickZone(toggleX - 2, headerY - 2, toggleW + 4, toggleH + 4, (cx, cy, btn) -> {
            this.focusedStringSetting = null;
            mod.toggle();
         }));
         int nextRowY = headerY + toggleH + 4;
         String desc = Lang.moduleDesc(mod);
         if (desc != null && !desc.isBlank()) {
            float descScale = 0.74F;
            String trimmedDesc = GuiTextUtil.trimToScaledWidth(tr, desc, this.width - pad * 2, descScale);
            GuiRenderUtil.drawScaledText(ctx, tr, trimmedDesc, this.x + pad, nextRowY, descScale, GuiRenderUtil.multiplyAlpha(-8549730, alpha), false);
            nextRowY += 10;
         }

         int bindRowY = nextRowY + 2;
         String keyLabel = this.listeningForKeybind ? Lang.tr("Bind: Press key...") : Lang.tr("Bind: ") + GuiTextUtil.getKeyName(mod.getKeyCode());
         float bindScale = 0.76F;
         String resetLbl = Lang.tr("Reset");
         float resetTextW = GuiRenderUtil.getScaledTextWidth(tr, resetLbl, bindScale);
         int resetW = Math.max(40, Math.min(68, Math.round(resetTextW) + 12));
         int maxBindW = Math.max(40, this.width - pad * 2 - resetW - 6);
         int bindBadgeW = Math.min(maxBindW, Math.round(GuiRenderUtil.getScaledTextWidth(tr, keyLabel, bindScale)) + 12);
         int bindBadgeH = 13;
         boolean bindHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.x + pad, bindRowY, bindBadgeW, bindBadgeH);
         int bindBg = this.listeningForKeybind ? GuiRenderUtil.withAlpha(accent, 0.25F) : (bindHover ? 1144341077 : 706948411);
         int bindBorder = this.listeningForKeybind ? GuiRenderUtil.withAlpha(accent, 0.85F) : (bindHover ? 2056958156 : 912289926);
         GuiRenderUtil.fillRoundedRect(ctx, this.x + pad, bindRowY, bindBadgeW, bindBadgeH, 6, GuiRenderUtil.multiplyAlpha(bindBg, alpha));
         GuiRenderUtil.drawRoundedBorder(ctx, this.x + pad, bindRowY, bindBadgeW, bindBadgeH, 6, GuiRenderUtil.multiplyAlpha(bindBorder, alpha));
         String trimBind = GuiTextUtil.trimToScaledWidth(tr, keyLabel, bindBadgeW - 8, bindScale);
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            trimBind,
            this.x + pad + 5,
            bindRowY + (bindBadgeH - 8.0F * bindScale) * 0.5F + 0.5F,
            bindScale,
            GuiRenderUtil.multiplyAlpha(this.listeningForKeybind ? accent : -8549730, alpha),
            false
         );
         this.clickZones.add(new InspectorPanelWidget.ClickZone(this.x + pad, bindRowY, bindBadgeW, bindBadgeH, (cx, cy, btn) -> {
            this.focusedStringSetting = null;
            if (btn == 1) {
               mod.setKeyCode(-1);
               this.listeningForKeybind = false;
               this.listeningKeybindSetting = null;
               ConfigManager.INSTANCE.markDirty();
            } else {
               this.listeningKeybindSetting = null;
               this.listeningForKeybind = !this.listeningForKeybind;
            }
         }));
         int resetX = this.x + this.width - pad - resetW;
         boolean resetHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, resetX, bindRowY, resetW, bindBadgeH);
         GuiRenderUtil.fillRoundedRect(ctx, resetX, bindRowY, resetW, bindBadgeH, 6, GuiRenderUtil.multiplyAlpha(resetHover ? 1211778908 : 706948411, alpha));
         GuiRenderUtil.drawRoundedBorder(ctx, resetX, bindRowY, resetW, bindBadgeH, 6, GuiRenderUtil.multiplyAlpha(resetHover ? 2056958156 : 912289926, alpha));
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            resetLbl,
            resetX + (resetW - resetTextW) * 0.5F,
            bindRowY + (bindBadgeH - 8.0F * bindScale) * 0.5F + 0.5F,
            bindScale,
            GuiRenderUtil.multiplyAlpha(resetHover ? -854276 : -8549730, alpha),
            false
         );
         this.clickZones.add(new InspectorPanelWidget.ClickZone(resetX, bindRowY, resetW, bindBadgeH, (cx, cy, btn) -> {
            this.focusedStringSetting = null;
            for (Setting<?> st : mod.getSettings()) {
               if (!(st instanceof ActionSetting)) {
                  st.reset();
               }
            }

            ConfigManager.INSTANCE.markDirty();
         }));
         int divY = bindRowY + bindBadgeH + 6;
         SmoothShapeRenderer.fillSolid(ctx, this.x + pad, divY, this.width - pad * 2, 1, GuiRenderUtil.withAlpha(-9732199, 0.22F * alpha));
         this.settingsY = divY + 6;
         this.settingsH = Math.max(24, this.y + this.height - pad - this.settingsY);
         List<Setting<?>> visibleSettings = this.visibleSettingsBuf;
         visibleSettings.clear();

         for (Setting<?> s : mod.getSettings()) {
            if (s.isVisible()) {
               visibleSettings.add(s);
            }
         }

         if (this.focusedStringSetting != null && !visibleSettings.contains(this.focusedStringSetting)) {
            this.focusedStringSetting = null;
         }

         int totalH = 0;

         for (Setting<?> sx : visibleSettings) {
            totalH += this.measureSettingHeight(sx);
         }

         float maxScroll = Math.max(0.0F, (float)(totalH - this.settingsH));
         this.lastMaxScroll = maxScroll;
         this.targetScroll = Math.max(0.0F, Math.min(maxScroll, this.targetScroll));
         this.scroll = this.scroll + (this.targetScroll - this.scroll) * Math.min(1.0F, dt * 16.0F);
         if (Math.abs(this.targetScroll - this.scroll) < 0.05F) {
            this.scroll = this.targetScroll;
         }
         ctx.enableScissor(this.x + 2, this.settingsY - 2, this.x + this.width - 2, this.settingsY + this.settingsH + 2);
         int sx = this.x + pad;
         int sw = this.width - pad * 2;
         float curY = this.settingsY - this.scroll;
         float labelScale = winW < 440 ? 0.84F : 0.92F;

         for (Setting<?> sxx : visibleSettings) {
            int sh = this.measureSettingHeight(sxx);
            int sy = Math.round(curY);
            if (sy + sh >= this.settingsY - 6 && sy <= this.settingsY + this.settingsH + 6) {
               this.renderSettingControl(ctx, tr, sxx, sx, sy, sw, labelScale, mouseX, mouseY, dt, accent, alpha);
            }

            curY += sh;
         }

         ctx.disableScissor();
         if (maxScroll > 1.0F) {
            float barH = Math.max(18.0F, this.settingsH * ((float)this.settingsH / totalH));
            this.lastBarH = barH;
            float barY = this.settingsY + this.scroll / maxScroll * (this.settingsH - barH);
            int barX = this.x + this.width - 5;
            boolean barHov = this.draggingScrollbar || GuiRenderUtil.isPointInRect(mouseX, mouseY, barX - 3, this.settingsY, 8, this.settingsH);
            GuiRenderUtil.fillRoundedRect(
               ctx,
               barX,
               Math.round(barY),
               barHov ? 3 : 2,
               Math.round(barH),
               1,
               GuiRenderUtil.withAlpha(barHov ? accent : -6639412, (barHov ? 0.72F : 0.36F) * alpha)
            );
            this.clickZones.add(new InspectorPanelWidget.ClickZone(barX - 3, this.settingsY, 8, this.settingsH, (cx, cy, btn) -> {
               if (btn == 0 && this.lastMaxScroll > 1.0F) {
                  this.focusedStringSetting = null;
                  float curBarY = this.settingsY + this.scroll / this.lastMaxScroll * (this.settingsH - this.lastBarH);
                  if (cy >= curBarY && cy <= curBarY + this.lastBarH) {
                     this.scrollbarGrabOffset = (float)(cy - curBarY);
                  } else {
                     this.scrollbarGrabOffset = this.lastBarH * 0.5F;
                     float ratio = (float)((cy - this.settingsY - this.scrollbarGrabOffset) / Math.max(1.0F, this.settingsH - this.lastBarH));
                     this.targetScroll = Math.max(0.0F, Math.min(this.lastMaxScroll, ratio * this.lastMaxScroll));
                     this.scroll = this.targetScroll;
                  }
                  this.draggingScrollbar = true;
               }
            }));
         }
      }
   }

   private int measureSettingHeight(Setting<?> s) {
      if (s instanceof ModeSetting ms) {
         int count = ms.getModes().size();
         if (count > 4) {
            int rows = (count + 2) / 3;
            return 14 + rows * 17 + Math.max(0, rows - 1) * 3 + 6;
         } else {
            return 40;
         }
      } else if (s instanceof NumberSetting) {
         return 32;
      } else if (s instanceof ColorSetting) {
         return 38;
      } else if (s instanceof BooleanSetting) {
         return 24;
      } else if (s instanceof KeybindSetting) {
         return 24;
      } else if (s instanceof ActionSetting) {
         return 26;
      } else {
         return s instanceof StringSetting ? 30 : 24;
      }
   }

   private void addClippedClickZone(int cx, int cy, int cw, int ch, InspectorPanelWidget.ClickAction action) {
      int cy1 = Math.max(cy, this.settingsY);
      int cy2 = Math.min(cy + ch, this.settingsY + this.settingsH);
      if (cy2 > cy1 && cw > 0) {
         this.clickZones.add(new InspectorPanelWidget.ClickZone(cx, cy1, cw, cy2 - cy1, action));
      }
   }

   private void renderSettingControl(
      DrawContext ctx, TextRenderer tr, Setting<?> s, int sx, int sy, int sw, float labelScale, int mouseX, int mouseY, float dt, int accent, float alpha
   ) {
      boolean inClip = mouseY >= this.settingsY && mouseY <= this.settingsY + this.settingsH;
      if (s instanceof ModeSetting ms) {
         this.renderModeControl(ctx, tr, ms, sx, sy, sw, labelScale, mouseX, mouseY, dt, accent, alpha, inClip);
      } else if (s instanceof NumberSetting ns) {
         String valStr = ns.getFormattedValue();
         float valW = GuiRenderUtil.getScaledTextWidth(tr, valStr, labelScale);
         String lbl = GuiTextUtil.trimToScaledWidth(tr, Lang.settingName(ns), Math.max(24, sw - Math.round(valW) - 6), labelScale);
         GuiRenderUtil.drawScaledText(ctx, tr, lbl, sx, sy, labelScale, GuiRenderUtil.multiplyAlpha(-4668204, alpha), false);
         GuiRenderUtil.drawScaledText(ctx, tr, valStr, sx + sw - valW, sy, labelScale, GuiRenderUtil.multiplyAlpha(-854276, alpha), false);
         int trackY = sy + 16;
         int trackH = 4;
         boolean active = this.draggingSlider == ns || inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, sx - 4, trackY - 7, sw + 8, trackH + 14);
         GuiRenderUtil.drawSlider(ctx, sx, trackY, sw, trackH, ns.getProgress(), GuiRenderUtil.multiplyAlpha(accent, alpha), active);
         this.addClippedClickZone(sx - 4, trackY - 7, sw + 8, trackH + 14, (clickX, clickY, btn) -> {
            this.focusedStringSetting = null;
            if (btn == 1) {
               ns.reset();
               ConfigManager.INSTANCE.markDirty();
            } else {
               this.draggingSlider = ns;
               this.draggingSliderX = sx;
               this.draggingSliderW = sw;
               ns.setFromProgress((float)((clickX - sx) / Math.max(1, sw)));
            }
         });
      } else if (s instanceof ColorSetting cs) {
         this.renderColorControl(ctx, tr, cs, sx, sy, sw, labelScale, mouseX, mouseY, accent, alpha, inClip);
      } else if (s instanceof BooleanSetting bs) {
         int toggleW = 30;
         int toggleH = 14;
         int toggleX = sx + sw - toggleW;
         int toggleY = sy + 2;
         String lbl = GuiTextUtil.trimToScaledWidth(tr, Lang.settingName(bs), sw - toggleW - 6, labelScale);
         GuiRenderUtil.drawScaledText(
            ctx, tr, lbl, sx, toggleY + (toggleH - 8.0F * labelScale) * 0.5F + 0.5F, labelScale, GuiRenderUtil.multiplyAlpha(-4668204, alpha), false
         );
         float anim = this.animateToggle(bs, bs.isEnabled(), dt);
         boolean hov = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, toggleX, toggleY, toggleW, toggleH);
         GuiRenderUtil.drawToggleSwitch(ctx, tr, toggleX, toggleY, toggleW, toggleH, anim, GuiRenderUtil.multiplyAlpha(accent, alpha), hov);
         this.addClippedClickZone(sx, sy, sw, 20, (clickX, clickY, btn) -> {
            this.focusedStringSetting = null;
            bs.toggle();
         });
      } else if (s instanceof KeybindSetting ks) {
         boolean isListening = this.listeningKeybindSetting == ks;
         String keyTxt = isListening ? Lang.tr("Press...") : GuiTextUtil.getKeyName(ks.getKeyCode());
         float keyScale = 0.78F;
         float ktw = GuiRenderUtil.getScaledTextWidth(tr, keyTxt, keyScale);
         int pillW = Math.max(36, Math.min(sw / 2, Math.round(ktw) + 14));
         int pillH = 15;
         int pillX = sx + sw - pillW;
         int pillY = sy + 2;
         String lbl = GuiTextUtil.trimToScaledWidth(tr, Lang.settingName(ks), sw - pillW - 6, labelScale);
         GuiRenderUtil.drawScaledText(
            ctx, tr, lbl, sx, pillY + (pillH - 8.0F * labelScale) * 0.5F + 0.5F, labelScale, GuiRenderUtil.multiplyAlpha(-4668204, alpha), false
         );
         boolean hov = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, pillX, pillY, pillW, pillH);
         int bg = isListening ? GuiRenderUtil.withAlpha(accent, 0.3F) : (hov ? 1345667669 : 907945524);
         int border = isListening ? GuiRenderUtil.withAlpha(accent, 0.92F) : (hov ? 2056958156 : GuiRenderUtil.withAlpha(accent, 0.45F));
         if (isListening) {
            GuiRenderUtil.drawRoundedGlow(ctx, pillX, pillY, pillW, pillH, 6, accent, 2, 0.24F * alpha);
         }

         GuiRenderUtil.fillRoundedRect(ctx, pillX, pillY, pillW, pillH, 6, GuiRenderUtil.multiplyAlpha(bg, alpha));
         GuiRenderUtil.drawRoundedBorder(ctx, pillX, pillY, pillW, pillH, 6, GuiRenderUtil.multiplyAlpha(border, alpha));
         String trimKey = GuiTextUtil.trimToScaledWidth(tr, keyTxt, pillW - 6, keyScale);
         float trimKtw = GuiRenderUtil.getScaledTextWidth(tr, trimKey, keyScale);
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            trimKey,
            pillX + (pillW - trimKtw) * 0.5F,
            pillY + (pillH - 8.0F * keyScale) * 0.5F + 0.5F,
            keyScale,
            GuiRenderUtil.multiplyAlpha(isListening ? accent : -854276, alpha),
            false
         );
         this.addClippedClickZone(sx, sy, sw, 20, (clickX, clickY, btn) -> {
            this.focusedStringSetting = null;
            if (btn == 1) {
               ks.setValue(-1);
               this.listeningKeybindSetting = null;
               this.listeningForKeybind = false;
               ConfigManager.INSTANCE.markDirty();
            } else {
               this.listeningForKeybind = false;
               this.listeningKeybindSetting = this.listeningKeybindSetting == ks ? null : ks;
            }
         });
      } else if (s instanceof ActionSetting as) {
         int btnH = 20;
         int btnY = sy + 2;
         boolean hov = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, sx, btnY, sw, btnH);
         int bg = hov ? GuiRenderUtil.withAlpha(accent, 0.32F) : GuiRenderUtil.withAlpha(accent, 0.16F);
         int border = hov ? GuiRenderUtil.withAlpha(accent, 0.92F) : GuiRenderUtil.withAlpha(accent, 0.55F);
         if (hov) {
            GuiRenderUtil.drawRoundedGlow(ctx, sx, btnY, sw, btnH, 6, accent, 2, 0.22F * alpha);
         }

         GuiRenderUtil.fillRoundedRect(ctx, sx, btnY, sw, btnH, 6, GuiRenderUtil.multiplyAlpha(bg, alpha));
         GuiRenderUtil.drawRoundedBorder(ctx, sx, btnY, sw, btnH, 6, GuiRenderUtil.multiplyAlpha(border, alpha));
         String btnLabel = GuiTextUtil.trimToScaledWidth(tr, Lang.tr(as.getButtonLabel()), sw - 12, labelScale);
         float tw = GuiRenderUtil.getScaledTextWidth(tr, btnLabel, labelScale);
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            btnLabel,
            sx + (sw - tw) * 0.5F,
            btnY + (btnH - 8.0F * labelScale) * 0.5F + 0.5F,
            labelScale,
            GuiRenderUtil.multiplyAlpha(hov ? -1 : -854276, alpha),
            false
         );
         this.addClippedClickZone(sx, btnY, sw, btnH, (clickX, clickY, btn) -> {
            this.focusedStringSetting = null;
            if (btn == 0) {
               as.trigger();
            }
         });
      } else if (s instanceof StringSetting ss) {
         GuiRenderUtil.drawScaledText(ctx, tr, Lang.settingName(ss), sx, sy, labelScale, GuiRenderUtil.multiplyAlpha(-4668204, alpha), false);
         boolean focused = this.focusedStringSetting == ss;
         String raw = ss.getValue();
         boolean hasVal = raw != null && !raw.isBlank();
         boolean looksLikePath = hasVal && (raw.indexOf('/') >= 0 || raw.indexOf('\\') >= 0);
         String shown;
         if (focused) {
            String cur = raw != null ? raw : "";
            shown = cur + (((int)(this.cursorBlink * 2.0F) & 1) == 0 ? "|" : "");
         } else if (hasVal) {
            shown = looksLikePath ? GuiTextUtil.extractFileName(raw) : raw;
         } else {
            shown = Lang.tr("Not set");
         }

         int boxY = sy + 11;
         int boxH = 15;
         boolean hov = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, sx, boxY, sw, boxH);
         int bg = focused ? 1311980619 : (hov ? 1144341077 : 907748144);
         int border = focused ? GuiRenderUtil.withAlpha(accent, 0.92F) : (hov ? 2056958156 : 1080062602);
         GuiRenderUtil.fillRoundedRect(ctx, sx, boxY, sw, boxH, 5, GuiRenderUtil.multiplyAlpha(bg, alpha));
         GuiRenderUtil.drawRoundedBorder(ctx, sx, boxY, sw, boxH, 5, GuiRenderUtil.multiplyAlpha(border, alpha));
         float fScale = 0.76F;
         String displayStr = focused ? this.trimTailToWidth(tr, shown, sw - 10, fScale) : GuiTextUtil.trimToScaledWidth(tr, shown, sw - 10, fScale);
         int valCol = focused ? -1 : (hasVal ? -854276 : -8549730);
         GuiRenderUtil.drawScaledText(
            ctx, tr, displayStr, sx + 5, boxY + (boxH - 8.0F * fScale) * 0.5F + 0.5F, fScale, GuiRenderUtil.multiplyAlpha(valCol, alpha), false
         );
         this.addClippedClickZone(sx, boxY, sw, boxH, (clickX, clickY, btn) -> {
            this.listeningForKeybind = false;
            this.listeningKeybindSetting = null;
            if (btn == 1) {
               ss.reset();
               this.focusedStringSetting = null;
               ConfigManager.INSTANCE.markDirty();
            } else {
               this.focusedStringSetting = ss;
               this.cursorBlink = 0.0F;
            }
         });
      }
   }

   private String trimTailToWidth(TextRenderer tr, String text, int maxWidth, float scale) {
      if (text == null || text.isEmpty() || GuiRenderUtil.getScaledTextWidth(tr, text, scale) <= maxWidth) {
         return text == null ? "" : text;
      }
      int start = 1;
      while (start < text.length() && GuiRenderUtil.getScaledTextWidth(tr, text.substring(start), scale) > maxWidth) {
         start++;
      }
      return text.substring(start);
   }

   private void renderModeControl(
      DrawContext ctx,
      TextRenderer tr,
      ModeSetting ms,
      int sx,
      int sy,
      int sw,
      float labelScale,
      int mouseX,
      int mouseY,
      float dt,
      int accent,
      float alpha,
      boolean inClip
   ) {
      GuiRenderUtil.drawScaledText(ctx, tr, Lang.settingName(ms), sx, sy, labelScale, GuiRenderUtil.multiplyAlpha(-4668204, alpha), false);
      this.addClippedClickZone(sx, sy, sw, 11, (clickX, clickY, btn) -> {
         this.focusedStringSetting = null;
         if (btn == 1) {
            ms.cyclePrev();
         } else {
            ms.cycleNext();
         }
      });
      List<String> modes = ms.getModes();
      int selIdx = ms.getIndex();
      if (modes.size() <= 4) {
         int ctrlY = sy + 12;
         int ctrlH = 20;
         float animIdx = this.modeAnims.getOrDefault(ms, (float)selIdx);
         animIdx += (selIdx - animIdx) * Math.min(1.0F, dt * 16.0F);
         this.modeAnims.put(ms, animIdx);
         int hoveredIdx = -1;
         if (inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, sx, ctrlY, sw, ctrlH) && !modes.isEmpty()) {
            float segW = (float)(sw - 4) / modes.size();
            hoveredIdx = Math.max(0, Math.min(modes.size() - 1, (int)((mouseX - (sx + 2)) / segW)));
         }

         GuiRenderUtil.drawSegmentedControl(ctx, tr, sx, ctrlY, sw, ctrlH, modes, animIdx, selIdx, GuiRenderUtil.multiplyAlpha(accent, alpha), hoveredIdx);
         if (!modes.isEmpty()) {
            float segW = (float)(sw - 4) / modes.size();

            for (int i = 0; i < modes.size(); i++) {
               int idx = i;
               int x1 = i == 0 ? sx : Math.round(sx + 2 + i * segW);
               int x2 = i == modes.size() - 1 ? sx + sw : Math.round(sx + 2 + (i + 1) * segW);
               this.addClippedClickZone(x1, ctrlY, Math.max(1, x2 - x1), ctrlH, (clickX, clickY, btn) -> {
                  this.focusedStringSetting = null;
                  ms.setIndex(idx);
               });
            }
         }
      } else {
         int cols = 3;
         int gap = 3;
         int cellH = 17;
         int cellW = Math.max(20, (sw - gap * (cols - 1)) / cols);
         int gridY = sy + 12;
         int activeTextCol = GuiRenderUtil.getContrastTextColor(accent);

         for (int i = 0; i < modes.size(); i++) {
            int idx = i;
            int col = i % cols;
            int row = i / cols;
            int cx = sx + col * (cellW + gap);
            int cy = gridY + row * (cellH + gap);
            int cw = col == cols - 1 ? sx + sw - cx : cellW;
            boolean active = i == selIdx;
            boolean hov = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, cx, cy, cw, cellH);
            if (active) {
               GuiRenderUtil.drawRoundedGlow(ctx, cx, cy, cw, cellH, 6, accent, 2, 0.25F * alpha);
               GuiRenderUtil.fillRoundedRect(ctx, cx, cy, cw, cellH, 6, GuiRenderUtil.multiplyAlpha(accent, alpha));
            } else {
               GuiRenderUtil.fillRoundedRect(ctx, cx, cy, cw, cellH, 6, GuiRenderUtil.multiplyAlpha(hov ? -400808910 : -670166245, alpha));
               GuiRenderUtil.drawRoundedBorder(ctx, cx, cy, cw, cellH, 6, GuiRenderUtil.multiplyAlpha(hov ? 2056958156 : 1146973572, alpha));
            }

            String label = Lang.mode(modes.get(i));
            float mScale = 0.78F;
            float measuredW = GuiRenderUtil.getScaledTextWidth(tr, label, mScale);
            if (measuredW > cw - 6 && measuredW > 0.0F) {
               mScale = Math.max(0.54F, mScale * ((cw - 6.0F) / measuredW));
               measuredW = GuiRenderUtil.getScaledTextWidth(tr, label, mScale);
            }

            float tx = cx + (cw - measuredW) * 0.5F;
            float ty = cy + (cellH - 8.0F * mScale) * 0.5F + 0.5F;
            int textCol = active ? activeTextCol : (hov ? -854276 : -4668204);
            GuiRenderUtil.drawScaledText(ctx, tr, label, tx, ty, mScale, GuiRenderUtil.multiplyAlpha(textCol, alpha), false);
            this.addClippedClickZone(cx, cy, cw, cellH, (clickX, clickY, btn) -> {
               this.focusedStringSetting = null;
               ms.setIndex(idx);
            });
         }
      }
   }

   private void renderColorControl(
      DrawContext ctx,
      TextRenderer tr,
      ColorSetting cs,
      int sx,
      int sy,
      int sw,
      float labelScale,
      int mouseX,
      int mouseY,
      int accent,
      float alpha,
      boolean inClip
   ) {
      String syncLabel = cs.isSyncTheme() ? Lang.tr("Sync: ON") : Lang.tr("Sync");
      float syncScale = 0.72F;
      float syncTxtW = GuiRenderUtil.getScaledTextWidth(tr, syncLabel, syncScale);
      int syncW = Math.round(syncTxtW) + 10;
      int syncH = 11;
      int syncX = sx + sw - syncW;
      int syncY = sy - 1;
      String lbl = GuiTextUtil.trimToScaledWidth(tr, Lang.settingName(cs), Math.max(24, sw - syncW - 6), labelScale);
      GuiRenderUtil.drawScaledText(ctx, tr, lbl, sx, sy, labelScale, GuiRenderUtil.multiplyAlpha(-4668204, alpha), false);
      boolean syncHover = inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, syncX, syncY, syncW, syncH);
      int syncBg = cs.isSyncTheme() ? GuiRenderUtil.withAlpha(accent, 0.28F) : (syncHover ? 1144406871 : 706948411);
      int syncBorder = cs.isSyncTheme() ? GuiRenderUtil.withAlpha(accent, 0.85F) : (syncHover ? 2056958156 : 979398790);
      GuiRenderUtil.fillRoundedRect(ctx, syncX, syncY, syncW, syncH, 5, GuiRenderUtil.multiplyAlpha(syncBg, alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, syncX, syncY, syncW, syncH, 5, GuiRenderUtil.multiplyAlpha(syncBorder, alpha));
      GuiRenderUtil.drawScaledText(
         ctx,
         tr,
         syncLabel,
         syncX + (syncW - syncTxtW) * 0.5F,
         syncY + (syncH - 8.0F * syncScale) * 0.5F + 0.5F,
         syncScale,
         GuiRenderUtil.multiplyAlpha(cs.isSyncTheme() ? accent : -8549730, alpha),
         false
      );
      this.addClippedClickZone(syncX, syncY, syncW, syncH, (clickX, clickY, btn) -> {
         this.focusedStringSetting = null;
         cs.setSyncTheme(!cs.isSyncTheme());
      });
      int barY = sy + 13;
      int barH = 14;
      boolean barActive = this.draggingHue == cs || inClip && GuiRenderUtil.isPointInRect(mouseX, mouseY, sx, barY - 2, sw, barH + 4);
      float displayHue = cs.isSyncTheme() ? GuiTextUtil.extractHue(accent) : cs.getHue();
      GuiRenderUtil.drawRainbowHueBar(ctx, sx, barY, sw, barH, displayHue, barActive);
      this.addClippedClickZone(sx, barY - 2, sw, barH + 4, (clickX, clickY, btn) -> {
         this.focusedStringSetting = null;
         if (btn == 1) {
            cs.reset();
            ConfigManager.INSTANCE.markDirty();
         } else {
            this.draggingHue = cs;
            this.draggingHueX = sx + 4;
            this.draggingHueW = Math.max(1, sw - 8);
            cs.setSyncTheme(false);
            cs.setHue((float)((clickX - this.draggingHueX) / this.draggingHueW));
         }
      });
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

   public boolean contains(double mouseX, double mouseY) {
      return GuiRenderUtil.isPointInRect(mouseX, mouseY, this.x, this.y, this.width, this.height);
   }

   public boolean mouseClicked(double mouseX, double mouseY) {
      return this.mouseClicked(mouseX, mouseY, 0);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      for (InspectorPanelWidget.ClickZone zone : this.clickZones) {
         if (zone.contains(mouseX, mouseY)) {
            zone.action.onClick(mouseX, mouseY, button);
            return true;
         }
      }

      this.focusedStringSetting = null;
      return false;
   }

   public boolean mouseDragged(double mouseX) {
      return this.mouseDragged(mouseX, 0.0);
   }

   public boolean mouseDragged(double mouseX, double mouseY) {
      if (this.draggingSlider != null) {
         this.draggingSlider.setFromProgress((float)((mouseX - this.draggingSliderX) / Math.max(1, this.draggingSliderW)));
         return true;
      } else if (this.draggingHue != null) {
         this.draggingHue.setSyncTheme(false);
         this.draggingHue.setHue((float)((mouseX - this.draggingHueX) / this.draggingHueW));
         return true;
      } else if (this.draggingScrollbar && this.lastMaxScroll > 1.0F) {
         float ratio = (float)((mouseY - this.settingsY - this.scrollbarGrabOffset) / Math.max(1.0F, this.settingsH - this.lastBarH));
         this.targetScroll = Math.max(0.0F, Math.min(this.lastMaxScroll, ratio * this.lastMaxScroll));
         this.scroll = this.targetScroll;
         return true;
      } else {
         return false;
      }
   }

   public void mouseReleased() {
      if (this.draggingSlider != null || this.draggingHue != null) {
         this.draggingSlider = null;
         this.draggingHue = null;
         ConfigManager.INSTANCE.markDirty();
      }
      this.draggingScrollbar = false;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
      if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.x, this.y, this.width, this.height)) {
         this.targetScroll = Math.max(0.0F, Math.min(this.lastMaxScroll, this.targetScroll - (float)(verticalAmount * 22.0)));
         return true;
      } else {
         return false;
      }
   }

   public boolean mouseBindClicked(int button, Module selectedModule) {
      if (button == 0) {
         return false;
      } else {
         int code = KeybindManager.fromMouseButton(button);
         if (!KeybindManager.isValidCode(code)) {
            return false;
         } else if (this.listeningKeybindSetting != null) {
            this.listeningKeybindSetting.setValue(code);
            this.listeningKeybindSetting = null;
            ConfigManager.INSTANCE.markDirty();
            return true;
         } else if (this.listeningForKeybind && selectedModule != null) {
            selectedModule.setKeyCode(code);
            this.listeningForKeybind = false;
            ConfigManager.INSTANCE.markDirty();
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean keyPressed(int keyCode, Module selectedModule) {
      if (this.listeningKeybindSetting != null) {
         if (keyCode == 256 || keyCode == 259 || keyCode == 261) {
            this.listeningKeybindSetting.setValue(-1);
         } else if (KeybindManager.isValidCode(keyCode)) {
            this.listeningKeybindSetting.setValue(keyCode);
         }

         this.listeningKeybindSetting = null;
         ConfigManager.INSTANCE.markDirty();
         return true;
      } else if (this.listeningForKeybind && selectedModule != null) {
         if (keyCode == 256 || keyCode == 259 || keyCode == 261) {
            selectedModule.setKeyCode(-1);
         } else if (KeybindManager.isValidCode(keyCode)) {
            selectedModule.setKeyCode(keyCode);
         }

         this.listeningForKeybind = false;
         ConfigManager.INSTANCE.markDirty();
         return true;
      } else if (this.focusedStringSetting != null) {
         if (keyCode == 256 || keyCode == 257 || keyCode == 335) {
            this.focusedStringSetting = null;
            ConfigManager.INSTANCE.markDirty();
            return true;
         } else if (keyCode == 259) {
            String cur = this.focusedStringSetting.getValue();
            if (cur != null && !cur.isEmpty()) {
               this.focusedStringSetting.setValue(cur.substring(0, cur.length() - 1));
            }
            return true;
         } else if (keyCode == 86 && isCtrlDown()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.keyboard != null) {
               String clip = mc.keyboard.getClipboard();
               if (clip != null && !clip.isEmpty()) {
                  String clean = clip.replace("\r", "").replace("\n", "");
                  String cur = this.focusedStringSetting.getValue();
                  String next = (cur != null ? cur : "") + clean;
                  if (next.length() > 260) {
                     next = next.substring(0, 260);
                  }
                  this.focusedStringSetting.setValue(next);
               }
            }
            return true;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public boolean charTyped(char ch) {
      if (this.focusedStringSetting == null) {
         return false;
      }
      if (!Character.isISOControl(ch)) {
         String cur = this.focusedStringSetting.getValue();
         String base = cur != null ? cur : "";
         if (base.length() < 260) {
            this.focusedStringSetting.setValue(base + ch);
         }
      }
      return true;
   }

   private static boolean isCtrlDown() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.getWindow() == null) {
         return false;
      }
      long h = mc.getWindow().getHandle();
      return GLFW.glfwGetKey(h, 341) == 1 || GLFW.glfwGetKey(h, 345) == 1;
   }

   @FunctionalInterface
   private interface ClickAction {
      void onClick(double clickX, double clickY, int button);
   }

   private record ClickZone(int x, int y, int w, int h, InspectorPanelWidget.ClickAction action) {
      boolean contains(double mx, double my) {
         return GuiRenderUtil.isPointInRect(mx, my, this.x, this.y, this.w, this.h);
      }
   }
}
