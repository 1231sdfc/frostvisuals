package dev.frostvisuals.core;

public class StringSetting extends Setting<String> {
   public StringSetting(String name, String defaultValue) {
      this(name, "", defaultValue);
   }

   public StringSetting(String name, String description, String defaultValue) {
      super(name, description, defaultValue == null ? "" : defaultValue);
   }

   public void setValue(String value) {
      super.setValue(value == null ? "" : value);
   }
}
