package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class ToggleSprintModule extends HudModule {
   public final BooleanSetting keepSprint = this.addSetting(new BooleanSetting("Toggle Sprint", "Automatically keeps sprinting while moving forward", true));
   public final BooleanSetting toggleSneak = this.addSetting(new BooleanSetting("Toggle Sneak", "Tap Sneak key once to toggle sneaking on/off", false));
   public final BooleanSetting showHud = this.addSetting(new BooleanSetting("Show HUD", "Display compact sprint/sneak status pill on screen", true));
   private boolean sprintToggled = true;
   private boolean sneakToggled = false;
   private boolean prevSprintKey = false;
   private boolean prevSneakKey = false;

   public ToggleSprintModule() {
      super("ToggleSprint", "Keeps sprint (and optional sneak) toggled with a sleek HUD status pill.", true, 12.0F, 48.0F, 84.0F, 18.0F);
   }

   @Override
   public void onEnable() {
      this.sprintToggled = true;
      this.sneakToggled = false;
   }

   @Override
   public void onDisable() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.options != null && this.sneakToggled) {
         mc.options.sneakKey.setPressed(false);
      }

      this.sneakToggled = false;
   }

   @Override
   public void onTick(MinecraftClient mc) {
      if (this.isEnabled() && mc != null && mc.player != null && mc.options != null) {
         if (mc.currentScreen == null) {
            boolean sprintDown = mc.options.sprintKey.isPressed();
            if (this.keepSprint.isEnabled()) {
               if (sprintDown && !this.prevSprintKey) {
                  this.sprintToggled = !this.sprintToggled;
               }

               if (this.sprintToggled
                  && mc.options.forwardKey.isPressed()
                  && !mc.player.isSneaking()
                  && !mc.player.horizontalCollision
                  && !mc.player.isUsingItem()) {
                  mc.player.setSprinting(true);
               }
            }

            this.prevSprintKey = sprintDown;
            boolean sneakDown = isPhysicallyPressed(mc, mc.options.sneakKey);
            if (this.toggleSneak.isEnabled()) {
               if (sneakDown && !this.prevSneakKey) {
                  this.sneakToggled = !this.sneakToggled;
               }

               mc.options.sneakKey.setPressed(this.sneakToggled || sneakDown);
            } else if (this.sneakToggled) {
               this.sneakToggled = false;
               mc.options.sneakKey.setPressed(false);
            }

            this.prevSneakKey = sneakDown;
         }
      }
   }

   private static boolean isPhysicallyPressed(MinecraftClient mc, KeyBinding binding) {
      if (mc == null || mc.getWindow() == null || binding == null || binding.isUnbound()) {
         return false;
      }
      try {
         InputUtil.Key key = InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey());
         long handle = mc.getWindow().getHandle();
         if (key.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(handle, key.getCode()) == 1;
         }
         if (key.getCategory() == InputUtil.Type.KEYSYM && key.getCode() >= 0) {
            return GLFW.glfwGetKey(handle, key.getCode()) == 1;
         }
      } catch (Throwable ignored) {
      }
      return binding.isPressed();
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      if (this.showHud.isEnabled() || previewMode) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null && mc.textRenderer != null) {
            TextRenderer tr = mc.textRenderer;
            boolean ru = Lang.isRussian();
            String label;
            boolean active;
            if (this.toggleSneak.isEnabled() && this.sneakToggled) {
               label = ru ? "Присед: ВКЛ" : "Sneak: ON";
               active = true;
            } else if (this.keepSprint.isEnabled() && this.sprintToggled) {
               label = ru ? "Спринт: ВКЛ" : "Sprint: ON";
               active = true;
            } else {
               label = ru ? "Спринт: ВЫКЛ" : "Sprint: OFF";
               active = false;
            }

            float textScale = 0.84F;
            float tw = HudRenderUtil.getScaledTextWidth(tr, label, textScale);
            this.width = tw + 18.0F;
            this.height = 17.0F;
            int accent = active ? ThemeManager.INSTANCE.getSmoothAccentColor() : -8681314;
            HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 6.0F, accent, 1.0F);
            HudRenderUtil.drawRoundedRect(context, 6.0F, (this.height - 4.5F) * 0.5F, 4.5F, 4.5F, 2.25F, active ? -11802456 : -7563092);
            HudRenderUtil.drawScaledText(context, tr, label, 13.5F, (this.height - 8.0F * textScale) * 0.5F, textScale, active ? -328193 : -4668204, true);
         }
      }
   }
}
