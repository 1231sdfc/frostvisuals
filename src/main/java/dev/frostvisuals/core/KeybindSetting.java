package dev.frostvisuals.core;

public class KeybindSetting extends Setting<Integer> {
   public KeybindSetting(String name, String description, int defaultKeyCode) {
      super(name, description, defaultKeyCode);
   }

   public int getKeyCode() {
      return this.getValue() != null ? this.getValue() : -1;
   }

   public boolean isBound() {
      return KeybindManager.isValidCode(this.getKeyCode());
   }

   public boolean matches(int code) {
      return KeybindManager.isValidCode(code) && this.isBound() && this.getKeyCode() == code;
   }
}
