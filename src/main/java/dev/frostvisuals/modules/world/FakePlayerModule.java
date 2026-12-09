package dev.frostvisuals.modules.world;

import com.mojang.authlib.GameProfile;
import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.TargetTracker;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

public class FakePlayerModule extends Module {
   private static final int FAKE_ENTITY_ID = 891337420;
   public final ModeSetting botName = this.addSetting(
      new ModeSetting("Bot Name", "Display name of the training dummy", "Dummy", List.of("Dummy", "Trainer", "Target", "Steve"))
   );
   public final BooleanSetting copyInventory = this.addSetting(new BooleanSetting("Copy Armor", "Copies your equipped armor and held items onto the bot", true));
   public final BooleanSetting takeHits = this.addSetting(
      new BooleanSetting("Take Hits", "Reacts to your attacks with damage flash, sound & TargetESP/HUD", true)
   );
   public final BooleanSetting autoHeal = this.addSetting(new BooleanSetting("Auto Heal", "Refills bot HP when low so you can combo endlessly", true));
   public final ActionSetting respawnBtn = this.addSetting(new ActionSetting("Respawn", "Respawn Bot Here", this::respawnBot));
   private OtherClientPlayerEntity fakePlayer = null;
   private ClientWorld spawnedWorld = null;

   public FakePlayerModule() {
      super("Fake Player", "Spawns a stationary client-side training bot in front of you", Category.WORLD, false);
      RenderHooks.fakePlayerAttackInterceptor = this::handleAttackOnFakePlayer;
      this.botName.onChange(v -> {
         if (this.isEnabled()) {
            this.spawnBot();
         }
      });
      this.copyInventory.onChange(v -> {
         if (this.isEnabled()) {
            this.spawnBot();
         }
      });
   }

   @Override
   public void onEnable() {
      RenderHooks.fakePlayerAttackInterceptor = this::handleAttackOnFakePlayer;
      this.spawnBot();
   }

   @Override
   public void onDisable() {
      this.removeBot();
   }

   @Override
   public void onTick(MinecraftClient client) {
      if (this.isEnabled()) {
         if (client == null || client.world == null || client.player == null) {
            this.fakePlayer = null;
            this.spawnedWorld = null;
         } else if (this.fakePlayer != null && this.spawnedWorld == client.world && !this.fakePlayer.isRemoved()) {
            this.fakePlayer.setVelocity(Vec3d.ZERO);
            if (this.fakePlayer.hurtTime > 0) {
               this.fakePlayer.hurtTime--;
            }
         } else {
            this.spawnBot();
         }
      }
   }

   private void respawnBot() {
      if (!this.isEnabled()) {
         this.setEnabled(true);
      } else {
         this.removeBot();
         this.spawnBot();
      }
   }

   private void spawnBot() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.world != null && mc.player != null) {
         this.removeBot();
         GameProfile profile = new GameProfile(UUID.randomUUID(), this.botName.getValue());
         OtherClientPlayerEntity bot = new OtherClientPlayerEntity(mc.world, profile);
         bot.setId(891337420);
         Vec3d look = mc.player.getRotationVec(1.0F);
         Vec3d horiz = new Vec3d(look.x, 0.0, look.z);
         if (horiz.lengthSquared() < 1.0E-4) {
            horiz = new Vec3d(0.0, 0.0, 1.0);
         } else {
            horiz = horiz.normalize();
         }

         double bx = mc.player.getX() + horiz.x * 2.6;
         double by = mc.player.getY();
         double bz = mc.player.getZ() + horiz.z * 2.6;
         float faceYaw = (mc.player.getYaw() + 180.0F) % 360.0F;
         bot.refreshPositionAndAngles(bx, by, bz, faceYaw, 0.0F);
         bot.setHeadYaw(faceYaw);
         bot.setBodyYaw(faceYaw);
         bot.setHealth(bot.getMaxHealth());
         if (this.copyInventory.isEnabled()) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
               bot.equipStack(slot, mc.player.getEquippedStack(slot).copy());
            }
         }

         mc.world.addEntity(bot);
         this.fakePlayer = bot;
         this.spawnedWorld = mc.world;
      }
   }

   private void removeBot() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.world != null && this.fakePlayer != null) {
         try {
            mc.world.removeEntity(891337420, RemovalReason.DISCARDED);
         } catch (Throwable var3) {
         }
      }

      this.fakePlayer = null;
      this.spawnedWorld = null;
   }

   private boolean handleAttackOnFakePlayer(Entity target) {
      if (this.fakePlayer == null || target != this.fakePlayer) {
         return false;
      } else if (!this.takeHits.isEnabled()) {
         return true;
      } else {
         MinecraftClient mc = MinecraftClient.getInstance();
         boolean crit = mc != null
            && mc.player != null
            && mc.player.fallDistance > 0.0
            && !mc.player.isOnGround()
            && !mc.player.isClimbing()
            && !mc.player.isTouchingWater();
         float dmg = crit ? 6.5F : 4.0F;
         this.fakePlayer.hurtTime = 10;
         this.fakePlayer.maxHurtTime = 10;
         float nextHp = this.fakePlayer.getHealth() - dmg;
         if (nextHp <= 1.0F && this.autoHeal.isEnabled()) {
            this.fakePlayer.setHealth(this.fakePlayer.getMaxHealth());
         } else {
            this.fakePlayer.setHealth(Math.max(1.0F, nextHp));
         }

         TargetTracker.INSTANCE.recordDamage(this.fakePlayer, dmg, crit);
         if (mc != null && mc.player != null) {
            mc.player.playSound(crit ? SoundEvents.ENTITY_PLAYER_ATTACK_CRIT : SoundEvents.ENTITY_PLAYER_HURT, 0.8F, 1.0F);
         }

         return true;
      }
   }
}
