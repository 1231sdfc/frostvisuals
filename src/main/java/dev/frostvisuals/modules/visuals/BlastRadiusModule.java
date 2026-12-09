package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.hud.HudRenderUtil;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class BlastRadiusModule extends Module {
   public final BooleanSetting showTnt = this.addSetting(new BooleanSetting("TNT Radius & Timer", "Shows blast radius ring & fuse countdown above primed TNT", true));
   public final BooleanSetting showCrystals = this.addSetting(new BooleanSetting("End Crystals", "Shows danger radius ring around End Crystals", true));
   public final BooleanSetting showAnchors = this.addSetting(new BooleanSetting("Respawn Anchors", "Shows blast radius around charged Respawn Anchors outside Nether", true));
   public final NumberSetting range = this.addSetting(new NumberSetting("Range", "Detection distance for explosives", 24.0, 8.0, 48.0, 2.0, "m"));

   private final BlockPos.Mutable scanPos = new BlockPos.Mutable();
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();
   private static final int MAX_GLOWS = 24;
   private final float[] glowX = new float[MAX_GLOWS];
   private final float[] glowY = new float[MAX_GLOWS];
   private final float[] glowZ = new float[MAX_GLOWS];
   private final float[] glowSize = new float[MAX_GLOWS];
   private final float[] glowAlpha = new float[MAX_GLOWS];
   private final int[] glowCol = new int[MAX_GLOWS];
   private final boolean[] glowStar = new boolean[MAX_GLOWS];
   private static final int MAX_ANCHORS = 6;
   private final double[] anchorX = new double[MAX_ANCHORS];
   private final double[] anchorY = new double[MAX_ANCHORS];
   private final double[] anchorZ = new double[MAX_ANCHORS];
   private final int[] anchorCharges = new int[MAX_ANCHORS];
   private int cachedAnchorCount = 0;
   private long lastAnchorScanMs = 0L;

   public BlastRadiusModule() {
      super("Blast Radius", "3D blast danger rings & fuse countdown for TNT, End Crystals & Anchors", Category.VISUALS, false);
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || mc.world == null) {
         return;
      }

      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      Camera camera = mc.gameRenderer.getCamera();
      float tickDelta = Render3DUtil.getTickDelta();
      double maxRange = this.range.getValue();
      double maxRangeSq = maxRange * maxRange;
      long nowMs = System.currentTimeMillis();
      float spin = (float)(nowMs % 10000L) / 1000.0F;
      int glowCount = 0;

      // Pass 1: all geometric gradient rings & countdown labels
      for (Entity e : mc.world.getEntities()) {
         if (e.isRemoved() || e.squaredDistanceTo(mc.player) > maxRangeSq) {
            continue;
         }

         if (this.showTnt.isEnabled() && e instanceof TntEntity tnt) {
            Vec3d pos = Render3DUtil.lerpPos(tnt, tickDelta);
            int fuse = Math.max(0, tnt.getFuse());
            float sec = fuse / 20.0F;
            float urgency = 1.0F - Math.min(1.0F, sec / 4.0F);
            int col = ThemeManager.INSTANCE.lerpColor(0xFFFFA834, 0xFFFF2442, urgency);
            float flash = sec < 1.0F ? (0.65F + 0.35F * (float)Math.sin(nowMs / 55.0)) : 0.85F;

            Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, pos.x, pos.y + 0.06, pos.z, 5.2F, 0.1F, 40, spin, col, 0xFFFF2442, 0.88F * flash);
            Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, pos.x, pos.y + 0.09, pos.z, 2.8F, 0.065F, 28, -spin * 1.4F, 0xFFFF3654, 0xFFFFD84D, 0.72F * flash);

            if (glowCount < MAX_GLOWS) {
               this.glowX[glowCount] = (float)(pos.x - camPos.x);
               this.glowY[glowCount] = (float)(pos.y + 0.55 - camPos.y);
               this.glowZ[glowCount] = (float)(pos.z - camPos.z);
               this.glowSize[glowCount] = 0.95F + urgency * 0.7F;
               this.glowAlpha[glowCount] = 0.62F * flash;
               this.glowCol[glowCount] = col;
               this.glowStar[glowCount] = sec < 1.5F;
               glowCount++;
            }

            String label = "TNT " + HudRenderUtil.formatTenths(sec) + "s";
            double dist = pos.distanceTo(camPos);
            float tScale = (float)Math.max(0.025, Math.min(0.075, 0.018 + dist * 0.0016));
            Render3DUtil.drawBillboardText(matrices, consumers, camera, camPos, pos.x, pos.y + 1.35, pos.z, label, col, tScale);
         } else if (this.showCrystals.isEnabled() && e instanceof EndCrystalEntity crystal) {
            Vec3d pos = Render3DUtil.lerpPos(crystal, tickDelta);
            double playerDist = mc.player.getEntityPos().distanceTo(pos);
            boolean lethalZone = playerDist <= 6.5;
            float pulse = 0.5F + 0.5F * (float)Math.sin(nowMs / (lethalZone ? 110.0 : 260.0));
            int col1 = lethalZone ? 0xFFFF2E55 : 0xFFD95BFF;
            int col2 = lethalZone ? 0xFFFF7A3D : 0xFF7B5CFF;
            Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, pos.x, pos.y + 0.08, pos.z, 6.0F, 0.09F, 36, spin * 0.7F, col1, col2, 0.68F + 0.25F * pulse);
            if (lethalZone) {
               Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, pos.x, pos.y + 0.11, pos.z, 3.2F + 0.35F * pulse, 0.06F, 24, -spin * 1.5F, 0xFFFF6677, 0xFFFFD84D, 0.78F);
            }
            if (glowCount < MAX_GLOWS) {
               this.glowX[glowCount] = (float)(pos.x - camPos.x);
               this.glowY[glowCount] = (float)(pos.y + 0.85 - camPos.y);
               this.glowZ[glowCount] = (float)(pos.z - camPos.z);
               this.glowSize[glowCount] = lethalZone ? (1.15F + 0.25F * pulse) : 0.85F;
               this.glowAlpha[glowCount] = lethalZone ? 0.58F : 0.38F;
               this.glowCol[glowCount] = col1;
               this.glowStar[glowCount] = lethalZone;
               glowCount++;
            }
         }
      }

      if (this.showAnchors.isEnabled() && !mc.world.getDimension().hasCeiling()) {
         if (nowMs - this.lastAnchorScanMs >= 350L) {
            this.lastAnchorScanMs = nowMs;
            int px = mc.player.getBlockX();
            int py = mc.player.getBlockY();
            int pz = mc.player.getBlockZ();
            int scanR = Math.min(12, (int)maxRange);
            int found = 0;
            for (int dx = -scanR; dx <= scanR && found < MAX_ANCHORS; dx++) {
               for (int dy = -4; dy <= 4 && found < MAX_ANCHORS; dy++) {
                  for (int dz = -scanR; dz <= scanR && found < MAX_ANCHORS; dz++) {
                     this.scanPos.set(px + dx, py + dy, pz + dz);
                     BlockState st = mc.world.getBlockState(this.scanPos);
                     if (st.isOf(Blocks.RESPAWN_ANCHOR)) {
                        int charges = st.get(RespawnAnchorBlock.CHARGES);
                        if (charges > 0) {
                           this.anchorX[found] = this.scanPos.getX() + 0.5;
                           this.anchorY[found] = this.scanPos.getY() + 0.08;
                           this.anchorZ[found] = this.scanPos.getZ() + 0.5;
                           this.anchorCharges[found] = charges;
                           found++;
                        }
                     }
                  }
               }
            }
            this.cachedAnchorCount = found;
         }

         for (int a = 0; a < this.cachedAnchorCount; a++) {
            double ax = this.anchorX[a];
            double ay = this.anchorY[a];
            double az = this.anchorZ[a];
            int charges = this.anchorCharges[a];
            Render3DUtil.drawGradientPolygonRing(matrices, consumers, camPos, ax, ay, az, 5.5F, 0.09F, 32, spin * 0.9F, 0xFFFF4D94, 0xFFFFA834, 0.85F);
            Render3DUtil.drawBillboardText(matrices, consumers, camera, camPos, ax, ay + 1.25, az, "ANCHOR [" + charges + "]", 0xFFFF4D94, 0.03F);
            if (glowCount < MAX_GLOWS) {
               this.glowX[glowCount] = (float)(ax - camPos.x);
               this.glowY[glowCount] = (float)(ay + 0.5 - camPos.y);
               this.glowZ[glowCount] = (float)(az - camPos.z);
               this.glowSize[glowCount] = 0.85F + charges * 0.1F;
               this.glowAlpha[glowCount] = 0.45F;
               this.glowCol[glowCount] = 0xFFFF4D94;
               this.glowStar[glowCount] = true;
               glowCount++;
            }
         }
      }

      // Pass 2: all HD velvety danger glow orbs & star flares in a single batched texture pass
      if (glowCount > 0) {
         VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, false);
         if (spriteVc != null) {
            this.camBasis.update(camera);
            Entry entry = matrices.peek();
            for (int i = 0; i < glowCount; i++) {
               TargetEspAtlas.emitGlowOrb(
                  spriteVc, entry, this.camBasis,
                  this.glowX[i], this.glowY[i], this.glowZ[i],
                  this.glowSize[i], this.glowCol[i], this.glowAlpha[i]
               );
               if (this.glowStar[i]) {
                  TargetEspAtlas.emitStarFlare(
                     spriteVc, entry, this.camBasis,
                     this.glowX[i], this.glowY[i], this.glowZ[i],
                     this.glowSize[i] * 0.48F, spin * 1.6F + i, 0xFFFFFFFF, this.glowAlpha[i] * 0.85F
                  );
               }
            }
         }
      }
   }
}
