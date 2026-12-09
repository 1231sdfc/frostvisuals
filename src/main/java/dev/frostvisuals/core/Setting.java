package dev.frostvisuals.core;

import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class Setting<T> {
   private final String name;
   private final String description;
   private final T defaultValue;
   protected T value;
   private Supplier<Boolean> visibility = () -> true;
   private Consumer<T> onChange;

   protected Setting(String name, String description, T defaultValue) {
      this.name = name;
      this.description = description;
      this.defaultValue = defaultValue;
      this.value = defaultValue;
   }

   public String getName() {
      return this.name;
   }

   public String getDescription() {
      return this.description;
   }

   public T getDefaultValue() {
      return this.defaultValue;
   }

   public T getValue() {
      return this.value;
   }

   public void setValue(T value) {
      this.value = value;
      this.notifyChange();
   }

   public void reset() {
      this.setValue(this.defaultValue);
   }

   public boolean isVisible() {
      return this.visibility == null || this.visibility.get();
   }

   public Setting<T> setVisibility(Supplier<Boolean> visibility) {
      this.visibility = visibility;
      return this;
   }

   public Setting<T> onChange(Consumer<T> onChange) {
      this.onChange = onChange;
      return this;
   }

   protected void notifyChange() {
      if (this.onChange != null) {
         this.onChange.accept(this.value);
      }

      ConfigManager.INSTANCE.markDirty();
   }
}
