package dev.frostvisuals.render;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

public final class Render3DShapes {
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final Quaternionf SCRATCH_QUAT = new Quaternionf();
   private static float[] starVx = new float[16];
   private static float[] starVz = new float[16];

   private Render3DShapes() {
   }

   public static void drawLine(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      int color1,
      int color2,
      float width,
      boolean translucent
   ) {
      float sx1 = (float)(x1 - camPos.x);
      float sy1 = (float)(y1 - camPos.y);
      float sz1 = (float)(z1 - camPos.z);
      float sx2 = (float)(x2 - camPos.x);
      float sy2 = (float)(y2 - camPos.y);
      float sz2 = (float)(z2 - camPos.z);
      float dx = sx2 - sx1;
      float dy = sy2 - sy1;
      float dz = sz2 - sz1;
      float len = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (!(len < 1.0E-6F)) {
         float inv = 1.0F / len;
         Entry entry = matrices.peek();
         VertexConsumer vc = consumers.getBuffer(Render3DUtil.linesLayer(translucent));
         vc.vertex(entry, sx1, sy1, sz1).color(color1).normal(entry, dx * inv, dy * inv, dz * inv).lineWidth(width);
         vc.vertex(entry, sx2, sy2, sz2).color(color2).normal(entry, dx * inv, dy * inv, dz * inv).lineWidth(width);
      }
   }

   public static void drawOutlinedBox(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Box box, int fillColor, int lineColor, float lineWidth) {
      drawOutlinedBoxCoords(matrices, consumers, camPos, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, fillColor, lineColor, lineWidth);
   }

   public static void drawOutlinedBoxCoords(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double minX,
      double minY,
      double minZ,
      double maxX,
      double maxY,
      double maxZ,
      int fillColor,
      int lineColor,
      float lineWidth
   ) {
      float x1 = (float)(minX - camPos.x);
      float y1 = (float)(minY - camPos.y);
      float z1 = (float)(minZ - camPos.z);
      float x2 = (float)(maxX - camPos.x);
      float y2 = (float)(maxY - camPos.y);
      float z2 = (float)(maxZ - camPos.z);
      Entry entry = matrices.peek();
      if ((fillColor >>> 24 & 0xFF) > 1) {
         VertexConsumer qvc = consumers.getBuffer(Render3DUtil.debugQuadsLayer());
         Render3DUtil.emitQuad(qvc, entry, x1, y1, z1, fillColor, x2, y1, z1, fillColor, x2, y1, z2, fillColor, x1, y1, z2, fillColor, false);
         Render3DUtil.emitQuad(qvc, entry, x1, y2, z1, fillColor, x1, y2, z2, fillColor, x2, y2, z2, fillColor, x2, y2, z1, fillColor, false);
         Render3DUtil.emitQuad(qvc, entry, x1, y1, z1, fillColor, x1, y2, z1, fillColor, x2, y2, z1, fillColor, x2, y1, z1, fillColor, false);
         Render3DUtil.emitQuad(qvc, entry, x2, y1, z1, fillColor, x2, y2, z1, fillColor, x2, y2, z2, fillColor, x2, y1, z2, fillColor, false);
         Render3DUtil.emitQuad(qvc, entry, x2, y1, z2, fillColor, x2, y2, z2, fillColor, x1, y2, z2, fillColor, x1, y1, z2, fillColor, false);
         Render3DUtil.emitQuad(qvc, entry, x1, y1, z2, fillColor, x1, y2, z2, fillColor, x1, y2, z1, fillColor, x1, y1, z1, fillColor, false);
      }

      if ((lineColor >>> 24 & 0xFF) > 1 && lineWidth > 0.0F) {
         VertexConsumer lvc = consumers.getBuffer(Render3DUtil.linesLayer(true));
         emitAxisLine(lvc, entry, x1, y1, z1, x2, y1, z1, 1.0F, 0.0F, 0.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x2, y1, z1, x2, y1, z2, 0.0F, 0.0F, 1.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x2, y1, z2, x1, y1, z2, -1.0F, 0.0F, 0.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x1, y1, z2, x1, y1, z1, 0.0F, 0.0F, -1.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x1, y2, z1, x2, y2, z1, 1.0F, 0.0F, 0.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x2, y2, z1, x2, y2, z2, 0.0F, 0.0F, 1.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x2, y2, z2, x1, y2, z2, -1.0F, 0.0F, 0.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x1, y2, z2, x1, y2, z1, 0.0F, 0.0F, -1.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x1, y1, z1, x1, y2, z1, 0.0F, 1.0F, 0.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x2, y1, z1, x2, y2, z1, 0.0F, 1.0F, 0.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x2, y1, z2, x2, y2, z2, 0.0F, 1.0F, 0.0F, lineColor, lineWidth);
         emitAxisLine(lvc, entry, x1, y1, z2, x1, y2, z2, 0.0F, 1.0F, 0.0F, lineColor, lineWidth);
      }
   }

   private static void emitAxisLine(VertexConsumer vc, Entry entry, float x1, float y1, float z1, float x2, float y2, float z2, float nx, float ny, float nz, int color, float width) {
      vc.vertex(entry, x1, y1, z1).color(color).normal(entry, nx, ny, nz).lineWidth(width);
      vc.vertex(entry, x2, y2, z2).color(color).normal(entry, nx, ny, nz).lineWidth(width);
   }

   public static void emitGlowBeam(
      VertexConsumer vc, Entry entry, float r1x, float r1y, float r1z, float r2x, float r2y, float r2z, float width, int color, float alpha
   ) {
      if (!(alpha <= 0.006F) && !(width <= 5.0E-4F)) {
         float dx = r2x - r1x;
         float dy = r2y - r1y;
         float dz = r2z - r1z;
         if (!(dx * dx + dy * dy + dz * dz < 1.0E-8F)) {
            Render3DUtil.markDrewLightning();
            float mx = (r1x + r2x) * 0.5F;
            float my = (r1y + r2y) * 0.5F;
            float mz = (r1z + r2z) * 0.5F;
            float sx = dy * -mz - dz * -my;
            float sy = dz * -mx - dx * -mz;
            float sz = dx * -my - dy * -mx;
            float sLenSq = sx * sx + sy * sy + sz * sz;
            if (sLenSq < 1.0E-8F) {
               sx = 1.0F;
               sy = 0.0F;
               sz = 0.0F;
            } else {
               float inv = 1.0F / (float)Math.sqrt(sLenSq);
               sx *= inv;
               sy *= inv;
               sz *= inv;
            }

            float outerHalf = width * 1.15F;
            float ox = sx * outerHalf;
            float oy = sy * outerHalf;
            float oz = sz * outerHalf;
            int coreCol = Render3DUtil.withAlpha(Render3DUtil.brighten(color, 0.58F), Math.min(1.0F, alpha));
            int zeroCol = Render3DUtil.withAlpha(color, 0.0F);
            Render3DUtil.emitQuad(
               vc, entry, r1x - ox, r1y - oy, r1z - oz, zeroCol, r1x, r1y, r1z, coreCol, r2x, r2y, r2z, coreCol, r2x - ox, r2y - oy, r2z - oz, zeroCol, true
            );
            Render3DUtil.emitQuad(
               vc, entry, r1x, r1y, r1z, coreCol, r1x + ox, r1y + oy, r1z + oz, zeroCol, r2x + ox, r2y + oy, r2z + oz, zeroCol, r2x, r2y, r2z, coreCol, true
            );
         }
      }
   }

   public static void drawGlowBeam(
      MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Vec3d p1, Vec3d p2, float width, int color, float alpha, boolean additive
   ) {
      VertexConsumer vc = consumers.getBuffer(Render3DUtil.lightningLayer());
      emitGlowBeam(
         vc,
         matrices.peek(),
         (float)(p1.x - camPos.x),
         (float)(p1.y - camPos.y),
         (float)(p1.z - camPos.z),
         (float)(p2.x - camPos.x),
         (float)(p2.y - camPos.y),
         (float)(p2.z - camPos.z),
         width,
         color,
         alpha
      );
   }

   public static void drawStarPolygon(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double cx,
      double cy,
      double cz,
      float radius,
      float beamWidth,
      int points,
      int step,
      float rotationY,
      int color,
      float alpha,
      boolean additive
   ) {
      if (points >= 3 && !(alpha <= 0.005F) && !(radius <= 0.001F)) {
         if (starVx.length < points) {
            starVx = new float[points];
            starVz = new float[points];
         }
         float bx = (float)(cx - camPos.x);
         float by = (float)(cy - camPos.y);
         float bz = (float)(cz - camPos.z);
         float angStep = TWO_PI / points;
         float cosStep = (float)Math.cos(angStep);
         float sinStep = (float)Math.sin(angStep);
         float c = (float)Math.cos(rotationY);
         float s = (float)Math.sin(rotationY);

         for (int i = 0; i < points; i++) {
            starVx[i] = bx + c * radius;
            starVz[i] = bz + s * radius;
            float cn = c * cosStep - s * sinStep;
            float sn = s * cosStep + c * sinStep;
            c = cn;
            s = sn;
         }

         VertexConsumer vc = consumers.getBuffer(Render3DUtil.lightningLayer());
         Entry entry = matrices.peek();

         for (int i = 0; i < points; i++) {
            int j = (i + step) % points;
            emitGlowBeam(vc, entry, starVx[i], by, starVz[i], starVx[j], by, starVz[j], beamWidth, color, alpha);
         }
      }
   }

   public static void drawTiltedRing(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      double cx,
      double cy,
      double cz,
      float radius,
      float thickness,
      int segments,
      float tiltXRad,
      float tiltZRad,
      float spinRad,
      int color,
      float alpha
   ) {
      if (!(alpha <= 0.005F) && !(radius <= 0.001F) && segments >= 6) {
         Render3DUtil.markDrewLightning();
         int effSegs = Math.min(segments, 22);
         matrices.push();
         matrices.translate(cx - camPos.x, cy - camPos.y, cz - camPos.z);
         SCRATCH_QUAT.identity().rotationXYZ(tiltXRad, spinRad, tiltZRad);
         matrices.multiply(SCRATCH_QUAT);
         Entry entry = matrices.peek();
         float halfT = Math.max(0.01F, thickness * 0.5F);
         float rIn = Math.max(0.001F, radius - halfT * 1.55F);
         float rOut = radius + halfT * 1.55F;
         int coreCol = Render3DUtil.withAlpha(Render3DUtil.brighten(color, 0.6F), Math.min(1.0F, alpha));
         int zeroCol = Render3DUtil.withAlpha(color, 0.0F);
         VertexConsumer vc = consumers.getBuffer(Render3DUtil.lightningLayer());
         float step = TWO_PI / effSegs;
         float cosStep = (float)Math.cos(step);
         float sinStep = (float)Math.sin(step);
         float cPrev = 1.0F;
         float sPrev = 0.0F;

         for (int i = 1; i <= effSegs; i++) {
            float cCur = i == effSegs ? 1.0F : cPrev * cosStep - sPrev * sinStep;
            float sCur = i == effSegs ? 0.0F : sPrev * cosStep + cPrev * sinStep;
            Render3DUtil.emitQuad(
               vc, entry,
               cPrev * rIn, 0.0F, sPrev * rIn, zeroCol,
               cPrev * radius, 0.0F, sPrev * radius, coreCol,
               cCur * radius, 0.0F, sCur * radius, coreCol,
               cCur * rIn, 0.0F, sCur * rIn, zeroCol,
               true
            );
            Render3DUtil.emitQuad(
               vc, entry,
               cPrev * radius, 0.0F, sPrev * radius, coreCol,
               cPrev * rOut, 0.0F, sPrev * rOut, zeroCol,
               cCur * rOut, 0.0F, sCur * rOut, zeroCol,
               cCur * radius, 0.0F, sCur * radius, coreCol,
               true
            );
            cPrev = cCur;
            sPrev = sCur;
         }

         matrices.pop();
      }
   }

   public static void emitGlowingHeart(
      VertexConsumer vc, Entry entry, Render3DUtil.CameraBasis cam, float bx, float by, float bz, float size, float rotRad, int color, float alpha
   ) {
      if (!(alpha <= 0.008F) && !(size <= 0.001F)) {
         Render3DUtil.markDrewLightning();
         float cos = rotRad == 0.0F ? 1.0F : (float)Math.cos(rotRad);
         float sin = rotRad == 0.0F ? 0.0F : (float)Math.sin(rotRad);
         float rrx = (cam.rx * cos + cam.ux * sin) * size;
         float rry = (cam.ry * cos + cam.uy * sin) * size;
         float rrz = (cam.rz * cos + cam.uz * sin) * size;
         float rux = (-cam.rx * sin + cam.ux * cos) * size;
         float ruy = (-cam.ry * sin + cam.uy * cos) * size;
         float ruz = (-cam.rz * sin + cam.uz * cos) * size;
         int coreCol = Render3DUtil.withAlpha(Render3DUtil.brighten(color, 0.35F), Math.min(1.0F, alpha));
         int edgeCol = Render3DUtil.withAlpha(color, alpha * 0.45F);
         float cx = bx + rux * 0.05F;
         float cy = by + ruy * 0.05F;
         float cz = bz + ruz * 0.05F;
         int segs = Render3DUtil.HEART_SEGS;

         for (int i = 0; i < segs; i++) {
            float hx0 = Render3DUtil.HEART_X[i];
            float hy0 = Render3DUtil.HEART_Y[i];
            float hx1 = Render3DUtil.HEART_X[i + 1];
            float hy1 = Render3DUtil.HEART_Y[i + 1];
            vc.vertex(entry, cx, cy, cz).color(coreCol);
            vc.vertex(entry, bx + rrx * hx1 + rux * hy1, by + rry * hx1 + ruy * hy1, bz + rrz * hx1 + ruz * hy1).color(edgeCol);
            vc.vertex(entry, bx + rrx * hx0 + rux * hy0, by + rry * hx0 + ruy * hy0, bz + rrz * hx0 + ruz * hy0).color(edgeCol);
            vc.vertex(entry, cx, cy, cz).color(coreCol);
         }
      }
   }

   public static void emitGlowingSnowflake(
      VertexConsumer vc, Entry entry, Render3DUtil.CameraBasis cam, float bx, float by, float bz, float radius, float rotRad, int color, float alpha
   ) {
      if (!(alpha <= 0.008F) && !(radius <= 0.001F)) {
         Render3DUtil.markDrewLightning();
         float cos = rotRad == 0.0F ? 1.0F : (float)Math.cos(rotRad);
         float sin = rotRad == 0.0F ? 0.0F : (float)Math.sin(rotRad);
         float rrx = cam.rx * cos + cam.ux * sin;
         float rry = cam.ry * cos + cam.uy * sin;
         float rrz = cam.rz * cos + cam.uz * sin;
         float rux = -cam.rx * sin + cam.ux * cos;
         float ruy = -cam.ry * sin + cam.uy * cos;
         float ruz = -cam.rz * sin + cam.uz * cos;
         int centerCol = Render3DUtil.withAlpha(Render3DUtil.brighten(color, 0.8F), Math.min(1.0F, alpha));
         int tipCol = Render3DUtil.withAlpha(color, alpha * 0.15F);
         float armW = radius * 0.15F;

         for (int axis = 0; axis < 3; axis++) {
            float ca = Render3DUtil.SNOW_COS[axis];
            float sa = Render3DUtil.SNOW_SIN[axis];
            float ax = (rrx * ca + rux * sa) * radius;
            float ay = (rry * ca + ruy * sa) * radius;
            float az = (rrz * ca + ruz * sa) * radius;
            float px = (-rrx * sa + rux * ca) * armW;
            float py = (-rry * sa + ruy * ca) * armW;
            float pz = (-rrz * sa + ruz * ca) * armW;
            vc.vertex(entry, bx - ax, by - ay, bz - az).color(tipCol);
            vc.vertex(entry, bx - px, by - py, bz - pz).color(centerCol);
            vc.vertex(entry, bx + ax, by + ay, bz + az).color(tipCol);
            vc.vertex(entry, bx + px, by + py, bz + pz).color(centerCol);
         }
      }
   }

   public static void emitGlowingPetal(
      VertexConsumer vc,
      Entry entry,
      Render3DUtil.CameraBasis cam,
      float bx,
      float by,
      float bz,
      float width,
      float length,
      float rotRad,
      int color,
      float alpha
   ) {
      if (!(alpha <= 0.008F) && !(length <= 0.001F)) {
         Render3DUtil.markDrewLightning();
         float cos = rotRad == 0.0F ? 1.0F : (float)Math.cos(rotRad);
         float sin = rotRad == 0.0F ? 0.0F : (float)Math.sin(rotRad);
         float wx = (cam.rx * cos + cam.ux * sin) * width;
         float wy = (cam.ry * cos + cam.uy * sin) * width;
         float wz = (cam.rz * cos + cam.uz * sin) * width;
         float lx = (-cam.rx * sin + cam.ux * cos) * length;
         float ly = (-cam.ry * sin + cam.uy * cos) * length;
         float lz = (-cam.rz * sin + cam.uz * cos) * length;
         int tipCol = Render3DUtil.withAlpha(Render3DUtil.brighten(color, 0.55F), Math.min(1.0F, alpha));
         int sideCol = Render3DUtil.withAlpha(color, alpha * 0.65F);
         vc.vertex(entry, bx + lx, by + ly, bz + lz).color(tipCol);
         vc.vertex(entry, bx - wx, by - wy, bz - wz).color(sideCol);
         vc.vertex(entry, bx - lx, by - ly, bz - lz).color(tipCol);
         vc.vertex(entry, bx + wx, by + wy, bz + wz).color(sideCol);
      }
   }
}
