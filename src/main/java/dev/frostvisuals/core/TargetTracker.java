package dev.frostvisuals.core;

import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntIterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class TargetTracker {
   public static final TargetTracker INSTANCE = new TargetTracker();
   private static final long TARGET_TIMEOUT_MS = 5000L;
   private static final long DAMAGE_EVENT_TTL_MS = 2200L;
   private LivingEntity currentTarget;
   private long lastAttackTime;
   private final List<TargetTracker.DamageEvent> damageEvents = new ArrayList<>(32);
   private final List<TargetTracker.DamageEvent> damageEventsView = Collections.unmodifiableList(this.damageEvents);
   private Int2FloatOpenHashMap trackedHealth = new Int2FloatOpenHashMap(64);
   private Int2FloatOpenHashMap nextHealthBuf = new Int2FloatOpenHashMap(64);
   private final Int2LongOpenHashMap recentCritAttack = new Int2LongOpenHashMap(16);
   private final Int2LongOpenHashMap watchedEntities = new Int2LongOpenHashMap(32);
   private final List<BiConsumer<LivingEntity, Boolean>> hitListeners = new CopyOnWriteArrayList<>();
   private final List<Consumer<ClientPlayerEntity>> jumpListeners = new CopyOnWriteArrayList<>();
   private long lastPruneMs = 0L;
   private int entityScanCounter = 0;

   private TargetTracker() {
      this.trackedHealth.defaultReturnValue(Float.NaN);
      this.nextHealthBuf.defaultReturnValue(Float.NaN);
      this.recentCritAttack.defaultReturnValue(Long.MIN_VALUE);
      this.watchedEntities.defaultReturnValue(Long.MIN_VALUE);
   }

   public void addHitListener(BiConsumer<LivingEntity, Boolean> listener) {
      if (listener != null) {
         this.hitListeners.add(listener);
      }
   }

   public void addJumpListener(Consumer<ClientPlayerEntity> listener) {
      if (listener != null) {
         this.jumpListeners.add(listener);
      }
   }

   public LivingEntity getCurrentTarget() {
      return this.getCurrentTarget(Double.MAX_VALUE);
   }

   public LivingEntity getCurrentTarget(double maxRange) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player != null && mc.world != null) {
         double maxRangeSq = maxRange >= 1.0E8 ? Double.MAX_VALUE : maxRange * maxRange;
         if (this.currentTarget != null
            && (
               !this.currentTarget.isAlive()
                  || this.currentTarget.isRemoved()
                  || FriendsManager.INSTANCE.isFriend(this.currentTarget)
                  || System.currentTimeMillis() - this.lastAttackTime > TARGET_TIMEOUT_MS
            )) {
            this.currentTarget = null;
         }

         if (this.currentTarget != null && mc.player.squaredDistanceTo(this.currentTarget) <= maxRangeSq) {
            return this.currentTarget;
         }

         if (mc.targetedEntity instanceof LivingEntity living
            && living != mc.player
            && living.isAlive()
            && !FriendsManager.INSTANCE.isFriend(living)
            && mc.player.squaredDistanceTo(living) <= maxRangeSq) {
            return living;
         }

         return null;
      } else {
         this.currentTarget = null;
         return null;
      }
   }

   public long getLastAttackTime() {
      return this.lastAttackTime;
   }

   public List<TargetTracker.DamageEvent> getDamageEvents() {
      if (!this.damageEvents.isEmpty()) {
         long now = System.currentTimeMillis();
         if (now - this.lastPruneMs >= 50L) {
            this.lastPruneMs = now;
            this.pruneDamageEvents(now);
         }
      }
      return this.damageEventsView;
   }

   public void onAttack(Entity target) {
      if (target instanceof LivingEntity living && living.isAlive()) {
         if (!FriendsManager.INSTANCE.isFriend(living)) {
            MinecraftClient mc = MinecraftClient.getInstance();
            boolean critical = false;
            if (mc.player != null) {
               critical = mc.player.fallDistance > 0.0
                  && !mc.player.isOnGround()
                  && !mc.player.isClimbing()
                  && !mc.player.isTouchingWater()
                  && !mc.player.hasVehicle();
            }

            this.currentTarget = living;
            this.lastAttackTime = System.currentTimeMillis();
            int id = living.getId();
            if (RenderHooks.damageNumbersEnabled) {
               this.watchedEntities.put(id, this.lastAttackTime);
               if (Float.isNaN(this.trackedHealth.get(id))) {
                  this.trackedHealth.put(id, living.getHealth() + living.getAbsorptionAmount());
               }
            }

            if (critical) {
               this.recentCritAttack.put(id, this.lastAttackTime);
            }

            for (BiConsumer<LivingEntity, Boolean> listener : this.hitListeners) {
               listener.accept(living, critical);
            }
         }
      }
   }

   public void onEntityDamagedPacket(int entityId) {
      if (RenderHooks.damageNumbersEnabled) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null && mc.world != null && mc.player != null && entityId != mc.player.getId()) {
            Entity e = mc.world.getEntityById(entityId);
            if (e instanceof LivingEntity living) {
               double dx = living.getX() - mc.player.getX();
               double dy = living.getY() - mc.player.getY();
               double dz = living.getZ() - mc.player.getZ();
               if (dx * dx + dy * dy + dz * dz <= 784.0) {
                  long now = System.currentTimeMillis();
                  this.watchedEntities.put(entityId, now);
                  this.checkLivingHealth(living, now);
               }
            }
         }
      }
   }

   private void checkLivingHealth(LivingEntity living, long now) {
      int id = living.getId();
      float hp = living.getHealth() + living.getAbsorptionAmount();
      float prev = this.trackedHealth.get(id);
      if (!Float.isNaN(prev) && hp < prev - 0.05F) {
         float delta = prev - hp;
         boolean crit = this.isRecentCrit(id, now);
         this.recordDamage(living, delta, crit);
      }

      this.trackedHealth.put(id, hp);
   }

   public void recordDamage(LivingEntity entity, float amount, boolean critical) {
      if (entity != null && !(amount <= 0.05F)) {
         double x = entity.getX() + (Math.random() - 0.5) * 0.4;
         double y = entity.getY() + entity.getHeight() * 0.72;
         double z = entity.getZ() + (Math.random() - 0.5) * 0.4;
         this.damageEvents.add(new TargetTracker.DamageEvent(entity.getId(), x, y, z, amount, critical, System.currentTimeMillis()));
      }
   }

   public void onPlayerJump(ClientPlayerEntity player) {
      if (player != null) {
         for (Consumer<ClientPlayerEntity> listener : this.jumpListeners) {
            listener.accept(player);
         }
      }
   }

   public void tick(MinecraftClient client) {
      if (client.world != null && client.player != null) {
         long now = System.currentTimeMillis();
         if (client.targetedEntity instanceof LivingEntity living
            && living.isAlive()
            && living != client.player
            && !FriendsManager.INSTANCE.isFriend(living)) {
            if (RenderHooks.damageNumbersEnabled) {
               this.watchedEntities.put(living.getId(), now);
            }
            if (this.currentTarget == null || now - this.lastAttackTime > 2500L) {
               this.currentTarget = living;
               this.lastAttackTime = now - 2500L;
            }
         }

         if (RenderHooks.damageNumbersEnabled) {
            double px = client.player.getX();
            double py = client.player.getY();
            double pz = client.player.getZ();

            // Always check players + watched/targeted entities every tick (fast O(players + watched))
            for (PlayerEntity p : client.world.getPlayers()) {
               if (p != client.player) {
                  double dx = p.getX() - px;
                  double dy = p.getY() - py;
                  double dz = p.getZ() - pz;
                  if (dx * dx + dy * dy + dz * dz <= 784.0) {
                     this.checkLivingHealth(p, now);
                  }
               }
            }

            if (!this.watchedEntities.isEmpty()) {
               var it = this.watchedEntities.int2LongEntrySet().fastIterator();
               while (it.hasNext()) {
                  var entry = it.next();
                  int id = entry.getIntKey();
                  if (now - entry.getLongValue() > 4000L) {
                     it.remove();
                  } else {
                     Entity e = client.world.getEntityById(id);
                     if (e instanceof LivingEntity living && living.isAlive() && !living.isRemoved()) {
                        this.checkLivingHealth(living, now);
                     } else {
                        it.remove();
                     }
                  }
               }
            }

            // Full baseline scan for nearby non-player mobs throttled to every 5 ticks (4x/sec instead of 20x/sec)
            if (++this.entityScanCounter >= 5) {
               this.entityScanCounter = 0;
               this.nextHealthBuf.clear();

               for (Entity entity : client.world.getEntities()) {
                  if (entity instanceof LivingEntity living && living != client.player) {
                     double dx = living.getX() - px;
                     double dy = living.getY() - py;
                     double dz = living.getZ() - pz;
                     if (dx * dx + dy * dy + dz * dz <= 784.0) {
                        int id = living.getId();
                        float hp = living.getHealth() + living.getAbsorptionAmount();
                        float prev = this.trackedHealth.get(id);
                        if (!Float.isNaN(prev) && hp < prev - 0.05F) {
                           float delta = prev - hp;
                           boolean crit = this.isRecentCrit(id, now);
                           this.recordDamage(living, delta, crit);
                        }

                        this.nextHealthBuf.put(id, hp);
                     }
                  }
               }

               Int2FloatOpenHashMap swap = this.trackedHealth;
               this.trackedHealth = this.nextHealthBuf;
               this.nextHealthBuf = swap;
            }
         } else if (!this.trackedHealth.isEmpty() || !this.watchedEntities.isEmpty()) {
            this.trackedHealth.clear();
            this.watchedEntities.clear();
            this.damageEvents.clear();
         }

         if (!this.recentCritAttack.isEmpty()) {
            var it = this.recentCritAttack.int2LongEntrySet().fastIterator();
            while (it.hasNext()) {
               if (now - it.next().getLongValue() > 800L) {
                  it.remove();
               }
            }
         }

         if (!this.damageEvents.isEmpty()) {
            this.pruneDamageEvents(now);
            this.lastPruneMs = now;
         }
      } else {
         this.currentTarget = null;
         this.trackedHealth.clear();
         this.watchedEntities.clear();
         this.damageEvents.clear();
         this.recentCritAttack.clear();
      }
   }

   private boolean isRecentCrit(int entityId, long now) {
      long ts = this.recentCritAttack.remove(entityId);
      return ts != Long.MIN_VALUE && now - ts < 600L;
   }

   private void pruneDamageEvents(long now) {
      for (int i = this.damageEvents.size() - 1; i >= 0; i--) {
         if (now - this.damageEvents.get(i).timestamp() > DAMAGE_EVENT_TTL_MS) {
            this.damageEvents.remove(i);
         }
      }
   }

   public record DamageEvent(int entityId, double x, double y, double z, float amount, boolean critical, long timestamp) {
   }
}
