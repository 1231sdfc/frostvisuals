package dev.frostvisuals.core;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ModeSetting extends Setting<String> {
   private final List<String> modes;
   private Map<String, String> aliases;

   public ModeSetting(String name, String defaultValue, List<String> modes) {
      this(name, "", defaultValue, modes);
   }

   public ModeSetting(String name, String description, String defaultValue, List<String> modes) {
      super(name, description, defaultValue);
      this.modes = List.copyOf(modes);
      if (!this.modes.isEmpty() && !this.modes.contains(defaultValue)) {
         this.value = this.modes.get(0);
      }
   }

   public ModeSetting addAlias(String oldName, String targetName) {
      if (oldName != null && targetName != null) {
         if (this.aliases == null) {
            this.aliases = new HashMap<>(4);
         }
         this.aliases.put(oldName.toLowerCase(Locale.ROOT), targetName);
      }
      return this;
   }

   public void setValue(String value) {
      if (value != null) {
         String resolved = value;
         if (this.aliases != null) {
            String mapped = this.aliases.get(value.toLowerCase(Locale.ROOT));
            if (mapped != null) {
               resolved = mapped;
            }
         }
         for (String mode : this.modes) {
            if (mode.equalsIgnoreCase(resolved)) {
               super.setValue(mode);
               return;
            }
         }
      }
   }

   public List<String> getModes() {
      return this.modes;
   }

   public int getIndex() {
      for (int i = 0; i < this.modes.size(); i++) {
         if (this.modes.get(i).equalsIgnoreCase(this.getValue())) {
            return i;
         }
      }

      return 0;
   }

   public void setIndex(int index) {
      if (!this.modes.isEmpty()) {
         int wrapped = (index % this.modes.size() + this.modes.size()) % this.modes.size();
         this.setValue(this.modes.get(wrapped));
      }
   }

   public void cycle() {
      this.cycleNext();
   }

   public void cycleNext() {
      this.setIndex(this.getIndex() + 1);
   }

   public void cyclePrev() {
      this.setIndex(this.getIndex() - 1);
   }

   public boolean is(String mode) {
      return this.getValue() != null && this.getValue().equalsIgnoreCase(mode);
   }
}
