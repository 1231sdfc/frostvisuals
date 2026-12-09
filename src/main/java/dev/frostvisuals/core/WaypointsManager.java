package dev.frostvisuals.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

public final class WaypointsManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static final WaypointsManager INSTANCE = new WaypointsManager();
   private final List<WaypointsManager.Waypoint> waypoints = new ArrayList<>();

   private WaypointsManager() {
   }

   private Path getFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("frostvisuals").resolve("waypoints.json");
   }

   public static String currentWorldKey(MinecraftClient mc) {
      if (mc == null) {
         return "global";
      } else if (mc.getCurrentServerEntry() != null && mc.getCurrentServerEntry().address != null) {
         return "srv:" + mc.getCurrentServerEntry().address;
      } else {
         return mc.isInSingleplayer() ? "singleplayer" : "global";
      }
   }

   public List<WaypointsManager.Waypoint> getForCurrentWorld(MinecraftClient mc) {
      String key = currentWorldKey(mc);
      List<WaypointsManager.Waypoint> out = new ArrayList<>();

      for (WaypointsManager.Waypoint w : this.waypoints) {
         if (w.worldKey().equalsIgnoreCase(key) || "global".equalsIgnoreCase(w.worldKey())) {
            out.add(w);
         }
      }

      return out;
   }

   public List<WaypointsManager.Waypoint> getAll() {
      return Collections.unmodifiableList(this.waypoints);
   }

   public void add(String name, double x, double y, double z, MinecraftClient mc) {
      this.addWithColor(name, x, y, z, ThemeManager.INSTANCE.getAccentColor(), mc);
   }

   public void addWithColor(String name, double x, double y, double z, int color, MinecraftClient mc) {
      String key = currentWorldKey(mc);
      this.waypoints.removeIf(w -> w.name().equalsIgnoreCase(name) && w.worldKey().equalsIgnoreCase(key));
      this.waypoints.add(new WaypointsManager.Waypoint(name, x, y, z, key, color));
      this.save();
   }

   public boolean remove(String name, MinecraftClient mc) {
      String key = currentWorldKey(mc);
      boolean removed = this.waypoints.removeIf(w -> w.name().equalsIgnoreCase(name) && w.worldKey().equalsIgnoreCase(key));
      if (!removed) {
         removed = this.waypoints.removeIf(w -> w.name().equalsIgnoreCase(name));
      }

      if (removed) {
         this.save();
      }

      return removed;
   }

   public void clearCurrent(MinecraftClient mc) {
      String key = currentWorldKey(mc);
      this.waypoints.removeIf(w -> w.worldKey().equalsIgnoreCase(key));
      this.save();
   }

   public void load() {
      this.waypoints.clear();
      Path file = this.getFile();
      if (Files.exists(file)) {
         try {
            JsonElement el = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            if (!el.isJsonArray()) {
               return;
            }

            for (JsonElement item : el.getAsJsonArray()) {
               if (item.isJsonObject()) {
                  JsonObject o = item.getAsJsonObject();
                  String name = o.has("name") ? o.get("name").getAsString() : "Point";
                  double x = o.has("x") ? o.get("x").getAsDouble() : 0.0;
                  double y = o.has("y") ? o.get("y").getAsDouble() : 64.0;
                  double z = o.has("z") ? o.get("z").getAsDouble() : 0.0;
                  String wk = o.has("world") ? o.get("world").getAsString() : "global";
                  int col = o.has("color") ? o.get("color").getAsInt() : -9505281;
                  this.waypoints.add(new WaypointsManager.Waypoint(name, x, y, z, wk, col));
               }
            }
         } catch (Exception var15) {
         }
      }
   }

   public void save() {
      try {
         Path file = this.getFile();
         Files.createDirectories(file.getParent());
         JsonArray arr = new JsonArray();

         for (WaypointsManager.Waypoint w : this.waypoints) {
            JsonObject o = new JsonObject();
            o.addProperty("name", w.name());
            o.addProperty("x", w.x());
            o.addProperty("y", w.y());
            o.addProperty("z", w.z());
            o.addProperty("world", w.worldKey());
            o.addProperty("color", w.color());
            arr.add(o);
         }

         Files.writeString(file, GSON.toJson(arr), StandardCharsets.UTF_8);
      } catch (Exception var6) {
      }
   }

   public record Waypoint(String name, double x, double y, double z, String worldKey, int color) {
   }
}
