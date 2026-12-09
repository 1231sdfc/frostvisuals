package dev.frostvisuals.core;

import java.awt.Color;

public class ColorSetting extends Setting<Integer> {
   private float hue;
   private float saturation;
   private float brightness;
   private float alpha;
   private boolean syncTheme;

   public ColorSetting(String name, int defaultArgb) {
      this(name, "", defaultArgb, true);
   }

   public ColorSetting(String name, int defaultArgb, boolean syncTheme) {
      this(name, "", defaultArgb, syncTheme);
   }

   public ColorSetting(String name, String description, int defaultArgb, boolean syncTheme) {
      super(name, description, defaultArgb);
      this.syncTheme = syncTheme;
      this.extractHsb(defaultArgb);
   }

   private void extractHsb(int argb) {
      int a = argb >>> 24 & 0xFF;
      int r = argb >>> 16 & 0xFF;
      int g = argb >>> 8 & 0xFF;
      int b = argb & 0xFF;
      float[] hsb = Color.RGBtoHSB(r, g, b, null);
      this.hue = hsb[0];
      this.saturation = hsb[1];
      this.brightness = hsb[2];
      this.alpha = a / 255.0F;
   }

   private void rebuildArgb() {
      int rgb = Color.HSBtoRGB(this.hue, this.saturation, this.brightness) & 16777215;
      int a = Math.max(0, Math.min(255, Math.round(this.alpha * 255.0F)));
      this.value = a << 24 | rgb;
      this.notifyChange();
   }

   public void setValue(Integer value) {
      if (value != null) {
         this.extractHsb(value);
         super.setValue(value);
      }
   }

   public float getHue() {
      return this.hue;
   }

   public void setHue(float hue) {
      this.hue = Math.max(0.0F, Math.min(1.0F, hue));
      if (this.saturation < 0.05F) {
         this.saturation = 0.85F;
      }

      if (this.brightness < 0.05F) {
         this.brightness = 1.0F;
      }

      this.rebuildArgb();
   }

   public float getSaturation() {
      return this.saturation;
   }

   public void setSaturation(float saturation) {
      this.saturation = Math.max(0.0F, Math.min(1.0F, saturation));
      this.rebuildArgb();
   }

   public float getBrightness() {
      return this.brightness;
   }

   public void setBrightness(float brightness) {
      this.brightness = Math.max(0.0F, Math.min(1.0F, brightness));
      this.rebuildArgb();
   }

   public float getAlpha() {
      return this.alpha;
   }

   public void setAlpha(float alpha) {
      this.alpha = Math.max(0.0F, Math.min(1.0F, alpha));
      this.rebuildArgb();
   }

   public void setHSB(float hue, float saturation, float brightness) {
      this.hue = Math.max(0.0F, Math.min(1.0F, hue));
      this.saturation = Math.max(0.0F, Math.min(1.0F, saturation));
      this.brightness = Math.max(0.0F, Math.min(1.0F, brightness));
      this.rebuildArgb();
   }

   public boolean isSyncTheme() {
      return this.syncTheme;
   }

   public void setSyncTheme(boolean syncTheme) {
      this.syncTheme = syncTheme;
      this.notifyChange();
   }

   public int getEffectiveColor() {
      int base = this.syncTheme ? ThemeManager.INSTANCE.getAccentColor() : this.getValue();
      return ThemeManager.INSTANCE.withAlpha(base, this.alpha);
   }

   public int getEffectiveColor(float extraAlpha) {
      int base = this.syncTheme ? ThemeManager.INSTANCE.getAccentColor() : this.getValue();
      return ThemeManager.INSTANCE.withAlpha(base, this.alpha * extraAlpha);
   }
}
