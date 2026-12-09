package dev.frostvisuals.modules.cosmetics;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.MinecraftClient;

public class ItemPhysicModule extends Module {
   public final NumberSetting spinSpeed = this.addSetting(new NumberSetting("Spin Speed", "Tumble rotation speed while falling", 1.35, 0.4, 3.0, 0.05, "x"));
   public final NumberSetting itemScale = this.addSetting(new NumberSetting("Item Scale", "Scale multiplier for dropped items", 1.0, 0.6, 1.6, 0.05, "x"));
   public final BooleanSetting flatBlocks = this.addSetting(new BooleanSetting("Flat Blocks", "Lay full 3D block items sideways on the floor too", false));

   public ItemPhysicModule() {
      super("Item Physic", "Dropped items lie flat on the ground and tumble realistically while falling", Category.COSMETICS, true);
   }

   @Override
   public void onEnable() {
      this.syncHooks();
   }

   @Override
   public void onDisable() {
      RenderHooks.itemPhysics = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      this.syncHooks();
   }

   private void syncHooks() {
      RenderHooks.itemPhysics = this.isEnabled();
      RenderHooks.itemPhysicsSpinSpeed = this.spinSpeed.getFloat();
      RenderHooks.itemPhysicsFlatBlocks = this.flatBlocks.isEnabled();
      RenderHooks.itemPhysicsScale = this.itemScale.getFloat();
   }
}
