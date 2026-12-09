package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.render.Render3DUtil;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.Axis;

final class FtHelperZones {
   private static ItemStack lastIdentifiedStack = null;
   private static boolean lastAllPickaxes = false;
   private static FtItemKind lastIdentifiedKind = FtItemKind.NONE;

   private FtHelperZones() {
   }

   static FtHelperZones.FtItemKind identify(ItemStack stack, boolean allPickaxes) {
      if (stack == null || stack.isEmpty()) {
         return FtHelperZones.FtItemKind.NONE;
      }
      if (stack == lastIdentifiedStack && allPickaxes == lastAllPickaxes) {
         return lastIdentifiedKind;
      }
      FtItemKind result = identifyUncached(stack, allPickaxes);
      lastIdentifiedStack = stack;
      lastAllPickaxes = allPickaxes;
      lastIdentifiedKind = result;
      return result;
   }

   private static FtHelperZones.FtItemKind identifyUncached(ItemStack stack, boolean allPickaxes) {
      {
         String name = stack.getName().getString().toLowerCase(Locale.ROOT);
         Item item = stack.getItem();
         if (!name.contains("дракон") || !name.contains("трап") && !name.contains("trap")) {
            if (name.contains("трапк") || name.contains("trap") || item == Items.NETHERITE_SCRAP) {
               return FtHelperZones.FtItemKind.TRAP;
            } else if (name.contains("пласт") || name.contains("plast") || item == Items.DRIED_KELP) {
               return FtHelperZones.FtItemKind.PLAST;
            } else if (name.contains("дезор") || name.contains("деск") || name.contains("desorient") || item == Items.ENDER_EYE) {
               return FtHelperZones.FtItemKind.DESORIENTATION;
            } else if (name.contains("явн") || name.contains("пыл") || item == Items.SUGAR) {
               return FtHelperZones.FtItemKind.EXPLICIT_DUST;
            } else if (name.contains("бож") || name.contains("аур") || item == Items.PHANTOM_MEMBRANE) {
               return FtHelperZones.FtItemKind.DIVINE_AURA;
            } else if ((name.contains("замор") || name.contains("снеж")) && item == Items.SNOWBALL) {
               return FtHelperZones.FtItemKind.FREEZE_SNOWBALL;
            } else {
               return !stack.isIn(ItemTags.PICKAXES)
                     || !allPickaxes && !name.contains("бур") && !name.contains("3x3") && !name.contains("3х3") && !name.contains("drill")
                  ? FtHelperZones.FtItemKind.NONE
                  : FtHelperZones.FtItemKind.DRILL;
            }
         } else {
            return FtHelperZones.FtItemKind.DRAGON_TRAP;
         }
      }
   }

   static void renderZonePreview(
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      Vec3d camPos,
      MinecraftClient mc,
      FtHelperZones.FtItemKind kind,
      int customColor,
      boolean useNaturalColor,
      boolean showTrapBox,
      boolean showPlast,
      boolean showRings,
      boolean showDrill
   ) {
      if (kind != FtHelperZones.FtItemKind.NONE && mc.player != null) {
         int col = useNaturalColor ? kind.accentColor : customColor;
         double timeSec = System.currentTimeMillis() % 100000L / 1000.0;
         float pulse = 0.72F + 0.28F * (float)Math.sin(timeSec * 4.0);
         Vec3d pPos = Render3DUtil.lerpPos(mc.player, Render3DUtil.getTickDelta());
         switch (kind) {
            case TRAP:
            case DRAGON_TRAP:
               if (!showTrapBox) {
                  return;
               }

               int half = kind == FtHelperZones.FtItemKind.DRAGON_TRAP ? 3 : 2;
               int bx = mc.player.getBlockX();
               int by = mc.player.getBlockY();
               int bz = mc.player.getBlockZ();
               Render3DUtil.drawOutlinedBoxCoords(
                  matrices,
                  consumers,
                  camPos,
                  bx - half,
                  by - 1,
                  bz - half,
                  bx + half + 1,
                  by + half + 2,
                  bz + half + 1,
                  Render3DUtil.withAlpha(col, 0.1F * pulse),
                  Render3DUtil.withAlpha(col, 0.88F * pulse),
                  2.4F
               );
               break;
            case PLAST:
               if (!showPlast) {
                  return;
               }

               renderPlastBox(matrices, consumers, camPos, mc, col, pulse);
               break;
            case DESORIENTATION:
            case EXPLICIT_DUST:
            case DIVINE_AURA:
            case FREEZE_SNOWBALL:
               if (!showRings) {
                  return;
               }

               float r = kind.radius;
               double ry = pPos.y + 0.08;
               Render3DUtil.drawPolygonRing(matrices, consumers, camPos, pPos.x, ry, pPos.z, r, 0.14F, 32, (float)(timeSec * 0.45), col, 0.82F * pulse, true);
               float waveR = r * (float)(timeSec * 0.55 % 1.0);
               Render3DUtil.drawPolygonRing(
                  matrices,
                  consumers,
                  camPos,
                  pPos.x,
                  ry + 0.02,
                  pPos.z,
                  Math.max(0.4F, waveR),
                  0.09F,
                  28,
                  (float)(-timeSec * 0.6),
                  Render3DUtil.brighten(col, 0.4F),
                  (1.0F - waveR / r) * 0.6F,
                  true
               );
               break;
            case DRILL:
               if (!showDrill) {
                  return;
               }

               renderDrill3x3Preview(matrices, consumers, camPos, mc, col, pulse);
         }
      }
   }

   private static void renderPlastBox(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, MinecraftClient mc, int col, float pulse) {
      int px = mc.player.getBlockX();
      int py = mc.player.getBlockY();
      int pz = mc.player.getBlockZ();
      float pitch = mc.player.getPitch();
      int minX, minY, minZ, maxX, maxY, maxZ;
      if (pitch > 55.0F) {
         minX = px - 2; minY = py - 1; minZ = pz - 2; maxX = px + 3; maxY = py; maxZ = pz + 3;
      } else if (pitch < -55.0F) {
         minX = px - 2; minY = py + 3; minZ = pz - 2; maxX = px + 3; maxY = py + 4; maxZ = pz + 3;
      } else {
         Direction facing = mc.player.getHorizontalFacing();
         int cx = px + facing.getOffsetX() * 2;
         int cz = pz + facing.getOffsetZ() * 2;
         if (facing.getAxis() == Axis.Z) {
            minX = cx - 2; minY = py; minZ = cz; maxX = cx + 3; maxY = py + 5; maxZ = cz + 1;
         } else {
            minX = cx; minY = py; minZ = cz - 2; maxX = cx + 1; maxY = py + 5; maxZ = cz + 3;
         }
      }
      Render3DUtil.drawOutlinedBoxCoords(
         matrices, consumers, camPos, minX, minY, minZ, maxX, maxY, maxZ, Render3DUtil.withAlpha(col, 0.14F * pulse), Render3DUtil.withAlpha(col, 0.9F * pulse), 2.4F
      );
   }

   private static void renderDrill3x3Preview(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, MinecraftClient mc, int col, float pulse) {
      HitResult hit = mc.crosshairTarget;
      if (hit instanceof BlockHitResult bhr && hit.getType() == Type.BLOCK) {
         BlockPos center = bhr.getBlockPos();
         Axis axis = bhr.getSide().getAxis();
         int dx = axis == Axis.X ? 0 : 1;
         int dy = axis == Axis.Y ? 0 : 1;
         int dz = axis == Axis.Z ? 0 : 1;
         Render3DUtil.drawOutlinedBoxCoords(
            matrices,
            consumers,
            camPos,
            center.getX() - dx - 0.004,
            center.getY() - dy - 0.004,
            center.getZ() - dz - 0.004,
            center.getX() + dx + 1.004,
            center.getY() + dy + 1.004,
            center.getZ() + dz + 1.004,
            Render3DUtil.withAlpha(col, 0.14F * pulse),
            Render3DUtil.withAlpha(Render3DUtil.brighten(col, 0.35F), 0.92F),
            2.5F
         );
      }
   }

   static enum FtItemKind {
      NONE("", 0, 0.0F, -9505281),
      TRAP("Трапка", 15, 2.5F, -38792),
      DRAGON_TRAP("Драконья трапка", 20, 3.5F, -3118849),
      PLAST("Пласт", 20, 2.5F, -11085569),
      DESORIENTATION("Дезориентация", 10, 10.0F, -11796555),
      EXPLICIT_DUST("Явная пыль", 15, 10.0F, -8090),
      DIVINE_AURA("Божья аура", 15, 6.0F, -18330),
      FREEZE_SNOWBALL("Снежок заморозки", 10, 4.0F, -8656641),
      DRILL("Бур 3x3", 0, 1.5F, -9505281);

      final String displayName;
      final int durationSec;
      final float radius;
      final int accentColor;

      private FtItemKind(String displayName, int durationSec, float radius, int accentColor) {
         this.displayName = displayName;
         this.durationSec = durationSec;
         this.radius = radius;
         this.accentColor = accentColor;
      }
   }
}
