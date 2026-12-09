package dev.frostvisuals.mixin;

import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.ThemeManager;
import java.awt.Color;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
   @Inject(method = "renderFirstPersonItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;push()V", shift = Shift.AFTER))
   private void frost$onRenderFirstPersonItem(
      AbstractClientPlayerEntity player,
      float tickProgress,
      float pitch,
      Hand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      MatrixStack matrices,
      OrderedRenderCommandQueue queue,
      int light,
      CallbackInfo ci
   ) {
      if (RenderHooks.customHand) {
         if (hand == Hand.MAIN_HAND) {
            matrices.translate(RenderHooks.mainHandX, RenderHooks.mainHandY, RenderHooks.mainHandZ);
            float s = RenderHooks.mainHandScale;
            if (s != 1.0F) {
               matrices.scale(s, s, s);
            }
         } else {
            matrices.translate(RenderHooks.offHandX, RenderHooks.offHandY, RenderHooks.offHandZ);
            float s = RenderHooks.offHandScale;
            if (s != 1.0F) {
               matrices.scale(s, s, s);
            }
         }
      }

      if (RenderHooks.swingAnimEnabled && hand == Hand.MAIN_HAND && swingProgress > 0.001F) {
         float p = Math.min(1.0F, swingProgress * RenderHooks.swingAnimSpeed);
         float sinP = (float)Math.sin(p * Math.PI);
         float sinSq = (float)Math.sin(Math.sqrt(p) * Math.PI);
         float ang = RenderHooks.swingAnimAngle;
         String var16 = RenderHooks.swingAnimMode;
         switch (var16) {
            case "Spin":
               matrices.translate(0.0F, 0.06F * sinP, -0.14F * sinP);
               matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-p * 360.0F * ang));
               break;
            case "BlockHit":
               matrices.translate(-0.14F * sinSq, 0.06F * sinP, -0.12F * sinSq);
               matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(45.0F * sinSq * ang));
               matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-62.0F * sinSq * ang));
               matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25.0F * sinSq * ang));
               break;
            case "Swipe":
               matrices.translate(-0.22F * sinP, -0.05F * sinP, -0.16F * sinSq);
               matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(72.0F * sinP * ang));
               matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-40.0F * sinSq * ang));
               break;
            case "Bonk":
               matrices.translate(0.0F, 0.14F * sinP, -0.22F * sinSq);
               matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-95.0F * sinSq * ang));
               break;
            case "Slide":
               matrices.translate(-0.18F * sinSq, 0.08F * sinP, -0.24F * sinSq);
               matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-45.0F * sinSq * ang));
               matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(32.0F * sinP * ang));
               break;
            default:
               matrices.translate(-0.08F * sinSq, 0.04F * sinP, -0.1F * sinSq);
               matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-35.0F * sinSq * ang));
               matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(18.0F * sinP * ang));
         }
      }
   }

   @Inject(method = "renderFirstPersonItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;pop()V"))
   private void frost$onRenderFirstPersonGlow(
      AbstractClientPlayerEntity player,
      float tickProgress,
      float pitch,
      Hand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      MatrixStack matrices,
      OrderedRenderCommandQueue queue,
      int light,
      CallbackInfo ci
   ) {
      if (RenderHooks.handGlow) {
         boolean emptyHand = item == null || item.isEmpty();
         String target = RenderHooks.handGlowTarget;
         if ("Weapons".equalsIgnoreCase(target)) {
            if (emptyHand || !frost$isWeaponOrTool(item)) {
               return;
            }
         } else if ("Hands".equalsIgnoreCase(target) && !emptyHand) {
            return;
         }

         double t = System.currentTimeMillis() % 1000000L / 1000.0 * Math.max(0.2, (double)RenderHooks.handGlowSpeed);
         String effect = RenderHooks.handGlowEffect;
         float baseIntensity = Math.max(0.05F, Math.min(1.0F, RenderHooks.handGlowIntensity));
         int baseColor = RenderHooks.handGlowColor;
         int glowColor = baseColor;
         float pulse = 1.0F;
         if ("Rainbow".equalsIgnoreCase(effect)) {
            int rgb = Color.HSBtoRGB((float)(t * 0.25 % 1.0), 0.85F, 1.0F) & 16777215;
            glowColor = 0xFF000000 | rgb;
         } else if ("Pulse".equalsIgnoreCase(effect)) {
            pulse = 0.62F + 0.38F * (float)Math.sin(t * 3.8);
         } else if ("Wave".equalsIgnoreCase(effect)) {
            pulse = 0.72F + 0.28F * (float)Math.sin(t * 5.2 + (hand == Hand.MAIN_HAND ? 0.0 : Math.PI));
         }

         int finalGlowColor = glowColor;
         float alpha = baseIntensity * pulse;
         int cCore = ThemeManager.INSTANCE.withAlpha(frost$brighten(finalGlowColor, 0.55F), alpha * 0.55F);
         int cMid = ThemeManager.INSTANCE.withAlpha(finalGlowColor, alpha * 0.32F);
         int cZero = ThemeManager.INSTANCE.withAlpha(finalGlowColor, 0.0F);
         float timeF = (float)t;
         boolean isEnergy = "Energy".equalsIgnoreCase(effect);
         boolean isWave = "Wave".equalsIgnoreCase(effect);
         boolean isAura = "Aura".equalsIgnoreCase(effect);
         queue.submitCustom(
            matrices,
            RenderLayers.lightning(),
            (entry, vc) -> {
               float cy = emptyHand ? 0.0F : 0.14F;
               float cz = emptyHand ? 0.0F : -0.04F;
               float rx = emptyHand ? 0.26F : 0.24F;
               float ry = emptyHand ? 0.32F : 0.48F;
               int segs = 10;
               float radialScale = isAura ? 1.25F : 1.0F;
               float step = (float)((Math.PI * 2) / segs);
               float x0 = rx * radialScale;
               float y0 = cy;

               for (int i = 1; i <= segs; i++) {
                  float a = step * i;
                  float x1 = (float)Math.cos(a) * rx * radialScale;
                  float y1 = cy + (float)Math.sin(a) * ry * radialScale;
                  frost$quad(vc, entry, 0.0F, cy, cz, cCore, x0, y0, cz, cZero, x1, y1, cz, cZero, 0.0F, cy, cz, cCore);
                  x0 = x1;
                  y0 = y1;
               }

               if (!isEnergy && !isWave) {
                  int sparks = 4;

                  for (int s = 0; s < sparks; s++) {
                     float ang = timeF * 2.2F + s * (float)((Math.PI * 2) / sparks);
                     float sx = (float)Math.cos(ang) * (rx * 0.75F);
                     float sy = cy + (float)Math.sin(ang * 1.5F + s) * (ry * 0.65F);
                     float sz = cz + (float)Math.sin(ang) * 0.14F;
                     float sr = 0.048F;
                     frost$quad(vc, entry, sx - sr, sy, sz, cZero, sx, sy - sr, sz, cMid, sx + sr, sy, sz, cZero, sx, sy + sr, sz, cMid);
                  }
               } else {
                  int rings = isEnergy ? 2 : 2;
                  int ringSegs = 10;
                  float rStep = (float)((Math.PI * 2) / ringSegs);

                  for (int r = 0; r < rings; r++) {
                     float phase = (timeF * 1.15F + (float)r / rings) % 1.0F;
                     float ringY = cy - ry * 0.7F + phase * (ry * 1.55F);
                     float ringR = (emptyHand ? 0.19F : 0.16F) * (1.0F - Math.abs(phase - 0.5F) * 0.5F);
                     float ringAlpha = (float)Math.sin(phase * Math.PI) * alpha * 0.72F;
                     int ringCol = ThemeManager.INSTANCE.withAlpha(frost$brighten(finalGlowColor, 0.4F), ringAlpha);
                     int ringFade = ThemeManager.INSTANCE.withAlpha(finalGlowColor, 0.0F);
                     float thick = 0.032F;
                     float a0 = timeF * 2.4F;
                     float c0 = (float)Math.cos(a0);
                     float s0 = (float)Math.sin(a0);

                     for (int i = 1; i <= ringSegs; i++) {
                        float a1 = timeF * 2.4F + rStep * i;
                        float c1 = (float)Math.cos(a1);
                        float s1 = (float)Math.sin(a1);
                        frost$quad(
                           vc,
                           entry,
                           c0 * ringR,
                           ringY - thick,
                           cz + s0 * ringR,
                           ringFade,
                           c0 * ringR,
                           ringY,
                           cz + s0 * ringR,
                           ringCol,
                           c1 * ringR,
                           ringY,
                           cz + s1 * ringR,
                           ringCol,
                           c1 * ringR,
                           ringY - thick,
                           cz + s1 * ringR,
                           ringFade
                        );
                        frost$quad(
                           vc,
                           entry,
                           c0 * ringR,
                           ringY,
                           cz + s0 * ringR,
                           ringCol,
                           c0 * ringR,
                           ringY + thick,
                           cz + s0 * ringR,
                           ringFade,
                           c1 * ringR,
                           ringY + thick,
                           cz + s1 * ringR,
                           ringFade,
                           c1 * ringR,
                           ringY,
                           cz + s1 * ringR,
                           ringCol
                        );
                        c0 = c1;
                        s0 = s1;
                     }
                  }
               }
            }
         );
      }
   }

   @Unique
   private static boolean frost$isWeaponOrTool(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         Item item = stack.getItem();
         return stack.isIn(ItemTags.SWORDS)
            || stack.isIn(ItemTags.AXES)
            || stack.isIn(ItemTags.PICKAXES)
            || item == Items.TRIDENT
            || item == Items.MACE
            || item == Items.BOW
            || item == Items.CROSSBOW;
      } else {
         return false;
      }
   }

   @Unique
   private static int frost$brighten(int argb, float amount) {
      int a = argb >>> 24 & 0xFF;
      int r = argb >>> 16 & 0xFF;
      int g = argb >>> 8 & 0xFF;
      int b = argb & 0xFF;
      r = Math.min(255, Math.round(r + (255 - r) * amount));
      g = Math.min(255, Math.round(g + (255 - g) * amount));
      b = Math.min(255, Math.round(b + (255 - b) * amount));
      return a << 24 | r << 16 | g << 8 | b;
   }

   @Unique
   private static void frost$quad(
      VertexConsumer vc,
      Entry entry,
      float x1,
      float y1,
      float z1,
      int c1,
      float x2,
      float y2,
      float z2,
      int c2,
      float x3,
      float y3,
      float z3,
      int c3,
      float x4,
      float y4,
      float z4,
      int c4
   ) {
      vc.vertex(entry, x1, y1, z1).color(c1);
      vc.vertex(entry, x2, y2, z2).color(c2);
      vc.vertex(entry, x3, y3, z3).color(c3);
      vc.vertex(entry, x4, y4, z4).color(c4);
      vc.vertex(entry, x4, y4, z4).color(c4);
      vc.vertex(entry, x3, y3, z3).color(c3);
      vc.vertex(entry, x2, y2, z2).color(c2);
      vc.vertex(entry, x1, y1, z1).color(c1);
   }
}
