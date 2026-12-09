package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ThemeManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class CooldownsHudModule extends HudModule {
   private static final ItemStack[] TRACKED_STACKS = new ItemStack[]{
      new ItemStack(Items.ENDER_PEARL),
      new ItemStack(Items.CHORUS_FRUIT),
      new ItemStack(Items.GOLDEN_APPLE),
      new ItemStack(Items.ENCHANTED_GOLDEN_APPLE),
      new ItemStack(Items.SHIELD),
      new ItemStack(Items.TOTEM_OF_UNDYING),
      new ItemStack(Items.WIND_CHARGE),
      new ItemStack(Items.GOAT_HORN)
   };
   private final BooleanSetting showBar = this.addSetting(new BooleanSetting("Show Bar", true));
   private final BooleanSetting showSeconds = this.addSetting(new BooleanSetting("Show Seconds", true));
   private final BooleanSetting compact = this.addSetting(new BooleanSetting("Compact", false));
   private final List<CooldownsHudModule.CooldownEntry> entries = new ArrayList<>(10);
   private final List<CooldownsHudModule.CooldownEntry> entryPool = new ArrayList<>(10);
   private final Set<Item> seenItems = new HashSet<>(12);
   private final Map<Item, Long> startTimesMs = new HashMap<>(12);
   private final Map<Item, Float> startProgressMap = new HashMap<>(12);
   private final Map<Item, String> itemNameCache = new IdentityHashMap<>(16);
   private long lastCollectMs = 0L;

   public CooldownsHudModule() {
      super("Cooldowns HUD", "Tracks active PvP item cooldowns like Ender Pearl, Shield, and Wind Charge.", false, 12.0F, 260.0F, 146.0F, 44.0F);
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      TextRenderer tr = mc.textRenderer;
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      long now = System.currentTimeMillis();
      if (previewMode || now - this.lastCollectMs >= 65L) {
         this.lastCollectMs = now;
         this.collectCooldowns(mc, tickDelta, previewMode, now);
      }

      if (!this.entries.isEmpty()) {
         if (!this.compact.isEnabled()) {
            float rowH = this.showBar.isEnabled() ? 22.0F : 18.0F;
            float gap = 3.0F;
            this.width = 148.0F;
            this.height = this.entries.size() * rowH + (this.entries.size() - 1) * gap;
            float y = 0.0F;

            for (int i = 0; i < this.entries.size(); i++) {
               CooldownsHudModule.CooldownEntry entry = this.entries.get(i);
               HudRenderUtil.drawFrostedPanel(context, 0.0F, y, this.width, rowH, 6.0F, accent, 0.96F);
               float textX = 23.0F;
               float textY = this.showBar.isEnabled() ? y + 4.0F : y + (rowH - 8.0F) * 0.5F;
               String timerText = this.formatTimer(entry);
               float timerW = HudRenderUtil.getScaledTextWidth(tr, timerText, 0.84F);
               float maxNameW = Math.max(36.0F, this.width - textX - 10.0F - timerW);
               String trimmedName = trimSmooth(tr, entry.name, maxNameW, 0.88F);
               HudRenderUtil.drawScaledText(context, tr, trimmedName, textX, textY, 0.88F, -722689, true);
               HudRenderUtil.drawScaledText(context, tr, timerText, this.width - timerW - 7.0F, textY + 0.2F, 0.84F, accent, true);
               if (this.showBar.isEnabled()) {
                  int endColor = ThemeManager.INSTANCE.getSecondaryAccentColor();
                  HudRenderUtil.drawProgressBar(
                     context,
                     textX,
                     y + rowH - 6.5F,
                     this.width - textX - 7.0F,
                     3.2F,
                     1.6F,
                     entry.progress,
                     -16118250,
                     accent,
                     endColor,
                     HudRenderUtil.withAlpha(accent, 0.22F)
                  );
               }

               y += rowH + gap;
            }

            dev.frostvisuals.gui.SmoothBatcher.flush(context);
            y = 0.0F;
            for (int i = 0; i < this.entries.size(); i++) {
               CooldownsHudModule.CooldownEntry entry = this.entries.get(i);
               context.getMatrices().pushMatrix();
               context.getMatrices().translate(6.0F, y + (rowH - 12.0F) * 0.5F);
               context.getMatrices().scale(0.75F, 0.75F);
               context.drawItem(entry.stack, 0, 0);
               context.getMatrices().popMatrix();
               y += rowH + gap;
            }
         } else {
            float cellW = 28.0F;
            float pad = 5.0F;
            this.width = pad * 2.0F + this.entries.size() * cellW;
            this.height = 30.0F;
            HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 6.0F, accent, 0.98F);
            float cx = pad;

            for (int i = 0; i < this.entries.size(); i++) {
               CooldownsHudModule.CooldownEntry entry = this.entries.get(i);
               String lbl = this.formatTimer(entry);
               float lw = HudRenderUtil.getScaledTextWidth(tr, lbl, 0.72F);
               HudRenderUtil.drawScaledText(context, tr, lbl, cx + (cellW - lw) * 0.5F, 18.5F, 0.72F, accent, true);
               cx += cellW;
            }

            dev.frostvisuals.gui.SmoothBatcher.flush(context);
            cx = pad;
            for (int i = 0; i < this.entries.size(); i++) {
               CooldownsHudModule.CooldownEntry entry = this.entries.get(i);
               context.getMatrices().pushMatrix();
               context.getMatrices().translate(cx + 6.0F, 3.0F);
               context.getMatrices().scale(0.85F, 0.85F);
               context.drawItem(entry.stack, 0, 0);
               context.getMatrices().popMatrix();
               cx += cellW;
            }
         }
      }
   }

   private String formatTimer(CooldownsHudModule.CooldownEntry e) {
      return this.showSeconds.isEnabled() && e.remainingSec > 0.05F ? HudRenderUtil.formatTenths(e.remainingSec) + "s" : Math.round(e.progress * 100.0F) + "%";
   }

   private CooldownsHudModule.CooldownEntry acquireEntry(int index) {
      while (this.entryPool.size() <= index) {
         this.entryPool.add(new CooldownsHudModule.CooldownEntry());
      }
      return this.entryPool.get(index);
   }

   private void collectCooldowns(MinecraftClient mc, float tickDelta, boolean previewMode, long now) {
      this.entries.clear();
      this.seenItems.clear();
      if (mc.player != null) {
         ItemCooldownManager cd = mc.player.getItemCooldownManager();

         for (int i = 0; i < TRACKED_STACKS.length; i++) {
            ItemStack stack = TRACKED_STACKS[i];
            float progress = cd.getCooldownProgress(stack, tickDelta);
            Item item = stack.getItem();
            if (progress > 0.005F) {
               this.seenItems.add(item);
               this.addEntry(stack, item, progress, now);
            } else {
               this.startTimesMs.remove(item);
               this.startProgressMap.remove(item);
            }
         }

         PlayerInventory inv = mc.player.getInventory();
         int size = inv.size();

         for (int ix = 0; ix < size; ix++) {
            ItemStack stack = inv.getStack(ix);
            if (!stack.isEmpty()) {
               Item item = stack.getItem();
               if (!this.seenItems.contains(item)) {
                  float progress = cd.getCooldownProgress(stack, tickDelta);
                  if (progress > 0.005F) {
                     this.seenItems.add(item);
                     this.addEntry(stack, item, progress, now);
                  }
               }
            }
         }
      }

      if (this.entries.isEmpty() && previewMode) {
         float t = (float)(now % 4000L) / 4000.0F;
         float p1 = Math.max(0.08F, 1.0F - t);
         float p2 = Math.max(0.08F, 1.0F - (t + 0.45F) % 1.0F);
         CooldownsHudModule.CooldownEntry e1 = this.acquireEntry(0);
         e1.stack = TRACKED_STACKS[0];
         e1.name = "Ender Pearl";
         e1.progress = p1;
         e1.remainingSec = p1 * 15.0F;
         this.entries.add(e1);
         CooldownsHudModule.CooldownEntry e2 = this.acquireEntry(1);
         e2.stack = TRACKED_STACKS[6];
         e2.name = "Wind Charge";
         e2.progress = p2;
         e2.remainingSec = p2 * 3.0F;
         this.entries.add(e2);
      }
   }

   private void addEntry(ItemStack stack, Item item, float progress, long now) {
      Long start = this.startTimesMs.get(item);
      Float startProg = this.startProgressMap.get(item);
      if (start == null || startProg == null || progress > startProg + 0.04F) {
         this.startTimesMs.put(item, now);
         this.startProgressMap.put(item, progress);
         start = now;
         startProg = progress;
      }

      float elapsedSec = (float)(now - start) / 1000.0F;
      float deltaProg = startProg - progress;
      float remSec;
      if (deltaProg > 0.03F && elapsedSec > 0.1F) {
         float totalEst = elapsedSec / deltaProg;
         remSec = Math.max(0.1F, Math.min(300.0F, progress * totalEst));
      } else {
         remSec = estimateDefaultSec(item) * progress;
      }

      CooldownsHudModule.CooldownEntry entry = this.acquireEntry(this.entries.size());
      entry.stack = stack;
      String cachedName = this.itemNameCache.get(item);
      if (cachedName == null) {
         cachedName = stack.getName().getString();
         this.itemNameCache.put(item, cachedName);
      }
      entry.name = cachedName;
      entry.progress = progress;
      entry.remainingSec = remSec;
      this.entries.add(entry);
   }

   private static float estimateDefaultSec(Item item) {
      if (item == Items.SHIELD) {
         return 5.0F;
      } else if (item == Items.ENDER_PEARL || item == Items.CHORUS_FRUIT) {
         return 1.0F;
      } else if (item == Items.WIND_CHARGE) {
         return 0.5F;
      } else {
         return item == Items.GOAT_HORN ? 7.0F : 10.0F;
      }
   }

   private static String trimSmooth(TextRenderer tr, String s, float maxW, float scale) {
      if (HudRenderUtil.getScaledTextWidth(tr, s, scale) <= maxW) {
         return s;
      } else {
         int end = s.length();

         while (end > 1 && HudRenderUtil.getScaledTextWidth(tr, s.substring(0, end) + "..", scale) > maxW) {
            end--;
         }

         return s.substring(0, end) + "..";
      }
   }

   private static final class CooldownEntry {
      ItemStack stack;
      String name;
      float progress;
      float remainingSec;
   }
}
