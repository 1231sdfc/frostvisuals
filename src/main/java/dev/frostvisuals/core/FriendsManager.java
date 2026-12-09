package dev.frostvisuals.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.entity.Entity;

public final class FriendsManager {
   public static final FriendsManager INSTANCE = new FriendsManager();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private final Set<String> friendsLower = new LinkedHashSet<>();
   private final List<String> displayNames = new ArrayList<>();

   private FriendsManager() {
   }

   private Path getFile() {
      return ConfigManager.INSTANCE.getConfigDir().resolve("friends.json");
   }

   public boolean add(String name) {
      if (name == null) {
         return false;
      } else {
         String clean = name.trim();
         if (clean.isEmpty()) {
            return false;
         } else {
            String key = clean.toLowerCase(Locale.ROOT);
            if (this.friendsLower.add(key)) {
               this.displayNames.add(clean);
               this.save();
               return true;
            } else {
               return false;
            }
         }
      }
   }

   public boolean remove(String name) {
      if (name == null) {
         return false;
      } else {
         String key = name.trim().toLowerCase(Locale.ROOT);
         if (this.friendsLower.remove(key)) {
            this.displayNames.removeIf(s -> s.equalsIgnoreCase(key));
            this.save();
            return true;
         } else {
            return false;
         }
      }
   }

   public void clear() {
      this.friendsLower.clear();
      this.displayNames.clear();
      this.save();
   }

   public boolean isFriend(String name) {
      return name != null && !name.isEmpty() && !this.friendsLower.isEmpty() ? this.friendsLower.contains(name.toLowerCase(Locale.ROOT)) : false;
   }

   public boolean isFriend(Entity entity) {
      return entity != null && !this.friendsLower.isEmpty() ? this.isFriend(entity.getName().getString()) : false;
   }

   public List<String> list() {
      return Collections.unmodifiableList(this.displayNames);
   }

   public void load() {
      this.friendsLower.clear();
      this.displayNames.clear();

      try {
         Path f = this.getFile();
         if (!Files.exists(f)) {
            return;
         }

         JsonElement parsed = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8));
         if (parsed.isJsonArray()) {
            for (JsonElement el : parsed.getAsJsonArray()) {
               if (el.isJsonPrimitive()) {
                  String n = el.getAsString().trim();
                  if (!n.isEmpty() && this.friendsLower.add(n.toLowerCase(Locale.ROOT))) {
                     this.displayNames.add(n);
                  }
               }
            }
         }
      } catch (Exception var6) {
      }
   }

   public void save() {
      try {
         Files.createDirectories(ConfigManager.INSTANCE.getConfigDir());
         JsonArray arr = new JsonArray();

         for (String n : this.displayNames) {
            arr.add(n);
         }

         Files.writeString(this.getFile(), GSON.toJson(arr), StandardCharsets.UTF_8);
      } catch (Exception var4) {
      }
   }
}
