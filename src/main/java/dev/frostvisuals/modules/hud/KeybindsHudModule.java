package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.MacroManager;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.ModuleManager;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.GuiTextUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class KeybindsHudModule extends HudModule {
   public final BooleanSetting onlyEnabled = this.addSetting(new BooleanSetting("Only Enabled", "Only list bound modules that are currently enabled", false));
   public final BooleanSetting includeMacros = this.addSetting(new BooleanSetting("Include Macros", "Also display bound instant macros", true));
   public final BooleanSetting showHeader = this.addSetting(new BooleanSetting("Show Header", "Shows Keybinds header bar", true));

   private final List<BindEntry> entries = new ArrayList<>(12);
   private long lastRefreshMs = 0L;

   public KeybindsHudModule() {
      super("Keybinds HUD", "Displays bound modules & macros with sleek key badges and live state", false, 12.0F, 140.0F, 122.0F, 64.0F);
   }

   @Override
   public void renderHud(DrawContext ctx, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.textRenderer == null) {
         return;
      }
      TextRenderer tr = mc.textRenderer;
      long now = System.currentTimeMillis();
      if (previewMode || now - this.lastRefreshMs >= 150L) {
         this.lastRefreshMs = now;
         this.entries.clear();

         for (Module m : ModuleManager.INSTANCE.getModules()) {
            if (KeybindManager.isValidCode(m.getKeyCode())) {
               if (!this.onlyEnabled.isEnabled() || m.isEnabled()) {
                  this.entries.add(new BindEntry(Lang.moduleName(m), GuiTextUtil.getKeyName(m.getKeyCode()), m.isEnabled(), false));
               }
            }
         }

         if (this.includeMacros.isEnabled()) {
            for (MacroManager.Macro mac : MacroManager.INSTANCE.getMacros()) {
               if (mac.isEnabled() && KeybindManager.isValidCode(mac.getKeyCode())) {
                  this.entries.add(new BindEntry(mac.getName(), GuiTextUtil.getKeyName(mac.getKeyCode()), true, true));
               }
            }
         }

         if (this.entries.isEmpty() && previewMode) {
            this.entries.add(new BindEntry("Target ESP", "R", true, false));
            this.entries.add(new BindEntry("FreeLook", "ALT", false, false));
            this.entries.add(new BindEntry("Zoom", "C", true, false));
         }
      }

      if (this.entries.isEmpty()) {
         return;
      }

      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      float rowH = 14.0F;
      float headerH = this.showHeader.isEnabled() ? 16.0F : 0.0F;
      float pad = 6.0F;
      float maxW = 108.0F;

      for (BindEntry e : this.entries) {
         float lw = HudRenderUtil.getScaledTextWidth(tr, e.name, 0.78F);
         float kw = HudRenderUtil.getScaledTextWidth(tr, e.key, 0.72F) + 10.0F;
         maxW = Math.max(maxW, pad * 2.0F + 10.0F + lw + 12.0F + kw);
      }

      this.width = maxW;
      this.height = headerH + this.entries.size() * rowH + pad * 1.4F;

      int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
      HudRenderUtil.drawFrostedPanel(ctx, 0.0F, 0.0F, this.width, this.height, 8.0F, accent, 0.94F);

      float curY = 4.0F;
      if (this.showHeader.isEnabled()) {
         String hdr = Lang.tr("Keybinds");
         HudRenderUtil.drawScaledText(ctx, tr, hdr, pad, curY + 1.5F, 0.82F, accent, true);
         String cnt = String.valueOf(this.entries.size());
         float cw = HudRenderUtil.getScaledTextWidth(tr, cnt, 0.75F);
         HudRenderUtil.drawScaledText(ctx, tr, cnt, this.width - pad - cw, curY + 1.5F, 0.75F, HudRenderUtil.TEXT_MUTED, false);
         HudRenderUtil.drawHorizontalGradientRounded(
            ctx, pad, curY + headerH - 4.0F, this.width - pad * 2.0F, 1.0F, 0.5F,
            HudRenderUtil.withAlpha(accent, 0.5F), HudRenderUtil.withAlpha(secAccent, 0.45F)
         );
         curY += headerH - 2.0F;
      }

      for (int i = 0; i < this.entries.size(); i++) {
         BindEntry e = this.entries.get(i);
         int dotCol = e.macro ? 0xFFFFC857 : (e.active ? accent : 0xFF5A687A);
         HudRenderUtil.drawRoundedRect(ctx, pad, curY + 4.5F, 4.0F, 4.0F, 2.0F, dotCol);
         int nameCol = e.active ? HudRenderUtil.TEXT_PRIMARY : HudRenderUtil.TEXT_MUTED;
         HudRenderUtil.drawScaledText(ctx, tr, e.name, pad + 7.5F, curY + 3.0F, 0.78F, nameCol, true);

         float kw = HudRenderUtil.getScaledTextWidth(tr, e.key, 0.7F);
         float pillW = Math.max(14.0F, kw + 7.0F);
         float pillX = this.width - pad - pillW;
         if (e.active) {
            HudStyleRenderer.drawTintedGlassPill(ctx, pillX, curY + 1.5F, pillW, 11.0F, 4.0F, dotCol, 0.86F);
         } else {
            HudStyleRenderer.drawGlassSubPill(ctx, pillX, curY + 1.5F, pillW, 11.0F, 4.0F, 0.72F);
         }
         HudRenderUtil.drawScaledText(ctx, tr, e.key, pillX + (pillW - kw) * 0.5F, curY + 3.5F, 0.7F, e.active ? 0xFFFFFFFF : HudRenderUtil.TEXT_MUTED, false);
         curY += rowH;
      }
   }

   private record BindEntry(String name, String key, boolean active, boolean macro) {
   }
}
