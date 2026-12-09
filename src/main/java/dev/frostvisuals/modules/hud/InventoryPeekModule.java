package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.SmoothBatcher;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.collection.DefaultedList;

public class InventoryPeekModule extends Module {
   public static InventoryPeekModule INSTANCE;
   public final BooleanSetting shulkerBoxes = this.addSetting(new BooleanSetting("Shulker Boxes", "Preview contents of shulker boxes on hover", true));
   public final BooleanSetting bundles = this.addSetting(new BooleanSetting("Bundles", "Preview contents of bundles on hover", true));
   public final BooleanSetting showTitle = this.addSetting(new BooleanSetting("Show Title", "Show container name and slot usage count", true));

   private static final DefaultedList<ItemStack> SHULKER_SLOTS = DefaultedList.ofSize(27, ItemStack.EMPTY);
   private static final List<ItemStack> BUNDLE_ITEMS = new ArrayList<>(32);

   public InventoryPeekModule() {
      super("Shulker Peek", "Liquid Frost glass preview of Shulker Box & Bundle contents on hover", Category.HUD, true);
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      RenderHooks.shulkerPeekEnabled = true;
   }

   @Override
   public void onDisable() {
      RenderHooks.shulkerPeekEnabled = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      RenderHooks.shulkerPeekEnabled = this.isEnabled();
   }

   public static void renderPeekOverlay(DrawContext ctx, ItemStack stack, int mouseX, int mouseY) {
      if (INSTANCE == null || !INSTANCE.isEnabled() || stack == null || stack.isEmpty()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.textRenderer == null) {
         return;
      }

      ContainerComponent container = INSTANCE.shulkerBoxes.isEnabled() ? stack.get(DataComponentTypes.CONTAINER) : null;
      if (container != null) {
         for (int i = 0; i < 27; i++) {
            SHULKER_SLOTS.set(i, ItemStack.EMPTY);
         }
         container.copyTo(SHULKER_SLOTS);
         int used = 0;
         for (int i = 0; i < 27; i++) {
            if (!SHULKER_SLOTS.get(i).isEmpty()) {
               used++;
            }
         }
         if (used > 0) {
            renderGrid(ctx, mc.textRenderer, stack.getName().getString(), used + "/27", SHULKER_SLOTS, 9, 3, mouseX, mouseY);
            return;
         }
      }

      BundleContentsComponent bundle = INSTANCE.bundles.isEnabled() ? stack.get(DataComponentTypes.BUNDLE_CONTENTS) : null;
      if (bundle != null && !bundle.isEmpty()) {
         BUNDLE_ITEMS.clear();
         for (ItemStack s : bundle.iterate()) {
            if (!s.isEmpty()) {
               BUNDLE_ITEMS.add(s);
            }
         }
         if (!BUNDLE_ITEMS.isEmpty()) {
            int count = BUNDLE_ITEMS.size();
            int cols = Math.min(6, Math.max(3, count));
            int rows = Math.min(4, (count + cols - 1) / cols);
            String title = stack.getName().getString();
            String badge = count + (Lang.isRussian() ? " шт." : " items");
            renderGrid(ctx, mc.textRenderer, title, badge, BUNDLE_ITEMS, cols, rows, mouseX, mouseY);
         }
      }
   }

   private static void renderGrid(
      DrawContext ctx, TextRenderer tr, String title, String badge, List<ItemStack> items, int cols, int rows, int mouseX, int mouseY
   ) {
      int cell = 18;
      int pad = 7;
      int headerH = INSTANCE.showTitle.isEnabled() ? 14 : 0;
      int panelW = cols * cell + pad * 2;
      int panelH = rows * cell + pad * 2 + headerH;

      int sw = ctx.getScaledWindowWidth();
      int sh = ctx.getScaledWindowHeight();
      int px = mouseX + 14;
      int py = mouseY - panelH - 10;
      if (py < 6) {
         py = mouseY + 18;
      }
      if (px + panelW > sw - 6) {
         px = mouseX - panelW - 12;
      }
      px = Math.max(6, Math.min(sw - panelW - 6, px));
      py = Math.max(6, Math.min(sh - panelH - 6, py));

      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      HudStyleRenderer.drawPanel(ctx, px, py, panelW, panelH, 8.0F, accent, 0.96F);

      if (INSTANCE.showTitle.isEnabled()) {
         String trimmed = title.length() > 20 ? title.substring(0, 19) + "…" : title;
         HudRenderUtil.drawScaledText(ctx, tr, trimmed, px + pad, py + 5.5F, 0.8F, HudRenderUtil.TEXT_PRIMARY, false);
         float bw = tr.getWidth(badge) * 0.75F;
         HudRenderUtil.drawScaledText(ctx, tr, badge, px + panelW - pad - bw, py + 5.5F, 0.75F, accent, false);
      }

      int gridX = px + pad;
      int gridY = py + pad + headerH;
      for (int r = 0; r < rows; r++) {
         for (int c = 0; c < cols; c++) {
            int sx = gridX + c * cell;
            int sy = gridY + r * cell;
            HudStyleRenderer.drawGlassSubPill(ctx, sx, sy, 17.0F, 17.0F, 4.0F, 0.72F);
         }
      }
      SmoothBatcher.flush(ctx);

      int total = Math.min(items.size(), cols * rows);
      for (int i = 0; i < total; i++) {
         ItemStack s = items.get(i);
         if (!s.isEmpty()) {
            int sx = gridX + (i % cols) * cell + 1;
            int sy = gridY + (i / cols) * cell + 1;
            ctx.drawItem(s, sx, sy);
            ctx.drawStackOverlay(tr, s, sx, sy);
         }
      }
   }
}
