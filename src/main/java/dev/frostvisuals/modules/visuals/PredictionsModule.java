package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.hud.HudRenderUtil;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.EnderPearlItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SnowballItem;
import net.minecraft.item.ThrowablePotionItem;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class PredictionsModule extends Module {
   public final BooleanSetting landingRing = this.addSetting(new BooleanSetting("Landing Ring", "Draws a glowing ring/orb at the predicted impact point", true));
   public final BooleanSetting trackProjectiles = this.addSetting(
      new BooleanSetting("Track Projectiles", "Predicts landing paths of in-flight enemy pearls, arrows, tridents & potions", true)
   );
   public final BooleanSetting landingTimer = this.addSetting(
      new BooleanSetting("Landing Timer", "Shows 3D countdown timer & owner name at projectile landing point", true)
   );
   public final NumberSetting lineWidth = this.addSetting(new NumberSetting("Line Width", "Trajectory arc thickness", 2.5, 1.0, 5.0, 0.5));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Trajectory color (syncs with theme accent)", -9505281, true));
   private final List<Vec3d> cachedPoints = new ArrayList<>(104);
   private final List<Vec3d> worldProjPoints = new ArrayList<>(64);
   private final BlockPos.Mutable fluidCheckPos = new BlockPos.Mutable();
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();
   private static final int MAX_MARKERS = 16;
   private final float[] mX = new float[MAX_MARKERS];
   private final float[] mY = new float[MAX_MARKERS];
   private final float[] mZ = new float[MAX_MARKERS];
   private final float[] mScale = new float[MAX_MARKERS];
   private final int[] mCol = new int[MAX_MARKERS];
   private final boolean[] mStar = new boolean[MAX_MARKERS];
   private int markerCount = 0;
   private HitResult cachedHit = null;
   private long lastTraceMs = 0L;
   private double lastEyeX = Double.NaN;
   private double lastEyeY = Double.NaN;
   private double lastEyeZ = Double.NaN;
   private float lastYaw = Float.NaN;
   private float lastPitch = Float.NaN;
   private float lastSpeed = Float.NaN;
   private float lastGravity = Float.NaN;

   public PredictionsModule() {
      super("Predictions", "Draws glowing 3D trajectory arcs for pearls, bows, crossbows, tridents & throwables", Category.VISUALS, false);
   }

   @Override
   public void onDisable() {
      this.cachedPoints.clear();
      this.cachedHit = null;
      this.lastEyeX = Double.NaN;
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && mc.world != null) {
            ItemStack stack = mc.player.getMainHandStack();
            PredictionsModule.ProjectileParams params = this.resolveParams(mc, stack);
            if (params == null) {
               stack = mc.player.getOffHandStack();
               params = this.resolveParams(mc, stack);
            }

            this.markerCount = 0;
            MatrixStack matrices = ctx.matrices();
            VertexConsumerProvider consumers = ctx.consumers();
            Vec3d camPos = Render3DUtil.getCameraPos(ctx);
            Camera camera = mc.gameRenderer.getCamera();
            long nowMs = System.currentTimeMillis();

            if (params != null) {
               float tickDelta = Render3DUtil.getTickDelta();
               float yaw = mc.player.getLerpedYaw(tickDelta);
               float pitch = mc.player.getLerpedPitch(tickDelta);
               Vec3d eyePos = mc.player.getCameraPosVec(tickDelta);

               boolean moved = Double.isNaN(this.lastEyeX)
                  || Math.abs(eyePos.x - this.lastEyeX) > 0.008
                  || Math.abs(eyePos.y - this.lastEyeY) > 0.008
                  || Math.abs(eyePos.z - this.lastEyeZ) > 0.008
                  || Math.abs(yaw - this.lastYaw) > 0.12F
                  || Math.abs(pitch - this.lastPitch) > 0.12F
                  || Math.abs(params.speed - this.lastSpeed) > 0.01F
                  || Math.abs(params.gravity - this.lastGravity) > 0.001F;

               if (moved || nowMs - this.lastTraceMs >= 60L) {
                  this.lastTraceMs = nowMs;
                  this.lastEyeX = eyePos.x;
                  this.lastEyeY = eyePos.y;
                  this.lastEyeZ = eyePos.z;
                  this.lastYaw = yaw;
                  this.lastPitch = pitch;
                  this.lastSpeed = params.speed;
                  this.lastGravity = params.gravity;
                  this.recomputeTrajectory(mc, eyePos, yaw, pitch, params);
               }

               List<Vec3d> points = this.cachedPoints;
               HitResult hit = this.cachedHit;
               if (points.size() >= 2) {
                  int baseCol = this.color.getEffectiveColor();
                  int secCol = this.color.isSyncTheme()
                     ? ThemeManager.INSTANCE.getSecondaryAccentColor()
                     : Render3DUtil.brighten(baseCol, 0.38F);
                  int startCol = Render3DUtil.withAlpha(baseCol, 0.28F);
                  int endCol = Render3DUtil.withAlpha(secCol, 0.96F);
                  float lw = this.lineWidth.getFloat();

                  for (int i = 0; i < points.size() - 1; i++) {
                     float t1 = (float)i / (points.size() - 1);
                     float t2 = (float)(i + 1) / (points.size() - 1);
                     int c1 = ThemeManager.INSTANCE.lerpColor(startCol, endCol, t1);
                     int c2 = ThemeManager.INSTANCE.lerpColor(startCol, endCol, t2);
                     Vec3d a = points.get(i);
                     Vec3d b = points.get(i + 1);
                     Render3DUtil.drawLine(matrices, consumers, camPos, a.x, a.y, a.z, b.x, b.y, b.z, c1, c2, lw, true);
                  }

                  Render3DUtil.drawRibbonTrail(matrices, consumers, camPos, points, 0.016F, 0.048F, secCol, 0.42F, true);
                  if (this.landingRing.isEnabled() && hit != null) {
                     Vec3d hp = hit.getPos();
                     double pulse = 0.5 + 0.5 * Math.sin(nowMs / 180.0);
                     boolean entityHit = hit.getType() == Type.ENTITY;
                     int hitCol = entityHit ? 0xFFFF4D6D : baseCol;
                     int hitCol2 = entityHit ? 0xFFFFD84D : secCol;
                     if (hit instanceof BlockHitResult bhr && bhr.getSide() == Direction.UP) {
                        Render3DUtil.drawGradientPolygonRing(
                           matrices,
                           consumers,
                           camPos,
                           hp.x,
                           hp.y + 0.025,
                           hp.z,
                           0.40F + 0.06F * (float)pulse,
                           0.05F,
                           28,
                           (float)(nowMs / 550.0),
                           hitCol,
                           hitCol2,
                           0.92F
                        );
                     }

                     if (this.markerCount < MAX_MARKERS) {
                        this.mX[this.markerCount] = (float)(hp.x - camPos.x);
                        this.mY[this.markerCount] = (float)(hp.y + 0.05 - camPos.y);
                        this.mZ[this.markerCount] = (float)(hp.z - camPos.z);
                        this.mScale[this.markerCount] = 0.42F + 0.08F * (float)pulse;
                        this.mCol[this.markerCount] = hitCol2;
                        this.mStar[this.markerCount] = true;
                        this.markerCount++;
                     }
                  }
               }
            }

            if (this.trackProjectiles.isEnabled()) {
               this.renderInFlightProjectiles(ctx, mc);
            }

            // Pass 2: all HD velvety glow & star flare impact markers
            if (this.markerCount > 0) {
               VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, false);
               if (spriteVc != null) {
                  this.camBasis.update(camera);
                  Entry entry = matrices.peek();
                  float spin = (float)(nowMs % 10000L) / 700.0F;
                  for (int i = 0; i < this.markerCount; i++) {
                     TargetEspAtlas.emitGlowOrb(
                        spriteVc, entry, this.camBasis,
                        this.mX[i], this.mY[i], this.mZ[i],
                        this.mScale[i], this.mCol[i], 0.85F
                     );
                     if (this.mStar[i]) {
                        TargetEspAtlas.emitStarFlare(
                           spriteVc, entry, this.camBasis,
                           this.mX[i], this.mY[i], this.mZ[i],
                           this.mScale[i] * 0.62F, spin + i * 0.8F, 0xFFFFFFFF, 0.78F
                        );
                     }
                  }
               }
            }
         }
      }
   }

    private void renderInFlightProjectiles(WorldRenderContext ctx, MinecraftClient mc) {
       MatrixStack matrices = ctx.matrices();
       VertexConsumerProvider consumers = ctx.consumers();
       Vec3d camPos = Render3DUtil.getCameraPos(ctx);
       Camera camera = mc.gameRenderer.getCamera();
       float tickDelta = Render3DUtil.getTickDelta();
       float lw = Math.max(1.5F, this.lineWidth.getFloat() * 0.85F);
       long nowMs = System.currentTimeMillis();
       int minY = mc.world.getBottomY() - 16;
       int rendered = 0;

       for (Entity entity : mc.world.getEntities()) {
          if (rendered >= 12) {
             break;
          }
          if (!(entity instanceof ProjectileEntity proj) || entity.isRemoved() || !entity.isAlive()) {
             continue;
          }
          Vec3d vel = entity.getVelocity();
          if (vel.lengthSquared() < 0.0025 || entity.squaredDistanceTo(mc.player) > 4096.0) {
             continue;
          }

          float gravity;
          float drag = 0.99F;
          float waterDrag;
          int projColor;
          String kindLabel;
          if (entity instanceof EnderPearlEntity) {
             gravity = 0.03F;
             waterDrag = 0.8F;
             projColor = 0xFFC864FF;
             kindLabel = Lang.isRussian() ? "Пёрл" : "Pearl";
          } else if (entity instanceof TridentEntity) {
             gravity = 0.05F;
             waterDrag = 0.99F;
             projColor = 0xFF3CE6D2;
             kindLabel = Lang.isRussian() ? "Трезубец" : "Trident";
          } else if (entity instanceof PotionEntity) {
             gravity = 0.05F;
             waterDrag = 0.8F;
             projColor = 0xFFFF66B2;
             kindLabel = Lang.isRussian() ? "Зелье" : "Potion";
          } else if (entity instanceof PersistentProjectileEntity) {
             gravity = 0.05F;
             waterDrag = 0.6F;
             projColor = 0xFFFFC857;
             kindLabel = Lang.isRussian() ? "Стрела" : "Arrow";
          } else {
             continue;
          }

          Vec3d pos = Render3DUtil.lerpPos(entity, tickDelta);
          this.worldProjPoints.clear();
          this.worldProjPoints.add(pos);
          Vec3d simPos = pos;
          Vec3d simVel = vel;
          HitResult hit = null;
          int steps = 0;

          for (int step = 0; step < 65; step++) {
             steps = step + 1;
             Vec3d next = simPos.add(simVel);
             BlockHitResult blockHit = mc.world.raycast(new RaycastContext(simPos, next, ShapeType.COLLIDER, FluidHandling.NONE, entity));
             if (blockHit.getType() != Type.MISS) {
                this.worldProjPoints.add(blockHit.getPos());
                hit = blockHit;
                break;
             }
             this.worldProjPoints.add(next);
             simPos = next;
             if (next.y < minY) {
                break;
             }
             this.fluidCheckPos.set(MathHelper.floor(next.x), MathHelper.floor(next.y), MathHelper.floor(next.z));
             boolean inWater = mc.world.getFluidState(this.fluidCheckPos).isIn(FluidTags.WATER);
             simVel = simVel.multiply(inWater ? waterDrag : drag).add(0.0, -gravity, 0.0);
          }

          if (this.worldProjPoints.size() < 2) {
             continue;
          }
          rendered++;

          int startCol = Render3DUtil.withAlpha(projColor, 0.28F);
          int endCol = Render3DUtil.withAlpha(Render3DUtil.brighten(projColor, 0.35F), 0.92F);
          int n = this.worldProjPoints.size();
          for (int i = 0; i < n - 1; i++) {
             Vec3d a = this.worldProjPoints.get(i);
             Vec3d b = this.worldProjPoints.get(i + 1);
             int c1 = ThemeManager.INSTANCE.lerpColor(startCol, endCol, (float)i / (n - 1));
             int c2 = ThemeManager.INSTANCE.lerpColor(startCol, endCol, (float)(i + 1) / (n - 1));
             Render3DUtil.drawLine(matrices, consumers, camPos, a.x, a.y, a.z, b.x, b.y, b.z, c1, c2, lw, true);
          }

          if (hit != null) {
             Vec3d hp = hit.getPos();
             double pulse = 0.5 + 0.5 * Math.sin(nowMs / 140.0);
             if (this.landingRing.isEnabled()) {
                Render3DUtil.drawGradientPolygonRing(
                   matrices, consumers, camPos, hp.x, hp.y + 0.03, hp.z,
                   0.42F + 0.08F * (float)pulse, 0.05F, 24, (float)(nowMs / 450.0), projColor, Render3DUtil.brighten(projColor, 0.4F), 0.9F
                );
                if (this.markerCount < MAX_MARKERS) {
                   this.mX[this.markerCount] = (float)(hp.x - camPos.x);
                   this.mY[this.markerCount] = (float)(hp.y + 0.06 - camPos.y);
                   this.mZ[this.markerCount] = (float)(hp.z - camPos.z);
                   this.mScale[this.markerCount] = 0.36F + 0.06F * (float)pulse;
                   this.mCol[this.markerCount] = projColor;
                   this.mStar[this.markerCount] = entity instanceof EnderPearlEntity || entity instanceof TridentEntity;
                   this.markerCount++;
                }
             }
             if (this.landingTimer.isEnabled()) {
                float sec = steps * 0.05F;
                Entity owner = proj.getOwner();
                String ownerPrefix = owner != null ? owner.getName().getString() + " · " : "";
                String label = ownerPrefix + kindLabel + " " + HudRenderUtil.formatTenths(sec) + "s";
                double dist = hp.distanceTo(camPos);
                float textScale = (float)Math.max(0.02, Math.min(0.065, 0.015 + dist * 0.0014));
                Render3DUtil.drawBillboardText(matrices, consumers, camera, camPos, hp.x, hp.y + 0.48, hp.z, label, projColor, textScale);
             }
          }
       }
    }

   private void recomputeTrajectory(MinecraftClient mc, Vec3d eyePos, float yaw, float pitch, ProjectileParams params) {
      float yawRad = yaw * (float) (Math.PI / 180.0);
      float pitchRad = pitch * (float) (Math.PI / 180.0);
      double startX = eyePos.x - Math.cos(yawRad) * 0.16;
      double startY = eyePos.y - 0.1;
      double startZ = eyePos.z - Math.sin(yawRad) * 0.16;
      Vec3d pos = new Vec3d(startX, startY, startZ);
      float vx = -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad);
      float vy = -MathHelper.sin((pitch + params.pitchOffsetDeg) * (float) (Math.PI / 180.0));
      float vz = MathHelper.cos(yawRad) * MathHelper.cos(pitchRad);
      Vec3d vel = new Vec3d(vx, vy, vz).normalize().multiply(params.speed);

      List<Vec3d> points = this.cachedPoints;
      points.clear();
      points.add(pos);
      HitResult hit = null;
      int minY = mc.world.getBottomY() - 16;

      for (int step = 0; step < 80; step++) {
         Vec3d next = pos.add(vel);
         BlockHitResult blockHit = mc.world.raycast(new RaycastContext(pos, next, ShapeType.COLLIDER, FluidHandling.NONE, mc.player));
         Vec3d endCheck = blockHit.getType() != Type.MISS ? blockHit.getPos() : next;
         if (step < 48) {
            Box searchBox = new Box(pos, endCheck).expand(0.35);
            EntityHitResult entityHit = ProjectileUtil.getEntityCollision(
               mc.world, mc.player, pos, endCheck, searchBox, e -> !e.isSpectator() && e.canHit() && e != mc.player, 0.3F
            );
            if (entityHit != null) {
               points.add(entityHit.getPos());
               hit = entityHit;
               break;
            }
         }

         if (blockHit.getType() != Type.MISS) {
            points.add(blockHit.getPos());
            hit = blockHit;
            break;
         }

         points.add(next);
         pos = next;
         if (next.y < minY) {
            break;
         }

         this.fluidCheckPos.set(MathHelper.floor(next.x), MathHelper.floor(next.y), MathHelper.floor(next.z));
         boolean inWater = mc.world.getFluidState(this.fluidCheckPos).isIn(FluidTags.WATER);
         float drag = inWater ? params.waterDrag : params.drag;
         vel = vel.multiply(drag).add(0.0, -params.gravity, 0.0);
      }

      this.cachedHit = hit;
   }

   private PredictionsModule.ProjectileParams resolveParams(MinecraftClient mc, ItemStack stack) {
      if (stack.isEmpty()) {
         return null;
      } else {
         Item item = stack.getItem();
         if (item instanceof EnderPearlItem || item instanceof SnowballItem || item == Items.EGG) {
            return PEARL_PARAMS;
         } else if (item instanceof ThrowablePotionItem) {
            return POTION_PARAMS;
         } else if (item == Items.EXPERIENCE_BOTTLE) {
            return XP_PARAMS;
         } else if (item == Items.WIND_CHARGE) {
            return WIND_PARAMS;
         } else if (item instanceof BowItem) {
            if (mc.player.isUsingItem() && mc.player.getActiveItem() == stack) {
               int useTicks = stack.getMaxUseTime(mc.player) - mc.player.getItemUseTimeLeft();
               float pull = BowItem.getPullProgress(useTicks);
               return pull < 0.1F ? null : new PredictionsModule.ProjectileParams(pull * 3.0F, 0.05F, 0.99F, 0.6F, 0.0F);
            } else {
               return null;
            }
         } else if (item instanceof CrossbowItem) {
            return !CrossbowItem.isCharged(stack) ? null : CROSSBOW_PARAMS;
         } else if (item instanceof TridentItem) {
            if (mc.player.isUsingItem() && mc.player.getActiveItem() == stack) {
               int useTicks = stack.getMaxUseTime(mc.player) - mc.player.getItemUseTimeLeft();
               return useTicks < 10 ? null : TRIDENT_PARAMS;
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static final ProjectileParams PEARL_PARAMS = new ProjectileParams(1.5F, 0.03F, 0.99F, 0.8F, 0.0F);
   private static final ProjectileParams POTION_PARAMS = new ProjectileParams(0.5F, 0.05F, 0.99F, 0.8F, -20.0F);
   private static final ProjectileParams XP_PARAMS = new ProjectileParams(0.7F, 0.07F, 0.99F, 0.8F, -20.0F);
   private static final ProjectileParams WIND_PARAMS = new ProjectileParams(1.5F, 0.0F, 1.0F, 1.0F, 0.0F);
   private static final ProjectileParams CROSSBOW_PARAMS = new ProjectileParams(3.15F, 0.05F, 0.99F, 0.6F, 0.0F);
   private static final ProjectileParams TRIDENT_PARAMS = new ProjectileParams(2.5F, 0.05F, 0.99F, 0.99F, 0.0F);

   private record ProjectileParams(float speed, float gravity, float drag, float waterDrag, float pitchOffsetDeg) {
   }
}
