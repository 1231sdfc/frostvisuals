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
import net.minecraft.client.MinecraftClient;

public final class MacroManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final long COOLDOWN_MS = 280L;
   public static final MacroManager INSTANCE = new MacroManager();
   private final List<MacroManager.Macro> macros = new ArrayList<>();

   private MacroManager() {
   }

   public List<MacroManager.Macro> getMacros() {
      return Collections.unmodifiableList(this.macros);
   }

   public MacroManager.Macro addMacro(String name, String command, int keyCode) {
      String cleanName = name != null && !name.isBlank() ? name.trim() : "Macro " + (this.macros.size() + 1);
      String cleanCmd = command == null ? "" : command.trim();
      MacroManager.Macro m = new MacroManager.Macro(cleanName, cleanCmd, keyCode, true);
      this.macros.add(m);
      this.save();
      return m;
   }

   public void removeMacro(MacroManager.Macro macro) {
      if (this.macros.remove(macro)) {
         this.save();
      }
   }

   public void onKeyPressed(int keyCode) {
      if (KeybindManager.isValidCode(keyCode)) {
         long now = System.currentTimeMillis();

         for (MacroManager.Macro m : this.macros) {
            if (m.isEnabled() && m.getKeyCode() == keyCode && !m.getCommand().isBlank() && now - m.lastTriggerMs >= 280L) {
               m.lastTriggerMs = now;
               this.execute(m);
            }
         }
      }
   }

   public boolean execute(MacroManager.Macro macro) {
      if (macro != null && !macro.getCommand().isBlank()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null && mc.player != null && mc.player.networkHandler != null) {
            String raw = macro.getCommand().trim();
            if (raw.startsWith("/")) {
               String cmd = raw.substring(1).trim();
               if (!cmd.isEmpty()) {
                  mc.player.networkHandler.sendChatCommand(cmd);
                  return true;
               } else {
                  return false;
               }
            } else {
               mc.player.networkHandler.sendChatMessage(raw);
               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private Path getMacrosFile() {
      return ConfigManager.INSTANCE.getConfigDir().resolve("macros.json");
   }

   public void save() {
      try {
         Files.createDirectories(ConfigManager.INSTANCE.getConfigDir());
         JsonArray arr = new JsonArray();

         for (MacroManager.Macro m : this.macros) {
            JsonObject obj = new JsonObject();
            obj.addProperty("name", m.getName());
            obj.addProperty("command", m.getCommand());
            obj.addProperty("keyCode", m.getKeyCode());
            obj.addProperty("enabled", m.isEnabled());
            arr.add(obj);
         }

         Files.writeString(this.getMacrosFile(), GSON.toJson(arr), StandardCharsets.UTF_8);
      } catch (Exception var5) {
         var5.printStackTrace();
      }
   }

   public void load() {
      Path file = this.getMacrosFile();
      this.macros.clear();
      if (!Files.exists(file)) {
         this.macros.add(new MacroManager.Macro("Spawn", "/spawn", -1, true));
         this.macros.add(new MacroManager.Macro("Home", "/home", -1, true));
         this.macros.add(new MacroManager.Macro("Auction", "/ah", -1, true));
         this.save();
      } else {
         try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            JsonElement parsed = JsonParser.parseString(raw);
            if (parsed.isJsonArray()) {
               for (JsonElement el : parsed.getAsJsonArray()) {
                  if (el.isJsonObject()) {
                     JsonObject obj = el.getAsJsonObject();
                     String name = obj.has("name") ? obj.get("name").getAsString() : "Macro";
                     String command = obj.has("command") ? obj.get("command").getAsString() : "";
                     int keyCode = obj.has("keyCode") ? obj.get("keyCode").getAsInt() : -1;
                     boolean enabled = !obj.has("enabled") || obj.get("enabled").getAsBoolean();
                     this.macros.add(new MacroManager.Macro(name, command, keyCode, enabled));
                  }
               }
            }
         } catch (Exception var11) {
            var11.printStackTrace();
         }
      }
   }

   public static final class Macro {
      private String name;
      private String command;
      private int keyCode;
      private boolean enabled;
      private transient long lastTriggerMs;

      public Macro(String name, String command, int keyCode, boolean enabled) {
         this.name = name == null ? "Macro" : name;
         this.command = command == null ? "" : command;
         this.keyCode = keyCode;
         this.enabled = enabled;
      }

      public String getName() {
         return this.name;
      }

      public void setName(String name) {
         this.name = name == null ? "Macro" : name;
      }

      public String getCommand() {
         return this.command;
      }

      public void setCommand(String command) {
         this.command = command == null ? "" : command;
      }

      public int getKeyCode() {
         return this.keyCode;
      }

      public void setKeyCode(int keyCode) {
         this.keyCode = keyCode;
      }

      public boolean isEnabled() {
         return this.enabled;
      }

      public void setEnabled(boolean enabled) {
         this.enabled = enabled;
      }

      public void toggle() {
         this.enabled = !this.enabled;
      }
   }
}
