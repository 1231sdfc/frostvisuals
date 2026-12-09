package dev.frostvisuals.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.MinecraftClient;

public final class ModuleManager {
   public static final ModuleManager INSTANCE = new ModuleManager();
   private final List<Module> modules = new ArrayList<>();
   private final Map<Class<? extends Module>, Module> byClass = new LinkedHashMap<>();

   private ModuleManager() {
   }

   public void register(Module module) {
      if (module != null && !this.byClass.containsKey(module.getClass())) {
         this.modules.add(module);
         this.byClass.put((Class<? extends Module>)module.getClass(), module);
         if (module.isEnabled()) {
            module.onEnable();
         }
      }
   }

   public List<Module> getModules() {
      return Collections.unmodifiableList(this.modules);
   }

   public List<Module> getByCategory(Category category) {
      List<Module> result = new ArrayList<>();

      for (Module m : this.modules) {
         if (m.getCategory() == category) {
            result.add(m);
         }
      }

      return sortFavoritesFirst(result);
   }

   public List<Module> getFavorites() {
      List<Module> result = new ArrayList<>();
      for (Module m : this.modules) {
         if (m.isFavorite()) {
            result.add(m);
         }
      }
      return result;
   }

   public static List<Module> sortFavoritesFirst(List<Module> list) {
      if (list.size() <= 1) {
         return list;
      }
      List<Module> favs = new ArrayList<>();
      List<Module> rest = new ArrayList<>(list.size());
      for (Module m : list) {
         if (m.isFavorite()) {
            favs.add(m);
         } else {
            rest.add(m);
         }
      }
      if (favs.isEmpty()) {
         return list;
      }
      favs.addAll(rest);
      return favs;
   }

   public Module getByName(String name) {
      if (name == null) {
         return null;
      } else {
         for (Module m : this.modules) {
            if (m.getName().equalsIgnoreCase(name)) {
               return m;
            }
         }

         return null;
      }
   }

   public <T extends Module> T get(Class<T> clazz) {
      return (T)this.byClass.get(clazz);
   }

   public List<Module> search(String query) {
      if (query != null && !query.isBlank()) {
         String q = query.trim().toLowerCase(Locale.ROOT);
         if ("★".equals(q) || "fav".equals(q) || "favorites".equals(q) || "избранное".equals(q)) {
            return this.getFavorites();
         }

         List<Module> result = new ArrayList<>();

         for (Module m : this.modules) {
            boolean match = m.getName().toLowerCase(Locale.ROOT).contains(q)
               || m.getDescription().toLowerCase(Locale.ROOT).contains(q)
               || Lang.moduleName(m).toLowerCase(Locale.ROOT).contains(q)
               || Lang.moduleDesc(m).toLowerCase(Locale.ROOT).contains(q);
            if (!match) {
               for (Setting<?> s : m.getSettings()) {
                  if (s.getName().toLowerCase(Locale.ROOT).contains(q)
                     || s.getDescription().toLowerCase(Locale.ROOT).contains(q)
                     || Lang.settingName(s).toLowerCase(Locale.ROOT).contains(q)) {
                     match = true;
                     break;
                  }
                  if (s instanceof ModeSetting ms) {
                     for (String opt : ms.getModes()) {
                        if (opt.toLowerCase(Locale.ROOT).contains(q) || Lang.mode(opt).toLowerCase(Locale.ROOT).contains(q)) {
                           match = true;
                           break;
                        }
                     }
                     if (match) {
                        break;
                     }
                  }
               }
            }
            if (match) {
               result.add(m);
            }
         }

         return sortFavoritesFirst(result);
      } else {
         return sortFavoritesFirst(new ArrayList<>(this.modules));
      }
   }

   public void onTick(MinecraftClient client) {
      TargetTracker.INSTANCE.tick(client);
      int n = this.modules.size();

      for (int i = 0; i < n; i++) {
         Module m = this.modules.get(i);
         if (m.isEnabled()) {
            m.onTick(client);
         }
      }

      ConfigManager.INSTANCE.tickAutoSave();
   }

   public void onKeyPressed(int keyCode) {
      if (KeybindManager.isValidCode(keyCode)) {
         int n = this.modules.size();

         for (int i = 0; i < n; i++) {
            Module m = this.modules.get(i);
            if (m.getKeyCode() == keyCode) {
               m.toggle();
            }
         }
      }
   }
}
