package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.ModuleManager;
import dev.frostvisuals.core.ThemeManager;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public class HudEditorScreen extends Screen {
   private static final float SNAP_THRESHOLD = 5.0F;
   private static final int GRID_STEP = 8;
   private static final float HANDLE_RADIUS = 5.5F;
   private final Screen parent;
   private HudModule draggingModule = null;
   private HudModule resizingModule = null;
   private HudModule selectedModule = null;
   private float dragOffsetX = 0.0F;
   private float dragOffsetY = 0.0F;
   private float resizeStartX = 0.0F;
   private float resizeStartY = 0.0F;
   private float resizeStartScale = 1.0F;
   private boolean snapEnabled = true;
   private Float activeGuideX = null;
   private Float activeGuideY = null;
   private float snapBtnX;
   private float snapBtnY;
   private float snapBtnW;
   private float snapBtnH;
   private float centerBtnX;
   private float centerBtnY;
   private float centerBtnW;
   private float centerBtnH;
   private float resetBtnX;
   private float resetBtnY;
   private float resetBtnW;
   private float resetBtnH;
   private float doneBtnX;
   private float doneBtnY;
   private float doneBtnW;
   private float doneBtnH;
   private float undoBtnX;
   private float undoBtnY;
   private float undoBtnW;
   private float undoBtnH;
   private final List<HudModule> hudModulesCache = new ArrayList<>(16);
   private final Deque<Map<HudModule, HudSnapshot>> undoStack = new ArrayDeque<>(32);
   private final Deque<Map<HudModule, HudSnapshot>> redoStack = new ArrayDeque<>(32);

   public HudEditorScreen() {
      this(null);
   }

   public HudEditorScreen(Screen parent) {
      super(Text.literal("FrostVisuals HUD Editor"));
      this.parent = parent;
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   @Override
   public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      context.fill(0, 0, this.width, this.height, 1644694546);
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      ThemeManager.INSTANCE.tickAnimation(Math.min(0.05F, deltaTicks * 0.05F));
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      TextRenderer tr = this.textRenderer;
      if (this.draggingModule != null) {
         this.drawAlignmentGrid(context, accent);
      }

      List<HudModule> modules = this.getHudModules();
      HudModule hovered = findHoveredModule(modules, mouseX, mouseY);

      for (HudModule mod : modules) {
         if (mod.isEnabled()) {
            mod.clampToScreen(this.width, this.height);
            mod.renderPositioned(context, deltaTicks, true);
            if (mod.isDraggable()) {
               boolean isDrag = mod == this.draggingModule;
               boolean isResize = mod == this.resizingModule;
               boolean isHover = mod == hovered || mod == this.selectedModule;
               if (isDrag || isResize || isHover) {
                  float mx = mod.getHudX();
                  float my = mod.getHudY();
                  float mw = mod.getScaledWidth();
                  float mh = mod.getScaledHeight();
                  int outlineColor = !isDrag && !isResize ? HudRenderUtil.withAlpha(accent, 0.72F) : accent;
                  HudRenderUtil.drawRoundedOutline(context, mx - 2.0F, my - 2.0F, mw + 4.0F, mh + 4.0F, 6.0F, outlineColor);
                  float hx = mx + mw + 1.0F;
                  float hy = my + mh + 1.0F;
                  boolean handleHover = isResize || isPointNearResizeHandle(mod, mouseX, mouseY);
                  float knobSize = handleHover ? 8.0F : 6.0F;
                  HudRenderUtil.drawRoundedRect(
                     context, hx - knobSize * 0.5F, hy - knobSize * 0.5F, knobSize, knobSize, knobSize * 0.5F, handleHover ? -1 : accent
                  );
                  HudRenderUtil.drawRoundedOutline(context, hx - knobSize * 0.5F, hy - knobSize * 0.5F, knobSize, knobSize, knobSize * 0.5F, -536211432);
                  String tag = Lang.moduleName(mod)
                     + "  "
                     + String.format(Locale.ROOT, "%.2fx", mod.getHudScale())
                     + "  ("
                     + Math.round(mx)
                     + ", "
                     + Math.round(my)
                     + ")";
                  float tagW = HudRenderUtil.getTextWidth(tr, tag) + 10.0F;
                  float tagX = Math.max(4.0F, Math.min(this.width - tagW - 4.0F, mx));
                  float tagY = my > 22.0F ? my - 17.0F : my + mh + 6.0F;
                  HudRenderUtil.drawRoundedRect(context, tagX, tagY, tagW, 13.0F, 4.0F, -552791526);
                  HudRenderUtil.drawRoundedOutline(context, tagX, tagY, tagW, 13.0F, 4.0F, HudRenderUtil.withAlpha(accent, 0.55F));
                  HudRenderUtil.drawText(context, tr, tag, tagX + 5.0F, tagY + 2.5F, -722689, false);
               }
            }
         }
      }

      if (this.draggingModule != null) {
         if (this.activeGuideX != null) {
            int gx = Math.round(this.activeGuideX);
            context.fill(gx, 0, gx + 1, this.height, HudRenderUtil.withAlpha(accent, 0.75F));
         }

         if (this.activeGuideY != null) {
            int gy = Math.round(this.activeGuideY);
            context.fill(0, gy, this.width, gy + 1, HudRenderUtil.withAlpha(accent, 0.75F));
         }
      }

      this.renderTopToolbar(context, tr, mouseX, mouseY, accent);
      dev.frostvisuals.gui.SmoothBatcher.flush(context);
   }

   private void drawAlignmentGrid(DrawContext context, int accent) {
      int gridColor = 278967500;

      for (int gx = 32; gx < this.width; gx += 32) {
         dev.frostvisuals.gui.SmoothShapeRenderer.fillSolid(context, gx, 0, 1, this.height, gridColor);
      }

      for (int gy = 32; gy < this.height; gy += 32) {
         dev.frostvisuals.gui.SmoothShapeRenderer.fillSolid(context, 0, gy, this.width, 1, gridColor);
      }

      int cx = this.width / 2;
      int cy = this.height / 2;
      int centerColor = HudRenderUtil.withAlpha(accent, 0.22F);
      dev.frostvisuals.gui.SmoothShapeRenderer.fillSolid(context, cx, 0, 1, this.height, centerColor);
      dev.frostvisuals.gui.SmoothShapeRenderer.fillSolid(context, 0, cy, this.width, 1, centerColor);
   }

   private void renderTopToolbar(DrawContext context, TextRenderer tr, int mouseX, int mouseY, int accent) {
      boolean ru = Lang.isRussian();
      String title = ru ? "Редактор HUD" : "HUD Editor";
      String hint = ru ? "Тяни — двигать  •  Угол/колёсико — размер  •  Стрелки — 1px" : "Drag — move  •  Corner/Scroll — resize  •  Arrows — 1px";
      String snapLbl = ru ? (this.snapEnabled ? "Сетка: ВКЛ" : "Сетка: ВЫКЛ") : (this.snapEnabled ? "Snap: ON" : "Snap: OFF");
      String undoLbl = ru ? "Отмена" : "Undo";
      String centerLbl = ru ? "Центр X" : "Center X";
      String resetLbl = ru ? "Сброс" : "Reset All";
      String doneLbl = ru ? "Готово" : "Done";
      float titleW = HudRenderUtil.getTextWidth(tr, title);
      float hintW = HudRenderUtil.getTextWidth(tr, hint);
      this.snapBtnW = HudRenderUtil.getTextWidth(tr, snapLbl) + 14.0F;
      this.undoBtnW = HudRenderUtil.getTextWidth(tr, undoLbl) + 12.0F;
      this.centerBtnW = HudRenderUtil.getTextWidth(tr, centerLbl) + 12.0F;
      this.resetBtnW = HudRenderUtil.getTextWidth(tr, resetLbl) + 14.0F;
      this.doneBtnW = HudRenderUtil.getTextWidth(tr, doneLbl) + 18.0F;
      float btnH = 16.0F;
      float buttonsTotal = this.snapBtnW + 5.0F + this.undoBtnW + 5.0F + this.centerBtnW + 5.0F + this.resetBtnW + 5.0F + this.doneBtnW;
      float barW = 14.0F + titleW + 12.0F + hintW + 14.0F + buttonsTotal + 10.0F;
      barW = Math.min(this.width - 16.0F, barW);
      float barH = 26.0F;
      float barX = (this.width - barW) * 0.5F;
      float barY = 8.0F;
      HudRenderUtil.drawFrostedPanel(context, barX, barY, barW, barH, 8.0F, accent, 0.96F);
      float textY = barY + (barH - 8.0F) * 0.5F;
      HudRenderUtil.drawText(context, tr, title, barX + 12.0F, textY, accent, true);
      float hintX = barX + 12.0F + titleW + 10.0F;
      if (hintX + hintW + buttonsTotal + 24.0F < barX + barW) {
         HudRenderUtil.drawText(context, tr, hint, hintX, textY, -6641476, false);
      }

      float rightCursor = barX + barW - 8.0F;
      this.doneBtnX = rightCursor - this.doneBtnW;
      this.doneBtnY = barY + 5.0F;
      this.doneBtnH = btnH;
      this.resetBtnX = this.doneBtnX - 5.0F - this.resetBtnW;
      this.resetBtnY = barY + 5.0F;
      this.resetBtnH = btnH;
      this.centerBtnX = this.resetBtnX - 5.0F - this.centerBtnW;
      this.centerBtnY = barY + 5.0F;
      this.centerBtnH = btnH;
      this.undoBtnX = this.centerBtnX - 5.0F - this.undoBtnW;
      this.undoBtnY = barY + 5.0F;
      this.undoBtnH = btnH;
      this.snapBtnX = this.undoBtnX - 5.0F - this.snapBtnW;
      this.snapBtnY = barY + 5.0F;
      this.snapBtnH = btnH;
      this.drawPillButton(
         context,
         tr,
         this.snapBtnX,
         this.snapBtnY,
         this.snapBtnW,
         this.snapBtnH,
         snapLbl,
         isHovered(mouseX, mouseY, this.snapBtnX, this.snapBtnY, this.snapBtnW, this.snapBtnH),
         this.snapEnabled,
         accent
      );
      this.drawPillButton(
         context,
         tr,
         this.undoBtnX,
         this.undoBtnY,
         this.undoBtnW,
         this.undoBtnH,
         undoLbl,
         isHovered(mouseX, mouseY, this.undoBtnX, this.undoBtnY, this.undoBtnW, this.undoBtnH),
         !this.undoStack.isEmpty(),
         accent
      );
      this.drawPillButton(
         context,
         tr,
         this.centerBtnX,
         this.centerBtnY,
         this.centerBtnW,
         this.centerBtnH,
         centerLbl,
         isHovered(mouseX, mouseY, this.centerBtnX, this.centerBtnY, this.centerBtnW, this.centerBtnH),
         this.selectedModule != null,
         accent
      );
      this.drawPillButton(
         context,
         tr,
         this.resetBtnX,
         this.resetBtnY,
         this.resetBtnW,
         this.resetBtnH,
         resetLbl,
         isHovered(mouseX, mouseY, this.resetBtnX, this.resetBtnY, this.resetBtnW, this.resetBtnH),
         false,
         accent
      );
      this.drawPillButton(
         context,
         tr,
         this.doneBtnX,
         this.doneBtnY,
         this.doneBtnW,
         this.doneBtnH,
         doneLbl,
         isHovered(mouseX, mouseY, this.doneBtnX, this.doneBtnY, this.doneBtnW, this.doneBtnH),
         true,
         accent
      );
   }

   private void drawPillButton(
      DrawContext context, TextRenderer tr, float x, float y, float w, float h, String label, boolean hovered, boolean active, int accent
   ) {
      int bg = active ? HudRenderUtil.withAlpha(accent, hovered ? 0.92F : 0.78F) : (hovered ? -584963528 : -870966234);
      int border = active ? accent : (hovered ? HudRenderUtil.withAlpha(accent, 0.75F) : 1151382732);
      int textColor = active ? -16117736 : -722689;
      HudRenderUtil.drawRoundedRect(context, x, y, w, h, 5.0F, bg);
      HudRenderUtil.drawRoundedOutline(context, x, y, w, h, 5.0F, border);
      float tw = HudRenderUtil.getTextWidth(tr, label);
      HudRenderUtil.drawText(context, tr, label, x + (w - tw) * 0.5F, y + (h - 8.0F) * 0.5F, textColor, !active);
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      int button = click.button();
      if (button == 0) {
         if (isHovered(mx, my, this.snapBtnX, this.snapBtnY, this.snapBtnW, this.snapBtnH)) {
            this.snapEnabled = !this.snapEnabled;
            return true;
         }

         if (isHovered(mx, my, this.undoBtnX, this.undoBtnY, this.undoBtnW, this.undoBtnH)) {
            this.performUndo();
            return true;
         }

         if (isHovered(mx, my, this.centerBtnX, this.centerBtnY, this.centerBtnW, this.centerBtnH)) {
            if (this.selectedModule != null && this.selectedModule.isDraggable()) {
               this.pushUndoSnapshot();
               this.selectedModule.setHudX((this.width - this.selectedModule.getScaledWidth()) * 0.5F);
               this.selectedModule.clampToScreen(this.width, this.height);
               ConfigManager.INSTANCE.saveDefault();
            }

            return true;
         }

         if (isHovered(mx, my, this.resetBtnX, this.resetBtnY, this.resetBtnW, this.resetBtnH)) {
            this.pushUndoSnapshot();
            for (HudModule mod : this.getHudModules()) {
               mod.resetPosition();
            }

            ConfigManager.INSTANCE.saveDefault();
            return true;
         }

         if (isHovered(mx, my, this.doneBtnX, this.doneBtnY, this.doneBtnW, this.doneBtnH)) {
            this.close();
            return true;
         }

         List<HudModule> mods = this.getHudModules();

         for (int i = mods.size() - 1; i >= 0; i--) {
            HudModule mod = mods.get(i);
            if (mod.isEnabled() && mod.isDraggable() && isPointNearResizeHandle(mod, mx, my)) {
               this.pushUndoSnapshot();
               this.selectedModule = mod;
               this.resizingModule = mod;
               this.draggingModule = null;
               this.resizeStartX = (float)mx;
               this.resizeStartY = (float)my;
               this.resizeStartScale = mod.getHudScale();
               return true;
            }
         }
      }

      HudModule hovered = findHoveredModule(this.getHudModules(), mx, my);
      if (hovered != null) {
         this.selectedModule = hovered;
         if (button == 0) {
            this.pushUndoSnapshot();
            this.draggingModule = hovered;
            this.resizingModule = null;
            this.dragOffsetX = (float)mx - hovered.getHudX();
            this.dragOffsetY = (float)my - hovered.getHudY();
            return true;
         }

         if (button == 1) {
            this.pushUndoSnapshot();
            hovered.resetPosition();
            hovered.clampToScreen(this.width, this.height);
            ConfigManager.INSTANCE.markDirty();
            return true;
         }
      } else {
         this.selectedModule = null;
      }

      return super.mouseClicked(click, doubled);
   }

   @Override
   public boolean mouseDragged(Click click, double offsetX, double offsetY) {
      if (this.resizingModule != null && click.button() == 0) {
         float dx = (float)click.x() - this.resizeStartX;
         float dy = (float)click.y() - this.resizeStartY;
         float baseDiag = Math.max(24.0F, (float)Math.hypot(this.resizingModule.getWidth(), this.resizingModule.getHeight()));
         float deltaProj = (dx + dy) * 0.75F;
         float targetScale = this.resizeStartScale + deltaProj / baseDiag;
         this.resizingModule.setHudScale(targetScale);
         this.resizingModule.clampToScreen(this.width, this.height);
         ConfigManager.INSTANCE.markDirty();
         return true;
      } else if (this.draggingModule != null && click.button() == 0) {
         float rawX = (float)click.x() - this.dragOffsetX;
         float rawY = (float)click.y() - this.dragOffsetY;
         float mw = this.draggingModule.getScaledWidth();
         float mh = this.draggingModule.getScaledHeight();
         rawX = Math.max(0.0F, Math.min(this.width - mw, rawX));
         rawY = Math.max(0.0F, Math.min(this.height - mh, rawY));
         this.activeGuideX = null;
         this.activeGuideY = null;
         if (this.snapEnabled) {
            float screenCenterX = this.width * 0.5F;
            float screenCenterY = this.height * 0.5F;
            float widgetCenterX = rawX + mw * 0.5F;
            float widgetCenterY = rawY + mh * 0.5F;
            boolean snappedX = false;
            boolean snappedY = false;
            if (Math.abs(widgetCenterX - screenCenterX) <= 5.0F) {
               rawX = screenCenterX - mw * 0.5F;
               this.activeGuideX = screenCenterX;
               snappedX = true;
            }

            if (Math.abs(widgetCenterY - screenCenterY) <= 5.0F) {
               rawY = screenCenterY - mh * 0.5F;
               this.activeGuideY = screenCenterY;
               snappedY = true;
            }

            for (HudModule other : this.getHudModules()) {
               if (other != this.draggingModule && other.isEnabled() && other.isDraggable()) {
                  float ox = other.getHudX();
                  float oy = other.getHudY();
                  float ow = other.getScaledWidth();
                  float oh = other.getScaledHeight();
                  if (!snappedX) {
                     if (Math.abs(rawX - ox) <= 5.0F) {
                        rawX = ox;
                        this.activeGuideX = ox;
                        snappedX = true;
                     } else if (Math.abs(rawX + mw - (ox + ow)) <= 5.0F) {
                        rawX = ox + ow - mw;
                        this.activeGuideX = ox + ow;
                        snappedX = true;
                     }
                  }

                  if (!snappedY) {
                     if (Math.abs(rawY - oy) <= 5.0F) {
                        rawY = oy;
                        this.activeGuideY = oy;
                        snappedY = true;
                     } else if (Math.abs(rawY + mh - (oy + oh)) <= 5.0F) {
                        rawY = oy + oh - mh;
                        this.activeGuideY = oy + oh;
                        snappedY = true;
                     }
                  }
               }
            }

            if (!snappedX) {
               rawX = Math.round(rawX / 8.0F) * 8.0F;
            }

            if (!snappedY) {
               rawY = Math.round(rawY / 8.0F) * 8.0F;
            }
         }

         this.draggingModule.setHudX(rawX);
         this.draggingModule.setHudY(rawY);
         this.draggingModule.clampToScreen(this.width, this.height);
         ConfigManager.INSTANCE.markDirty();
         return true;
      } else {
         return super.mouseDragged(click, offsetX, offsetY);
      }
   }

   @Override
   public boolean mouseReleased(Click click) {
      if (click.button() != 0 || this.draggingModule == null && this.resizingModule == null) {
         return super.mouseReleased(click);
      } else {
         this.draggingModule = null;
         this.resizingModule = null;
         this.activeGuideX = null;
         this.activeGuideY = null;
         ConfigManager.INSTANCE.saveDefault();
         return true;
      }
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      HudModule target = findHoveredModule(this.getHudModules(), mouseX, mouseY);
      if (target == null) {
         target = this.selectedModule;
      }

      if (target != null && target.isDraggable()) {
         float deltaScale = (float)verticalAmount * 0.05F;
         target.setHudScale(target.getHudScale() + deltaScale);
         target.clampToScreen(this.width, this.height);
         ConfigManager.INSTANCE.markDirty();
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
      }
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      if (input.key() == 256) {
         this.close();
         return true;
      } else if ((input.modifiers() & 2) != 0 && input.key() == 90) {
         this.performUndo();
         return true;
      } else if ((input.modifiers() & 2) != 0 && input.key() == 89) {
         this.performRedo();
         return true;
      } else {
         if (this.selectedModule != null && this.selectedModule.isDraggable()) {
            float step = (input.modifiers() & 1) != 0 ? 5.0F : 1.0F;
            boolean moved = false;
            if (input.key() == 263) {
               this.pushUndoSnapshot();
               this.selectedModule.setHudX(this.selectedModule.getHudX() - step);
               moved = true;
            } else if (input.key() == 262) {
               this.pushUndoSnapshot();
               this.selectedModule.setHudX(this.selectedModule.getHudX() + step);
               moved = true;
            } else if (input.key() == 265) {
               this.pushUndoSnapshot();
               this.selectedModule.setHudY(this.selectedModule.getHudY() - step);
               moved = true;
            } else if (input.key() == 264) {
               this.pushUndoSnapshot();
               this.selectedModule.setHudY(this.selectedModule.getHudY() + step);
               moved = true;
            }

            if (moved) {
               this.selectedModule.clampToScreen(this.width, this.height);
               ConfigManager.INSTANCE.markDirty();
               return true;
            }
         }

         return super.keyPressed(input);
      }
   }

   private Map<HudModule, HudSnapshot> captureSnapshot() {
      Map<HudModule, HudSnapshot> snap = new HashMap<>();
      for (HudModule m : this.getHudModules()) {
         snap.put(m, new HudSnapshot(m.getHudX(), m.getHudY(), m.getHudScale()));
      }
      return snap;
   }

   private void applySnapshot(Map<HudModule, HudSnapshot> snap) {
      for (Map.Entry<HudModule, HudSnapshot> e : snap.entrySet()) {
         HudModule m = e.getKey();
         HudSnapshot s = e.getValue();
         m.setHudScale(s.scale);
         m.setHudX(s.x);
         m.setHudY(s.y);
         m.clampToScreen(this.width, this.height);
      }
      ConfigManager.INSTANCE.saveDefault();
   }

   private void pushUndoSnapshot() {
      this.undoStack.push(this.captureSnapshot());
      while (this.undoStack.size() > 30) {
         this.undoStack.removeLast();
      }
      this.redoStack.clear();
   }

   private void performUndo() {
      if (!this.undoStack.isEmpty()) {
         this.redoStack.push(this.captureSnapshot());
         this.applySnapshot(this.undoStack.pop());
      }
   }

   private void performRedo() {
      if (!this.redoStack.isEmpty()) {
         this.undoStack.push(this.captureSnapshot());
         this.applySnapshot(this.redoStack.pop());
      }
   }

   private record HudSnapshot(float x, float y, float scale) {
   }

   @Override
   public void close() {
      ConfigManager.INSTANCE.saveIfDirty();
      MinecraftClient mc = this.client != null ? this.client : MinecraftClient.getInstance();
      if (this.parent != null && mc != null) {
         mc.setScreen(this.parent);
      } else {
         super.close();
      }
   }

   private static boolean isPointNearResizeHandle(HudModule mod, double mx, double my) {
      float hx = mod.getHudX() + mod.getScaledWidth() + 1.0F;
      float hy = mod.getHudY() + mod.getScaledHeight() + 1.0F;
      return Math.abs(mx - hx) <= 7.5 && Math.abs(my - hy) <= 7.5;
   }

   private List<HudModule> getHudModules() {
      this.hudModulesCache.clear();

      for (Module m : ModuleManager.INSTANCE.getModules()) {
         if (m instanceof HudModule hm) {
            this.hudModulesCache.add(hm);
         }
      }

      return this.hudModulesCache;
   }

   private static HudModule findHoveredModule(List<HudModule> modules, double mouseX, double mouseY) {
      for (int i = modules.size() - 1; i >= 0; i--) {
         HudModule mod = modules.get(i);
         if (mod.isEnabled() && mod.isDraggable()) {
            float x = mod.getHudX();
            float y = mod.getHudY();
            float w = mod.getScaledWidth();
            float h = mod.getScaledHeight();
            if (mouseX >= x - 2.0F && mouseX <= x + w + 2.0F && mouseY >= y - 2.0F && mouseY <= y + h + 2.0F) {
               return mod;
            }
         }
      }

      return null;
   }

   private static boolean isHovered(double mx, double my, float x, float y, float w, float h) {
      return mx >= x && mx <= x + w && my >= y && my <= y + h;
   }
}
