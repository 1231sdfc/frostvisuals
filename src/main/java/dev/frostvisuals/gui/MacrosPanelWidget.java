package dev.frostvisuals.gui;

import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.MacroManager;
import dev.frostvisuals.core.ThemeManager;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public final class MacrosPanelWidget {
   private int x;
   private int y;
   private int width;
   private int height;
   private String nameInput = "";
   private String cmdInput = "";
   private int pendingKeyCode = -1;
   private int focusedField = 0;
   private boolean listeningNewKey = false;
   private MacroManager.Macro listeningMacroKey = null;
   private float scrollOffset = 0.0F;
   private float targetScroll = 0.0F;
   private float cursorBlink = 0.0F;
   private String statusText = "";
   private float statusTimer = 0.0F;
   private int statusColor = -9505281;
   private int nameX;
   private int nameY;
   private int nameW;
   private int nameH;
   private int cmdX;
   private int cmdY;
   private int cmdW;
   private int cmdH;
   private int bindX;
   private int bindY;
   private int bindW;
   private int bindH;
   private int addX;
   private int addY;
   private int addW;
   private int addH;
   private int listX;
   private int listY;
   private int listW;
   private int listH;
   private int listInnerY;
   private int listInnerH;

   public void setBounds(int x, int y, int width, int height) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
   }

   public boolean isCapturingInput() {
      return this.focusedField != 0 || this.listeningNewKey || this.listeningMacroKey != null;
   }

   public void unfocus() {
      this.focusedField = 0;
      this.listeningNewKey = false;
      this.listeningMacroKey = null;
   }

   public void render(DrawContext ctx, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
      if (this.width > 60 && this.height > 60 && !(alpha <= 0.02F)) {
         this.cursorBlink += dt;
         if (this.statusTimer > 0.0F) {
            this.statusTimer = Math.max(0.0F, this.statusTimer - dt);
         }

         int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
         int gap = 10;
         int leftW = Math.max(150, Math.round((this.width - gap) * 0.39F));
         int rightW = this.width - gap - leftW;
         int rightX = this.x + leftW + gap;
         GuiRenderUtil.drawGlassCard(
            ctx,
            this.x,
            this.y,
            leftW,
            this.height,
            9,
            GuiRenderUtil.multiplyAlpha(-368176357, alpha),
            GuiRenderUtil.multiplyAlpha(-234222317, alpha),
            GuiRenderUtil.multiplyAlpha(-588712705, alpha),
            true
         );
         int pad = 12;
         int cy = this.y + pad;
         GuiRenderUtil.drawScaledText(ctx, tr, Lang.tr("Instant Macros"), this.x + pad, cy, 0.98F, GuiRenderUtil.multiplyAlpha(-854276, alpha), false);
         cy += 12;
         GuiRenderUtil.drawScaledText(
            ctx, tr, Lang.tr("Executes command instantly without Enter"), this.x + pad, cy, 0.76F, GuiRenderUtil.multiplyAlpha(-8549730, alpha), false
         );
         cy += 14;
         GuiRenderUtil.drawScaledText(ctx, tr, Lang.tr("Macro Name"), this.x + pad, cy, 0.9F, GuiRenderUtil.multiplyAlpha(-4668204, alpha), false);
         cy += 11;
         this.nameX = this.x + pad;
         this.nameY = cy;
         this.nameW = leftW - pad * 2;
         this.nameH = 20;
         this.drawInputBox(
            ctx,
            tr,
            this.nameX,
            this.nameY,
            this.nameW,
            this.nameH,
            this.nameInput,
            Lang.tr("e.g. Spawn"),
            this.focusedField == 1,
            mouseX,
            mouseY,
            accent,
            alpha
         );
         cy += this.nameH + 8;
         GuiRenderUtil.drawScaledText(ctx, tr, Lang.tr("Command or Chat Message"), this.x + pad, cy, 0.9F, GuiRenderUtil.multiplyAlpha(-4668204, alpha), false);
         cy += 11;
         this.cmdX = this.x + pad;
         this.cmdY = cy;
         this.cmdW = leftW - pad * 2;
         this.cmdH = 20;
         this.drawInputBox(
            ctx,
            tr,
            this.cmdX,
            this.cmdY,
            this.cmdW,
            this.cmdH,
            this.cmdInput,
            Lang.tr("e.g. /spawn or /home"),
            this.focusedField == 2,
            mouseX,
            mouseY,
            accent,
            alpha
         );
         cy += this.cmdH + 9;
         this.bindX = this.x + pad;
         this.bindY = cy;
         this.bindW = leftW - pad * 2;
         this.bindH = 20;
         boolean bindHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.bindX, this.bindY, this.bindW, this.bindH);
         int bindBg = this.listeningNewKey ? GuiRenderUtil.withAlpha(accent, 0.28F) : (bindHover ? 1429553749 : 941828920);
         int bindBorder = this.listeningNewKey ? GuiRenderUtil.withAlpha(accent, 0.9F) : (bindHover ? 2056958156 : 1282243988);
         GuiRenderUtil.fillRoundedRect(ctx, this.bindX, this.bindY, this.bindW, this.bindH, 6, GuiRenderUtil.multiplyAlpha(bindBg, alpha));
         GuiRenderUtil.drawRoundedBorder(ctx, this.bindX, this.bindY, this.bindW, this.bindH, 6, GuiRenderUtil.multiplyAlpha(bindBorder, alpha));
         String bindText = this.listeningNewKey ? Lang.tr("Press any key... (ESC clears)") : Lang.tr("Keybind: ") + keyName(this.pendingKeyCode);
         int btw = tr.getWidth(bindText);
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            trimToWidth(tr, bindText, this.bindW - 10),
            this.bindX + Math.max(5, (this.bindW - Math.min(btw, this.bindW - 10)) / 2),
            this.bindY + 6,
            0.9F,
            GuiRenderUtil.multiplyAlpha(this.listeningNewKey ? accent : -854276, alpha),
            false
         );
         cy += this.bindH + 10;
         this.addX = this.x + pad;
         this.addY = cy;
         this.addW = leftW - pad * 2;
         this.addH = 22;
         boolean addHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.addX, this.addY, this.addW, this.addH);
         GuiRenderUtil.drawRoundedGlow(ctx, this.addX, this.addY, this.addW, this.addH, 10, accent, 3, (addHover ? 0.34F : 0.22F) * alpha);
         int addBg = addHover ? GuiRenderUtil.lerpColor(accent, -1, 0.14F) : accent;
         GuiRenderUtil.fillRoundedRect(ctx, this.addX, this.addY, this.addW, this.addH, 10, GuiRenderUtil.multiplyAlpha(addBg, alpha));
         String addLabel = Lang.tr("+ Add Macro");
         int atw = tr.getWidth(addLabel);
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            addLabel,
            this.addX + (this.addW - atw) * 0.5F,
            this.addY + 7,
            0.94F,
            GuiRenderUtil.multiplyAlpha(GuiRenderUtil.getContrastTextColor(accent), alpha),
            false
         );
         if (this.statusTimer > 0.0F && !this.statusText.isEmpty()) {
            GuiRenderUtil.drawScaledText(
               ctx,
               tr,
               trimToWidth(tr, this.statusText, leftW - pad * 2),
               this.x + pad,
               this.y + this.height - 18,
               0.88F,
               GuiRenderUtil.multiplyAlpha(this.statusColor, Math.min(1.0F, this.statusTimer) * alpha),
               false
            );
         }

         this.listX = rightX;
         this.listY = this.y;
         this.listW = rightW;
         this.listH = this.height;
         GuiRenderUtil.drawGlassCard(
            ctx,
            this.listX,
            this.listY,
            this.listW,
            this.listH,
            9,
            GuiRenderUtil.multiplyAlpha(-502130912, alpha),
            GuiRenderUtil.multiplyAlpha(-334753769, alpha),
            GuiRenderUtil.multiplyAlpha(1282243988, alpha),
            true
         );
         List<MacroManager.Macro> macros = MacroManager.INSTANCE.getMacros();
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            Lang.tr("Saved Macros") + " (" + macros.size() + ")",
            this.listX + pad,
            this.listY + pad,
            0.96F,
            GuiRenderUtil.multiplyAlpha(-854276, alpha),
            false
         );
         this.listInnerY = this.listY + pad + 16;
         this.listInnerH = Math.max(24, this.listY + this.listH - pad - this.listInnerY);
         int rowH = 34;
         int rowGap = 6;
         int contentH = macros.size() * (rowH + rowGap);
         float maxScroll = Math.max(0.0F, (float)(contentH - this.listInnerH));
         this.targetScroll = Math.max(0.0F, Math.min(maxScroll, this.targetScroll));
         this.scrollOffset = this.scrollOffset + (this.targetScroll - this.scrollOffset) * Math.min(1.0F, dt * 16.0F);
         ctx.enableScissor(this.listX + 4, this.listInnerY, this.listX + this.listW - 4, this.listInnerY + this.listInnerH);
         int rowW = this.listW - pad * 2;

         for (int i = 0; i < macros.size(); i++) {
            MacroManager.Macro m = macros.get(i);
            int ry = Math.round(this.listInnerY + i * (rowH + rowGap) - this.scrollOffset);
            if (ry + rowH >= this.listInnerY - 2 && ry <= this.listInnerY + this.listInnerH + 2) {
               boolean isListening = this.listeningMacroKey == m;
               boolean rowHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.listX + pad, ry, rowW, rowH);
               int rowBg = rowHover ? -501669584 : -871295456;
               int rowBorder = isListening ? GuiRenderUtil.withAlpha(accent, 0.9F) : (m.isEnabled() ? GuiRenderUtil.withAlpha(accent, 0.42F) : 1282243988);
               GuiRenderUtil.fillRoundedRect(ctx, this.listX + pad, ry, rowW, rowH, 7, GuiRenderUtil.multiplyAlpha(rowBg, alpha));
               GuiRenderUtil.drawRoundedBorder(ctx, this.listX + pad, ry, rowW, rowH, 7, GuiRenderUtil.multiplyAlpha(rowBorder, alpha));
               int btnH = 16;
               int btnY = ry + (rowH - btnH) / 2;
               int delW = 26;
               int runW = 28;
               int togW = 28;
               int kbW = 46;
               int bGap = 4;
               int delX = this.listX + pad + rowW - 6 - delW;
               int runX = delX - bGap - runW;
               int togX = runX - bGap - togW;
               int kbX = togX - bGap - kbW;
               int textX = this.listX + pad + 9;
               int maxTextW = Math.max(24, kbX - textX - 6);
               ctx.drawText(tr, trimToWidth(tr, m.getName(), maxTextW), textX, ry + 6, GuiRenderUtil.multiplyAlpha(-854276, alpha), false);
               GuiRenderUtil.drawScaledText(
                  ctx,
                  tr,
                  trimToWidth(tr, m.getCommand(), Math.round(maxTextW / 0.8F)),
                  textX,
                  ry + 19,
                  0.8F,
                  GuiRenderUtil.multiplyAlpha(accent, 0.88F * alpha),
                  false
               );
               boolean kbHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, kbX, btnY, kbW, btnH);
               String kbLabel = isListening ? "..." : keyName(m.getKeyCode());
               this.drawMiniButton(
                  ctx,
                  tr,
                  kbX,
                  btnY,
                  kbW,
                  btnH,
                  kbLabel,
                  isListening ? GuiRenderUtil.withAlpha(accent, 0.35F) : (kbHover ? 1430277734 : 941763384),
                  isListening ? accent : -854276,
                  isListening ? accent : 1282243988,
                  alpha
               );
               boolean togHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, togX, btnY, togW, btnH);
               this.drawMiniButton(
                  ctx,
                  tr,
                  togX,
                  btnY,
                  togW,
                  btnH,
                  m.isEnabled() ? "ON" : "OFF",
                  m.isEnabled() ? accent : (togHover ? 1429881940 : 941302060),
                  m.isEnabled() ? GuiRenderUtil.getContrastTextColor(accent) : -8549730,
                  m.isEnabled() ? accent : 1282243988,
                  alpha
               );
               boolean runHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, runX, btnY, runW, btnH);
               this.drawMiniButton(
                  ctx,
                  tr,
                  runX,
                  btnY,
                  runW,
                  btnH,
                  "Run",
                  runHover ? GuiRenderUtil.withAlpha(accent, 0.5F) : 942158402,
                  -854276,
                  runHover ? accent : 1282243988,
                  alpha
               );
               boolean delHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, delX, btnY, delW, btnH);
               this.drawMiniButton(ctx, tr, delX, btnY, delW, btnH, "Del", delHover ? -1193719206 : 886655578, delHover ? -1 : -30570, 1627351160, alpha);
            }
         }

         ctx.disableScissor();
      }
   }

   private void drawInputBox(
      DrawContext ctx,
      TextRenderer tr,
      int bx,
      int by,
      int bw,
      int bh,
      String val,
      String placeholder,
      boolean focused,
      int mouseX,
      int mouseY,
      int accent,
      float alpha
   ) {
      boolean hover = GuiRenderUtil.isPointInRect(mouseX, mouseY, bx, by, bw, bh);
      int bg = focused ? 1916487257 : 1311980619;
      int border = focused ? GuiRenderUtil.withAlpha(accent, 0.85F) : (hover ? 2056958156 : 1652592549);
      GuiRenderUtil.fillRoundedRect(ctx, bx, by, bw, bh, 6, GuiRenderUtil.multiplyAlpha(bg, alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, bx, by, bw, bh, 6, GuiRenderUtil.multiplyAlpha(border, alpha));
      boolean empty = val.isEmpty() && !focused;
      boolean showCaret = focused && (int)(this.cursorBlink * 2.2F) % 2 == 0;
      String shown = empty ? placeholder : (showCaret ? val + "|" : val);
      int textCol = empty ? -8549730 : -854276;
      ctx.drawText(tr, trimToWidth(tr, shown, bw - 10), bx + 6, by + 6, GuiRenderUtil.multiplyAlpha(textCol, alpha), false);
   }

   private void drawMiniButton(DrawContext ctx, TextRenderer tr, int bx, int by, int bw, int bh, String label, int bg, int fg, int border, float alpha) {
      int r = bh / 2;
      GuiRenderUtil.fillRoundedRect(ctx, bx, by, bw, bh, r, GuiRenderUtil.multiplyAlpha(bg, alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, bx, by, bw, bh, r, GuiRenderUtil.multiplyAlpha(border, alpha));
      float scale = 0.76F;
      int rawW = tr.getWidth(label);
      if (rawW * scale > bw - 6 && rawW > 0) {
         scale = Math.max(0.55F, (bw - 6.0F) / rawW);
      }

      float tw = rawW * scale;
      GuiRenderUtil.drawScaledText(
         ctx, tr, label, bx + (bw - tw) * 0.5F, by + (bh - 8.0F * scale) * 0.5F + 0.5F, scale, GuiRenderUtil.multiplyAlpha(fg, alpha), false
      );
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return false;
      } else if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.nameX, this.nameY, this.nameW, this.nameH)) {
         this.focusedField = 1;
         this.listeningNewKey = false;
         this.listeningMacroKey = null;
         return true;
      } else if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.cmdX, this.cmdY, this.cmdW, this.cmdH)) {
         this.focusedField = 2;
         this.listeningNewKey = false;
         this.listeningMacroKey = null;
         return true;
      } else {
         this.focusedField = 0;
         if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.bindX, this.bindY, this.bindW, this.bindH)) {
            this.listeningNewKey = !this.listeningNewKey;
            this.listeningMacroKey = null;
            return true;
         } else if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.addX, this.addY, this.addW, this.addH)) {
            this.createMacroFromInputs();
            return true;
         } else {
            if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.listX, this.listInnerY, this.listW, this.listInnerH)) {
               int pad = 12;
               int rowH = 34;
               int rowGap = 6;
               int rowW = this.listW - pad * 2;
               List<MacroManager.Macro> macros = MacroManager.INSTANCE.getMacros();

               for (int i = 0; i < macros.size(); i++) {
                  MacroManager.Macro m = macros.get(i);
                  int ry = Math.round(this.listInnerY + i * (rowH + rowGap) - this.scrollOffset);
                  if (!(mouseY < ry) && !(mouseY > ry + rowH)) {
                     int btnH = 16;
                     int btnY = ry + (rowH - btnH) / 2;
                     int delW = 26;
                     int runW = 28;
                     int togW = 28;
                     int kbW = 46;
                     int bGap = 4;
                     int delX = this.listX + pad + rowW - 6 - delW;
                     int runX = delX - bGap - runW;
                     int togX = runX - bGap - togW;
                     int kbX = togX - bGap - kbW;
                     if (GuiRenderUtil.isPointInRect(mouseX, mouseY, kbX, btnY, kbW, btnH)) {
                        this.listeningMacroKey = this.listeningMacroKey == m ? null : m;
                        this.listeningNewKey = false;
                        return true;
                     }

                     if (GuiRenderUtil.isPointInRect(mouseX, mouseY, togX, btnY, togW, btnH)) {
                        m.toggle();
                        MacroManager.INSTANCE.save();
                        return true;
                     }

                     if (GuiRenderUtil.isPointInRect(mouseX, mouseY, runX, btnY, runW, btnH)) {
                        boolean ok = MacroManager.INSTANCE.execute(m);
                        this.setStatus(ok ? "Executed: " + m.getCommand() : "Join a world first", ok ? ThemeManager.INSTANCE.getAccentColor() : -25994);
                        return true;
                     }

                     if (GuiRenderUtil.isPointInRect(mouseX, mouseY, delX, btnY, delW, btnH)) {
                        if (this.listeningMacroKey == m) {
                           this.listeningMacroKey = null;
                        }

                        MacroManager.INSTANCE.removeMacro(m);
                        this.setStatus("Deleted macro '" + m.getName() + "'", -34168);
                        return true;
                     }
                  }
               }
            }

            this.listeningNewKey = false;
            this.listeningMacroKey = null;
            return false;
         }
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
      if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.listX, this.listY, this.listW, this.listH)) {
         this.targetScroll -= (float)(verticalAmount * 20.0);
         return true;
      } else {
         return false;
      }
   }

   public boolean keyPressed(int keyCode) {
      if (this.listeningNewKey) {
         if (keyCode == 256 || keyCode == 259 || keyCode == 261) {
            this.pendingKeyCode = -1;
         } else if (KeybindManager.isValidCode(keyCode)) {
            this.pendingKeyCode = keyCode;
         }

         this.listeningNewKey = false;
         return true;
      } else if (this.listeningMacroKey != null) {
         if (keyCode == 256 || keyCode == 259 || keyCode == 261) {
            this.listeningMacroKey.setKeyCode(-1);
         } else if (KeybindManager.isValidCode(keyCode)) {
            this.listeningMacroKey.setKeyCode(keyCode);
         }

         MacroManager.INSTANCE.save();
         this.listeningMacroKey = null;
         return true;
      } else if (this.focusedField != 1 && this.focusedField != 2) {
         return false;
      } else if (keyCode == 256) {
         this.focusedField = 0;
         return true;
      } else if (keyCode == 258) {
         this.focusedField = this.focusedField == 1 ? 2 : 1;
         return true;
      } else if (keyCode != 257 && keyCode != 335) {
         if (keyCode != 259) {
            return true;
         } else {
            if (this.focusedField == 1 && !this.nameInput.isEmpty()) {
               this.nameInput = this.nameInput.substring(0, this.nameInput.length() - 1);
            } else if (this.focusedField == 2 && !this.cmdInput.isEmpty()) {
               this.cmdInput = this.cmdInput.substring(0, this.cmdInput.length() - 1);
            }

            return true;
         }
      } else {
         if (this.focusedField == 1) {
            this.focusedField = 2;
         } else {
            this.createMacroFromInputs();
         }

         return true;
      }
   }

   public boolean charTyped(char ch) {
      if (this.focusedField == 1) {
         if (this.nameInput.length() < 20 && !Character.isISOControl(ch)) {
            this.nameInput = this.nameInput + ch;
         }

         return true;
      } else if (this.focusedField == 2) {
         if (this.cmdInput.length() < 96 && !Character.isISOControl(ch)) {
            this.cmdInput = this.cmdInput + ch;
         }

         return true;
      } else {
         return false;
      }
   }

   private void createMacroFromInputs() {
      if (this.cmdInput.isBlank()) {
         this.setStatus("Enter a command (e.g. /spawn)", -25994);
      } else {
         String n = this.nameInput.isBlank() ? this.cmdInput.trim() : this.nameInput.trim();
         MacroManager.INSTANCE.addMacro(n, this.cmdInput.trim(), this.pendingKeyCode);
         this.setStatus("Added macro '" + n + "'", ThemeManager.INSTANCE.getAccentColor());
         this.nameInput = "";
         this.cmdInput = "";
         this.pendingKeyCode = -1;
         this.focusedField = 0;
      }
   }

   private void setStatus(String text, int color) {
      this.statusText = text;
      this.statusColor = color;
      this.statusTimer = 3.0F;
   }

   private static String trimToWidth(TextRenderer tr, String s, int maxWidth) {
      if (s == null) {
         return "";
      } else {
         return tr.getWidth(s) <= maxWidth ? s : tr.trimToWidth(s, Math.max(8, maxWidth - 6)) + "...";
      }
   }

   public boolean mouseBindClicked(int button) {
      if (button == 0) {
         return false;
      } else {
         int code = KeybindManager.fromMouseButton(button);
         if (!KeybindManager.isValidCode(code)) {
            return false;
         } else if (this.listeningNewKey) {
            this.pendingKeyCode = code;
            this.listeningNewKey = false;
            return true;
         } else if (this.listeningMacroKey != null) {
            this.listeningMacroKey.setKeyCode(code);
            MacroManager.INSTANCE.save();
            this.listeningMacroKey = null;
            return true;
         } else {
            return false;
         }
      }
   }

   private static String keyName(int keyCode) {
      return GuiTextUtil.getKeyName(keyCode);
   }
}
