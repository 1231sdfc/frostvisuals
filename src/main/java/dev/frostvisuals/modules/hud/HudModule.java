package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.HudConfigAware;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public abstract class HudModule extends Module implements HudConfigAware {
   public static final float MIN_SCALE = 0.4F;
   public static final float MAX_SCALE = 2.5F;
   protected float x;
   protected float y;
   protected float width;
   protected float height;
   protected float scale = 1.0F;
   private final float defaultX;
   private final float defaultY;
   protected final NumberSetting scaleSetting;
   private boolean anchoredRight = false;
   private float rightMargin = 0.0F;
   private boolean anchoredBottom = false;
   private float bottomMargin = 0.0F;
   private int lastScreenW = 0;
   private int lastScreenH = 0;

   protected HudModule(String name, String description, boolean defaultEnabled, float defaultX, float defaultY, float width, float height) {
      super(name, description, Category.HUD, defaultEnabled);
      this.x = defaultX;
      this.y = defaultY;
      this.defaultX = defaultX;
      this.defaultY = defaultY;
      this.width = width;
      this.height = height;
      this.scaleSetting = this.addSetting(new NumberSetting("Scale", "Individual HUD element size multiplier", 1.0, 0.4F, 2.5, 0.05, "x"));
      this.scaleSetting.onChange(val -> {
         if (val != null) {
            this.scale = val.floatValue();
         }
      });
   }

   public abstract void renderHud(DrawContext drawContext, float f, boolean bl);

   public void renderPositioned(DrawContext context, float tickDelta, boolean previewMode) {
      if (this.isEnabled()) {
         if (!this.isDraggable()) {
            this.renderHud(context, tickDelta, previewMode);
         } else {
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(this.x, this.y);
            context.getMatrices().scale(this.scale, this.scale);
            this.renderHud(context, tickDelta, previewMode);
            context.getMatrices().popMatrix();
         }
      }
   }

   public boolean isDraggable() {
      return true;
   }

   public boolean isVisibleInEditor() {
      return this.isEnabled();
   }

   @Override
   public float getHudX() {
      return this.x;
   }

   @Override
   public void setHudX(float x) {
      this.x = Math.max(0.0F, x);
      if (this.lastScreenW > 0) {
         float distRight = this.lastScreenW - (this.x + this.getScaledWidth());
         this.anchoredRight = distRight <= 16.0F && this.x > this.lastScreenW * 0.5F;
         this.rightMargin = Math.max(0.0F, distRight);
      }
   }

   @Override
   public float getHudY() {
      return this.y;
   }

   @Override
   public void setHudY(float y) {
      this.y = Math.max(0.0F, y);
      if (this.lastScreenH > 0) {
         float distBottom = this.lastScreenH - (this.y + this.getScaledHeight());
         this.anchoredBottom = distBottom <= 16.0F && this.y > this.lastScreenH * 0.5F;
         this.bottomMargin = Math.max(0.0F, distBottom);
      }
   }

   @Override
   public float getHudScale() {
      return this.scale;
   }

   @Override
   public void setHudScale(float scale) {
      float clamped = Math.max(0.4F, Math.min(2.5F, Math.round(scale * 20.0F) / 20.0F));
      this.scale = clamped;
      if (Math.abs(this.scaleSetting.getFloat() - clamped) > 0.001F) {
         this.scaleSetting.setValue((double)clamped);
      }
   }

   public float getWidth() {
      return this.width;
   }

   public float getHeight() {
      return this.height;
   }

   public float getScaledWidth() {
      return this.width * this.scale;
   }

   public float getScaledHeight() {
      return this.height * this.scale;
   }

   public float getDefaultX() {
      return this.defaultX;
   }

   public float getDefaultY() {
      return this.defaultY;
   }

   public boolean isAnchoredRight() {
      return this.anchoredRight;
   }

   public float getRightMargin() {
      return this.rightMargin;
   }

   public boolean isAnchoredBottom() {
      return this.anchoredBottom;
   }

   public float getBottomMargin() {
      return this.bottomMargin;
   }

   public void restoreAnchors(boolean ar, float rm, boolean ab, float bm) {
      this.anchoredRight = ar;
      this.rightMargin = Math.max(0.0F, rm);
      this.anchoredBottom = ab;
      this.bottomMargin = Math.max(0.0F, bm);
   }

   public void resetPosition() {
      this.x = this.defaultX;
      this.y = this.defaultY;
      this.anchoredRight = this.defaultX >= 900.0F;
      this.rightMargin = 4.0F;
      this.anchoredBottom = false;
      this.bottomMargin = 0.0F;
      this.setHudScale(1.0F);
      ConfigManager.INSTANCE.markDirty();
   }

   public void clampToScreen(int screenWidth, int screenHeight) {
      if (this.isDraggable() && screenWidth > 0 && screenHeight > 0) {
         if (this.lastScreenW == 0 && this.lastScreenH == 0) {
            if (this.x >= screenWidth - this.getScaledWidth() - 12.0F && this.x > screenWidth * 0.5F) {
               this.anchoredRight = true;
               this.rightMargin = Math.max(4.0F, Math.min(14.0F, screenWidth - (this.x + this.getScaledWidth())));
            }

            if (this.y >= screenHeight - this.getScaledHeight() - 12.0F && this.y > screenHeight * 0.5F) {
               this.anchoredBottom = true;
               this.bottomMargin = Math.max(4.0F, Math.min(14.0F, screenHeight - (this.y + this.getScaledHeight())));
            }
         } else if (screenWidth != this.lastScreenW || screenHeight != this.lastScreenH) {
            if (this.anchoredRight) {
               this.x = Math.max(0.0F, screenWidth - this.getScaledWidth() - this.rightMargin);
            }

            if (this.anchoredBottom) {
               this.y = Math.max(0.0F, screenHeight - this.getScaledHeight() - this.bottomMargin);
            }
         }

         this.lastScreenW = screenWidth;
         this.lastScreenH = screenHeight;
         float maxX = Math.max(0.0F, screenWidth - this.getScaledWidth());
         float maxY = Math.max(0.0F, screenHeight - this.getScaledHeight());
         this.x = Math.max(0.0F, Math.min(maxX, this.x));
         this.y = Math.max(0.0F, Math.min(maxY, this.y));
      }
   }

   protected static float frameDeltaSeconds(long[] lastNanosHolder) {
      long now = System.nanoTime();
      long prev = lastNanosHolder[0];
      lastNanosHolder[0] = now;
      return prev == 0L ? 0.016F : Math.min(0.05F, Math.max(0.001F, (float)(now - prev) / 1.0E9F));
   }

   protected static boolean hasWorld(MinecraftClient mc) {
      return mc != null && mc.player != null && mc.world != null;
   }
}
