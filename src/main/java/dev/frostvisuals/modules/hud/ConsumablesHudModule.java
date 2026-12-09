package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class ConsumablesHudModule extends HudModule {
   public final ModeSetting orientation = this.addSetting(new ModeSetting("Orientation", "Horizontal", List.of("Horizontal", "Vertical")));
   public final BooleanSetting showTotems = this.addSetting(new BooleanSetting("Totems", true));
   public final BooleanSetting showGapples = this.addSetting(new BooleanSetting("Gapples", true));
   public final BooleanSetting showPearls = this.addSetting(new BooleanSetting("Pearls", true));
   public final BooleanSetting showXp = this.addSetting(new BooleanSetting("XP Bottles", true));
   public final BooleanSetting showCrystals = this.addSetting(new BooleanSetting("Crystals", false));
   public final BooleanSetting showChorus = this.addSetting(new BooleanSetting("Chorus", false));
   public final BooleanSetting showWind = this.addSetting(new BooleanSetting("Wind Charges", false));
   public final BooleanSetting lowHpAlert = this.addSetting(new BooleanSetting("Low HP Glow", true));
   public final NumberSetting lowHpThreshold = this.addSetting(new NumberSetting("HP Warning", 8.0, 2.0, 16.0, 1.0, " HP"));
   private static final ItemStack TOTEM_ICON = new ItemStack(Items.TOTEM_OF_UNDYING);
   private static final ItemStack GAPPLE_ICON = new ItemStack(Items.GOLDEN_APPLE);
   private static final ItemStack PEARL_ICON = new ItemStack(Items.ENDER_PEARL);
   private static final ItemStack XP_ICON = new ItemStack(Items.EXPERIENCE_BOTTLE);
   private static final ItemStack CRYSTAL_ICON = new ItemStack(Items.END_CRYSTAL);
   private static final ItemStack CHORUS_ICON = new ItemStack(Items.CHORUS_FRUIT);
   private static final ItemStack WIND_ICON = new ItemStack(Items.WIND_CHARGE);
   private static final String[] COUNT_STRS = new String[100];
   static {
      for (int i = 0; i < 100; i++) {
         COUNT_STRS[i] = String.valueOf(i);
      }
   }
   private final ItemStack[] slotIcons = new ItemStack[7];
   private final int[] slotCounts = new int[7];
   private final int[] slotColors = new int[7];
   private int totems;
   private int gapples;
   private int pearls;
   private int xpBottles;
   private int crystals;
   private int chorus;
   private int windCharges;
   private long lastCountMs = 0L;

   public ConsumablesHudModule() {
      super("Consumables HUD", "Shows live counts of Totems, Gapples, Pearls, XP & PvP items + Low HP warning", false, 12.0F, 120.0F, 118.0F, 26.0F);
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null) {
         TextRenderer tr = mc.textRenderer;
         long now = System.currentTimeMillis();
         if (previewMode) {
            this.totems = 4;
            this.gapples = 32;
            this.pearls = 16;
            this.xpBottles = 64;
            this.crystals = 48;
            this.chorus = 12;
            this.windCharges = 16;
         } else if (mc.player != null && now - this.lastCountMs >= 200L) {
            this.lastCountMs = now;
            this.recountInventory(mc.player.getInventory());
         }

         int slots = 0;
         if (this.showTotems.isEnabled()) {
            slots++;
         }

         if (this.showGapples.isEnabled()) {
            slots++;
         }

         if (this.showPearls.isEnabled()) {
            slots++;
         }

         if (this.showXp.isEnabled()) {
            slots++;
         }

         if (this.showCrystals.isEnabled()) {
            slots++;
         }

         if (this.showChorus.isEnabled()) {
            slots++;
         }

         if (this.showWind.isEnabled()) {
            slots++;
         }

         if (slots != 0) {
            boolean vertical = this.orientation.is("Vertical");
            int pad = 6;
            if (vertical) {
               this.width = 48.0F;
               this.height = pad * 2.0F + slots * 20.0F;
            } else {
               this.width = pad * 2.0F + slots * 28.0F;
               this.height = 26.0F;
            }

            int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
            boolean lowHp = !previewMode
               && this.lowHpAlert.isEnabled()
               && mc.player != null
               && mc.player.getHealth() + mc.player.getAbsorptionAmount() <= this.lowHpThreshold.getFloat();
            int panelAccent = lowHp ? -47531 : accent;
            HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 6.0F, panelAccent, 1.0F);
            if (lowHp) {
               float pulse = 0.45F + 0.55F * (float)Math.sin(now * 0.012);
               if (dev.frostvisuals.gui.SmoothShapeRenderer.ensureInitialized()) {
                  dev.frostvisuals.gui.SmoothShapeRenderer.drawSoftGlow(context, 0.0F, 0.0F, this.width, this.height, 6.0F, 4.5F, HudRenderUtil.withAlpha(-47531, 0.35F * pulse));
               }
               HudRenderUtil.drawRoundedOutline(context, -1.0F, -1.0F, this.width + 2.0F, this.height + 2.0F, 7.0F, HudRenderUtil.withAlpha(-47531, pulse));
            }

            int idx = 0;
            if (this.showTotems.isEnabled()) {
               this.slotIcons[idx] = TOTEM_ICON;
               this.slotCounts[idx] = this.totems;
               this.slotColors[idx++] = this.totems == 0 ? -38792 : -722689;
            }
            if (this.showGapples.isEnabled()) {
               this.slotIcons[idx] = GAPPLE_ICON;
               this.slotCounts[idx] = this.gapples;
               this.slotColors[idx++] = -6776;
            }
            if (this.showPearls.isEnabled()) {
               this.slotIcons[idx] = PEARL_ICON;
               this.slotCounts[idx] = this.pearls;
               this.slotColors[idx++] = -8656641;
            }
            if (this.showXp.isEnabled()) {
               this.slotIcons[idx] = XP_ICON;
               this.slotCounts[idx] = this.xpBottles;
               this.slotColors[idx++] = -5701768;
            }
            if (this.showCrystals.isEnabled()) {
               this.slotIcons[idx] = CRYSTAL_ICON;
               this.slotCounts[idx] = this.crystals;
               this.slotColors[idx++] = -30488;
            }
            if (this.showChorus.isEnabled()) {
               this.slotIcons[idx] = CHORUS_ICON;
               this.slotCounts[idx] = this.chorus;
               this.slotColors[idx++] = -3103489;
            }
            if (this.showWind.isEnabled()) {
               this.slotIcons[idx] = WIND_ICON;
               this.slotCounts[idx] = this.windCharges;
               this.slotColors[idx++] = -1639681;
            }

            if (vertical) {
               for (int i = 0; i < idx; i++) {
                  int cnt = this.slotCounts[i];
                  String str = cnt > 99 ? "99+" : (cnt >= 0 ? COUNT_STRS[cnt] : "0");
                  float rowY = 6.0F + i * 20.0F;
                  float tw = HudRenderUtil.getScaledTextWidth(tr, str, 0.84F);
                  HudRenderUtil.drawScaledText(context, tr, str, this.width - 6.0F - tw, rowY + 6.0F, 0.84F, this.slotColors[i], true);
               }
               dev.frostvisuals.gui.SmoothBatcher.flush(context);
               for (int i = 0; i < idx; i++) {
                  context.drawItem(this.slotIcons[i], 6, Math.round(7.0F + i * 20.0F));
               }
            } else {
               dev.frostvisuals.gui.SmoothBatcher.flush(context);
               for (int i = 0; i < idx; i++) {
                  int x = 6 + i * 28;
                  context.drawItem(this.slotIcons[i], x + 2, 5);
               }
               for (int i = 0; i < idx; i++) {
                  int cnt = this.slotCounts[i];
                  String str = cnt > 99 ? "99+" : (cnt >= 0 ? COUNT_STRS[cnt] : "0");
                  int x = 6 + i * 28;
                  HudRenderUtil.drawScaledText(context, tr, str, x + 15.0F, 14.5F, 0.74F, this.slotColors[i], true);
               }
            }
         }
      }
   }

   private void recountInventory(PlayerInventory inv) {
      int t = 0;
      int g = 0;
      int p = 0;
      int x = 0;
      int c = 0;
      int ch = 0;
      int w = 0;
      int size = inv.size();

      for (int i = 0; i < size; i++) {
         ItemStack st = inv.getStack(i);
         if (!st.isEmpty()) {
            Item item = st.getItem();
            if (item == Items.TOTEM_OF_UNDYING) {
               t += st.getCount();
            } else if (item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE) {
               g += st.getCount();
            } else if (item == Items.ENDER_PEARL) {
               p += st.getCount();
            } else if (item == Items.EXPERIENCE_BOTTLE) {
               x += st.getCount();
            } else if (item == Items.END_CRYSTAL) {
               c += st.getCount();
            } else if (item == Items.CHORUS_FRUIT) {
               ch += st.getCount();
            } else if (item == Items.WIND_CHARGE) {
               w += st.getCount();
            }
         }
      }

      this.totems = t;
      this.gapples = g;
      this.pearls = p;
      this.xpBottles = x;
      this.crystals = c;
      this.chorus = ch;
      this.windCharges = w;
   }
}
