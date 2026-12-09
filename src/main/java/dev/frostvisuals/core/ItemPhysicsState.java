package dev.frostvisuals.core;

public interface ItemPhysicsState {
   boolean frost$isOnGround();

   void frost$setOnGround(boolean bl);

   boolean frost$isBlockItem();

   void frost$setBlockItem(boolean bl);

   float frost$getGroundYaw();

   void frost$setGroundYaw(float f);
}
