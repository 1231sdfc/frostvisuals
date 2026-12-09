package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.KeybindSetting;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.hud.HudRenderUtil;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public class QuickSwapModule extends Module {
   public static QuickSwapModule INSTANCE;
   private static final int OFFHAND_HANDLER_SLOT = 45;
   private static final long SWAP_COOLDOWN_MS = 120L;
   private static final List<String> ITEM_OPTIONS = List.of("Totem", "Gapple", "Head", "Shield", "Pearl", "Firework", "XP", "Crystal", "Chorus", "None");
   public final KeybindSetting swapKey = this.addSetting(
      new KeybindSetting("Swap Key", "Hotkey inside Quick Swap settings that immediately swaps your offhand item", 86)
   );
   public final ModeSetting slot1 = this.addSetting(new ModeSetting("Item 1", "First offhand cycle item", "Totem", ITEM_OPTIONS));
   public final ModeSetting slot2 = this.addSetting(new ModeSetting("Item 2", "Second offhand cycle item", "Head", ITEM_OPTIONS));
   public final ModeSetting slot3 = this.addSetting(new ModeSetting("Item 3", "Optional third offhand cycle item", "Gapple", ITEM_OPTIONS));
   public final BooleanSetting searchMainInventory = this.addSetting(
      new BooleanSetting("Main Inventory", "Also pulls items stored inside your main inventory (not on hotbar 1-9)", true)
   );
   public final ModeSetting swapMethod = this.addSetting(
      new ModeSetting(
         "Swap Method",
         "Pickup works reliably for main inventory slots; F-Swap uses single swap packet",
         "Inventory Pickup",
         List.of("Inventory Pickup", "Vanilla F-Swap")
      )
   );
   public final BooleanSetting showToast = this.addSetting(new BooleanSetting("Swap Toast", "Shows a sleek HUD indicator when you swap offhand item", true));
   public final ActionSetting swapNowBtn = this.addSetting(new ActionSetting("Test Swap", "Swap Offhand Now", () -> this.performSwap(false)));
   private int cycleIndex = 0;
   private long lastSwapMs = 0L;
   private String toastText = "";
   private ItemStack toastIcon = ItemStack.EMPTY;
   private long toastStartMs = 0L;

   public QuickSwapModule() {
      super("Quick Swap", "Manual hotkey (V) to cycle 2-3 chosen items into your offhand", Category.VISUALS, false);
      INSTANCE = this;
      KeybindManager.INSTANCE.registerAction(this.swapKey, this::isEnabled, this::triggerManualSwap);
   }

   public void triggerManualSwap() {
      this.performSwap(true);
   }

   private void performSwap(boolean fromKeybind) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null && mc.player != null && mc.interactionManager != null) {
            if (!fromKeybind || mc.currentScreen == null) {
               long now = System.currentTimeMillis();
               if (now - this.lastSwapMs >= 120L) {
                  this.lastSwapMs = now;
                  String[] configured = new String[]{this.slot1.getValue(), this.slot2.getValue(), this.slot3.getValue()};
                  ItemStack offhand = mc.player.getOffHandStack();
                  boolean includeMain = this.searchMainInventory.isEnabled();
                  boolean usePickup = !"Vanilla F-Swap".equalsIgnoreCase(this.swapMethod.getValue());

                  for (int attempt = 0; attempt < 3; attempt++) {
                     int idx = (this.cycleIndex + attempt) % 3;
                     String target = configured[idx];
                     if (!"None".equalsIgnoreCase(target) && !matchesOption(offhand, target)) {
                        int invSlot = findInInventory(mc.player.getInventory(), target, includeMain);
                        if (invSlot >= 0) {
                           int handlerSlot = invSlot < 9 ? invSlot + 36 : invSlot;
                           ItemStack swappedStack = mc.player.getInventory().getStack(invSlot).copy();
                           int syncId = mc.player.playerScreenHandler.syncId;
                           if (usePickup) {
                              boolean hadOffhand = !offhand.isEmpty();
                              mc.interactionManager.clickSlot(syncId, handlerSlot, 0, SlotActionType.PICKUP, mc.player);
                              mc.interactionManager.clickSlot(syncId, 45, 0, SlotActionType.PICKUP, mc.player);
                              if (hadOffhand || !mc.player.playerScreenHandler.getCursorStack().isEmpty()) {
                                 mc.interactionManager.clickSlot(syncId, handlerSlot, 0, SlotActionType.PICKUP, mc.player);
                              }
                           } else {
                              mc.interactionManager.clickSlot(syncId, handlerSlot, 40, SlotActionType.SWAP, mc.player);
                           }

                           this.cycleIndex = (idx + 1) % 3;
                           String prefix = Lang.isRussian() ? "Вторая рука → " : "Offhand → ";
                           this.toastText = prefix + swappedStack.getName().getString();
                           this.toastIcon = swappedStack;
                           this.toastStartMs = System.currentTimeMillis();
                           return;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public void renderToast(DrawContext ctx) {
      if (this.isEnabled() && this.showToast.isEnabled() && this.toastStartMs != 0L) {
         long elapsed = System.currentTimeMillis() - this.toastStartMs;
         long totalMs = 1550L;
         if (elapsed >= 0L && elapsed < totalMs) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && !mc.options.hudHidden) {
               float t = (float)elapsed / (float)totalMs;
               float inProg = Math.min(1.0F, t / 0.16F);
               float outProg = t > 0.74F ? Math.max(0.0F, (1.0F - t) / 0.26F) : 1.0F;
               float easeIn = 1.0F - (1.0F - inProg) * (1.0F - inProg) * (1.0F - inProg);
               float alpha = easeIn * outProg;
               float slideY = (1.0F - easeIn) * 8.0F - (1.0F - outProg) * 5.0F;
               TextRenderer tr = mc.textRenderer;
               int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
               int accent2 = ThemeManager.INSTANCE.getSecondaryAccentColor();
               int iconW = this.toastIcon.isEmpty() ? 0 : 19;
               float textW = HudRenderUtil.getTextWidth(tr, this.toastText);
               int w = Math.max(94, Math.round(textW + 18 + iconW));
               int h = 24;
               int x = (ctx.getScaledWindowWidth() - w) / 2;
               int y = Math.round(ctx.getScaledWindowHeight() - 80 + slideY);
               HudRenderUtil.drawFrostedPanel(ctx, x, y, w, h, 7.0F, accent, alpha);
               HudRenderUtil.drawProgressBar(
                  ctx, x + 5.0F, y + h - 3.5F, w - 10.0F, 2.0F, 1.0F,
                  1.0F - t,
                  HudRenderUtil.withAlpha(0x44101622, alpha),
                  HudRenderUtil.withAlpha(accent, alpha),
                  HudRenderUtil.withAlpha(accent2, alpha),
                  HudRenderUtil.withAlpha(accent, 0.3F * alpha)
               );
               dev.frostvisuals.gui.SmoothBatcher.flush(ctx);
               if (!this.toastIcon.isEmpty()) {
                  ctx.drawItem(this.toastIcon, x + 6, y + 3);
               }

               HudRenderUtil.drawText(ctx, tr, this.toastText, x + 8 + iconW, y + 7, HudRenderUtil.withAlpha(-788225, alpha), true);
            }
         } else {
            this.toastStartMs = 0L;
         }
      }
   }

   private static int findInInventory(PlayerInventory inv, String option, boolean includeMain) {
      if (includeMain) {
         for (int i = 9; i < 36; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty() && matchesOption(stack, option)) {
               return i;
            }
         }
      }

      for (int ix = 0; ix < 9; ix++) {
         ItemStack stack = inv.getStack(ix);
         if (!stack.isEmpty() && matchesOption(stack, option)) {
            return ix;
         }
      }

      return -1;
   }

   private static boolean matchesOption(ItemStack stack, String option) {
      if (stack != null && !stack.isEmpty() && option != null) {
         Item item = stack.getItem();

         return switch (option) {
            case "Totem" -> item == Items.TOTEM_OF_UNDYING;
            case "Gapple" -> item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE;
            case "Shield" -> item == Items.SHIELD;
            case "Head" -> item == Items.PLAYER_HEAD;
            case "Pearl" -> item == Items.ENDER_PEARL;
            case "Firework" -> item == Items.FIREWORK_ROCKET;
            case "XP" -> item == Items.EXPERIENCE_BOTTLE;
            case "Crystal" -> item == Items.END_CRYSTAL;
            case "Chorus" -> item == Items.CHORUS_FRUIT;
            default -> false;
         };
      } else {
         return false;
      }
   }
}
