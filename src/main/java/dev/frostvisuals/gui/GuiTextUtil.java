package dev.frostvisuals.gui;

import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.Lang;
import java.awt.Color;
import net.minecraft.client.font.TextRenderer;

public final class GuiTextUtil {
   private GuiTextUtil() {
   }

   public static String trimToScaledWidth(TextRenderer tr, String text, int maxWidth, float scale) {
      if (text == null || text.isEmpty()) {
         return "";
      } else if (GuiRenderUtil.getScaledTextWidth(tr, text, scale) <= maxWidth) {
         return text;
      } else {
         String ellipsis = "...";
         float ellipsisW = GuiRenderUtil.getScaledTextWidth(tr, ellipsis, scale);
         float targetW = Math.max(4.0F, maxWidth - ellipsisW);
         int lo = 0;
         int hi = text.length();
         while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (GuiRenderUtil.getScaledTextWidth(tr, text.substring(0, mid), scale) <= targetW) {
               lo = mid;
            } else {
               hi = mid - 1;
            }
         }
         return lo <= 0 ? ellipsis : text.substring(0, lo) + ellipsis;
      }
   }

   public static String extractFileName(String path) {
      if (path == null) {
         return "";
      } else {
         int slash = Math.max(path.lastIndexOf(47), path.lastIndexOf(92));
         return slash >= 0 && slash + 1 < path.length() ? path.substring(slash + 1) : path;
      }
   }

   public static float extractHue(int argb) {
      int r = argb >>> 16 & 0xFF;
      int g = argb >>> 8 & 0xFF;
      int b = argb & 0xFF;
      float[] hsb = Color.RGBtoHSB(r, g, b, null);
      return hsb[0];
   }

   public static String getKeyName(int code) {
      if (!KeybindManager.isValidCode(code)) {
         return Lang.isRussian() ? "Нет" : "None";
      } else if (KeybindManager.isMouseCode(code)) {
         int btn = KeybindManager.toMouseButton(code);

         return switch (btn) {
            case 0 -> "LMB";
            case 1 -> "RMB";
            case 2 -> "MMB";
            case 3 -> "MB4";
            case 4 -> "MB5";
            default -> "MB" + (btn + 1);
         };
      } else if (code >= 65 && code <= 90) {
         return String.valueOf((char)(65 + (code - 65)));
      } else if (code >= 48 && code <= 57) {
         return String.valueOf((char)(48 + (code - 48)));
      } else if (code >= 290 && code <= 301) {
         return "F" + (code - 290 + 1);
      } else if (code >= 320 && code <= 329) {
         return "NUM" + (code - 320);
      } else {
         return switch (code) {
            case 32 -> "SPACE";
            case 39 -> "'";
            case 44 -> ",";
            case 45 -> "-";
            case 46 -> ".";
            case 47 -> "/";
            case 59 -> ";";
            case 61 -> "=";
            case 91 -> "[";
            case 92 -> "\\";
            case 93 -> "]";
            case 96 -> "~";
            case 257, 335 -> "ENTER";
            case 258 -> "TAB";
            case 260 -> "INS";
            case 262 -> "RIGHT";
            case 263 -> "LEFT";
            case 264 -> "DOWN";
            case 265 -> "UP";
            case 266 -> "PGUP";
            case 267 -> "PGDN";
            case 268 -> "HOME";
            case 269 -> "END";
            case 280 -> "CAPS";
            case 340 -> "LSHIFT";
            case 341 -> "LCTRL";
            case 342 -> "LALT";
            case 344 -> "RSHIFT";
            case 345 -> "RCTRL";
            case 346 -> "RALT";
            default -> "KEY " + code;
         };
      }
   }
}
