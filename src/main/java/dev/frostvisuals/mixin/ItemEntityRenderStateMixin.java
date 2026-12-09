package dev.frostvisuals.mixin;

import dev.frostvisuals.core.ItemPhysicsState;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public class ItemEntityRenderStateMixin implements ItemPhysicsState {
   @Unique
   private boolean frost$onGround = false;
   @Unique
   private boolean frost$blockItem = false;
   @Unique
   private float frost$groundYaw = 0.0F;

   @Override
   public boolean frost$isOnGround() {
      return this.frost$onGround;
   }

   @Override
   public void frost$setOnGround(boolean onGround) {
      this.frost$onGround = onGround;
   }

   @Override
   public boolean frost$isBlockItem() {
      return this.frost$blockItem;
   }

   @Override
   public void frost$setBlockItem(boolean blockItem) {
      this.frost$blockItem = blockItem;
   }

   @Override
   public float frost$getGroundYaw() {
      return this.frost$groundYaw;
   }

   @Override
   public void frost$setGroundYaw(float yaw) {
      this.frost$groundYaw = yaw;
   }
}
