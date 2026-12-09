package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.KeybindManager;
import dev.frostvisuals.core.KeybindSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;

public class ZoomModule extends Module {
   public final KeybindSetting zoomKey = this.addSetting(new KeybindSetting("Zoom Key", "Hold this key to smoothly zoom in", 67));
   public final NumberSetting defaultZoom = this.addSetting(new NumberSetting("Zoom Level", "Base zoom magnification", 3.5, 1.5, 10.0, 0.25, "x"));
   public final BooleanSetting scrollZoom = this.addSetting(new BooleanSetting("Mouse Scroll", "Adjust magnification with scroll wheel while zooming", true));
   public final BooleanSetting smoothSens = this.addSetting(
      new BooleanSetting("Slow Sensitivity", "Lowers mouse sensitivity proportionally while zoomed", true)
   );
   private float currentFactor = 1.0F;
   private float dynamicZoomLevel = 3.5F;
   private boolean wasHolding = false;
   private long lastNs = System.nanoTime();

   public ZoomModule() {
      super("Zoom", "Cinematic smooth hold-to-zoom (C) with scroll wheel control", Category.WORLD, true);
      RenderHooks.onZoomScroll = this::handleScroll;
   }

   private void handleScroll(double vertical) {
      if (this.isEnabled() && this.scrollZoom.isEnabled()) {
         this.dynamicZoomLevel = (float)Math.max(1.5, Math.min(12.0, this.dynamicZoomLevel + vertical * 0.65));
      }
   }

   @Override
   public void onDisable() {
      this.currentFactor = 1.0F;
      RenderHooks.zoomActive = false;
      RenderHooks.zoomFovFactor = 1.0F;
      RenderHooks.zoomSensFactor = 1.0F;
      this.wasHolding = false;
   }

   public void updateFrame(MinecraftClient mc) {
      long now = System.nanoTime();
      float dt = Math.min(0.05F, Math.max(0.001F, (float)(now - this.lastNs) / 1.0E9F));
      this.lastNs = now;
      boolean holding = this.isEnabled() && this.zoomKey.isBound() && KeybindManager.INSTANCE.isHeld(mc, this.zoomKey.getKeyCode());
      if (holding && !this.wasHolding) {
         this.dynamicZoomLevel = this.defaultZoom.getFloat();
      }

      this.wasHolding = holding;
      float target = holding ? 1.0F / Math.max(1.5F, this.dynamicZoomLevel) : 1.0F;
      this.currentFactor = this.currentFactor + (target - this.currentFactor) * Math.min(1.0F, dt * 16.0F);
      if (Math.abs(target - this.currentFactor) < 0.002F) {
         this.currentFactor = target;
      }

      RenderHooks.zoomActive = holding;
      RenderHooks.zoomFovFactor = this.currentFactor;
      RenderHooks.zoomSensFactor = holding && this.smoothSens.isEnabled() ? Math.max(0.18F, this.currentFactor) : 1.0F;
   }
}
