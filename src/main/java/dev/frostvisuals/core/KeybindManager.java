package dev.frostvisuals.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BooleanSupplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

public final class KeybindManager {
   public static final int UNBOUND = -1;
   public static final int MOUSE_OFFSET = -100;
   public static final KeybindManager INSTANCE = new KeybindManager();
   private static final Map<Integer, Integer> SCANCODE_TO_KEY = new HashMap<>();
   private static volatile boolean scancodeMapBuilt = false;
   private final List<KeybindManager.ActionBinding> actionBindings = new ArrayList<>();
   private final ConcurrentLinkedQueue<Integer> pendingPresses = new ConcurrentLinkedQueue<>();
   private final Set<Integer> heldCodes = new HashSet<>();
   private final Map<Integer, Boolean> polledDown = new HashMap<>();
   private final Set<Integer> watchedCodes = new HashSet<>();
   private int screenCooldownTicks = 0;
   private int watchedRefreshTick = 0;

   private KeybindManager() {
   }

   public static int fromMouseButton(int glfwMouseButton) {
      return glfwMouseButton >= 0 && glfwMouseButton <= 7 ? -100 - glfwMouseButton : -1;
   }

   public static boolean isMouseCode(int code) {
      return code <= -100 && code >= -107;
   }

   public static int toMouseButton(int code) {
      return -100 - code;
   }

   public static boolean isKeyboardCode(int code) {
      return code >= 32 && code <= 348;
   }

   public static boolean isValidCode(int code) {
      return isKeyboardCode(code) || isMouseCode(code);
   }

   public static int resolveKey(KeyInput input) {
      return input == null ? -1 : resolveKey(input.key(), input.scancode());
   }

   public static int resolveKey(int key, int scancode) {
      if (isKeyboardCode(key)) {
         return key;
      } else {
         if (scancode > 0) {
            ensureScancodeMap();
            Integer mapped = SCANCODE_TO_KEY.get(scancode);
            if (mapped != null && isKeyboardCode(mapped)) {
               return mapped;
            }
         }

         return -1;
      }
   }

   private static void ensureScancodeMap() {
      if (!scancodeMapBuilt) {
         synchronized (SCANCODE_TO_KEY) {
            if (!scancodeMapBuilt) {
               for (int k = 32; k <= 348; k++) {
                  try {
                     int sc = GLFW.glfwGetKeyScancode(k);
                     if (sc > 0) {
                        SCANCODE_TO_KEY.putIfAbsent(sc, k);
                     }
                  } catch (Throwable var4) {
                  }
               }

               scancodeMapBuilt = true;
            }
         }
      }
   }

   public void registerAction(KeybindSetting setting, BooleanSupplier condition, Runnable action) {
      if (setting != null && action != null) {
         this.actionBindings.removeIf(ab -> ab.setting() == setting);
         this.actionBindings.add(new KeybindManager.ActionBinding(setting, condition != null ? condition : () -> true, action));
      }
   }

   public void onPhysicalInput(MinecraftClient mc, int code, int action) {
      if (isValidCode(code)) {
         if (action == 0) {
            this.heldCodes.remove(code);
            this.polledDown.put(code, false);
         } else if (action == 1) {
            boolean isFreshPress = this.heldCodes.add(code);
            if (mc != null && mc.player != null && mc.currentScreen == null && this.screenCooldownTicks <= 0) {
               if (isFreshPress) {
                  this.polledDown.put(code, true);
                  this.pendingPresses.add(code);
               }
            } else {
               this.polledDown.put(code, true);
            }
         }
      }
   }

   public static boolean isRawDown(long windowHandle, int code) {
      if (windowHandle == 0L || !isValidCode(code)) {
         return false;
      } else if (isMouseCode(code)) {
         int btn = toMouseButton(code);
         return GLFW.glfwGetMouseButton(windowHandle, btn) == 1;
      } else {
         return GLFW.glfwGetKey(windowHandle, code) == 1;
      }
   }

   public boolean isHeld(MinecraftClient mc, int code) {
      if (mc != null && mc.player != null && mc.currentScreen == null && mc.getWindow() != null && isValidCode(code)) {
         long handle = mc.getWindow().getHandle();
         return handle != 0L && GLFW.glfwGetWindowAttrib(handle, 131073) != 0 ? isRawDown(handle, code) || this.heldCodes.contains(code) : false;
      } else {
         return false;
      }
   }

   public void tick(MinecraftClient mc) {
      if (mc != null && mc.getWindow() != null) {
         long handle = mc.getWindow().getHandle();
         if (handle != 0L) {
            if (this.watchedRefreshTick <= 0) {
               this.watchedRefreshTick = 10;
               this.collectWatchedCodes();
            } else {
               this.watchedRefreshTick--;
            }

            boolean unfocused = GLFW.glfwGetWindowAttrib(handle, 131073) == 0;
            if (!unfocused && mc.currentScreen == null && mc.player != null) {
               if (this.screenCooldownTicks > 0) {
                  this.screenCooldownTicks--;
                  this.pendingPresses.clear();

                  for (int code : this.watchedCodes) {
                     boolean down = isRawDown(handle, code);
                     this.polledDown.put(code, down);
                     if (!down) {
                        this.heldCodes.remove(code);
                     }
                  }
               } else {
                  Set<Integer> toDispatch = null;

                  Integer queued;
                  while ((queued = this.pendingPresses.poll()) != null) {
                     if (isValidCode(queued)) {
                        if (toDispatch == null) {
                           toDispatch = new LinkedHashSet<>(4);
                        }

                        toDispatch.add(queued);
                     }
                  }

                  for (int codex : this.watchedCodes) {
                     boolean down = isRawDown(handle, codex);
                     boolean was = Boolean.TRUE.equals(this.polledDown.put(codex, down));
                     if (!down) {
                        this.heldCodes.remove(codex);
                     } else if (!was) {
                        this.heldCodes.add(codex);
                        if (toDispatch == null) {
                           toDispatch = new LinkedHashSet<>(4);
                        }

                        toDispatch.add(codex);
                     }
                  }

                  if (toDispatch != null) {
                     for (int codexx : toDispatch) {
                        this.dispatchKeyPress(codexx);
                     }
                  }
               }
            } else {
               this.pendingPresses.clear();
               this.heldCodes.clear();

               for (int codexx : this.watchedCodes) {
                  this.polledDown.put(codexx, isRawDown(handle, codexx));
               }

               this.screenCooldownTicks = 2;
            }
         }
      }
   }

   private void dispatchKeyPress(int code) {
      boolean consumedByAction = false;

      for (KeybindManager.ActionBinding ab : this.actionBindings) {
         if (ab.setting().matches(code) && ab.condition().getAsBoolean()) {
            try {
               ab.action().run();
            } catch (Throwable var6) {
               var6.printStackTrace();
            }

            consumedByAction = true;
         }
      }

      if (!consumedByAction) {
         ModuleManager.INSTANCE.onKeyPressed(code);
      }

      MacroManager.INSTANCE.onKeyPressed(code);
   }

   private void collectWatchedCodes() {
      this.watchedCodes.clear();

      for (KeybindManager.ActionBinding ab : this.actionBindings) {
         int c = ab.setting().getKeyCode();
         if (isValidCode(c)) {
            this.watchedCodes.add(c);
         }
      }

      for (Module m : ModuleManager.INSTANCE.getModules()) {
         int c = m.getKeyCode();
         if (isValidCode(c)) {
            this.watchedCodes.add(c);
         }
      }

      for (MacroManager.Macro macro : MacroManager.INSTANCE.getMacros()) {
         int c = macro.getKeyCode();
         if (isValidCode(c)) {
            this.watchedCodes.add(c);
         }
      }
   }

   private record ActionBinding(KeybindSetting setting, BooleanSupplier condition, Runnable action) {
   }
}
