package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.ThemeManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class ArmorHudModule extends HudModule {
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final ItemStack[] PREVIEW_ARMOR = new ItemStack[]{
      new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)
   };
   private final ModeSetting orientation = this.addSetting(new ModeSetting("Orientation", "Vertical", List.of("Vertical", "Horizontal")));
   private final BooleanSetting showTotems = this.addSetting(new BooleanSetting("Show Totems", true));
   private final BooleanSetting showHeld = this.addSetting(new BooleanSetting("Show Held", false));
   private final BooleanSetting showPercent = this.addSetting(new BooleanSetting("Show Percent", true));
   private final BooleanSetting durabilityBar = this.addSetting(new BooleanSetting("Durability Bar", true));
   private static final ItemStack TOTEM_DISPLAY_STACK = new ItemStack(Items.TOTEM_OF_UNDYING);
   private final List<ArmorHudModule.SlotDisplay> cachedDisplays = new ArrayList<>(6);
   private long lastCollectMs = 0L;

   public ArmorHudModule() {
      super("Armor HUD", "Displays equipped armor durability and offhand totem count.", true, 12.0F, 214.0F, 64.0F, 92.0F);
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      TextRenderer tr = mc.textRenderer;
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      List<ArmorHudModule.SlotDisplay> items = this.collectDisplays(mc, previewMode);
      if (!items.isEmpty()) {
         boolean glass = HudStyleRenderer.isGlassStyle();
         boolean vertical = this.orientation.is("Vertical");
         if (vertical) {
            float rowH = 21.0F;
            this.width = this.showPercent.isEnabled() || this.durabilityBar.isEnabled() ? 66.0F : 32.0F;
            this.height = items.size() * rowH + 8.0F;
            HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 7.0F, accent, 0.98F);
            float y = 4.0F;

            for (int i = 0; i < items.size(); i++) {
               ArmorHudModule.SlotDisplay slot = items.get(i);
               if (slot.countBadge() >= 0) {
                  String countText = "x" + slot.countBadge();
                  float tw = HudRenderUtil.getScaledTextWidth(tr, countText, 0.9F);
                  HudRenderUtil.drawScaledText(context, tr, countText, this.width - tw - 7.0F, y + 6.5F, 0.9F, -9859, true);
               } else {
                  int durColor = durabilityColor(slot.durabilityRatio(), glass ? -10557185 : accent);
                  int durEnd = ThemeManager.INSTANCE.lerpColor(durColor, -2295553, 0.35F);
                  if (this.showPercent.isEnabled()) {
                     String pct = Math.round(slot.durabilityRatio() * 100.0F) + "%";
                     float pScale = 0.88F;
                     float tw = HudRenderUtil.getScaledTextWidth(tr, pct, pScale);
                     int txtCol = glass && slot.durabilityRatio() > 0.25F ? -591105 : durColor;
                     HudRenderUtil.drawScaledText(context, tr, pct, this.width - tw - 7.0F, y + 3.5F, pScale, txtCol, true);
                  }

                  if (this.durabilityBar.isEnabled()) {
                     float barX = 26.0F;
                     float barW = Math.max(8.0F, this.width - barX - 7.0F);
                     float barY = this.showPercent.isEnabled() ? y + 14.5F : y + 9.0F;
                     HudRenderUtil.drawProgressBar(
                        context,
                        barX,
                        barY,
                        barW,
                        3.0F,
                        1.5F,
                        slot.durabilityRatio(),
                        -2146429148,
                        durColor,
                        durEnd,
                        HudRenderUtil.withAlpha(durColor, 0.24F)
                     );
                  }
               }

               y += rowH;
            }

            dev.frostvisuals.gui.SmoothBatcher.flush(context);
            y = 4.0F;
            for (int i = 0; i < items.size(); i++) {
               context.drawItem(items.get(i).stack(), 6, Math.round(y + 2.5F));
               y += rowH;
            }
         } else {
            float cellW = 24.0F;
            this.width = items.size() * cellW + 8.0F;
            this.height = !this.showPercent.isEnabled() && !this.durabilityBar.isEnabled() ? 26.0F : 34.0F;
            HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 7.0F, accent, 0.98F);
            float x = 5.0F;

            for (int i = 0; i < items.size(); i++) {
               ArmorHudModule.SlotDisplay slot = items.get(i);
               if (slot.countBadge() >= 0) {
                  String countStr = String.valueOf(slot.countBadge());
                  float tw = HudRenderUtil.getTextWidth(tr, countStr);
                  HudRenderUtil.drawText(context, tr, countStr, x + (cellW - tw) * 0.5F, 21.0F, slot.countBadge() > 0 ? -11930 : -6641476, true);
               } else {
                  int durColorx = durabilityColor(slot.durabilityRatio(), glass ? -10557185 : accent);
                  int durEndx = ThemeManager.INSTANCE.lerpColor(durColorx, -2295553, 0.35F);
                  if (this.showPercent.isEnabled()) {
                     String pct = Math.round(slot.durabilityRatio() * 100.0F) + "%";
                     float pScale = 0.76F;
                     float tw = HudRenderUtil.getScaledTextWidth(tr, pct, pScale);
                     HudRenderUtil.drawScaledText(context, tr, pct, x + (cellW - tw) * 0.5F, 20.0F, pScale, glass ? -591105 : durColorx, true);
                  }

                  if (this.durabilityBar.isEnabled()) {
                     float barY = this.showPercent.isEnabled() ? 28.5F : 22.0F;
                     HudRenderUtil.drawProgressBar(
                        context, x + 2.0F, barY, cellW - 5.0F, 2.5F, 1.2F, slot.durabilityRatio(), -2146429148, durColorx, durEndx, 0
                     );
                  }
               }

               x += cellW;
            }

            dev.frostvisuals.gui.SmoothBatcher.flush(context);
            x = 5.0F;
            for (int i = 0; i < items.size(); i++) {
               context.drawItem(items.get(i).stack(), Math.round(x + 3.0F), 4);
               x += cellW;
            }
         }
      }
   }

   private List<ArmorHudModule.SlotDisplay> collectDisplays(MinecraftClient mc, boolean previewMode) {
      long now = System.currentTimeMillis();
      if (!previewMode && now - this.lastCollectMs < 150L) {
         return this.cachedDisplays;
      } else {
         this.lastCollectMs = now;
         this.cachedDisplays.clear();
         boolean hasAnyRealArmor = false;
         if (mc.player != null) {
            for (EquipmentSlot slot : ARMOR_SLOTS) {
               ItemStack stack = mc.player.getEquippedStack(slot);
               if (!stack.isEmpty()) {
                  hasAnyRealArmor = true;
                  float ratio = stack.isDamageable() && stack.getMaxDamage() > 0
                     ? Math.max(0.0F, (float)(stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage())
                     : 1.0F;
                  this.cachedDisplays.add(new ArmorHudModule.SlotDisplay(stack, ratio, -1));
               }
            }
         }

         if (!hasAnyRealArmor && previewMode) {
            float[] demoRatios = new float[]{0.98F, 0.84F, 0.92F, 1.0F};

            for (int i = 0; i < PREVIEW_ARMOR.length; i++) {
               this.cachedDisplays.add(new ArmorHudModule.SlotDisplay(PREVIEW_ARMOR[i], demoRatios[i], -1));
            }
         }

         if (this.showHeld.isEnabled() && mc.player != null) {
            ItemStack main = mc.player.getMainHandStack();
            if (!main.isEmpty()) {
               float ratio = main.isDamageable() && main.getMaxDamage() > 0
                  ? Math.max(0.0F, (float)(main.getMaxDamage() - main.getDamage()) / main.getMaxDamage())
                  : 1.0F;
               this.cachedDisplays.add(new ArmorHudModule.SlotDisplay(main, ratio, main.isDamageable() ? -1 : main.getCount()));
            }
         }

         if (this.showTotems.isEnabled()) {
            int totems = countTotems(mc);
            if (totems > 0 || previewMode && !HudStyleRenderer.isGlassStyle()) {
               int displayCount = totems > 0 ? totems : 2;
               this.cachedDisplays.add(new ArmorHudModule.SlotDisplay(TOTEM_DISPLAY_STACK, 1.0F, displayCount));
            }
         }

         return this.cachedDisplays;
      }
   }

   private static int countTotems(MinecraftClient mc) {
      if (mc.player == null) {
         return 0;
      } else {
         int total = 0;
         if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            total += mc.player.getOffHandStack().getCount();
         }

         PlayerInventory inv = mc.player.getInventory();

         for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isOf(Items.TOTEM_OF_UNDYING) && s != mc.player.getOffHandStack()) {
               total += s.getCount();
            }
         }

         return total;
      }
   }

   private static int durabilityColor(float ratio, int accent) {
      if (ratio > 0.65F) {
         return accent;
      } else {
         return ratio > 0.3F ? -14249 : -42401;
      }
   }

   private record SlotDisplay(ItemStack stack, float durabilityRatio, int countBadge) {
   }
}
