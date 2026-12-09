package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ThemeManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

public class PotionsHudModule extends HudModule {
   private static final Comparator<StatusEffectInstance> DURATION_COMPARATOR = Comparator.comparingInt(StatusEffectInstance::getDuration);
   private final BooleanSetting showIcons = this.addSetting(new BooleanSetting("Show Icons", true));
   private final BooleanSetting blinkLow = this.addSetting(new BooleanSetting("Blink Low", true));
   private final BooleanSetting compact = this.addSetting(new BooleanSetting("Compact", false));
   private final List<PotionsHudModule.PotionEntry> cachedEntries = new ArrayList<>(8);
   private final List<StatusEffectInstance> sortBuf = new ArrayList<>(8);
   private long lastCollectMs = 0L;

   public PotionsHudModule() {
      super("Potions HUD", "Lists active potion effects with Roman numerals and countdown timers.", true, 12.0F, 52.0F, 118.0F, 76.0F);
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      TextRenderer tr = mc.textRenderer;
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      List<PotionsHudModule.PotionEntry> entries = this.collectEntries(mc, previewMode);
      if (!entries.isEmpty()) {
         long nowMs = System.currentTimeMillis();
         float blinkPulse = 0.55F + 0.45F * (float)Math.sin(nowMs / 160.0);
         if (HudStyleRenderer.isGlassStyle() && !this.compact.isEnabled()) {
            this.renderGlassPotions(context, tr, entries, accent, blinkPulse);
         } else {
            float rowH = this.compact.isEnabled() ? 16.0F : 20.0F;
            float gap = 3.0F;
            float iconSpace = this.showIcons.isEnabled() ? (this.compact.isEnabled() ? 16.0F : 19.0F) : 0.0F;
            float maxWidth = 104.0F;

            for (PotionsHudModule.PotionEntry entry : entries) {
               float rowW = 10.0F
                  + iconSpace
                  + HudRenderUtil.getTextWidth(tr, entry.label())
                  + 12.0F
                  + HudRenderUtil.getTextWidth(tr, entry.durationText())
                  + 8.0F;
               maxWidth = Math.max(maxWidth, rowW);
            }

            this.width = maxWidth;
            this.height = entries.size() * rowH + (entries.size() - 1) * gap;
            float curY = 0.0F;
            boolean iconsOn = this.showIcons.isEnabled();
            int iconSize = this.compact.isEnabled() ? 12 : 14;

            for (int i = 0; i < entries.size(); i++) {
               PotionsHudModule.PotionEntry entry = entries.get(i);
               HudRenderUtil.drawFrostedPanel(context, 0.0F, curY, this.width, rowH, 6.0F, accent, 0.96F);
               if (!HudStyleRenderer.isGlassStyle() && !HudStyleRenderer.isHardStyle()) {
                  int stripColor = entry.low() && this.blinkLow.isEnabled()
                     ? HudRenderUtil.withAlpha(-45747, blinkPulse)
                     : HudRenderUtil.withAlpha(entry.effectColor() | 0xFF000000, 0.85F);
                  HudRenderUtil.drawRoundedRect(context, 3.0F, curY + 4.0F, 2.0F, rowH - 8.0F, 1.0F, stripColor);
               }

               float textX = iconsOn && entry.effectType() != null ? 8.0F + iconSize + 5.0F : 8.0F;
               float textY = curY + (rowH - 8.0F) * 0.5F;
               HudRenderUtil.drawText(context, tr, entry.label(), textX, textY, -722689, true);
               int timeColor = entry.low() && this.blinkLow.isEnabled() ? HudRenderUtil.withAlpha(-43691, blinkPulse) : -4667688;
               float timeX = this.width - HudRenderUtil.getTextWidth(tr, entry.durationText()) - 7.0F;
               HudRenderUtil.drawText(context, tr, entry.durationText(), timeX, textY, timeColor, true);
               curY += rowH + gap;
            }

            if (iconsOn) {
               dev.frostvisuals.gui.SmoothBatcher.flush(context);
               curY = 0.0F;
               for (int i = 0; i < entries.size(); i++) {
                  PotionsHudModule.PotionEntry entry = entries.get(i);
                  if (entry.effectType() != null) {
                     int iconY = Math.round(curY + (rowH - iconSize) * 0.5F);
                     Identifier tex = InGameHud.getEffectTexture(entry.effectType());
                     context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, tex, 8, iconY, iconSize, iconSize);
                  }
                  curY += rowH + gap;
               }
            }
         }
      }
   }

   private void renderGlassPotions(DrawContext ctx, TextRenderer tr, List<PotionsHudModule.PotionEntry> entries, int accent, float blinkPulse) {
      float rowH = 24.0F;
      float gap = 4.0F;
      int iconSize = 14;
      boolean iconsOn = this.showIcons.isEnabled();
      float iconSpace = iconsOn ? iconSize + 7.0F : 0.0F;
      float nameScale = 0.94F;
      float timeScale = 0.78F;
      float maxW = 96.0F;

      for (int i = 0; i < entries.size(); i++) {
         PotionsHudModule.PotionEntry entry = entries.get(i);
         float textW = Math.max(
            HudRenderUtil.getScaledTextWidth(tr, entry.label(), nameScale), HudRenderUtil.getScaledTextWidth(tr, entry.durationText(), timeScale)
         );
         maxW = Math.max(maxW, 8.0F + iconSpace + textW + 10.0F);
      }

      this.width = maxW;
      this.height = entries.size() * rowH + (entries.size() - 1) * gap;
      float curY = 0.0F;

      for (int i = 0; i < entries.size(); i++) {
         PotionsHudModule.PotionEntry entry = entries.get(i);
         HudRenderUtil.drawFrostedPanel(ctx, 0.0F, curY, this.width, rowH, 7.0F, accent, 1.0F);
         float textX = 8.0F;
         if (iconsOn) {
            if (entry.effectType() == null) {
               int iconY = Math.round(curY + (rowH - iconSize) * 0.5F);
               int orbCol = HudRenderUtil.withAlpha(entry.effectColor() | 0xFF000000, 0.9F);
               HudRenderUtil.drawRoundedRect(ctx, textX + 2.0F, iconY + 2.0F, iconSize - 4.0F, iconSize - 4.0F, 5.0F, orbCol);
            }
            textX += iconSize + 6.0F;
         }

         HudRenderUtil.drawScaledText(ctx, tr, entry.label(), textX, curY + 4.2F, nameScale, -525569, true);
         int timeColor = entry.low() && this.blinkLow.isEnabled() ? HudRenderUtil.withAlpha(-39322, blinkPulse) : -3813154;
         HudRenderUtil.drawScaledText(ctx, tr, entry.durationText(), textX, curY + 13.8F, timeScale, timeColor, false);
         curY += rowH + gap;
      }

      if (iconsOn) {
         dev.frostvisuals.gui.SmoothBatcher.flush(ctx);
         curY = 0.0F;
         for (int i = 0; i < entries.size(); i++) {
            PotionsHudModule.PotionEntry entry = entries.get(i);
            if (entry.effectType() != null) {
               int iconY = Math.round(curY + (rowH - iconSize) * 0.5F);
               Identifier tex = InGameHud.getEffectTexture(entry.effectType());
               ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, tex, 8, iconY, iconSize, iconSize);
            }
            curY += rowH + gap;
         }
      }
   }

   private List<PotionsHudModule.PotionEntry> collectEntries(MinecraftClient mc, boolean previewMode) {
      long now = System.currentTimeMillis();
      if (!previewMode && now - this.lastCollectMs < 200L) {
         return this.cachedEntries;
      } else {
         this.lastCollectMs = now;
         this.cachedEntries.clear();
         if (mc.player != null && !mc.player.getStatusEffects().isEmpty()) {
            this.sortBuf.clear();
            this.sortBuf.addAll(mc.player.getStatusEffects());
            this.sortBuf.sort(DURATION_COMPARATOR);

            for (int i = 0; i < this.sortBuf.size(); i++) {
               StatusEffectInstance inst = this.sortBuf.get(i);
               RegistryEntry<StatusEffect> type = inst.getEffectType();
               String name = type.value().getName().getString();
               String roman = HudRenderUtil.toRoman(inst.getAmplifier() + 1);
               String label = name + " " + roman;
               boolean infinite = inst.isInfinite();
               String dur = infinite ? "∞" : HudRenderUtil.formatDuration(inst.getDuration());
               boolean low = !infinite && inst.getDuration() < 200;
               this.cachedEntries.add(new PotionsHudModule.PotionEntry(type, label, dur, low, type.value().getColor()));
            }

            return this.cachedEntries;
         } else {
            if (previewMode) {
               this.cachedEntries.add(new PotionsHudModule.PotionEntry(null, "Speed II", "02:34", false, -10690049));
               this.cachedEntries.add(new PotionsHudModule.PotionEntry(null, "Strength II", "01:15", false, -14592));
               this.cachedEntries.add(new PotionsHudModule.PotionEntry(null, "Fire Resistance", "05:40", false, -30669));
            }

            return this.cachedEntries;
         }
      }
   }

   private record PotionEntry(RegistryEntry<StatusEffect> effectType, String label, String durationText, boolean low, int effectColor) {
   }
}
