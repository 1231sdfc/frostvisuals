package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.mob.AmbientEntity;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderManager.class)
public class EntityRenderManagerMixin {
   @Unique
   private int frost$itemsThisFrame = 0;
   @Unique
   private int frost$xpThisFrame = 0;

   @Inject(method = "configure", at = @At("HEAD"))
   private void frost$resetPerFrameEntityBudgets(Camera camera, Entity target, CallbackInfo ci) {
      this.frost$itemsThisFrame = 0;
      this.frost$xpThisFrame = 0;
      if (camera != null) {
         Vec3d pos = camera.getCameraPos();
         RenderHooks.camX = pos.x;
         RenderHooks.camY = pos.y;
         RenderHooks.camZ = pos.z;
         Vector3fc fwd = camera.getHorizontalPlane();
         if (fwd != null) {
            RenderHooks.camFwdX = fwd.x();
            RenderHooks.camFwdY = fwd.y();
            RenderHooks.camFwdZ = fwd.z();
         }
         RenderHooks.camValid = true;
      }
   }

   @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
   private <E extends Entity> void frost$cullDistantClutter(
      E entity, Frustum frustum, double camX, double camY, double camZ, CallbackInfoReturnable<Boolean> cir
   ) {
      if (entity == null) {
         return;
      }

      if (entity instanceof PlayerEntity) {
         if (RenderHooks.optimizerPlayerDistCulling) {
            double dx = entity.getX() - camX;
            double dy = entity.getY() - camY;
            double dz = entity.getZ() - camZ;
            if (dx * dx + dy * dy + dz * dz > RenderHooks.optimizerPlayerDistSq) {
               cir.setReturnValue(false);
            }
         }
         return;
      }

      if (!RenderHooks.optimizerEntityCulling && !RenderHooks.optimizerMobDistCulling) {
         return;
      }

      double dx = entity.getX() - camX;
      double dy = entity.getY() - camY;
      double dz = entity.getZ() - camZ;
      double distSq = dx * dx + dy * dy + dz * dz;

      if (RenderHooks.optimizerEntityCulling) {
         if (entity instanceof ItemEntity) {
            if (distSq > RenderHooks.optimizerClutterDistSq || this.frost$itemsThisFrame >= RenderHooks.optimizerMaxItemsPerFrame) {
               cir.setReturnValue(false);
            }
            return;
         }

         if (entity instanceof ExperienceOrbEntity) {
            if (distSq > RenderHooks.optimizerClutterDistSq || this.frost$xpThisFrame >= RenderHooks.optimizerMaxXpPerFrame) {
               cir.setReturnValue(false);
            }
            return;
         }

         if (entity instanceof DisplayEntity
            || entity instanceof ArmorStandEntity
            || entity instanceof ItemFrameEntity
            || entity instanceof PaintingEntity
            || entity instanceof FallingBlockEntity
            || entity instanceof PersistentProjectileEntity
            || entity instanceof AreaEffectCloudEntity
            || entity instanceof FireworkRocketEntity
            || entity instanceof AbstractMinecartEntity
            || entity instanceof AbstractBoatEntity) {
            if (distSq > RenderHooks.optimizerClutterDistSq) {
               cir.setReturnValue(false);
            }
            return;
         }

         if ((entity instanceof AmbientEntity || entity instanceof WaterCreatureEntity) && distSq > RenderHooks.optimizerClutterDistSq * 2.25) {
            cir.setReturnValue(false);
            return;
         }
      }

      if (RenderHooks.optimizerMobDistCulling && entity instanceof LivingEntity && distSq > RenderHooks.optimizerMobDistSq) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
   private <E extends Entity> void frost$countVisibleClutter(
      E entity, Frustum frustum, double camX, double camY, double camZ, CallbackInfoReturnable<Boolean> cir
   ) {
      if (RenderHooks.optimizerEntityCulling && cir.getReturnValueZ()) {
         if (entity instanceof ItemEntity) {
            if (++this.frost$itemsThisFrame > RenderHooks.optimizerMaxItemsPerFrame) {
               cir.setReturnValue(false);
            }
         } else if (entity instanceof ExperienceOrbEntity) {
            if (++this.frost$xpThisFrame > RenderHooks.optimizerMaxXpPerFrame) {
               cir.setReturnValue(false);
            }
         }
      }
   }
}
