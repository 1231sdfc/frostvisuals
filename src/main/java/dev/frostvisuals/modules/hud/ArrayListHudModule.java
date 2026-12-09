package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.ModuleManager;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.SmoothShapeRenderer;
import dev.frostvisuals.modules.visuals.ClickGuiModule;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class ArrayListHudModule extends HudModule {
   private static final String[] PREVIEW_ENTRIES = new String[]{"ToggleSprint", "FreeLook", "FullBright", "Animations", "Armor HUD", "Target HUD"};
   private static final int CAP_TOP_CYAN = -12783873;
   private static final int CAP_MID_BLUE = -9728257;
   private static final int CAP_BOT_VIOLET = -6527233;
   private final ModeSetting sortMode = this.addSetting(new ModeSetting("Sort Mode", "Width", List.of("Width", "Alphabetical")));
   private final BooleanSetting hideHudModules = this.addSetting(new BooleanSetting("Hide HUD Modules", false));
   private final BooleanSetting rightAccentCap = this.addSetting(new BooleanSetting("Right Accent Cap", true));
   private final BooleanSetting compact = this.addSetting(new BooleanSetting("Compact", false));
   private static final Comparator<ArrayListHudModule.Entry> SORT_ALPHA = (a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.label, b.label);
   private static final Comparator<ArrayListHudModule.Entry> SORT_WIDTH = (a, b) -> Float.compare(b.textW, a.textW);
   private final Map<String, ArrayListHudModule.Entry> entryPool = new HashMap<>(32);
   private final List<ArrayListHudModule.Entry> visibleEntries = new ArrayList<>(16);
   private final Set<String> activeKeys = new HashSet<>(24);
   private final long[] lastFrameNanos = new long[1];
   private long lastRebuildMs = 0L;
   private boolean sortDirty = true;
   private String lastSortMode = "";

   public ArrayListHudModule() {
      super("Active Modules", "Displays enabled modules as sleek frosted glass pills with a glowing edge accent.", true, 1200.0F, 12.0F, 92.0F, 110.0F);
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      TextRenderer tr = mc.textRenderer;
      if (tr != null) {
         float dt = frameDeltaSeconds(this.lastFrameNanos);
         float textScale = this.compact.isEnabled() ? 0.78F : 0.86F;
         long now = System.currentTimeMillis();
         if (previewMode || now - this.lastRebuildMs >= 100L) {
            this.lastRebuildMs = now;
            this.syncEntries(tr, textScale, previewMode);
            this.sortDirty = true;
         }

         String curSort = this.sortMode.getValue();
         if (!curSort.equals(this.lastSortMode)) {
            this.lastSortMode = curSort;
            this.sortDirty = true;
         }

         float rate = Math.min(1.0F, dt * 15.0F);
         boolean listChanged = false;
         if (this.sortDirty) {
            this.visibleEntries.clear();
            for (ArrayListHudModule.Entry e : this.entryPool.values()) {
               float target = e.active ? 1.0F : 0.0F;
               e.anim = e.anim + (target - e.anim) * rate;
               if (!e.active && e.anim < 0.02F) {
                  e.anim = 0.0F;
               } else {
                  if (e.active && e.anim > 0.995F) {
                     e.anim = 1.0F;
                  }
                  this.visibleEntries.add(e);
               }
            }
            listChanged = true;
         } else {
            for (int i = this.visibleEntries.size() - 1; i >= 0; i--) {
               ArrayListHudModule.Entry e = this.visibleEntries.get(i);
               float target = e.active ? 1.0F : 0.0F;
               if (e.anim != target) {
                  e.anim = e.anim + (target - e.anim) * rate;
                  if (!e.active && e.anim < 0.02F) {
                     e.anim = 0.0F;
                     this.visibleEntries.remove(i);
                  } else if (e.active && e.anim > 0.995F) {
                     e.anim = 1.0F;
                  }
               }
            }
         }

         if (!this.visibleEntries.isEmpty()) {
            if (listChanged) {
               this.sortDirty = false;
               this.visibleEntries.sort("Alphabetical".equalsIgnoreCase(curSort) ? SORT_ALPHA : SORT_WIDTH);
               if (this.visibleEntries.size() > 14) {
                  this.visibleEntries.subList(14, this.visibleEntries.size()).clear();
               }
            }

            boolean glass = HudStyleRenderer.isGlassStyle();
            boolean hard = HudStyleRenderer.isHardStyle();
            boolean showCap = this.rightAccentCap.isEnabled();
            int themeAccent = ThemeManager.INSTANCE.getSmoothAccentColor();
            int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
            float timeWave = (float)(now % 6000L) / 6000.0F * (float)(Math.PI * 2.0);
            float pillH = this.compact.isEnabled() ? 14.5F : 16.5F;
            float rowGap = this.compact.isEnabled() ? 2.5F : 3.2F;
            float padLeft = this.compact.isEnabled() ? 7.0F : 8.5F;
            float padRight = showCap ? (this.compact.isEnabled() ? 9.5F : 11.0F) : padLeft;
            float rightMargin = 4.0F;
            float maxPillW = 48.0F;
            float totalH = 0.0F;
            int count = this.visibleEntries.size();

            for (int i = 0; i < count; i++) {
               ArrayListHudModule.Entry ex = this.visibleEntries.get(i);
               float pw = ex.textW + padLeft + padRight;
               if (pw > maxPillW) {
                  maxPillW = pw;
               }

               totalH += (pillH + rowGap) * ex.anim;
            }

            this.width = maxPillW + rightMargin;
            this.height = Math.max(pillH, totalH - rowGap);
            int sw = context.getScaledWindowWidth();
            boolean alignRight = this.x + this.getScaledWidth() * 0.5F >= sw * 0.45F;
            float rightAnchorX = this.width - rightMargin;
            float pillRadius = hard ? 0.0F : (this.compact.isEnabled() ? 4.5F : 5.5F);
            boolean smooth = SmoothShapeRenderer.ensureInitialized();
            float cursorY = 0.0F;

            for (int i = 0; i < count; i++) {
               ArrayListHudModule.Entry ex = this.visibleEntries.get(i);
               float a = ex.anim;
               float pillW = ex.textW + padLeft + padRight;
               float slideX = (1.0F - a) * (pillW * 0.45F);
               float px = alignRight ? rightAnchorX - pillW + slideX : -slideX;
               float t = count <= 1 ? 0.0F : (float)i / (count - 1);
               float flowT = 0.5F + 0.5F * (float)Math.sin(t * 2.8F - timeWave);
               int rowAccent = ThemeManager.INSTANCE.lerpColor(themeAccent, secAccent, flowT);
               HudRenderUtil.drawFrostedPanel(context, px, cursorY, pillW, pillH, pillRadius, rowAccent, a);
               if (showCap) {
                  float capW = hard ? 2.2F : 3.0F;
                  float capH = hard ? pillH : Math.max(6.0F, pillH - 2.0F);
                  float capX = alignRight ? px + pillW - capW - (hard ? 0.0F : 0.8F) : px + (hard ? 0.0F : 0.8F);
                  float capY = cursorY + (pillH - capH) * 0.5F;
                  float capR = hard ? 0.0F : Math.min(2.0F, capW * 0.5F);
                  if (smooth && !hard && !dev.frostvisuals.core.RenderHooks.optimizerLowFpsActive) {
                     SmoothShapeRenderer.drawSoftGlow(context, capX, capY, capW, capH, capR, 3.2F, HudRenderUtil.withAlpha(rowAccent, 0.52F * a));
                  }

                  HudRenderUtil.drawRoundedRect(context, capX, capY, capW, capH, capR, HudRenderUtil.withAlpha(rowAccent, 0.96F * a));
                  if (!hard) {
                     SmoothShapeRenderer.fillSolid(
                        context,
                        Math.round(capX + 0.6F),
                        Math.round(capY + 1.5F),
                        Math.max(1, Math.round(capW - 1.2F)),
                        Math.max(2, Math.round(capH - 3.0F)),
                        HudRenderUtil.withAlpha(1442840575, a)
                     );
                  }
               }

               float textX = alignRight ? px + padLeft : px + (showCap ? padRight : padLeft);
               float textY = cursorY + (pillH - 8.0F * textScale) * 0.5F - 0.3F;
               HudRenderUtil.drawScaledText(context, tr, ex.label, textX, textY, textScale, HudRenderUtil.withAlpha(-328193, a), true);
               cursorY += (pillH + rowGap) * a;
            }
         }
      }
   }

   private void syncEntries(TextRenderer tr, float textScale, boolean previewMode) {
      this.activeKeys.clear();
      List<Module> modules = ModuleManager.INSTANCE.getModules();

      for (int i = 0; i < modules.size(); i++) {
         Module mod = modules.get(i);
         if (mod.isEnabled() && mod != this && !(mod instanceof ClickGuiModule) && (!this.hideHudModules.isEnabled() || mod.getCategory() != Category.HUD)) {
            String key = mod.getName();
            this.activeKeys.add(key);
            ArrayListHudModule.Entry e = this.entryPool.computeIfAbsent(key, k -> {
               ArrayListHudModule.Entry n = new ArrayListHudModule.Entry();
               n.key = k;
               n.anim = previewMode ? 1.0F : 0.05F;
               return n;
            });
            e.label = Lang.moduleName(mod);
            e.textW = HudRenderUtil.getScaledTextWidth(tr, e.label, textScale);
            e.active = true;
         }
      }

      if (this.activeKeys.isEmpty() && previewMode) {
         for (String sample : PREVIEW_ENTRIES) {
            this.activeKeys.add(sample);
            ArrayListHudModule.Entry e = this.entryPool.computeIfAbsent(sample, k -> {
               ArrayListHudModule.Entry n = new ArrayListHudModule.Entry();
               n.key = k;
               n.anim = 1.0F;
               return n;
            });
            e.label = Lang.tr(sample);
            e.textW = HudRenderUtil.getScaledTextWidth(tr, e.label, textScale);
            e.active = true;
         }
      }

      for (ArrayListHudModule.Entry e : this.entryPool.values()) {
         if (!this.activeKeys.contains(e.key)) {
            e.active = false;
         }
      }
   }

   private static int gradientAccent(float t) {
      return t <= 0.5F
         ? ThemeManager.INSTANCE.lerpColor(-12783873, -9728257, t * 2.0F)
         : ThemeManager.INSTANCE.lerpColor(-9728257, -6527233, (t - 0.5F) * 2.0F);
   }

   private static final class Entry {
      String key;
      String label;
      float textW;
      boolean active;
      float anim;
   }
}
