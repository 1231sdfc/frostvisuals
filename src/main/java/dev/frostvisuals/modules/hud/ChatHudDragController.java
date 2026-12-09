package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.ModuleManager;
import dev.frostvisuals.core.ThemeManager;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

public final class ChatHudDragController {
   private static HudModule draggedModule = null;
   private static float dragOffsetX = 0.0F;
   private static float dragOffsetY = 0.0F;

   private ChatHudDragController() {
   }

   public static boolean onChatMouseClicked(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return false;
      } else {
         List<Module> modules = ModuleManager.INSTANCE.getModules();

         for (int i = modules.size() - 1; i >= 0; i--) {
            Module m = modules.get(i);
            if (m instanceof HudModule hud && hud.isEnabled() && hud.isDraggable()) {
               float hx = hud.getHudX();
               float hy = hud.getHudY();
               float hw = Math.max(24.0F, hud.getScaledWidth());
               float hh = Math.max(14.0F, hud.getScaledHeight());
               if (mouseX >= hx - 2.0F && mouseX <= hx + hw + 2.0F && mouseY >= hy - 2.0F && mouseY <= hy + hh + 2.0F) {
                  draggedModule = hud;
                  dragOffsetX = (float)mouseX - hx;
                  dragOffsetY = (float)mouseY - hy;
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static void onChatRender(DrawContext ctx, int mouseX, int mouseY, int screenWidth, int screenHeight) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.getWindow() != null) {
         boolean leftDown = GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), 0) == 1;
         if (draggedModule != null) {
            if (leftDown && draggedModule.isEnabled()) {
               float newX = mouseX - dragOffsetX;
               float newY = mouseY - dragOffsetY;
               float hw = Math.max(24.0F, draggedModule.getScaledWidth());
               float hh = Math.max(14.0F, draggedModule.getScaledHeight());
               float centerX = (screenWidth - hw) * 0.5F;
               float centerY = (screenHeight - hh) * 0.5F;
               boolean snappedX = Math.abs(newX - centerX) <= 5.0F;
               boolean snappedY = Math.abs(newY - centerY) <= 5.0F;
               if (snappedX) {
                  newX = centerX;
               }

               if (snappedY) {
                  newY = centerY;
               }

               draggedModule.setHudX(newX);
               draggedModule.setHudY(newY);
               draggedModule.clampToScreen(screenWidth, screenHeight);
               int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
               if (snappedX) {
                  int cx = screenWidth / 2;
                  ctx.fill(cx, 0, cx + 1, screenHeight, HudRenderUtil.withAlpha(accent, 0.35F));
               }

               if (snappedY) {
                  int cy = screenHeight / 2;
                  ctx.fill(0, cy, screenWidth, cy + 1, HudRenderUtil.withAlpha(accent, 0.35F));
               }
            } else {
               finishDrag();
            }
         }

         int accentx = ThemeManager.INSTANCE.getSmoothAccentColor();
         TextRenderer tr = mc.textRenderer;
         List<Module> modules = ModuleManager.INSTANCE.getModules();

         for (int i = 0; i < modules.size(); i++) {
            Module m = modules.get(i);
            if (m instanceof HudModule hud && hud.isEnabled() && hud.isDraggable()) {
               float hx = hud.getHudX();
               float hy = hud.getHudY();
               float hwx = Math.max(24.0F, hud.getScaledWidth());
               float hhx = Math.max(14.0F, hud.getScaledHeight());
               boolean isDragged = hud == draggedModule;
               boolean isHovered = isDragged || mouseX >= hx - 2.0F && mouseX <= hx + hwx + 2.0F && mouseY >= hy - 2.0F && mouseY <= hy + hhx + 2.0F;
               if (!isHovered && !isDragged) {
                  HudRenderUtil.drawRoundedOutline(ctx, hx - 1.0F, hy - 1.0F, hwx + 2.0F, hhx + 2.0F, 6.0F, HudRenderUtil.withAlpha(accentx, 0.2F));
               } else {
                  int borderCol = HudRenderUtil.withAlpha(isDragged ? accentx : -1641217, isDragged ? 0.92F : 0.62F);
                  HudRenderUtil.drawRoundedOutline(ctx, hx - 2.0F, hy - 2.0F, hwx + 4.0F, hhx + 4.0F, 6.0F, borderCol);
                  String tag = hud.getName() + " (" + Math.round(hx) + ", " + Math.round(hy) + ")";
                  int tw = tr.getWidth(tag);
                  int tx = Math.max(4, Math.min(screenWidth - tw - 8, Math.round(hx)));
                  int ty = hy >= 16.0F ? Math.round(hy - 13.0F) : Math.round(hy + hhx + 4.0F);
                  ctx.fill(tx - 3, ty - 1, tx + tw + 3, ty + 10, -871624424);
                  ctx.drawText(tr, tag, tx, ty + 1, isDragged ? accentx : -1379329, false);
               }
            }
         }
      }
   }

   public static void finishDrag() {
      if (draggedModule != null) {
         draggedModule = null;
         ConfigManager.INSTANCE.markDirty();
         ConfigManager.INSTANCE.saveDefault();
      }
   }

   public static void cancelDrag() {
      finishDrag();
   }
}
