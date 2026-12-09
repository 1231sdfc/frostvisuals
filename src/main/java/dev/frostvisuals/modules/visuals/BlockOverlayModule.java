package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.render.Render3DShapes;
import dev.frostvisuals.render.Render3DUtil;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

public class BlockOverlayModule extends Module {
   public final ModeSetting effect = this.addSetting(
      new ModeSetting("Effect", "Visual effect on hovered block", "Pulse", List.of("Solid", "Pulse", "Breathing", "Rainbow", "Corners", "Scanner"))
   );
   public final NumberSetting fillOpacity = this.addSetting(new NumberSetting("Fill Opacity", "Translucent inner fill alpha", 26.0, 0.0, 80.0, 2.0, "%"));
   public final NumberSetting outlineWidth = this.addSetting(new NumberSetting("Outline Width", "Edge line thickness", 2.2, 0.5, 5.0, 0.1));
   public final NumberSetting speed = this.addSetting(new NumberSetting("Speed", "Effect animation speed", 1.0, 0.2, 3.0, 0.1, "x"));
   public final BooleanSetting smoothMove = this.addSetting(new BooleanSetting("Smooth Move", "Smoothly glides between targeted blocks", true));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Block highlight color (syncs with theme accent)", -9505281, true));
   private boolean hasSmooth = false;
   private double sMinX;
   private double sMinY;
   private double sMinZ;
   private double sMaxX;
   private double sMaxY;
   private double sMaxZ;
   private long cachedPosLong = Long.MIN_VALUE;
   private BlockState cachedState = null;
   private double tMinX;
   private double tMinY;
   private double tMinZ;
   private double tMaxX;
   private double tMaxY;
   private double tMaxZ;
   private double animTime = 0.0;
   private long lastFrameNs = System.nanoTime();

   public BlockOverlayModule() {
      super("Block Overlay", "Custom glowing block selection highlight with animated effects", Category.VISUALS, true);
   }

   @Override
   public void onEnable() {
      RenderHooks.customBlockOverlay = true;
   }

   @Override
   public void onDisable() {
      RenderHooks.customBlockOverlay = false;
      this.hasSmooth = false;
      this.cachedState = null;
   }

   @Override
   public void onTick(MinecraftClient client) {
      RenderHooks.customBlockOverlay = this.isEnabled();
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world != null && mc.player != null) {
            HitResult hit = mc.crosshairTarget;
            if (hit instanceof BlockHitResult bhr && hit.getType() == Type.BLOCK) {
               BlockPos pos = bhr.getBlockPos();
               BlockState state = mc.world.getBlockState(pos);
               if (state.isAir()) {
                  this.hasSmooth = false;
                  this.cachedState = null;
               } else {
                  long posLong = pos.asLong();
                  if (posLong != this.cachedPosLong || state != this.cachedState) {
                     this.cachedPosLong = posLong;
                     this.cachedState = state;
                     VoxelShape shape = state.getOutlineShape(mc.world, pos);
                     if (shape.isEmpty()) {
                        this.tMinX = pos.getX();
                        this.tMinY = pos.getY();
                        this.tMinZ = pos.getZ();
                        this.tMaxX = pos.getX() + 1.0;
                        this.tMaxY = pos.getY() + 1.0;
                        this.tMaxZ = pos.getZ() + 1.0;
                     } else {
                        Box bb = shape.getBoundingBox();
                        this.tMinX = bb.minX + pos.getX();
                        this.tMinY = bb.minY + pos.getY();
                        this.tMinZ = bb.minZ + pos.getZ();
                        this.tMaxX = bb.maxX + pos.getX();
                        this.tMaxY = bb.maxY + pos.getY();
                        this.tMaxZ = bb.maxZ + pos.getZ();
                     }
                  }

                  long nowNs = System.nanoTime();
                  float dt = Math.min(0.1F, Math.max(0.001F, (float)(nowNs - this.lastFrameNs) / 1.0E9F));
                  this.lastFrameNs = nowNs;
                  if (this.smoothMove.isEnabled() && this.hasSmooth) {
                     double scx = (this.sMinX + this.sMaxX) * 0.5;
                     double scy = (this.sMinY + this.sMaxY) * 0.5;
                     double scz = (this.sMinZ + this.sMaxZ) * 0.5;
                     double tcx = (this.tMinX + this.tMaxX) * 0.5;
                     double tcy = (this.tMinY + this.tMaxY) * 0.5;
                     double tcz = (this.tMinZ + this.tMaxZ) * 0.5;
                     double ddx = scx - tcx;
                     double ddy = scy - tcy;
                     double ddz = scz - tcz;
                     if (ddx * ddx + ddy * ddy + ddz * ddz > 64.0) {
                        this.sMinX = this.tMinX;
                        this.sMinY = this.tMinY;
                        this.sMinZ = this.tMinZ;
                        this.sMaxX = this.tMaxX;
                        this.sMaxY = this.tMaxY;
                        this.sMaxZ = this.tMaxZ;
                     } else {
                        double t = Math.min(1.0, dt * 18.0);
                        this.sMinX = lerp(this.sMinX, this.tMinX, t);
                        this.sMinY = lerp(this.sMinY, this.tMinY, t);
                        this.sMinZ = lerp(this.sMinZ, this.tMinZ, t);
                        this.sMaxX = lerp(this.sMaxX, this.tMaxX, t);
                        this.sMaxY = lerp(this.sMaxY, this.tMaxY, t);
                        this.sMaxZ = lerp(this.sMaxZ, this.tMaxZ, t);
                     }
                  } else {
                     this.sMinX = this.tMinX;
                     this.sMinY = this.tMinY;
                     this.sMinZ = this.tMinZ;
                     this.sMaxX = this.tMaxX;
                     this.sMaxY = this.tMaxY;
                     this.sMaxZ = this.tMaxZ;
                     this.hasSmooth = true;
                  }

                  this.animTime += dt * this.speed.getValue();
                  if (this.animTime > 100000.0) {
                     this.animTime -= 100000.0;
                  }
                  double timeSec = this.animTime;
                  String eff = this.effect.getValue();
                  int primaryCol = this.color.getEffectiveColor();
                  int secCol = this.color.isSyncTheme()
                     ? dev.frostvisuals.core.ThemeManager.INSTANCE.getSecondaryAccentColor()
                     : Render3DUtil.shiftHue(primaryCol, 0.14F);
                  float gradBlend = 0.5F + 0.5F * (float)Math.sin(timeSec * 2.2);
                  int baseCol = "Rainbow".equalsIgnoreCase(eff)
                     ? Render3DUtil.rainbow((float)(timeSec * 0.22), 1.0F)
                     : dev.frostvisuals.core.ThemeManager.INSTANCE.lerpColor(primaryCol, secCol, gradBlend * 0.45F);
                  float fillAlpha = this.fillOpacity.getFloat() / 100.0F;
                  float lineAlpha = 0.94F;
                  double expand = 0.0025;
                  if ("Pulse".equalsIgnoreCase(eff)) {
                     float p = 0.55F + 0.45F * (float)Math.sin(timeSec * 4.0);
                     fillAlpha *= p;
                     lineAlpha = 0.62F + 0.38F * p;
                  } else if ("Breathing".equalsIgnoreCase(eff)) {
                     expand = 0.002 + 0.018 * (0.5 + 0.5 * Math.sin(timeSec * 3.2));
                  }

                  double rMinX = this.sMinX - expand;
                  double rMinY = this.sMinY - expand;
                  double rMinZ = this.sMinZ - expand;
                  double rMaxX = this.sMaxX + expand;
                  double rMaxY = this.sMaxY + expand;
                  double rMaxZ = this.sMaxZ + expand;
                  MatrixStack matrices = ctx.matrices();
                  VertexConsumerProvider consumers = ctx.consumers();
                  Vec3d camPos = Render3DUtil.getCameraPos(ctx);
                  int fillCol = Render3DUtil.withAlpha(baseCol, fillAlpha);
                  int lineCol = Render3DUtil.withAlpha(Render3DUtil.brighten(baseCol, 0.35F), lineAlpha);
                  if ("Corners".equalsIgnoreCase(eff)) {
                     Render3DUtil.drawOutlinedBoxCoords(matrices, consumers, camPos, rMinX, rMinY, rMinZ, rMaxX, rMaxY, rMaxZ, fillCol, 0, 0.0F);
                     drawCornerBrackets(matrices, consumers, camPos, rMinX, rMinY, rMinZ, rMaxX, rMaxY, rMaxZ, baseCol, lineAlpha, this.outlineWidth.getFloat());
                  } else {
                     Render3DUtil.drawOutlinedBoxCoords(
                        matrices, consumers, camPos, rMinX, rMinY, rMinZ, rMaxX, rMaxY, rMaxZ, fillCol, lineCol, this.outlineWidth.getFloat()
                     );
                     if ("Scanner".equalsIgnoreCase(eff)) {
                        double scanFrac = 0.5 + 0.48 * Math.sin(timeSec * 3.0);
                        double sy = rMinY + (rMaxY - rMinY) * scanFrac;
                        double cx = (rMinX + rMaxX) * 0.5;
                        double cz = (rMinZ + rMaxZ) * 0.5;
                        float r = (float)Math.max(rMaxX - rMinX, rMaxZ - rMinZ) * 0.72F;
                        Render3DUtil.drawGradientPolygonRing(
                           matrices, consumers, camPos, cx, sy, cz, r, 0.032F, 4, (float)(Math.PI / 4),
                           Render3DUtil.brighten(primaryCol, 0.45F), Render3DUtil.brighten(secCol, 0.45F), 0.94F
                        );
                     }
                  }
               }
            } else {
               this.hasSmooth = false;
            }
         } else {
            this.hasSmooth = false;
            this.cachedState = null;
         }
      }
   }

   private static void drawCornerBrackets(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double minX,
      double minY,
      double minZ,
      double maxX,
      double maxY,
      double maxZ,
      int color,
      float alpha,
      float outlineWidth
   ) {
      float lx = (float)Math.min(0.24, (maxX - minX) * 0.28);
      float ly = (float)Math.min(0.24, (maxY - minY) * 0.28);
      float lz = (float)Math.min(0.24, (maxZ - minZ) * 0.28);
      float x0 = (float)(minX - camPos.x);
      float x1 = (float)(maxX - camPos.x);
      float y0 = (float)(minY - camPos.y);
      float y1 = (float)(maxY - camPos.y);
      float z0 = (float)(minZ - camPos.z);
      float z1 = (float)(maxZ - camPos.z);
      float bw = Math.max(0.008F, 0.008F * outlineWidth);
      VertexConsumer vc = consumers.getBuffer(Render3DUtil.lightningLayer());
      Entry entry = matrices.peek();

      for (int xi = 0; xi < 2; xi++) {
         float x = xi == 0 ? x0 : x1;
         float dx = xi == 0 ? lx : -lx;

         for (int yi = 0; yi < 2; yi++) {
            float y = yi == 0 ? y0 : y1;
            float dy = yi == 0 ? ly : -ly;

            for (int zi = 0; zi < 2; zi++) {
               float z = zi == 0 ? z0 : z1;
               float dz = zi == 0 ? lz : -lz;
               Render3DShapes.emitGlowBeam(vc, entry, x, y, z, x + dx, y, z, bw, color, alpha);
               Render3DShapes.emitGlowBeam(vc, entry, x, y, z, x, y + dy, z, bw, color, alpha);
               Render3DShapes.emitGlowBeam(vc, entry, x, y, z, x, y, z + dz, bw, color, alpha);
            }
         }
      }
   }

   private static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }
}
