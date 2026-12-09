package dev.frostvisuals.gui;

import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.hud.HudRenderUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

public final class ConfigPanelWidget {
   private int x;
   private int y;
   private int width;
   private int height;
   private List<String> configs = new ArrayList<>();
   private String nameInput = "";
   private boolean inputFocused = false;
   private float scrollOffset = 0.0F;
   private float targetScroll = 0.0F;
   private String statusText = "";
   private float statusTimer = 0.0F;
   private int statusColor = -9505281;
   private float cursorBlink = 0.0F;
   private int inputX;
   private int inputY;
   private int inputW;
   private int inputH;
   private int saveNewX;
   private int saveNewY;
   private int saveNewW;
   private int saveNewH;
   private int saveCurX;
   private int saveCurY;
   private int saveCurW;
   private int saveCurH;
   private int exportX;
   private int exportY;
   private int exportW;
   private int exportH;
   private int importX;
   private int importY;
   private int importW;
   private int importH;
   private int bindSrvX;
   private int bindSrvY;
   private int bindSrvW;
   private int bindSrvH;
   private int listX;
   private int listY;
   private int listW;
   private int listH;
   private int listInnerY;
   private int listInnerH;

   public void refresh() {
      this.configs = new ArrayList<>(ConfigManager.INSTANCE.listConfigs());
      if (this.configs.isEmpty()) {
         ConfigManager.INSTANCE.saveDefault();
         this.configs = new ArrayList<>(ConfigManager.INSTANCE.listConfigs());
      }
   }

   public void setBounds(int x, int y, int width, int height) {
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
   }

   public boolean isInputFocused() {
      return this.inputFocused;
   }

   public void unfocus() {
      this.inputFocused = false;
   }

   public void render(DrawContext ctx, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
      if (this.width > 60 && this.height > 60 && !(alpha <= 0.02F)) {
         this.cursorBlink += dt;
         if (this.statusTimer > 0.0F) {
            this.statusTimer = Math.max(0.0F, this.statusTimer - dt);
         }

         int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
         int gap = 10;
         int leftW = Math.max(130, Math.round((this.width - gap) * 0.37F));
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
         GuiRenderUtil.drawScaledText(ctx, tr, Lang.tr("Config Profiles"), this.x + pad, cy, 0.98F, GuiRenderUtil.multiplyAlpha(-854276, alpha), false);
         cy += 14;
         String activeLabel = Lang.tr("Active: ") + ConfigManager.INSTANCE.getActiveConfigName();
         GuiRenderUtil.drawScaledText(
            ctx, tr, trimToWidth(tr, activeLabel, leftW - pad * 2), this.x + pad, cy, 0.9F, GuiRenderUtil.multiplyAlpha(accent, alpha), false
         );
         cy += 16;
         GuiRenderUtil.drawScaledText(ctx, tr, Lang.tr("New Config Name"), this.x + pad, cy, 0.9F, GuiRenderUtil.multiplyAlpha(-4668204, alpha), false);
         cy += 12;
         this.inputX = this.x + pad;
         this.inputY = cy;
         this.inputW = leftW - pad * 2;
         this.inputH = 22;
         boolean inputHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.inputX, this.inputY, this.inputW, this.inputH);
         int inputBg = this.inputFocused ? 1916487257 : 1311980619;
         int inputBorder = this.inputFocused ? GuiRenderUtil.withAlpha(accent, 0.85F) : (inputHover ? 2056958156 : 1652592549);
         GuiRenderUtil.fillRoundedRect(ctx, this.inputX, this.inputY, this.inputW, this.inputH, 6, GuiRenderUtil.multiplyAlpha(inputBg, alpha));
         GuiRenderUtil.drawRoundedBorder(ctx, this.inputX, this.inputY, this.inputW, this.inputH, 6, GuiRenderUtil.multiplyAlpha(inputBorder, alpha));
         String displayInput = this.nameInput.isEmpty() && !this.inputFocused ? Lang.tr("Enter profile name...") : this.nameInput;
         int textCol = this.nameInput.isEmpty() && !this.inputFocused ? -8549730 : -854276;
         boolean showCaret = this.inputFocused && (int)(this.cursorBlink * 2.2F) % 2 == 0;
         String renderedText = showCaret ? displayInput + "|" : displayInput;
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            trimToWidth(tr, renderedText, this.inputW - 12),
            this.inputX + 7,
            this.inputY + 7,
            0.92F,
            GuiRenderUtil.multiplyAlpha(textCol, alpha),
            false
         );
         cy += this.inputH + 10;
         this.saveNewX = this.x + pad;
         this.saveNewY = cy;
         this.saveNewW = leftW - pad * 2;
         this.saveNewH = 22;
         boolean saveNewHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.saveNewX, this.saveNewY, this.saveNewW, this.saveNewH);
         GuiRenderUtil.drawRoundedGlow(ctx, this.saveNewX, this.saveNewY, this.saveNewW, this.saveNewH, 11, accent, 3, (saveNewHover ? 0.34F : 0.22F) * alpha);
         int btnBg = saveNewHover ? GuiRenderUtil.lerpColor(accent, -1, 0.14F) : accent;
         GuiRenderUtil.fillRoundedRect(ctx, this.saveNewX, this.saveNewY, this.saveNewW, this.saveNewH, 11, GuiRenderUtil.multiplyAlpha(btnBg, alpha));
         String saveNewText = Lang.tr("Save New Config");
         float snTw = HudRenderUtil.getScaledTextWidth(tr, saveNewText, 0.94F);
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            saveNewText,
            this.saveNewX + (this.saveNewW - snTw) * 0.5F,
            this.saveNewY + 7,
            0.94F,
            GuiRenderUtil.multiplyAlpha(GuiRenderUtil.getContrastTextColor(accent), alpha),
            false
         );
         cy += this.saveNewH + 7;
         this.saveCurX = this.x + pad;
         this.saveCurY = cy;
         this.saveCurW = leftW - pad * 2;
         this.saveCurH = 20;
         boolean saveCurHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.saveCurX, this.saveCurY, this.saveCurW, this.saveCurH);
         GuiRenderUtil.fillRoundedRect(
            ctx, this.saveCurX, this.saveCurY, this.saveCurW, this.saveCurH, 10, GuiRenderUtil.multiplyAlpha(saveCurHover ? 1429619285 : 941828920, alpha)
         );
         GuiRenderUtil.drawRoundedBorder(
            ctx, this.saveCurX, this.saveCurY, this.saveCurW, this.saveCurH, 10, GuiRenderUtil.multiplyAlpha(saveCurHover ? 2056958156 : 1282243988, alpha)
         );
         String saveCurText = Lang.tr("Quick-Save Active");
         float scTw = HudRenderUtil.getScaledTextWidth(tr, saveCurText, 0.92F);
         GuiRenderUtil.drawScaledText(
            ctx, tr, saveCurText, this.saveCurX + (this.saveCurW - scTw) * 0.5F, this.saveCurY + 6, 0.92F, GuiRenderUtil.multiplyAlpha(-854276, alpha), false
         );
         cy += this.saveCurH + 7;
         int halfGap = 6;
         int halfW = Math.max(40, (leftW - pad * 2 - halfGap) / 2);
         this.exportX = this.x + pad;
         this.exportY = cy;
         this.exportW = halfW;
         this.exportH = 19;
         this.importX = this.exportX + halfW + halfGap;
         this.importY = cy;
         this.importW = leftW - pad * 2 - halfW - halfGap;
         this.importH = 19;
         boolean expHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.exportX, this.exportY, this.exportW, this.exportH);
         this.drawMiniButton(
            ctx,
            tr,
            this.exportX,
            this.exportY,
            this.exportW,
            this.exportH,
            Lang.tr("Copy Code"),
            expHover ? GuiRenderUtil.withAlpha(accent, 0.36F) : 874720056,
            expHover ? accent : -854276,
            expHover ? GuiRenderUtil.withAlpha(accent, 0.72F) : 1282243988,
            alpha
         );
         boolean impHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.importX, this.importY, this.importW, this.importH);
         this.drawMiniButton(
            ctx,
            tr,
            this.importX,
            this.importY,
            this.importW,
            this.importH,
            Lang.tr("Paste Code"),
            impHover ? GuiRenderUtil.withAlpha(accent, 0.36F) : 874720056,
            impHover ? accent : -854276,
            impHover ? GuiRenderUtil.withAlpha(accent, 0.72F) : 1282243988,
            alpha
         );

         cy += this.importH + 7;
         MinecraftClient mcSrv = MinecraftClient.getInstance();
         String curServer = ConfigManager.getCurrentServerAddress(mcSrv);
         String activeCfgName = ConfigManager.INSTANCE.getActiveConfigName();
         String boundCfg = curServer.isEmpty() ? null : ConfigManager.INSTANCE.getBoundConfigForServer(curServer);
         boolean isBoundToActive = !curServer.isEmpty() && activeCfgName.equalsIgnoreCase(boundCfg);
         this.bindSrvX = this.x + pad;
         this.bindSrvY = cy;
         this.bindSrvW = leftW - pad * 2;
         this.bindSrvH = 19;
         boolean bindHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.bindSrvX, this.bindSrvY, this.bindSrvW, this.bindSrvH);
         String bindLabel = curServer.isEmpty()
            ? Lang.tr("Server: Offline")
            : (isBoundToActive ? Lang.tr("Unbind Server") : Lang.tr("Bind to Server"));
         this.drawMiniButton(
            ctx,
            tr,
            this.bindSrvX,
            this.bindSrvY,
            this.bindSrvW,
            this.bindSrvH,
            bindLabel,
            isBoundToActive
               ? GuiRenderUtil.withAlpha(accent, bindHover ? 0.55F : 0.36F)
               : (bindHover ? 1429619285 : 874720056),
            curServer.isEmpty() ? -8549730 : (isBoundToActive ? accent : -854276),
            isBoundToActive ? GuiRenderUtil.withAlpha(accent, 0.8F) : (bindHover ? 2056958156 : 1282243988),
            alpha
         );
         if (this.statusTimer > 0.0F && !this.statusText.isEmpty()) {
            float toastAlpha = Math.min(1.0F, this.statusTimer) * alpha;
            GuiRenderUtil.drawScaledText(
               ctx,
               tr,
               trimToWidth(tr, this.statusText, leftW - pad * 2),
               this.x + pad,
               this.y + this.height - 18,
               0.88F,
               GuiRenderUtil.multiplyAlpha(this.statusColor, toastAlpha),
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
         GuiRenderUtil.drawScaledText(
            ctx,
            tr,
            Lang.tr("Saved Configs") + " (" + this.configs.size() + ")",
            this.listX + pad,
            this.listY + pad,
            0.96F,
            GuiRenderUtil.multiplyAlpha(-854276, alpha),
            false
         );
         this.listInnerY = this.listY + pad + 16;
         this.listInnerH = Math.max(20, this.listY + this.listH - pad - this.listInnerY);
         int rowH = 30;
         int rowGap = 6;
         int contentH = this.configs.size() * (rowH + rowGap);
         float maxScroll = Math.max(0.0F, (float)(contentH - this.listInnerH));
         this.targetScroll = Math.max(0.0F, Math.min(maxScroll, this.targetScroll));
         this.scrollOffset = this.scrollOffset + (this.targetScroll - this.scrollOffset) * Math.min(1.0F, dt * 16.0F);
         ctx.enableScissor(this.listX + 4, this.listInnerY, this.listX + this.listW - 4, this.listInnerY + this.listInnerH);
         String activeName = ConfigManager.INSTANCE.getActiveConfigName();
         int rowW = this.listW - pad * 2;

         for (int i = 0; i < this.configs.size(); i++) {
            String cfg = this.configs.get(i);
            int ry = Math.round(this.listInnerY + i * (rowH + rowGap) - this.scrollOffset);
            if (ry + rowH >= this.listInnerY - 2 && ry <= this.listInnerY + this.listInnerH + 2) {
               boolean isActive = cfg.equalsIgnoreCase(activeName);
               boolean rowHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, this.listX + pad, ry, rowW, rowH);
               int rowBg = rowHover ? -669375952 : -871229664;
               int rowBorder = isActive ? GuiRenderUtil.withAlpha(accent, 0.75F) : (rowHover ? 2056958156 : 1282243988);
               GuiRenderUtil.fillRoundedRect(ctx, this.listX + pad, ry, rowW, rowH, 7, GuiRenderUtil.multiplyAlpha(rowBg, alpha));
               GuiRenderUtil.drawRoundedBorder(ctx, this.listX + pad, ry, rowW, rowH, 7, GuiRenderUtil.multiplyAlpha(rowBorder, alpha));
               if (isActive) {
                  GuiRenderUtil.fillCircle(ctx, this.listX + pad + 9.0F, ry + rowH * 0.5F, 2.8F, GuiRenderUtil.multiplyAlpha(accent, alpha));
               }

               int btnH = 16;
               int btnY = ry + (rowH - btnH) / 2;
               int delW = 30;
               int ovrW = 36;
               int loadW = 36;
               int btnGap = 4;
               boolean canDelete = !"default".equalsIgnoreCase(cfg);
               int delX = this.listX + pad + rowW - 6 - delW;
               int ovrX = delX - btnGap - ovrW;
               int loadX = ovrX - btnGap - loadW;
               int nameX = this.listX + pad + (isActive ? 17 : 10);
               int maxNameW = Math.max(24, loadX - nameX - 6);
               String boundSrv = ConfigManager.INSTANCE.getServerForConfig(cfg);
               if (boundSrv != null && !boundSrv.isEmpty()) {
                  GuiRenderUtil.drawScaledText(
                     ctx, tr, trimToWidth(tr, cfg, maxNameW), nameX, ry + 5.5F, 0.88F, GuiRenderUtil.multiplyAlpha(-854276, alpha), false
                  );
                  GuiRenderUtil.drawScaledText(
                     ctx, tr, trimToWidth(tr, "⚡ " + boundSrv, maxNameW), nameX, ry + 16.5F, 0.68F, GuiRenderUtil.multiplyAlpha(accent, alpha), false
                  );
               } else {
                  GuiRenderUtil.drawScaledText(
                     ctx, tr, trimToWidth(tr, cfg, maxNameW), nameX, ry + (rowH - 8) * 0.5F, 0.92F, GuiRenderUtil.multiplyAlpha(-854276, alpha), false
                  );
               }
               boolean loadHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, loadX, btnY, loadW, btnH);
               this.drawMiniButton(
                  ctx,
                  tr,
                  loadX,
                  btnY,
                  loadW,
                  btnH,
                  Lang.tr("Load"),
                  loadHover ? accent : GuiRenderUtil.withAlpha(accent, 0.25F),
                  loadHover ? GuiRenderUtil.getContrastTextColor(accent) : accent,
                  GuiRenderUtil.withAlpha(accent, 0.65F),
                  alpha
               );
               boolean ovrHover = GuiRenderUtil.isPointInRect(mouseX, mouseY, ovrX, btnY, ovrW, btnH);
               this.drawMiniButton(
                  ctx, tr, ovrX, btnY, ovrW, btnH, Lang.tr("Save"), ovrHover ? 1430738542 : 942158402, -854276, ovrHover ? 2056958156 : 1282243988, alpha
               );
               boolean delHover = canDelete && GuiRenderUtil.isPointInRect(mouseX, mouseY, delX, btnY, delW, btnH);
               this.drawMiniButton(
                  ctx,
                  tr,
                  delX,
                  btnY,
                  delW,
                  btnH,
                  Lang.tr("Del"),
                  canDelete ? (delHover ? -1193719206 : 886655578) : 505555252,
                  canDelete ? (delHover ? -1 : -30570) : -8549730,
                  canDelete ? 1627351160 : 709383270,
                  alpha
               );
            }
         }

         ctx.disableScissor();
      }
   }

   private void drawMiniButton(DrawContext ctx, TextRenderer tr, int bx, int by, int bw, int bh, String label, int bg, int fg, int border, float alpha) {
      int r = bh / 2;
      GuiRenderUtil.fillRoundedRect(ctx, bx, by, bw, bh, r, GuiRenderUtil.multiplyAlpha(bg, alpha));
      GuiRenderUtil.drawRoundedBorder(ctx, bx, by, bw, bh, r, GuiRenderUtil.multiplyAlpha(border, alpha));
      float scale = 0.8F;
      float tw = HudRenderUtil.getScaledTextWidth(tr, label, scale);
      GuiRenderUtil.drawScaledText(
         ctx, tr, label, bx + (bw - tw) * 0.5F, by + (bh - 8.0F * scale) * 0.5F + 0.5F, scale, GuiRenderUtil.multiplyAlpha(fg, alpha), false
      );
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return false;
      } else if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.inputX, this.inputY, this.inputW, this.inputH)) {
         this.inputFocused = true;
         return true;
      } else {
         this.inputFocused = false;
         if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.saveNewX, this.saveNewY, this.saveNewW, this.saveNewH)) {
            this.saveFromInput();
            return true;
         } else if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.saveCurX, this.saveCurY, this.saveCurW, this.saveCurH)) {
            String cur = ConfigManager.INSTANCE.getActiveConfigName();
            if (ConfigManager.INSTANCE.save(cur)) {
               this.setStatus((Lang.isRussian() ? "Сохранено: '" : "Saved '") + cur + "'", ThemeManager.INSTANCE.getAccentColor());
               this.refresh();
            }

            return true;
         } else if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.exportX, this.exportY, this.exportW, this.exportH)) {
            String code = ConfigManager.INSTANCE.exportToShareCode();
            MinecraftClient mc = MinecraftClient.getInstance();
            if (code != null && mc != null && mc.keyboard != null) {
               mc.keyboard.setClipboard(code);
               this.setStatus(Lang.isRussian() ? "Код конфига скопирован!" : "Config code copied!", ThemeManager.INSTANCE.getAccentColor());
            } else {
               this.setStatus(Lang.isRussian() ? "Ошибка экспорта" : "Export failed", -37254);
            }

            return true;
         } else if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.importX, this.importY, this.importW, this.importH)) {
            MinecraftClient mc = MinecraftClient.getInstance();
            String clip = mc != null && mc.keyboard != null ? mc.keyboard.getClipboard() : "";
            if (ConfigManager.INSTANCE.importFromShareCode(clip)) {
               this.setStatus(Lang.isRussian() ? "Конфиг импортирован!" : "Config imported!", -11079512);
               this.refresh();
            } else {
               this.setStatus(Lang.isRussian() ? "В буфере нет FROST3-кода" : "No valid FROST3 code in clipboard", -30570);
            }

            return true;
         } else if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.bindSrvX, this.bindSrvY, this.bindSrvW, this.bindSrvH)) {
            MinecraftClient mc = MinecraftClient.getInstance();
            String srv = ConfigManager.getCurrentServerAddress(mc);
            if (srv.isEmpty()) {
               this.setStatus(Lang.isRussian() ? "Зайдите на сервер для привязки" : "Join a server to bind profile", -30570);
            } else {
               String active = ConfigManager.INSTANCE.getActiveConfigName();
               String curBound = ConfigManager.INSTANCE.getBoundConfigForServer(srv);
               if (active.equalsIgnoreCase(curBound)) {
                  ConfigManager.INSTANCE.unbindServerProfile(srv);
                  this.setStatus((Lang.isRussian() ? "Отвязано от " : "Unbound from ") + srv, -34168);
               } else {
                  ConfigManager.INSTANCE.bindServerProfile(srv, active);
                  this.setStatus((Lang.isRussian() ? "Привязано к " : "Bound to ") + srv, ThemeManager.INSTANCE.getAccentColor());
               }
            }
            return true;
         } else {
            if (GuiRenderUtil.isPointInRect(mouseX, mouseY, this.listX, this.listInnerY, this.listW, this.listInnerH)) {
               int pad = 12;
               int rowH = 30;
               int rowGap = 6;
               int rowW = this.listW - pad * 2;

               for (int i = 0; i < this.configs.size(); i++) {
                  String cfg = this.configs.get(i);
                  int ry = Math.round(this.listInnerY + i * (rowH + rowGap) - this.scrollOffset);
                  if (!(mouseY < ry) && !(mouseY > ry + rowH)) {
                     int btnH = 16;
                     int btnY = ry + (rowH - btnH) / 2;
                     int delW = 30;
                     int ovrW = 36;
                     int loadW = 36;
                     int btnGap = 4;
                     int delX = this.listX + pad + rowW - 6 - delW;
                     int ovrX = delX - btnGap - ovrW;
                     int loadX = ovrX - btnGap - loadW;
                     if (GuiRenderUtil.isPointInRect(mouseX, mouseY, loadX, btnY, loadW, btnH)) {
                        if (ConfigManager.INSTANCE.load(cfg)) {
                           this.setStatus((Lang.isRussian() ? "Загружено: '" : "Loaded '") + cfg + "'", ThemeManager.INSTANCE.getAccentColor());
                           this.refresh();
                        } else {
                           this.setStatus(Lang.isRussian() ? "Ошибка загрузки конфига" : "Failed to load config", -37254);
                        }

                        return true;
                     }

                     if (GuiRenderUtil.isPointInRect(mouseX, mouseY, ovrX, btnY, ovrW, btnH)) {
                        if (ConfigManager.INSTANCE.save(cfg)) {
                           this.setStatus((Lang.isRussian() ? "Перезаписано: '" : "Overwrote '") + cfg + "'", ThemeManager.INSTANCE.getAccentColor());
                           this.refresh();
                        }

                        return true;
                     }

                     if (!"default".equalsIgnoreCase(cfg) && GuiRenderUtil.isPointInRect(mouseX, mouseY, delX, btnY, delW, btnH)) {
                        if (ConfigManager.INSTANCE.delete(cfg)) {
                           this.setStatus((Lang.isRussian() ? "Удалено: '" : "Deleted '") + cfg + "'", -34168);
                           this.refresh();
                        }

                        return true;
                     }
                  }
               }
            }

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
      if (!this.inputFocused) {
         return false;
      } else if (keyCode == 259) {
         if (!this.nameInput.isEmpty()) {
            this.nameInput = this.nameInput.substring(0, this.nameInput.length() - 1);
         }

         return true;
      } else if (keyCode == 257 || keyCode == 335) {
         this.saveFromInput();
         return true;
      } else if (keyCode == 256) {
         this.inputFocused = false;
         return true;
      } else {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (keyCode == 86
            && mc != null
            && mc.getWindow() != null
            && (GLFW.glfwGetKey(mc.getWindow().getHandle(), 341) == 1 || GLFW.glfwGetKey(mc.getWindow().getHandle(), 345) == 1)) {
            String clip = mc.keyboard != null ? mc.keyboard.getClipboard() : "";
            if (clip != null && !clip.isEmpty()) {
               for (int i = 0; i < clip.length() && this.nameInput.length() < 24; i++) {
                  char c = clip.charAt(i);
                  if (Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == ' ') {
                     this.nameInput = this.nameInput + c;
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   public boolean charTyped(char ch) {
      if (!this.inputFocused) {
         return false;
      } else if (this.nameInput.length() >= 24) {
         return true;
      } else if (!Character.isLetterOrDigit(ch) && ch != '_' && ch != '-' && ch != ' ') {
         return false;
      } else {
         this.nameInput = this.nameInput + ch;
         return true;
      }
   }

   private void saveFromInput() {
      String trimmed = this.nameInput.trim();
      if (trimmed.isEmpty()) {
         this.setStatus(Lang.isRussian() ? "Сначала введите имя" : "Enter a config name first", -25994);
      } else {
         if (ConfigManager.INSTANCE.save(trimmed)) {
            this.setStatus((Lang.isRussian() ? "Сохранено: '" : "Saved '") + trimmed + "'", ThemeManager.INSTANCE.getAccentColor());
            this.nameInput = "";
            this.inputFocused = false;
            this.refresh();
         } else {
            this.setStatus(Lang.isRussian() ? "Ошибка сохранения" : "Failed to save config", -37254);
         }
      }
   }

   private void setStatus(String text, int color) {
      this.statusText = text;
      this.statusColor = color;
      this.statusTimer = 2.8F;
   }

   private static String trimToWidth(TextRenderer tr, String s, int maxWidth) {
      return tr.getWidth(s) <= maxWidth ? s : tr.trimToWidth(s, Math.max(8, maxWidth - 6)) + "...";
   }
}
