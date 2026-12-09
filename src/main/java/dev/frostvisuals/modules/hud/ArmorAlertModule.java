package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.SynthSoundUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

public class ArmorAlertModule extends HudModule {
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   public final NumberSetting threshold = this.addSetting(
      new NumberSetting("Threshold", "Warn when armor durability drops below this %", 15.0, 5.0, 45.0, 5.0, "%")
   );
   public final BooleanSetting playSound = this.addSetting(new BooleanSetting("Alert Sound", "Plays a soft warning chime when armor is about to break", true));
   private final List<ItemStack> lowPieces = new ArrayList<>(4);
   private long lastSoundMs = 0L;

   public ArmorAlertModule() {
      super("Armor Alert", "Pulsing HUD warning & chime when any armor piece drops below 15%", false, 280.0F, 54.0F, 152.0F, 26.0F);
   }

   @Override
   public void renderHud(DrawContext ctx, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.player != null) {
         TextRenderer tr = mc.textRenderer;
         this.lowPieces.clear();
         int lowestPct = 100;
         int limit = this.threshold.getInt();

         for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack st = mc.player.getEquippedStack(slot);
            if (!st.isEmpty() && st.isDamageable()) {
               int max = Math.max(1, st.getMaxDamage());
               int pct = Math.max(0, Math.round((float)(max - st.getDamage()) / max * 100.0F));
               if (pct <= limit) {
                  this.lowPieces.add(st);
                  if (pct < lowestPct) {
                     lowestPct = pct;
                  }
               }
            }
         }

         if (!this.lowPieces.isEmpty() || previewMode) {
            if (!this.lowPieces.isEmpty() && this.playSound.isEnabled()) {
               long now = System.currentTimeMillis();
               if (now - this.lastSoundMs > 4500L) {
                  this.lastSoundMs = now;
                  SynthSoundUtil.playPreset("Warning", 0.65F, 1.0F);
               }
            }

            double t = System.currentTimeMillis() % 10000L / 1000.0;
            float pulse = 0.65F + 0.35F * (float)Math.sin(t * 7.0);
            int warnCol = -47522;
            String label = (Lang.isRussian() ? "БРОНЯ ЛОМАЕТСЯ! " : "LOW ARMOR! ") + (this.lowPieces.isEmpty() ? "12%" : lowestPct + "%");
            int iconsW = this.lowPieces.size() * 16;
            this.width = Math.max(128.0F, HudRenderUtil.getTextWidth(tr, label) + 18.0F + iconsW);
            this.height = 24.0F;
            HudRenderUtil.drawFrostedPanel(ctx, 0.0F, 0.0F, this.width, this.height, 6.0F, warnCol, 0.96F);
            if (dev.frostvisuals.gui.SmoothShapeRenderer.ensureInitialized()) {
               dev.frostvisuals.gui.SmoothShapeRenderer.drawSoftGlow(ctx, 0.0F, 0.0F, this.width, this.height, 6.0F, 4.5F, HudRenderUtil.withAlpha(warnCol, 0.35F * pulse));
            }
            HudRenderUtil.drawRoundedOutline(ctx, 0.0F, 0.0F, this.width, this.height, 6.0F, HudRenderUtil.withAlpha(warnCol, pulse));
            dev.frostvisuals.gui.SmoothBatcher.flush(ctx);
            float cx = 8.0F;

            for (ItemStack st : this.lowPieces) {
               ctx.drawItem(st, Math.round(cx), 4);
               cx += 16.0F;
            }

            HudRenderUtil.drawText(
               ctx, tr, label, cx + (this.lowPieces.isEmpty() ? 0.0F : 3.0F), 8.0F, HudRenderUtil.withAlpha(-12074, 0.78F + 0.22F * pulse), true
            );
         }
      }
   }
}
