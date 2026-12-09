package dev.frostvisuals.core;

public class ActionSetting extends Setting<String> {
   private final Runnable action;

   public ActionSetting(String name, String buttonLabel, Runnable action) {
      super(name, "", buttonLabel == null ? name : buttonLabel);
      this.action = action;
   }

   public String getButtonLabel() {
      return this.getValue();
   }

   public void trigger() {
      if (this.action != null) {
         this.action.run();
      }
   }
}
