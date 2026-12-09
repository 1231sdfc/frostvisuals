package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class NotificationsModule extends HudModule {
   public static NotificationsModule INSTANCE;
   public final BooleanSetting onModuleToggle = this.addSetting(new BooleanSetting("Module Toggles", "Show toast when toggling modules", true));
   public final BooleanSetting onTotemPop = this.addSetting(new BooleanSetting("Totem Pops", "Show toast when an enemy pops a totem", true));
   public final NumberSetting duration = this.addSetting(new NumberSetting("Duration", "Notification display time", 2.4, 1.0, 6.0, 0.2, "s"));
   private final List<NotificationsModule.Toast> toasts = new ArrayList<>(8);
   private final List<NotificationsModule.Toast> activeBuf = new ArrayList<>(8);
   private final long[] lastFrameNanos = new long[1];

   public NotificationsModule() {
      super("Notifications", "Animated slide-in notifications for toggles, configs, and PvP events.", true, 1200.0F, 880.0F, 154.0F, 68.0F);
      INSTANCE = this;
   }

   public static void push(String title, String subtitle, int color) {
      if (INSTANCE != null && INSTANCE.isEnabled()) {
         INSTANCE.enqueue(title, subtitle, color);
      }
   }

   public static void pushToggle(String moduleLabel, boolean enabled) {
      if (INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.onModuleToggle.isEnabled()) {
         int col = enabled ? -11802456 : -38792;
         String sub = Lang.isRussian() ? (enabled ? "Включено" : "Выключено") : (enabled ? "Enabled" : "Disabled");
         INSTANCE.enqueue(moduleLabel, sub, col);
      }
   }

   private void enqueue(String title, String subtitle, int color) {
      long ttl = Math.round(this.duration.getFloat() * 1000.0F);
      synchronized (this.toasts) {
         this.toasts.add(new NotificationsModule.Toast(title != null ? title : "", subtitle != null ? subtitle : "", color, ttl));

         while (this.toasts.size() > 5) {
            this.toasts.remove(0);
         }
      }
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      if (previewMode || !this.toasts.isEmpty()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         TextRenderer tr = mc.textRenderer;
         if (tr != null) {
            float dt = frameDeltaSeconds(this.lastFrameNanos);
            long now = System.currentTimeMillis();
            this.activeBuf.clear();
            synchronized (this.toasts) {
               Iterator<NotificationsModule.Toast> it = this.toasts.iterator();

               while (it.hasNext()) {
                  NotificationsModule.Toast t = it.next();
                  if (now - t.createdMs > t.ttlMs + 350L) {
                     it.remove();
                  } else {
                     this.activeBuf.add(t);
                  }
               }
            }

            List<NotificationsModule.Toast> active = this.activeBuf;
            if (active.isEmpty() && previewMode) {
               int acc = ThemeManager.INSTANCE.getSmoothAccentColor();
               NotificationsModule.Toast sample1 = new NotificationsModule.Toast("Target HUD", Lang.tr("Enabled"), -11802456, 3000L);
               sample1.slideAnim = 1.0F;
               NotificationsModule.Toast sample2 = new NotificationsModule.Toast("FrostVisuals", "v4.0.2", acc, 3000L);
               sample2.slideAnim = 1.0F;
               active.add(sample1);
               active.add(sample2);
            }

            float cardW = 152.0F;
            float cardH = 30.0F;
            float gap = 5.0F;
            this.width = cardW + 4.0F;
            this.height = Math.max(cardH, active.size() * (cardH + gap) - gap);
            if (!active.isEmpty()) {
               boolean hard = HudStyleRenderer.isHardStyle();
               float radius = hard ? 0.0F : 6.5F;

               for (int i = 0; i < active.size(); i++) {
                  NotificationsModule.Toast toast = active.get(i);
                  long age = now - toast.createdMs;
                  boolean fadingOut = !previewMode && age > toast.ttlMs;
                  float targetSlide = fadingOut ? 0.0F : 1.0F;
                  toast.slideAnim = toast.slideAnim + (targetSlide - toast.slideAnim) * Math.min(1.0F, dt * 14.0F);
                  float anim = Math.max(0.0F, Math.min(1.0F, toast.slideAnim));
                  if (!(anim <= 0.02F)) {
                     float slideOffset = (1.0F - anim) * (cardW + 18.0F);
                     float py = this.height - (i + 1) * cardH - i * gap;
                     HudRenderUtil.drawFrostedPanel(context, slideOffset, py, cardW, cardH, radius, toast.accentColor, anim);
                     float barW = hard ? 2.5F : 3.0F;
                     if (!hard && dev.frostvisuals.gui.SmoothShapeRenderer.ensureInitialized()) {
                        dev.frostvisuals.gui.SmoothShapeRenderer.drawSoftGlow(
                           context, slideOffset + 4.5F, py + 5.0F, barW, cardH - 12.0F, 1.5F, 3.0F, HudRenderUtil.withAlpha(toast.accentColor, 0.48F * anim)
                        );
                     }
                     HudRenderUtil.drawRoundedRect(
                        context,
                        slideOffset + 4.5F,
                        py + 5.0F,
                        barW,
                        cardH - 12.0F,
                        hard ? 0.0F : 1.5F,
                        HudRenderUtil.withAlpha(toast.accentColor, 0.96F * anim)
                     );
                     float tx = slideOffset + 11.5F;
                     HudRenderUtil.drawScaledText(context, tr, toast.title, tx, py + 5.0F, 0.9F, HudRenderUtil.withAlpha(-328193, anim), true);
                     HudRenderUtil.drawScaledText(context, tr, toast.subtitle, tx, py + 15.2F, 0.76F, HudRenderUtil.withAlpha(-3089173, anim), false);
                     float remain = previewMode ? 0.68F : Math.max(0.0F, Math.min(1.0F, 1.0F - (float)age / Math.max(1.0F, (float)toast.ttlMs)));
                     if (remain > 0.01F) {
                        float pBarW = Math.max(4.0F, (cardW - 12.0F) * remain);
                        int pEnd = ThemeManager.INSTANCE.lerpColor(toast.accentColor, 0xFFFFFFFF, 0.32F);
                        HudRenderUtil.drawHorizontalGradientRounded(
                           context,
                           slideOffset + 6.0F,
                           py + cardH - 3.6F,
                           pBarW,
                           2.2F,
                           hard ? 0.0F : 1.1F,
                           HudRenderUtil.withAlpha(toast.accentColor, 0.92F * anim),
                           HudRenderUtil.withAlpha(pEnd, 0.92F * anim)
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static final class Toast {
      final String title;
      final String subtitle;
      final int accentColor;
      final long createdMs;
      final long ttlMs;
      float slideAnim = 0.0F;

      Toast(String title, String subtitle, int accentColor, long ttlMs) {
         this.title = title;
         this.subtitle = subtitle;
         this.accentColor = accentColor;
         this.createdMs = System.currentTimeMillis();
         this.ttlMs = ttlMs;
      }
   }
}
