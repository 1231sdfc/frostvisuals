package dev.frostvisuals.core;

import dev.frostvisuals.gui.ClickGuiManager;
import dev.frostvisuals.gui.GuiTextUtil;
import dev.frostvisuals.modules.hud.MediaPlayerModule;
import dev.frostvisuals.modules.visuals.ClickGuiModule;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;

public final class CommandManager {
   public static final CommandManager INSTANCE = new CommandManager();

   private CommandManager() {
   }

   public boolean execute(String rawInput) {
      if (rawInput == null) {
         return false;
      } else {
         String trimmed = rawInput.trim();
         if (!trimmed.startsWith(".")) {
            return false;
         } else {
            MinecraftClient mc = MinecraftClient.getInstance();
            String body = trimmed.substring(1).trim();
            if (body.isEmpty()) {
               this.printHelp(mc);
               return true;
            } else {
               String[] parts = body.split("\\s+");
               String cmd = parts[0].toLowerCase(Locale.ROOT);
               switch (cmd) {
                  case "navigation":
                  case "nav":
                  case "gps":
                     this.handleNavigation(mc, parts);
                     break;
                  case "way":
                  case "waypoint":
                  case "wp":
                     this.handleWaypoints(mc, parts);
                     break;
                  case "friend":
                  case "friends":
                  case "f":
                     this.handleFriends(mc, parts);
                     break;
                  case "toggle":
                  case "t":
                     this.handleToggle(mc, parts);
                     break;
                  case "bind":
                     this.handleBind(mc, parts);
                     break;
                  case "gui":
                  case "clickgui":
                     this.handleGuiStyle(mc, parts);
                     break;
                  case "hudstyle":
                  case "hudtheme":
                  case "hud":
                     this.handleHudStyle(mc, parts);
                     break;
                  case "smooth":
                  case "pixel":
                     this.handleSmooth(mc);
                     break;
                  case "lang":
                  case "language":
                     this.handleLang(mc);
                     break;
                  case "music":
                  case "media":
                     this.handleMusic(mc, parts);
                     break;
                  case "config":
                  case "cfg":
                     this.handleConfig(mc, parts);
                     break;
                  case "help":
                  case "?":
                     this.printHelp(mc);
                     break;
                  default:
                     msg(mc, "§cНеизвестная команда: §f." + cmd + "§7. Введите §b.help");
               }

               return true;
            }
         }
      }
   }

   private void handleNavigation(MinecraftClient mc, String[] args) {
      if (args.length < 2) {
         msg(mc, "§7Использование: §b.navigation <x> <z>§7 или §b.navigation <x> <y> <z>§7 | §b.navigation off§7 | §b.navigation radius <блоки>");
      } else {
         String sub = args[1].toLowerCase(Locale.ROOT);
         if (sub.equals("off") || sub.equals("stop") || sub.equals("clear") || sub.equals("cancel")) {
            NavigationManager.INSTANCE.clear();
            msg(mc, "Навигация отключена.");
         } else if (!sub.equals("radius") && !sub.equals("dist")) {
            try {
               if (args.length == 3) {
                  double x = parseCoord(args[1], mc.player != null ? mc.player.getX() : 0.0);
                  double z = parseCoord(args[2], mc.player != null ? mc.player.getZ() : 0.0);
                  double y = mc.player != null ? mc.player.getY() : 64.0;
                  NavigationManager.INSTANCE.setTarget(x, y, z, false, "Navigation");
                  msg(
                     mc,
                     "Навигация запущена → §bX:"
                        + Math.round(x)
                        + " Z:"
                        + Math.round(z)
                        + "§7 (авто-отключение ближе "
                        + Math.round(NavigationManager.INSTANCE.getArriveRadius())
                        + " блоков)"
                  );
               } else if (args.length >= 4) {
                  double x = parseCoord(args[1], mc.player != null ? mc.player.getX() : 0.0);
                  double y = parseCoord(args[2], mc.player != null ? mc.player.getY() : 64.0);
                  double z = parseCoord(args[3], mc.player != null ? mc.player.getZ() : 0.0);
                  NavigationManager.INSTANCE.setTarget(x, y, z, true, "Navigation");
                  msg(
                     mc,
                     "Навигация запущена → §b"
                        + Math.round(x)
                        + " "
                        + Math.round(y)
                        + " "
                        + Math.round(z)
                        + "§7 (авто-отключение ближе "
                        + Math.round(NavigationManager.INSTANCE.getArriveRadius())
                        + " блоков)"
                  );
               } else {
                  msg(mc, "§cНужно минимум 2 координаты: §f.navigation <x> <z>§c или §f.navigation <x> <y> <z>");
               }
            } catch (NumberFormatException var10) {
               msg(mc, "§cНеверные координаты! Пример: §f.navigation 120 -340§c или §f.navigation 120 70 -340");
            }
         } else if (args.length < 3) {
            msg(mc, "Текущий радиус прибытия: §b" + Math.round(NavigationManager.INSTANCE.getArriveRadius()) + " блоков");
         } else {
            try {
               double r = Double.parseDouble(args[2]);
               NavigationManager.INSTANCE.setArriveRadius(r);
               msg(mc, "Радиус прибытия установлен на §b" + Math.round(NavigationManager.INSTANCE.getArriveRadius()) + " блоков§r.");
            } catch (NumberFormatException var11) {
               msg(mc, "§cУкажите число, например: §f.navigation radius 50");
            }
         }
      }
   }

   private static double parseCoord(String token, double relBase) {
      if (token.startsWith("~")) {
         String rest = token.substring(1);
         return rest.isEmpty() ? relBase : relBase + Double.parseDouble(rest);
      } else {
         return Double.parseDouble(token);
      }
   }

   private void handleToggle(MinecraftClient mc, String[] args) {
      if (args.length < 2) {
         msg(mc, "§7Использование: §b.toggle <модуль>");
      } else {
         String query = joinArgs(args, 1);
         Module mod = findModule(query);
         if (mod == null) {
            msg(mc, "§cМодуль не найден: §f" + query);
         } else {
            mod.toggle();
            msg(mc, "§f" + mod.getName() + " §7→ " + (mod.isEnabled() ? "§aВКЛ" : "§cВЫКЛ"));
         }
      }
   }

   private void handleBind(MinecraftClient mc, String[] args) {
      if (args.length < 3) {
         msg(mc, "§7Использование: §b.bind <модуль> <клавиша|mb4|none>§7 или §b.bind key <модуль> <клавиша|none>");
      } else {
         boolean bindActionKey = args.length >= 4 && (args[1].equalsIgnoreCase("key") || args[1].equalsIgnoreCase("action"));
         int nameStart = bindActionKey ? 2 : 1;
         String keyStr = args[args.length - 1].toUpperCase(Locale.ROOT);
         String modName = joinArgsRange(args, nameStart, args.length - 1);
         Module mod = findModule(modName);
         if (mod == null) {
            msg(mc, "§cМодуль не найден: §f" + modName);
         } else {
            boolean clear = keyStr.equals("NONE") || keyStr.equals("CLEAR") || keyStr.equals("OFF");
            int code = clear ? -1 : resolveKeyCode(keyStr);
            if (!clear && !KeybindManager.isValidCode(code)) {
               msg(mc, "§cНеизвестная клавиша: §f" + keyStr);
            } else if (!bindActionKey) {
               if (clear) {
                  mod.setKeyCode(-1);
                  msg(mc, "Бинд снят с §b" + mod.getName());
               } else {
                  mod.setKeyCode(code);
                  msg(mc, "§b" + mod.getName() + "§r привязан к §a" + GuiTextUtil.getKeyName(code));
               }
            } else {
               KeybindSetting ks = null;

               for (Setting<?> st : mod.getSettings()) {
                  if (st instanceof KeybindSetting k) {
                     ks = k;
                     break;
                  }
               }

               if (ks == null) {
                  msg(mc, "§cУ модуля §f" + mod.getName() + "§c нет отдельной клавиши срабатывания.");
               } else {
                  ks.setValue(code);
                  ConfigManager.INSTANCE.markDirty();
                  if (clear) {
                     msg(mc, "Клавиша §b" + ks.getName() + "§r снята с §b" + mod.getName());
                  } else {
                     msg(mc, "§b" + mod.getName() + " (" + ks.getName() + ")§r привязан к §a" + GuiTextUtil.getKeyName(code));
                  }
               }
            }
         }
      }
   }

   private void handleGuiStyle(MinecraftClient mc, String[] args) {
      if (args.length < 2) {
         ClickGuiManager.toggleStyle();
         msg(mc, "Стиль ClickGUI переключён на §b" + ClickGuiManager.getStyle().getDisplayName());
      } else {
         String v = args[1].toLowerCase(Locale.ROOT);
         if (!v.contains("grid") && !v.contains("sidebar") && !v.contains("wex") && !v.equals("2")) {
            ClickGuiManager.setStyle(ClickGuiManager.GuiStyle.LIQUID_FROST);
         } else {
            ClickGuiManager.setStyle(ClickGuiManager.GuiStyle.SIDEBAR_GRID);
         }

         msg(mc, "Стиль ClickGUI: §b" + ClickGuiManager.getStyle().getDisplayName());
      }
   }

   private void handleConfig(MinecraftClient mc, String[] args) {
      if (args.length < 2) {
         msg(mc, "§7Использование: §b.config save|load|del|list|export|import|reset [имя]");
      } else {
         String action = args[1].toLowerCase(Locale.ROOT);
         if (action.equals("list")) {
            List<String> cfgs = ConfigManager.INSTANCE.listConfigs();
            msg(
               mc,
               "Конфиги (" + cfgs.size() + "): §b" + String.join("§7, §b", cfgs) + " §8(активный: §a" + ConfigManager.INSTANCE.getActiveConfigName() + "§8)"
            );
         } else if (action.equals("reset")) {
            ConfigManager.INSTANCE.resetAllToDefaults();
            msg(mc, "Все настройки сброшены по умолчанию.");
         } else if (action.equals("export") || action.equals("copy")) {
            String code = ConfigManager.INSTANCE.exportToShareCode();
            if (code != null && mc != null && mc.keyboard != null) {
               mc.keyboard.setClipboard(code);
               msg(mc, "Код конфига §aскопирован в буфер обмена§r!");
            } else {
               msg(mc, "§cОшибка экспорта конфига.");
            }
         } else if (action.equals("bind")) {
            String srv = ConfigManager.getCurrentServerAddress(mc);
            if (srv.isEmpty()) {
               msg(mc, "§cВы не на сервере. Зайдите на сервер, чтобы привязать профиль.");
            } else {
               String cfg = args.length >= 3 ? joinArgs(args, 2) : ConfigManager.INSTANCE.getActiveConfigName();
               boolean ok = ConfigManager.INSTANCE.bindServerProfile(srv, cfg);
               msg(mc, ok ? "Профиль §b" + cfg + "§r привязан к серверу §a" + srv + "§r." : "§cНе удалось привязать профиль.");
            }
         } else if (action.equals("unbind")) {
            String srv = ConfigManager.getCurrentServerAddress(mc);
            if (srv.isEmpty()) {
               msg(mc, "§cВы не на сервере.");
            } else {
               boolean ok = ConfigManager.INSTANCE.unbindServerProfile(srv);
               msg(mc, ok ? "Привязка для сервера §a" + srv + "§r удалена." : "§7Для этого сервера нет привязанного профиля.");
            }
         } else if (!action.equals("import") && !action.equals("paste")) {
            if (args.length < 3) {
               msg(mc, "§cУкажите имя конфига.");
            } else {
               String name = joinArgs(args, 2);
               if (action.equals("save")) {
                  boolean ok = ConfigManager.INSTANCE.save(name);
                  msg(mc, ok ? "Конфиг §b" + name + "§r сохранён." : "§cОшибка сохранения.");
               } else if (action.equals("load")) {
                  boolean ok = ConfigManager.INSTANCE.load(name);
                  msg(mc, ok ? "Конфиг §b" + name + "§r загружен." : "§cКонфиг не найден: " + name);
               } else if (action.equals("del") || action.equals("delete") || action.equals("remove")) {
                  boolean ok = ConfigManager.INSTANCE.delete(name);
                  msg(mc, ok ? "Конфиг §c" + name + "§r удалён." : "§cНельзя удалить конфиг: " + name);
               }
            }
         } else {
            String raw = args.length >= 3 ? joinArgs(args, 2) : (mc != null && mc.keyboard != null ? mc.keyboard.getClipboard() : "");
            boolean ok = ConfigManager.INSTANCE.importFromShareCode(raw);
            msg(mc, ok ? "Конфиг §aуспешно импортирован§r!" : "§cНеверный FROST3-код в буфере.");
         }
      }
   }

   private void handleMusic(MinecraftClient mc, String[] args) {
      MediaPlayerModule mp = MediaPlayerModule.INSTANCE;
      if (mp != null) {
         if (args.length < 2) {
            mp.togglePlayPause();
            msg(mc, OpenAlAudioEngine.INSTANCE.isPlaying() ? "Музыка запущена." : "Музыка на паузе / остановлена.");
         } else {
            String sub = args[1].toLowerCase(Locale.ROOT);
            if (sub.equals("play") || sub.equals("start")) {
               mp.setEnabled(true);
               mp.playManual();
               msg(mc, "Воспроизведение запущено.");
            } else if (sub.equals("pause") || sub.equals("toggle")) {
               mp.togglePlayPause();
               msg(mc, "Пауза / продолжение.");
            } else if (sub.equals("stop") || sub.equals("off")) {
               OpenAlAudioEngine.INSTANCE.stop();
               msg(mc, "Музыка остановлена.");
            } else if (sub.equals("next") || sub.equals("skip")) {
               mp.skipTrack(1);
               msg(mc, "Следующий трек.");
            } else if (!sub.equals("prev") && !sub.equals("back")) {
               try {
                  double s = Double.parseDouble(args[1]);
                  double e = args.length >= 3 ? Double.parseDouble(args[2]) : 0.0;
                  int rep = args.length >= 4 ? Integer.parseInt(args[3]) : mp.repeats.getInt();
                  mp.startSec.setValue(s);
                  mp.endSec.setValue(e);
                  mp.repeats.setValue((double)rep);
                  mp.setEnabled(true);
                  mp.playManual();
                  msg(mc, "Отрезок §b" + Math.round(s) + "s → " + (e > 0.0 ? Math.round(e) + "s" : "конец") + "§r (" + rep + "x) запущен!");
               } catch (NumberFormatException var10) {
                  msg(mc, "§7Использование: §b.music play|pause|stop§7 или §b.music <от_сек> <до_сек> [повторов]");
               }
            } else {
               mp.skipTrack(-1);
               msg(mc, "Предыдущий трек.");
            }
         }
      }
   }

   private void handleHudStyle(MinecraftClient mc, String[] args) {
      ClickGuiModule mod = ClickGuiModule.INSTANCE;
      if (mod != null) {
         List<String> themes = ClickGuiModule.HUD_THEMES;
         if (args.length < 2) {
            mod.hudTheme.cycle();
            msg(mc, "Стиль HUD: §b" + Lang.mode(mod.hudTheme.getValue()) + " §7(всего " + themes.size() + ")");
         } else {
            String q = joinArgs(args, 1).trim();

            try {
               int num = Integer.parseInt(q);
               if (num >= 1 && num <= themes.size()) {
                  mod.hudTheme.setValue(themes.get(num - 1));
                  msg(mc, "Стиль HUD #" + num + ": §b" + Lang.mode(mod.hudTheme.getValue()));
                  return;
               }
            } catch (NumberFormatException var7) {
            }

            String low = q.toLowerCase(Locale.ROOT);
            if (low.contains("стекл") || low.contains("glass")) {
               mod.hudTheme.setValue("Glass");
               msg(mc, "Стиль HUD: §bСтекло");
            } else if (low.contains("глянц") || low.contains("gloss")) {
               mod.hudTheme.setValue("Glossy");
               msg(mc, "Стиль HUD: §bГлянцевый");
            } else if (low.contains("жест") || low.contains("жёст") || low.contains("тверд") || low.contains("твёрд") || low.contains("hard")) {
               mod.hudTheme.setValue("Hard");
               msg(mc, "Стиль HUD: §bЖёсткий");
            } else if (!low.contains("макс") && !low.contains("max")) {
               msg(mc, "§7Доступные стили (1-4): §bСтекло§7, §bГлянцевый§7, §bЖёсткий§7, §bМаксимализм");
            } else {
               mod.hudTheme.setValue("Maximalism");
               msg(mc, "Стиль HUD: §bМаксимализм");
            }
         }
      }
   }

   private void handleSmooth(MinecraftClient mc) {
      ClickGuiModule mod = ClickGuiModule.INSTANCE;
      if (mod != null) {
         mod.smoothMode.toggle();
         msg(mc, "Гладкий режим (выкл. пикселей): " + (mod.smoothMode.isEnabled() ? "§aВКЛ" : "§cВЫКЛ"));
      }
   }

   private void handleLang(MinecraftClient mc) {
      ClickGuiModule mod = ClickGuiModule.INSTANCE;
      if (mod != null) {
         mod.language.cycle();
         msg(mc, "Язык интерфейса: §b" + mod.language.getValue());
      }
   }

   private void handleWaypoints(MinecraftClient mc, String[] args) {
      if (args.length < 2) {
         msg(mc, "§7Использование: §b.way add <имя> [x y z] §7| §b.way del <имя> §7| §b.way list §7| §b.way clear");
      } else {
         String sub = args[1].toLowerCase(Locale.ROOT);
         if (!sub.equals("list")) {
            if (sub.equals("clear")) {
               WaypointsManager.INSTANCE.clearCurrent(mc);
               msg(mc, "Все метки текущего мира удалены.");
            } else if (sub.equals("del") || sub.equals("remove")) {
               if (args.length < 3) {
                  msg(mc, "§cУкажите имя метки: §f.way del <имя>");
               } else {
                  boolean ok = WaypointsManager.INSTANCE.remove(args[2], mc);
                  msg(mc, ok ? "Метка §b" + args[2] + "§r удалена." : "§cМетка не найдена: " + args[2]);
               }
            } else if (sub.equals("add")) {
               if (args.length < 3) {
                  msg(mc, "§cУкажите имя метки: §f.way add <имя> [x y z]");
               } else {
                  String name = args[2];
                  double x = mc.player != null ? mc.player.getX() : 0.0;
                  double y = mc.player != null ? mc.player.getY() : 64.0;
                  double z = mc.player != null ? mc.player.getZ() : 0.0;

                  try {
                     if (args.length >= 6) {
                        x = parseCoord(args[3], x);
                        y = parseCoord(args[4], y);
                        z = parseCoord(args[5], z);
                     } else if (args.length == 5) {
                        x = parseCoord(args[3], x);
                        z = parseCoord(args[4], z);
                     }

                     WaypointsManager.INSTANCE.add(name, x, y, z, mc);
                     msg(mc, "Метка §b" + name + "§r сохранена на §a" + Math.round(x) + " " + Math.round(y) + " " + Math.round(z));
                  } catch (NumberFormatException var12) {
                     msg(mc, "§cНеверные координаты.");
                  }
               }
            } else {
               this.handleNavigation(mc, args);
            }
         } else {
            List<WaypointsManager.Waypoint> list = WaypointsManager.INSTANCE.getForCurrentWorld(mc);
            if (list.isEmpty()) {
               msg(mc, "Меток в этом мире пока нет.");
            } else {
               StringBuilder sb = new StringBuilder("Метки: ");

               for (int i = 0; i < list.size(); i++) {
                  WaypointsManager.Waypoint w = list.get(i);
                  if (i > 0) {
                     sb.append("§7, ");
                  }

                  sb.append("§b")
                     .append(w.name())
                     .append(" §8(")
                     .append(Math.round(w.x()))
                     .append(" ")
                     .append(Math.round(w.y()))
                     .append(" ")
                     .append(Math.round(w.z()))
                     .append(")");
               }

               msg(mc, sb.toString());
            }
         }
      }
   }

   private void handleFriends(MinecraftClient mc, String[] args) {
      if (args.length < 2) {
         msg(mc, "§7Использование: §b.friend add|del|list|clear <ник>");
      } else {
         String sub = args[1].toLowerCase(Locale.ROOT);
         if (sub.equals("list")) {
            List<String> list = FriendsManager.INSTANCE.list();
            if (list.isEmpty()) {
               msg(mc, "Список друзей пуст.");
            } else {
               msg(mc, "Друзья (" + list.size() + "): §a" + String.join("§7, §a", list));
            }
         } else if (sub.equals("clear")) {
            FriendsManager.INSTANCE.clear();
            msg(mc, "Список друзей очищен.");
         } else if (args.length < 3) {
            msg(mc, "§cУкажите ник игрока.");
         } else {
            String target = args[2];
            if (sub.equals("add")) {
               boolean ok = FriendsManager.INSTANCE.add(target);
               msg(mc, ok ? "Игрок §a" + target + "§r добавлен в друзья." : "§7Игрок уже в списке друзей.");
            } else if (sub.equals("del") || sub.equals("remove")) {
               boolean ok = FriendsManager.INSTANCE.remove(target);
               msg(mc, ok ? "Игрок §c" + target + "§r удалён из друзей." : "§cИгрок не найден в списке друзей.");
            }
         }
      }
   }

   private void printHelp(MinecraftClient mc) {
      msg(mc, "§b=== FrostVisuals v4.0.2 Команды ===");
      msg(mc, "§b.friend add|del|list|clear <ник> §8- §fСписок друзей (игнор в Target HUD/ESP)");
      msg(mc, "§b.way add|del|list|clear <имя> [x y z] §8- §fМетки мира (Waypoints)");
      msg(mc, "§b.lang §8- §fСменить язык (Русский / English)");
      msg(mc, "§b.hudstyle <1-4|название> §8- §fСменить стиль HUD (Стекло / Глянцевый / Жёсткий / Максимализм)");
      msg(mc, "§b.smooth §8- §fВкл/выкл гладкий (не пиксельный) режим UI и текста");
      msg(mc, "§b.navigation <x> <z> §7или §b<x> <y> <z> §8- §fМетка-навигатор (до 50 блоков)");
      msg(mc, "§b.navigation off §8- §fОтключить навигатор");
      msg(mc, "§b.music play|pause|next|prev|stop §8- §fУправление Media Player");
      msg(mc, "§b.gui <frost|grid> §8- §fСменить стиль ClickGUI");
      msg(mc, "§b.toggle <модуль> §8- §fВкл/Выкл визуал");
      msg(mc, "§b.bind <модуль> <клавиша|none> §8- §fЗабиндить модуль");
      msg(mc, "§b.config <save|load|list|export|import|bind|unbind> [имя] §8- §fКонфиги и авто-профили серверов");
   }

   private static Module findModule(String query) {
      String norm = query.replace(" ", "").toLowerCase(Locale.ROOT);

      for (Module m : ModuleManager.INSTANCE.getModules()) {
         if (m.getName().equalsIgnoreCase(query) || m.getName().replace(" ", "").equalsIgnoreCase(norm)) {
            return m;
         }
      }

      for (Module mx : ModuleManager.INSTANCE.getModules()) {
         if (mx.getName().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) {
            return mx;
         }
      }

      return null;
   }

   private static int resolveKeyCode(String k) {
      if (k.length() == 1) {
         char c = k.charAt(0);
         if (c >= 'A' && c <= 'Z') {
            return 65 + (c - 65);
         }

         if (c >= '0' && c <= '9') {
            return 48 + (c - 48);
         }
      }

      if (k.startsWith("F") && k.length() <= 3) {
         try {
            int fn = Integer.parseInt(k.substring(1));
            if (fn >= 1 && fn <= 12) {
               return 290 + (fn - 1);
            }
         } catch (NumberFormatException var3) {
         }
      }
      return switch (k) {
         case "RSHIFT" -> 344;
         case "LSHIFT", "SHIFT" -> 340;
         case "LCTRL", "CTRL" -> 341;
         case "RCTRL" -> 345;
         case "LALT", "ALT" -> 342;
         case "RALT" -> 346;
         case "TAB" -> 258;
         case "SPACE" -> 32;
         case "CAPS" -> 280;
         case "INS", "INSERT" -> 260;
         case "HOME" -> 268;
         case "END" -> 269;
         case "PGUP", "PAGEUP" -> 266;
         case "PGDN", "PAGEDOWN" -> 267;
         case "RMB", "MOUSE2", "MB2" -> KeybindManager.fromMouseButton(1);
         case "MMB", "MOUSE3", "MB3" -> KeybindManager.fromMouseButton(2);
         case "MB4", "MOUSE4" -> KeybindManager.fromMouseButton(3);
         case "MB5", "MOUSE5" -> KeybindManager.fromMouseButton(4);
         case "MB6", "MOUSE6" -> KeybindManager.fromMouseButton(5);
         case "MB7", "MOUSE7" -> KeybindManager.fromMouseButton(6);
         case "MB8", "MOUSE8" -> KeybindManager.fromMouseButton(7);
         default -> -1;
      };
   }

   private static String joinArgs(String[] args, int from) {
      return joinArgsRange(args, from, args.length);
   }

   private static String joinArgsRange(String[] args, int from, int to) {
      StringBuilder sb = new StringBuilder();

      for (int i = from; i < to; i++) {
         if (i > from) {
            sb.append(' ');
         }

         sb.append(args[i]);
      }

      return sb.toString();
   }

   private static void msg(MinecraftClient mc, String text) {
      NavigationManager.sendClientMsg(mc, "§b[FrostVisuals]§r " + text);
   }
}
