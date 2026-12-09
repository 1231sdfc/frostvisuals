package dev.frostvisuals.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.frostvisuals.gui.ClickGuiManager;
import dev.frostvisuals.gui.SmoothFontRenderer;
import dev.frostvisuals.modules.hud.HudModule;
import dev.frostvisuals.modules.hud.NotificationsModule;
import dev.frostvisuals.modules.visuals.ClickGuiModule;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

public final class ConfigManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final String DEFAULT_CONFIG = "default";
   private static final String ACTIVE_POINTER_FILE = "active_config.txt";
   public static final ConfigManager INSTANCE = new ConfigManager();
   private static final ExecutorService IO_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "FrostVisuals-ConfigIO");
      t.setDaemon(true);
      return t;
   });
   private volatile String activeConfigName = "default";
   private volatile boolean dirty = false;
   private volatile long lastDirtyTime = 0L;
   private volatile boolean loading = false;
   private final Map<String, String> serverProfiles = new LinkedHashMap<>();
   private String lastServerKey = "";

   private ConfigManager() {
   }

   public Path getConfigDir() {
      return FabricLoader.getInstance().getConfigDir().resolve("frostvisuals");
   }

   public String getActiveConfigName() {
      return this.activeConfigName;
   }

   public boolean isLoading() {
      return this.loading;
   }

   public boolean isDirty() {
      return this.dirty;
   }

   public void markDirty() {
      if (!this.loading) {
         this.dirty = true;
         this.lastDirtyTime = System.currentTimeMillis();
      }
   }

   public void tickAutoSave() {
      if (this.dirty && !this.loading && System.currentTimeMillis() - this.lastDirtyTime > 900L) {
         this.dirty = false;
         this.saveAsync(this.activeConfigName);
      }
   }

   public void saveIfDirty() {
      if (this.dirty && !this.loading) {
         this.dirty = false;
         this.saveAsync(this.activeConfigName);
      }
   }

   public void saveDefault() {
      this.save(this.activeConfigName);
   }

   public void flushSync() {
      if (this.dirty) {
         this.save(this.activeConfigName);
      }
   }

   public void loadDefault() {
      String preferred = this.readActivePointer();
      if (preferred == null || preferred.isEmpty() || !Files.exists(this.resolveConfigPath(preferred)) || !this.load(preferred)) {
         Path defaultFile = this.resolveConfigPath("default");
         if (Files.exists(defaultFile)) {
            if (!this.load("default")) {
               this.save("default");
            }
         } else {
            this.save("default");
         }
      }
   }

   public void resetAllToDefaults() {
      this.loading = true;

      try {
         ThemeManager.INSTANCE.loadAccentSilent(0, false, -9505281);

         for (Module module : ModuleManager.INSTANCE.getModules()) {
            module.resetToDefaults();
            if (module instanceof HudModule hm) {
               hm.resetPosition();
            }
         }

         if (ClickGuiModule.INSTANCE != null) {
            SmoothFontRenderer.setFontStyle(ClickGuiModule.INSTANCE.fontFamily.getValue());
         }
      } finally {
         this.loading = false;
      }

      this.save(this.activeConfigName);
   }

   private void saveAsync(String name) {
      String safeName = sanitizeName(name);
      if (!isReservedName(safeName)) {
         String jsonSnapshot = GSON.toJson(this.buildConfigJson());
         this.activeConfigName = safeName;
         IO_EXECUTOR.execute(() -> {
            try {
               this.writeAtomic(this.resolveConfigPath(safeName), jsonSnapshot);
               this.writeActivePointer(safeName);
            } catch (IOException var4) {
               var4.printStackTrace();
            }
         });
      }
   }

   public boolean save(String name) {
      String safeName = sanitizeName(name);
      if (isReservedName(safeName)) {
         return false;
      } else {
         try {
            String jsonSnapshot = GSON.toJson(this.buildConfigJson());
            this.writeAtomic(this.resolveConfigPath(safeName), jsonSnapshot);
            this.activeConfigName = safeName;
            this.writeActivePointer(safeName);
            this.dirty = false;
            return true;
         } catch (IOException var4) {
            var4.printStackTrace();
            return false;
         }
      }
   }

   public String exportToShareCode() {
      try {
         String json = GSON.toJson(this.buildConfigJson());
         ByteArrayOutputStream baos = new ByteArrayOutputStream();

         try (GZIPOutputStream gzip = new GZIPOutputStream(baos)) {
            gzip.write(json.getBytes(StandardCharsets.UTF_8));
         }

         return "FROST3:" + Base64.getUrlEncoder().withoutPadding().encodeToString(baos.toByteArray());
      } catch (Exception var8) {
         var8.printStackTrace();
         return null;
      }
   }

   public boolean importFromShareCode(String rawCode) {
      if (rawCode == null) {
         return false;
      } else {
         String trimmed = rawCode.trim();
         if (!trimmed.startsWith("FROST3:")) {
            return false;
         } else {
            try {
               byte[] compressed = Base64.getUrlDecoder().decode(trimmed.substring("FROST3:".length()));
               ByteArrayOutputStream baos = new ByteArrayOutputStream();
               GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed));

               try {
                  byte[] buf = new byte[2048];

                  int n;
                  while ((n = gzip.read(buf)) > 0) {
                     baos.write(buf, 0, n);
                  }
               } catch (Throwable var15) {
                  try {
                     gzip.close();
                  } catch (Throwable var13) {
                     var15.addSuppressed(var13);
                  }

                  throw var15;
               }

               gzip.close();
               String json = baos.toString(StandardCharsets.UTF_8);
               JsonElement parsed = JsonParser.parseString(json);
               if (!parsed.isJsonObject()) {
                  return false;
               } else {
                  this.loading = true;

                  try {
                     this.applyConfigJson(parsed.getAsJsonObject());
                  } finally {
                     this.loading = false;
                  }

                  this.save(this.activeConfigName);
                  return true;
               }
            } catch (Exception var16) {
               return false;
            }
         }
      }
   }

   private JsonObject buildConfigJson() {
      JsonObject root = new JsonObject();
      root.addProperty("formatVersion", 4);
      root.addProperty("themeAccentIndex", ThemeManager.INSTANCE.getAccentIndex());
      root.addProperty("themeUseCustom", ThemeManager.INSTANCE.isUsingCustomColor());
      root.addProperty("themeCustomColor", ThemeManager.INSTANCE.getCustomAccentColor());
      root.addProperty("themeUseCustomSecondary", ThemeManager.INSTANCE.isUsingCustomSecondary());
      root.addProperty("themeCustomSecondaryColor", ThemeManager.INSTANCE.getCustomSecondaryColor());
      root.addProperty("themeAnimMode", ThemeManager.INSTANCE.getAnimMode().name());
      root.addProperty("clickGuiStyle", ClickGuiManager.getStyle().name());
      JsonObject modulesObj = new JsonObject();

      for (Module module : ModuleManager.INSTANCE.getModules()) {
         JsonObject mObj = new JsonObject();
         mObj.addProperty("enabled", module.isEnabled());
         mObj.addProperty("keyCode", module.getKeyCode());
         mObj.addProperty("favorite", module.isFavorite());
         if (module instanceof HudConfigAware hud) {
            mObj.addProperty("hudX", hud.getHudX());
            mObj.addProperty("hudY", hud.getHudY());
            mObj.addProperty("hudScale", hud.getHudScale());
         }

         if (module instanceof HudModule hm) {
            mObj.addProperty("anchorRight", hm.isAnchoredRight());
            mObj.addProperty("rightMargin", hm.getRightMargin());
            mObj.addProperty("anchorBottom", hm.isAnchoredBottom());
            mObj.addProperty("bottomMargin", hm.getBottomMargin());
         }

         JsonObject settingsObj = new JsonObject();

         for (Setting<?> setting : module.getSettings()) {
            if (setting instanceof BooleanSetting bs) {
               settingsObj.addProperty(bs.getName(), bs.isEnabled());
            } else if (setting instanceof NumberSetting ns) {
               settingsObj.addProperty(ns.getName(), ns.getValue());
            } else if (setting instanceof ModeSetting ms) {
               settingsObj.addProperty(ms.getName(), ms.getValue());
            } else if (setting instanceof StringSetting ss) {
               settingsObj.addProperty(ss.getName(), ss.getValue());
            } else if (setting instanceof KeybindSetting ks) {
               settingsObj.addProperty(ks.getName(), ks.getKeyCode());
            } else if (setting instanceof ColorSetting cs) {
               JsonObject cObj = new JsonObject();
               cObj.addProperty("value", cs.getValue());
               cObj.addProperty("syncTheme", cs.isSyncTheme());
               settingsObj.add(cs.getName(), cObj);
            }
         }

         mObj.add("settings", settingsObj);
         modulesObj.add(module.getName(), mObj);
      }

      root.add("modules", modulesObj);
      return root;
   }

   private void applyConfigJson(JsonObject root) {
      int accIdx = 0;
      boolean useCustom = false;
      int customCol = -9505281;
      if (root.has("themeAccentIndex") && root.get("themeAccentIndex").isJsonPrimitive()) {
         try {
            accIdx = root.get("themeAccentIndex").getAsInt();
         } catch (Exception var26) {
         }
      }

      if (root.has("themeUseCustom") && root.get("themeUseCustom").isJsonPrimitive()) {
         try {
            useCustom = root.get("themeUseCustom").getAsBoolean();
         } catch (Exception var25) {
         }
      }

      if (root.has("themeCustomColor") && root.get("themeCustomColor").isJsonPrimitive()) {
         try {
            customCol = root.get("themeCustomColor").getAsInt();
         } catch (Exception var24) {
         }
      }

      boolean useCustomSec = false;
      int customSecCol = -6527233;
      ThemeManager.ThemeAnimMode animMode = ThemeManager.ThemeAnimMode.STATIC;
      if (root.has("themeUseCustomSecondary") && root.get("themeUseCustomSecondary").isJsonPrimitive()) {
         try {
            useCustomSec = root.get("themeUseCustomSecondary").getAsBoolean();
         } catch (Exception var24b) {
         }
      }
      if (root.has("themeCustomSecondaryColor") && root.get("themeCustomSecondaryColor").isJsonPrimitive()) {
         try {
            customSecCol = root.get("themeCustomSecondaryColor").getAsInt();
         } catch (Exception var24c) {
         }
      }
      if (root.has("themeAnimMode") && root.get("themeAnimMode").isJsonPrimitive()) {
         try {
            animMode = ThemeManager.ThemeAnimMode.fromId(root.get("themeAnimMode").getAsString());
         } catch (Exception var24d) {
         }
      }

      ThemeManager.INSTANCE.loadAccentSilent(accIdx, useCustom, customCol, useCustomSec, customSecCol, animMode);
      if (root.has("clickGuiStyle") && root.get("clickGuiStyle").isJsonPrimitive()) {
         try {
            ClickGuiManager.setStyleSilent(ClickGuiManager.GuiStyle.fromId(root.get("clickGuiStyle").getAsString()));
         } catch (Exception var23) {
         }
      }

      if (root.has("modules") && root.get("modules").isJsonObject()) {
         JsonObject modulesObj = root.getAsJsonObject("modules");

         for (Module module : ModuleManager.INSTANCE.getModules()) {
            if (modulesObj.has(module.getName()) && modulesObj.get(module.getName()).isJsonObject()) {
               JsonObject mObj = modulesObj.getAsJsonObject(module.getName());
               if (mObj.has("keyCode") && mObj.get("keyCode").isJsonPrimitive()) {
                  try {
                     module.setKeyCode(mObj.get("keyCode").getAsInt());
                  } catch (Exception var22) {
                  }
               } else {
                  module.setKeyCode(-1);
               }

               if (mObj.has("favorite") && mObj.get("favorite").isJsonPrimitive()) {
                  try {
                     module.setFavoriteSilent(mObj.get("favorite").getAsBoolean());
                  } catch (Exception var22b) {
                  }
               } else {
                  module.setFavoriteSilent(false);
               }

               if (mObj.has("settings") && mObj.get("settings").isJsonObject()) {
                  JsonObject settingsObj = mObj.getAsJsonObject("settings");

                  for (Setting<?> setting : module.getSettings()) {
                     if (!settingsObj.has(setting.getName())) {
                        setting.reset();
                     } else {
                        JsonElement el = settingsObj.get(setting.getName());

                        try {
                           if (setting instanceof BooleanSetting bs && el.isJsonPrimitive()) {
                              bs.setValue(el.getAsBoolean());
                           } else if (setting instanceof NumberSetting ns && el.isJsonPrimitive()) {
                              ns.setValue(el.getAsDouble());
                           } else if (setting instanceof ModeSetting ms && el.isJsonPrimitive()) {
                              ms.setValue(el.getAsString());
                           } else if (setting instanceof StringSetting ss && el.isJsonPrimitive()) {
                              ss.setValue(el.getAsString());
                           } else if (setting instanceof KeybindSetting ks && el.isJsonPrimitive()) {
                              ks.setValue(el.getAsInt());
                           } else if (setting instanceof ColorSetting cs) {
                              if (el.isJsonObject()) {
                                 JsonObject cObj = el.getAsJsonObject();
                                 if (cObj.has("value")) {
                                    cs.setValue(cObj.get("value").getAsInt());
                                 }

                                 if (cObj.has("syncTheme")) {
                                    cs.setSyncTheme(cObj.get("syncTheme").getAsBoolean());
                                 }
                              } else if (el.isJsonPrimitive()) {
                                 cs.setValue(el.getAsInt());
                              }
                           }
                        } catch (Exception var27) {
                        }
                     }
                  }
               }

               if (module instanceof HudConfigAware hud) {
                  try {
                     if (mObj.has("hudX")) {
                        hud.setHudX(mObj.get("hudX").getAsFloat());
                     }

                     if (mObj.has("hudY")) {
                        hud.setHudY(mObj.get("hudY").getAsFloat());
                     }

                     if (mObj.has("hudScale")) {
                        hud.setHudScale(mObj.get("hudScale").getAsFloat());
                     }
                  } catch (Exception var21) {
                  }
               }

               if (module instanceof HudModule hm) {
                  try {
                     boolean ar = mObj.has("anchorRight") && mObj.get("anchorRight").getAsBoolean();
                     float rm = mObj.has("rightMargin") ? mObj.get("rightMargin").getAsFloat() : 4.0F;
                     boolean ab = mObj.has("anchorBottom") && mObj.get("anchorBottom").getAsBoolean();
                     float bm = mObj.has("bottomMargin") ? mObj.get("bottomMargin").getAsFloat() : 4.0F;
                     if (mObj.has("anchorRight") || mObj.has("anchorBottom")) {
                        hm.restoreAnchors(ar, rm, ab, bm);
                     }
                  } catch (Exception var28) {
                  }
               }

               if (mObj.has("enabled") && mObj.get("enabled").isJsonPrimitive()) {
                  try {
                     boolean want = mObj.get("enabled").getAsBoolean();
                     if (module.isEnabled() == want) {
                        if (want) {
                           module.onEnable();
                        } else {
                           module.onDisable();
                        }
                     } else {
                        module.setEnabled(want);
                     }
                  } catch (Exception var20) {
                  }
               }
            } else {
               module.resetToDefaults();
               if (module instanceof HudModule hm) {
                  hm.resetPosition();
               }
            }
         }
      }

      if (ClickGuiModule.INSTANCE != null) {
         SmoothFontRenderer.setFontStyle(ClickGuiModule.INSTANCE.fontFamily.getValue());
         ClickGuiModule.syncThemeIdCache();
      }
   }

   public boolean load(String name) {
      String safeName = sanitizeName(name);
      if (isReservedName(safeName)) {
         return false;
      } else {
         Path file = this.resolveConfigPath(safeName);
         if (!Files.exists(file)) {
            return false;
         } else {
            this.loading = true;

            boolean var6;
            try {
               String raw = Files.readString(file, StandardCharsets.UTF_8);
               if (raw == null || raw.isBlank()) {
                  return false;
               }

               JsonElement parsed = JsonParser.parseString(raw);
               if (parsed.isJsonObject()) {
                  this.applyConfigJson(parsed.getAsJsonObject());
                  this.activeConfigName = safeName;
                  this.writeActivePointer(safeName);
                  this.dirty = false;
                  return true;
               }

               var6 = false;
            } catch (Exception var10) {
               var10.printStackTrace();
               return false;
            } finally {
               this.loading = false;
               this.dirty = false;
            }

            return var6;
         }
      }
   }

   public boolean delete(String name) {
      String safeName = sanitizeName(name);
      if (!isReservedName(safeName) && !"default".equalsIgnoreCase(safeName)) {
         try {
            boolean deleted = Files.deleteIfExists(this.resolveConfigPath(safeName));
            if (deleted && safeName.equalsIgnoreCase(this.activeConfigName)) {
               this.activeConfigName = "default";
               this.writeActivePointer("default");
            }

            return deleted;
         } catch (IOException var4) {
            var4.printStackTrace();
            return false;
         }
      } else {
         return false;
      }
   }

   public List<String> listConfigs() {
      Path dir = this.getConfigDir();
      if (!Files.exists(dir)) {
         return Collections.emptyList();
      } else {
         List<String> configs = new ArrayList<>();

         try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(p -> {
               String fn = p.getFileName().toString();
               return fn.endsWith(".json")
                  && !fn.equalsIgnoreCase("macros.json")
                  && !fn.equalsIgnoreCase("friends.json")
                  && !fn.equalsIgnoreCase("waypoints.json")
                  && !fn.equalsIgnoreCase("server_profiles.json");
            }).forEach(p -> {
               String fn = p.getFileName().toString();
               configs.add(fn.substring(0, fn.length() - 5));
            });
         } catch (IOException var8) {
            var8.printStackTrace();
         }

         Collections.sort(configs, String.CASE_INSENSITIVE_ORDER);
         return configs;
      }
   }

   private void writeAtomic(Path target, String content) throws IOException {
      Files.createDirectories(this.getConfigDir());
      Path tmp = target.resolveSibling(target.getFileName().toString() + ".tmp");
      Files.writeString(tmp, content, StandardCharsets.UTF_8);

      try {
         Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException var5) {
         Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private void writeActivePointer(String safeName) {
      try {
         this.writeAtomic(this.getConfigDir().resolve("active_config.txt"), safeName);
      } catch (IOException var3) {
      }
   }

   private String readActivePointer() {
      try {
         Path p = this.getConfigDir().resolve("active_config.txt");
         if (Files.exists(p)) {
            return sanitizeName(Files.readString(p, StandardCharsets.UTF_8));
         }
      } catch (IOException var2) {
      }

      return null;
   }

   private Path resolveConfigPath(String safeName) {
      return this.getConfigDir().resolve(safeName + ".json");
   }

   private static boolean isReservedName(String safeName) {
      return safeName.isEmpty()
         || "macros".equalsIgnoreCase(safeName)
         || "friends".equalsIgnoreCase(safeName)
         || "waypoints".equalsIgnoreCase(safeName)
         || "server_profiles".equalsIgnoreCase(safeName);
   }

   public void loadServerProfiles() {
      this.serverProfiles.clear();
      Path file = this.getConfigDir().resolve("server_profiles.json");
      if (Files.exists(file)) {
         try {
            JsonElement el = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            if (el.isJsonObject()) {
               for (Map.Entry<String, JsonElement> e : el.getAsJsonObject().entrySet()) {
                  if (e.getValue().isJsonPrimitive()) {
                     String cfg = sanitizeName(e.getValue().getAsString());
                     if (!isReservedName(cfg)) {
                        this.serverProfiles.put(normalizeServerKey(e.getKey()), cfg);
                     }
                  }
               }
            }
         } catch (Exception ignored) {
         }
      }
   }

   public void saveServerProfiles() {
      try {
         JsonObject obj = new JsonObject();
         for (Map.Entry<String, String> e : this.serverProfiles.entrySet()) {
            obj.addProperty(e.getKey(), e.getValue());
         }
         this.writeAtomic(this.getConfigDir().resolve("server_profiles.json"), GSON.toJson(obj));
      } catch (Exception ignored) {
      }
   }

   public static String normalizeServerKey(String addr) {
      if (addr == null) {
         return "";
      }
      String s = addr.trim().toLowerCase(Locale.ROOT);
      int portIdx = s.lastIndexOf(':');
      if (portIdx > 0 && s.endsWith(":25565")) {
         s = s.substring(0, portIdx);
      }
      return s;
   }

   public static String getCurrentServerAddress(MinecraftClient mc) {
      if (mc != null && mc.getCurrentServerEntry() != null && mc.getCurrentServerEntry().address != null) {
         return normalizeServerKey(mc.getCurrentServerEntry().address);
      }
      return "";
   }

   public boolean bindServerProfile(String serverAddr, String configName) {
      String key = normalizeServerKey(serverAddr);
      String cfg = sanitizeName(configName);
      if (key.isEmpty() || isReservedName(cfg)) {
         return false;
      }
      this.serverProfiles.put(key, cfg);
      this.saveServerProfiles();
      return true;
   }

   public boolean unbindServerProfile(String serverAddr) {
      String key = normalizeServerKey(serverAddr);
      if (this.serverProfiles.remove(key) != null) {
         this.saveServerProfiles();
         return true;
      }
      return false;
   }

   public String getBoundConfigForServer(String serverAddr) {
      return this.serverProfiles.get(normalizeServerKey(serverAddr));
   }

   public String getServerForConfig(String configName) {
      if (configName == null) {
         return null;
      }
      for (Map.Entry<String, String> e : this.serverProfiles.entrySet()) {
         if (e.getValue().equalsIgnoreCase(configName)) {
            return e.getKey();
         }
      }
      return null;
   }

   public Map<String, String> getServerProfiles() {
      return Collections.unmodifiableMap(this.serverProfiles);
   }

   public void tickServerAutoProfile(MinecraftClient mc) {
      if (mc == null || mc.world == null || mc.player == null) {
         this.lastServerKey = "";
         return;
      }
      String cur = getCurrentServerAddress(mc);
      if (!cur.equals(this.lastServerKey)) {
         this.lastServerKey = cur;
         if (!cur.isEmpty()) {
            String targetCfg = this.serverProfiles.get(cur);
            if (targetCfg != null && !targetCfg.equalsIgnoreCase(this.activeConfigName) && Files.exists(this.resolveConfigPath(targetCfg))) {
               if (this.load(targetCfg)) {
                  NotificationsModule.push(
                     Lang.isRussian() ? "Профиль сервера" : "Server Profile",
                     targetCfg + " (" + cur + ")",
                     ThemeManager.INSTANCE.getAccentColor()
                  );
               }
            }
         }
      }
   }

   private static String sanitizeName(String name) {
      if (name == null) {
         return "";
      } else {
         String cleaned = name.trim().replaceAll("[^\\p{L}\\p{N}_\\- ]", "").trim();
         if (cleaned.length() > 32) {
            cleaned = cleaned.substring(0, 32).trim();
         }

         return cleaned;
      }
   }
}
