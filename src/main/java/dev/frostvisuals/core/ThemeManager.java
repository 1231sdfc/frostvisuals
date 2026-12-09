package dev.frostvisuals.core;

public final class ThemeManager {
   public enum ThemeAnimMode {
      STATIC("Static"),
      WAVE("Wave"),
      BREATHING("Breathing"),
      RAINBOW("Rainbow");

      private final String displayName;

      ThemeAnimMode(String displayName) {
         this.displayName = displayName;
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public ThemeAnimMode next() {
         ThemeAnimMode[] vals = values();
         return vals[(this.ordinal() + 1) % vals.length];
      }

      public static ThemeAnimMode fromId(String id) {
         if (id == null) {
            return STATIC;
         }
         for (ThemeAnimMode m : values()) {
            if (m.name().equalsIgnoreCase(id) || m.displayName.equalsIgnoreCase(id)) {
               return m;
            }
         }
         return STATIC;
      }
   }

   private static final int[] PRESETS = new int[]{-9505281, -11559681, -6394881, -38732, -42386, -12652376, -13736, -8678480, -13024682, -854273};
   private static final int[] SECONDARY_PRESETS = new int[]{-6527233, -11082497, -38712, -6394881, -26014, -11802369, -34215, -4666140, -9534808, -6564609};
   public static final ThemeManager INSTANCE = new ThemeManager();
   private int accentIndex = 0;
   private boolean useCustomColor = false;
   private int customAccentColor = -9505281;
   private boolean useCustomSecondary = false;
   private int customSecondaryColor = -6527233;
   private ThemeAnimMode animMode = ThemeAnimMode.STATIC;
   private float animTime = 0.0F;
   private int smoothAccentColor = PRESETS[0];
   private int smoothSecondaryColor = SECONDARY_PRESETS[0];

   private ThemeManager() {
   }

   public int[] getPresets() {
      return (int[])PRESETS.clone();
   }

   public int getAccentIndex() {
      return this.accentIndex;
   }

   public void setAccentIndex(int index) {
      if (index >= 0 && index < PRESETS.length) {
         this.accentIndex = index;
         this.useCustomColor = false;
         this.useCustomSecondary = false;
         ConfigManager.INSTANCE.markDirty();
      }
   }

   public boolean isUsingCustomColor() {
      return this.useCustomColor;
   }

   public int getCustomAccentColor() {
      return this.customAccentColor;
   }

   public void setCustomAccentColor(int argb) {
      this.customAccentColor = 0xFF000000 | argb & 16777215;
      this.useCustomColor = true;
      ConfigManager.INSTANCE.markDirty();
   }

   public boolean isUsingCustomSecondary() {
      return this.useCustomSecondary;
   }

   public int getCustomSecondaryColor() {
      return this.customSecondaryColor;
   }

   public void setCustomSecondaryColor(int argb) {
      this.customSecondaryColor = 0xFF000000 | argb & 16777215;
      this.useCustomSecondary = true;
      ConfigManager.INSTANCE.markDirty();
   }

   public ThemeAnimMode getAnimMode() {
      return this.animMode;
   }

   public void setAnimMode(ThemeAnimMode mode) {
      if (mode != null && this.animMode != mode) {
         this.animMode = mode;
         ConfigManager.INSTANCE.markDirty();
      }
   }

   public void cycleAnimMode() {
      this.setAnimMode(this.animMode.next());
   }

   public void loadAccentSilent(int index, boolean custom, int customRgb) {
      this.loadAccentSilent(index, custom, customRgb, false, -6527233, ThemeAnimMode.STATIC);
   }

   public void loadAccentSilent(int index, boolean custom, int customRgb, boolean customSec, int customSecRgb, ThemeAnimMode mode) {
      if (index >= 0 && index < PRESETS.length) {
         this.accentIndex = index;
      }

      this.useCustomColor = custom;
      this.customAccentColor = 0xFF000000 | customRgb & 16777215;
      this.useCustomSecondary = customSec;
      this.customSecondaryColor = 0xFF000000 | customSecRgb & 16777215;
      this.animMode = mode != null ? mode : ThemeAnimMode.STATIC;
      this.smoothAccentColor = this.getBaseAccentColor();
      this.smoothSecondaryColor = this.getBaseSecondaryColor();
   }

   public int getBaseAccentColor() {
      return this.useCustomColor ? this.customAccentColor : PRESETS[this.accentIndex];
   }

   public int getBaseSecondaryColor() {
      if (this.useCustomSecondary) {
         return this.customSecondaryColor;
      }
      return this.useCustomColor ? this.lerpColor(this.customAccentColor, -6527233, 0.45F) : SECONDARY_PRESETS[this.accentIndex];
   }

   public int getAccentColor() {
      return this.getAnimatedAccentColor(0.0F);
   }

   public int getSecondaryAccentColor() {
      if (this.animMode == ThemeAnimMode.RAINBOW) {
         float h = (this.animTime * 0.16F + 0.18F) % 1.0F;
         return 0xFF000000 | java.awt.Color.HSBtoRGB(h, 0.72F, 1.0F) & 0xFFFFFF;
      }
      if (this.animMode == ThemeAnimMode.WAVE) {
         float wave = 0.5F - 0.5F * (float)Math.cos(this.animTime * 2.4F + 1.57F);
         return this.lerpColor(this.smoothSecondaryColor, this.smoothAccentColor, wave);
      }
      if (this.animMode == ThemeAnimMode.BREATHING) {
         float breath = 0.5F + 0.5F * (float)Math.sin(this.animTime * 2.2F);
         return this.lerpColor(this.smoothSecondaryColor, 0xFFFFFFFF, breath * 0.22F);
      }
      return this.smoothSecondaryColor;
   }

   public int getAnimatedAccentColor(float phaseOffset) {
      int c1 = this.smoothAccentColor;
      int c2 = this.smoothSecondaryColor;
      return switch (this.animMode) {
         case STATIC -> phaseOffset == 0.0F ? this.getBaseAccentColor() : this.lerpColor(c1, c2, 0.5F + 0.5F * (float)Math.sin(phaseOffset));
         case WAVE -> {
            float wave = 0.5F + 0.5F * (float)Math.sin(this.animTime * 2.4F + phaseOffset);
            yield this.lerpColor(c1, c2, wave);
         }
         case BREATHING -> {
            float breath = 0.5F + 0.5F * (float)Math.sin(this.animTime * 2.2F + phaseOffset * 0.5F);
            int base = this.lerpColor(c1, c2, 0.35F * breath);
            yield this.lerpColor(base, 0xFFFFFFFF, breath * 0.24F);
         }
         case RAINBOW -> {
            float h = (this.animTime * 0.16F + phaseOffset * 0.08F) % 1.0F;
            if (h < 0.0F) {
               h += 1.0F;
            }
            yield 0xFF000000 | java.awt.Color.HSBtoRGB(h, 0.72F, 1.0F) & 0xFFFFFF;
         }
      };
   }

   public int getAccentColor(float alpha) {
      return this.withAlpha(this.getAccentColor(), alpha);
   }

   public int getSmoothAccentColor() {
      return this.animMode == ThemeAnimMode.STATIC ? this.smoothAccentColor : this.getAnimatedAccentColor(0.0F);
   }

   public void tickAnimation(float deltaSeconds) {
      float dt = Math.min(0.05F, Math.max(0.001F, deltaSeconds));
      this.animTime = (this.animTime + dt) % 10000.0F;
      float t = Math.min(1.0F, Math.max(0.0F, dt * 12.0F));
      this.smoothAccentColor = this.lerpColor(this.smoothAccentColor, this.getBaseAccentColor(), t);
      this.smoothSecondaryColor = this.lerpColor(this.smoothSecondaryColor, this.getBaseSecondaryColor(), t);
   }

   public int withAlpha(int color, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
      return a << 24 | color & 16777215;
   }

   public int withAlpha(int color, int alpha255) {
      int a = Math.max(0, Math.min(255, alpha255));
      return a << 24 | color & 16777215;
   }

   public int lerpColor(int c1, int c2, float t) {
      float clamped = Math.max(0.0F, Math.min(1.0F, t));
      int a1 = c1 >>> 24 & 0xFF;
      int r1 = c1 >>> 16 & 0xFF;
      int g1 = c1 >>> 8 & 0xFF;
      int b1 = c1 & 0xFF;
      int a2 = c2 >>> 24 & 0xFF;
      int r2 = c2 >>> 16 & 0xFF;
      int g2 = c2 >>> 8 & 0xFF;
      int b2 = c2 & 0xFF;
      int a = Math.round(a1 + (a2 - a1) * clamped);
      int r = Math.round(r1 + (r2 - r1) * clamped);
      int g = Math.round(g1 + (g2 - g1) * clamped);
      int b = Math.round(b1 + (b2 - b1) * clamped);
      return a << 24 | r << 16 | g << 8 | b;
   }
}
