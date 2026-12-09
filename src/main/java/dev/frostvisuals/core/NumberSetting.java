package dev.frostvisuals.core;

import java.util.Locale;

public class NumberSetting extends Setting<Double> {
   private final double min;
   private final double max;
   private final double step;
   private final String suffix;

   public NumberSetting(String name, double defaultValue, double min, double max, double step) {
      this(name, "", defaultValue, min, max, step, "");
   }

   public NumberSetting(String name, double defaultValue, double min, double max, double step, String suffix) {
      this(name, "", defaultValue, min, max, step, suffix);
   }

   public NumberSetting(String name, String description, double defaultValue, double min, double max, double step) {
      this(name, description, defaultValue, min, max, step, "");
   }

   public NumberSetting(String name, String description, double defaultValue, double min, double max, double step, String suffix) {
      super(name, description, clampAndSnap(defaultValue, min, max, step));
      this.min = min;
      this.max = max;
      this.step = step;
      this.suffix = suffix == null ? "" : suffix;
   }

   private static double clampAndSnap(double val, double min, double max, double step) {
      double clamped = Math.max(min, Math.min(max, val));
      if (step > 0.0) {
         clamped = Math.round((clamped - min) / step) * step + min;
         clamped = Math.max(min, Math.min(max, clamped));
         clamped = Math.round(clamped * 10000.0) / 10000.0;
      }

      return clamped;
   }

   public void setValue(Double value) {
      if (value != null) {
         super.setValue(clampAndSnap(value, this.min, this.max, this.step));
      }
   }

   public double getMin() {
      return this.min;
   }

   public double getMax() {
      return this.max;
   }

   public double getStep() {
      return this.step;
   }

   public String getSuffix() {
      return this.suffix;
   }

   public float getFloat() {
      return this.getValue().floatValue();
   }

   public int getInt() {
      return (int)Math.round(this.getValue());
   }

   public float getProgress() {
      return this.max <= this.min ? 0.0F : (float)((this.getValue() - this.min) / (this.max - this.min));
   }

   public void setFromProgress(float progress) {
      float clamped = Math.max(0.0F, Math.min(1.0F, progress));
      this.setValue(this.min + clamped * (this.max - this.min));
   }

   public String getFormattedValue() {
      double v = this.getValue();
      String numStr;
      if (this.step >= 1.0 && Math.abs(v - Math.rint(v)) < 1.0E-4) {
         numStr = Integer.toString((int)Math.rint(v));
      } else if (this.step >= 0.1) {
         numStr = String.format(Locale.ROOT, "%.1f", v);
         if (numStr.endsWith(".0")) {
            numStr = numStr.substring(0, numStr.length() - 2);
         }
      } else {
         numStr = String.format(Locale.ROOT, "%.2f", v);
      }

      return this.suffix.isEmpty() ? numStr : numStr + this.suffix;
   }
}
