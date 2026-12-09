package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.visuals.TotemPopChamsModule;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class TargetHudModule extends HudModule {
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{
      EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
   };
   private static final ItemStack[] PREVIEW_ITEMS = new ItemStack[]{
      new ItemStack(Items.NETHERITE_HELMET),
      new ItemStack(Items.NETHERITE_CHESTPLATE),
      new ItemStack(Items.NETHERITE_LEGGINGS),
      new ItemStack(Items.NETHERITE_BOOTS),
      new ItemStack(Items.NETHERITE_SWORD)
   };
   private final ModeSetting style = this.addSetting(new ModeSetting("Style", "Liquid Frost", List.of("Liquid Frost", "Compact", "Pulse")));
   private final BooleanSetting showArmor = this.addSetting(new BooleanSetting("Show Armor", true));
   private final BooleanSetting showDistance = this.addSetting(new BooleanSetting("Show Distance", true));
   private final BooleanSetting showStatus = this.addSetting(new BooleanSetting("Win / Lose", true));
   private final BooleanSetting accentGlow = this.addSetting(new BooleanSetting("Accent Glow", true));
   private final long[] lastFrameNanos = new long[1];
   private float openAnim = 0.0F;
   private float smoothHealth = 20.0F;
   private float trailHealth = 20.0F;
   private float smoothAbsorption = 0.0F;
   private int lastEntityId = -1;
   private LivingEntity cachedTarget = null;

   public TargetHudModule() {
      super("Target HUD", "Displays combat target health, armor, and distance.", true, 20.0F, 150.0F, 166.0F, 54.0F);
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      float dt = frameDeltaSeconds(this.lastFrameNanos);
      LivingEntity liveTarget = hasWorld(mc) ? TargetTracker.INSTANCE.getCurrentTarget() : null;
      if (liveTarget != null) {
         this.cachedTarget = liveTarget;
      }

      boolean shouldShow = previewMode || liveTarget != null;
      this.openAnim = this.openAnim + ((shouldShow ? 1.0F : 0.0F) - this.openAnim) * Math.min(1.0F, dt * 12.0F);
      if (this.openAnim < 0.02F) {
         if (!shouldShow) {
            this.cachedTarget = null;
         }
      } else {
         LivingEntity target = (LivingEntity)(liveTarget != null ? liveTarget : (previewMode ? mc.player : this.cachedTarget));
         boolean hasRealEntity = target != null;
         String name;
         float health;
         float maxHealth;
         float absorption;
         float distance;
         if (hasRealEntity) {
            if (target.getId() != this.lastEntityId) {
               this.lastEntityId = target.getId();
               this.smoothHealth = target.getHealth();
               this.trailHealth = this.smoothHealth;
               this.smoothAbsorption = target.getAbsorptionAmount();
            }

            name = target.getName().getString();
            health = Math.max(0.0F, target.getHealth());
            maxHealth = Math.max(1.0F, target.getMaxHealth());
            absorption = Math.max(0.0F, target.getAbsorptionAmount());
            distance = mc.player != null && target != mc.player ? mc.player.distanceTo(target) : 3.4F;
         } else {
            name = "FrostPlayer";
            health = 16.5F;
            maxHealth = 20.0F;
            absorption = 4.0F;
            distance = 3.8F;
         }

         this.smoothHealth = this.smoothHealth + (health - this.smoothHealth) * Math.min(1.0F, dt * 14.0F);
         if (this.trailHealth < this.smoothHealth) {
            this.trailHealth = this.smoothHealth;
         } else {
            this.trailHealth = this.trailHealth + (this.smoothHealth - this.trailHealth) * Math.min(1.0F, dt * 4.5F);
         }

         this.smoothAbsorption = this.smoothAbsorption + (absorption - this.smoothAbsorption) * Math.min(1.0F, dt * 14.0F);
         String mode = this.style.getValue();
         boolean glassDefault = HudStyleRenderer.isGlassStyle() && "Liquid Frost".equalsIgnoreCase(mode);
         if ("Compact".equalsIgnoreCase(mode)) {
            this.width = 148.0F;
            this.height = 38.0F;
         } else if ("Pulse".equalsIgnoreCase(mode)) {
            this.width = 172.0F;
            this.height = 56.0F;
         } else if (glassDefault) {
            this.width = 162.0F;
            this.height = 48.0F;
         } else {
            this.width = 166.0F;
            this.height = 54.0F;
         }

         float scaleAnim = 0.88F + 0.12F * this.openAnim;
         float cx = this.width * 0.5F;
         float cy = this.height * 0.5F;
         context.getMatrices().pushMatrix();
         context.getMatrices().translate(cx, cy);
         context.getMatrices().scale(scaleAnim, scaleAnim);
         context.getMatrices().translate(-cx, -cy);
         if ("Compact".equalsIgnoreCase(mode)) {
            this.renderCompact(context, mc, target, name, this.smoothHealth, this.trailHealth, maxHealth, this.smoothAbsorption, distance, this.openAnim);
         } else if ("Pulse".equalsIgnoreCase(mode)) {
            this.renderPulse(context, mc, target, name, this.smoothHealth, this.trailHealth, maxHealth, this.smoothAbsorption, distance, this.openAnim);
         } else if (glassDefault) {
            this.renderGlass(context, mc, target, name, this.smoothHealth, this.trailHealth, maxHealth, this.smoothAbsorption, distance, this.openAnim);
         } else {
            this.renderLiquidFrost(context, mc, target, name, this.smoothHealth, this.trailHealth, maxHealth, this.smoothAbsorption, distance, this.openAnim);
         }

         context.getMatrices().popMatrix();
      }
   }

   private void renderGlass(
      DrawContext context, MinecraftClient mc, LivingEntity target, String name, float hp, float trailHp, float maxHp, float abs, float dist, float alpha
   ) {
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 8.0F, accent, alpha);
      int faceSize = 28;
      float frameX = 8.0F;
      float frameY = 8.0F;
      float frameSize = faceSize + 4.0F;
      HudRenderUtil.drawRoundedRect(context, frameX, frameY, frameSize, frameSize, 5.0F, HudRenderUtil.withAlpha(1376786470, alpha));
      this.drawTargetFace(context, mc, target, name, Math.round(frameX + 2.0F), Math.round(frameY + 2.0F), faceSize, accent, alpha);
      HudRenderUtil.drawRoundedOutline(context, frameX, frameY, frameSize, frameSize, 5.0F, HudRenderUtil.withAlpha(-1695812353, alpha));
      TextRenderer tr = mc.textRenderer;
      float contentX = frameX + frameSize + 8.0F;
      float rightEdge = this.width - 8.0F;
      String badgeText = "";
      int badgeCol = -11802456;
      if (target != null && TotemPopChamsModule.INSTANCE != null) {
         int pops = TotemPopChamsModule.INSTANCE.getPopCount(target.getId());
         if (pops > 0) {
            badgeText = "-" + pops;
            badgeCol = -11940;
         }
      }

      if (badgeText.isEmpty() && this.showStatus.isEnabled() && mc.player != null && target != mc.player) {
         float myHp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
         float theirHp = hp + abs;
         if (myHp > theirHp + 1.0F) {
            badgeText = "WIN";
            badgeCol = -11802456;
         } else if (theirHp > myHp + 1.0F) {
            badgeText = "LOSE";
            badgeCol = -41357;
         } else {
            badgeText = "TIE";
            badgeCol = -11940;
         }
      }

      float badgeReserve = badgeText.isEmpty() ? 0.0F : HudRenderUtil.getScaledTextWidth(tr, badgeText, 0.7F) + 6.0F;
      String trimmedName = trimSmooth(tr, name, Math.max(36.0F, rightEdge - contentX - badgeReserve));
      HudRenderUtil.drawText(context, tr, trimmedName, contentX, 7.5F, HudRenderUtil.withAlpha(-328193, alpha), true);
      if (!badgeText.isEmpty()) {
         float bw = HudRenderUtil.getScaledTextWidth(tr, badgeText, 0.7F);
         HudRenderUtil.drawScaledText(context, tr, badgeText, rightEdge - bw, 8.8F, 0.7F, HudRenderUtil.withAlpha(badgeCol, alpha), true);
      }

      String hpText = formatHp(hp, abs) + " HP";
      float hpScale = 0.78F;
      float hpW = HudRenderUtil.getScaledTextWidth(tr, hpText, hpScale);
      float barW = Math.max(34.0F, rightEdge - contentX - hpW - 5.0F);
      float barY = 20.5F;
      float barH = 6.5F;
      this.drawGlassHealthBar(context, contentX, barY, barW, barH, hp, trailHp, maxHp, abs, alpha);
      int hpCol = abs > 0.1F ? -8062 : -657153;
      HudRenderUtil.drawScaledText(context, tr, hpText, rightEdge - hpW, barY + 0.2F, hpScale, HudRenderUtil.withAlpha(hpCol, alpha), true);
      if (this.showDistance.isEnabled()) {
         String distText = HudRenderUtil.formatTenths(dist) + "m";
         float distScale = 0.72F;
         float distTextW = HudRenderUtil.getScaledTextWidth(tr, distText, distScale);
         float pillW = Math.max(26.0F, distTextW + 10.0F);
         float pillH = 11.5F;
         float pillX = rightEdge - pillW;
         float pillY = 30.5F;
         HudStyleRenderer.drawTintedGlassPill(context, pillX, pillY, pillW, pillH, pillH * 0.5F, -11802369, alpha);
         HudRenderUtil.drawScaledText(
            context, tr, distText, pillX + (pillW - distTextW) * 0.5F, pillY + 2.8F, distScale, HudRenderUtil.withAlpha(-328193, alpha), true
         );
      }

      if (this.showArmor.isEnabled()) {
         this.drawArmorRowCompact(context, target, contentX - 1.0F, 30.5F);
      }
   }

   private void drawGlassHealthBar(DrawContext context, float x, float y, float w, float h, float hp, float trailHp, float maxHp, float abs, float alpha) {
      float hpRatio = Math.max(0.0F, Math.min(1.0F, hp / maxHp));
      float trailRatio = Math.max(hpRatio, Math.min(1.0F, trailHp / maxHp));
      float r = h * 0.5F;
      HudRenderUtil.drawRoundedRect(context, x, y, w, h, r, HudRenderUtil.withAlpha(1812993828, alpha));
      HudRenderUtil.drawRoundedOutline(context, x, y, w, h, r, HudRenderUtil.withAlpha(1189277951, alpha));
      if (trailRatio > hpRatio + 0.005F) {
         float trailW = Math.max(h, w * trailRatio);
         HudRenderUtil.drawRoundedRect(context, x, y, trailW, h, r, HudRenderUtil.withAlpha(-1, 0.42F * alpha));
      }

      if (hpRatio > 0.005F) {
         float fillW = Math.max(h, w * hpRatio);
         int coralStart = HudRenderUtil.withAlpha(-46229, alpha);
         int coralEnd = HudRenderUtil.withAlpha(-32148, alpha);
         if (this.accentGlow.isEnabled() && dev.frostvisuals.gui.SmoothShapeRenderer.ensureInitialized()) {
            dev.frostvisuals.gui.SmoothShapeRenderer.drawSoftGlow(context, x, y, fillW, h, r, 2.2F, HudRenderUtil.withAlpha(-41357, 0.3F * alpha));
         }
         HudRenderUtil.drawHorizontalGradientRounded(context, x, y, fillW, h, r, coralStart, coralEnd);
         if (dev.frostvisuals.gui.SmoothShapeRenderer.ensureInitialized() && h >= 3.0F && fillW > 6.0F) {
            dev.frostvisuals.gui.SmoothShapeRenderer.drawGlossDome(context, x + 0.5F, y + 0.5F, fillW - 1.0F, Math.max(2.0F, h * 0.55F), Math.max(0.8F, r - 0.5F), HudRenderUtil.withAlpha(1224736767, alpha));
         }
      }

      if (abs > 0.1F) {
         float absRatio = Math.max(0.0F, Math.min(1.0F, abs / maxHp));
         float absW = Math.max(4.0F, w * absRatio);
         HudRenderUtil.drawHorizontalGradientRounded(
            context, x, y, absW, Math.max(2.0F, h * 0.42F), r * 0.5F, HudRenderUtil.withAlpha(-11930, alpha), HudRenderUtil.withAlpha(-18685, alpha)
         );
      }
   }

   private void drawArmorRowCompact(DrawContext context, LivingEntity target, float x, float y) {
      dev.frostvisuals.gui.SmoothBatcher.flush(context);
      float cursorX = x;

      for (int i = 0; i < 4; i++) {
         ItemStack stack = target != null ? target.getEquippedStack(ARMOR_SLOTS[i]) : PREVIEW_ITEMS[i];
         if (stack.isEmpty() && target == null) {
            stack = PREVIEW_ITEMS[i];
         }

         if (!stack.isEmpty()) {
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(cursorX, y);
            context.getMatrices().scale(0.62F, 0.62F);
            context.drawItem(stack, 0, 0);
            context.getMatrices().popMatrix();
            cursorX += 11.2F;
         }
      }
   }

   private void renderLiquidFrost(
      DrawContext context, MinecraftClient mc, LivingEntity target, String name, float hp, float trailHp, float maxHp, float abs, float dist, float alpha
   ) {
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 7.0F, accent, alpha);
      int faceSize = 30;
      float fx = 8.0F;
      float fy = 8.0F;
      HudRenderUtil.drawRoundedRect(context, fx - 1.0F, fy - 1.0F, faceSize + 2.0F, faceSize + 2.0F, 5.0F, HudRenderUtil.withAlpha(-16118251, alpha));
      this.drawTargetFace(context, mc, target, name, Math.round(fx), Math.round(fy), faceSize, accent, alpha);
      HudRenderUtil.drawRoundedOutline(
         context,
         fx - 1.0F,
         fy - 1.0F,
         faceSize + 2.0F,
         faceSize + 2.0F,
         5.0F,
         HudRenderUtil.withAlpha(ThemeManager.INSTANCE.lerpColor(1436595404, accent, 0.35F), alpha)
      );
      TextRenderer tr = mc.textRenderer;
      float contentX = fx + faceSize + 8.0F;
      float rightEdge = this.width - 8.0F;
      String statusText = this.resolveStatusBadge(mc, target, hp, abs);
      int statusCol = this.resolveStatusColor(mc, target, hp, abs);
      String distText = this.showDistance.isEnabled() ? HudRenderUtil.formatTenths(dist) + "m" : "";
      String rightTop = !statusText.isEmpty() && !distText.isEmpty() ? statusText + " " + distText : (!statusText.isEmpty() ? statusText : distText);
      float rightTopW = rightTop.isEmpty() ? 0.0F : HudRenderUtil.getTextWidth(tr, rightTop) + 5.0F;
      String trimmedName = trimSmooth(tr, name, Math.max(30.0F, rightEdge - contentX - rightTopW));
      HudRenderUtil.drawText(context, tr, trimmedName, contentX, 8.0F, HudRenderUtil.withAlpha(-722689, alpha), true);
      if (!rightTop.isEmpty()) {
         float cursorR = rightEdge;
         if (!distText.isEmpty()) {
            float dw = HudRenderUtil.getTextWidth(tr, distText);
            cursorR -= dw;
            HudRenderUtil.drawText(context, tr, distText, cursorR, 8.0F, HudRenderUtil.withAlpha(-6641476, alpha), false);
            cursorR -= 4.0F;
         }
         if (!statusText.isEmpty()) {
            float sw = HudRenderUtil.getTextWidth(tr, statusText);
            HudRenderUtil.drawText(context, tr, statusText, cursorR - sw, 8.0F, HudRenderUtil.withAlpha(statusCol, alpha), true);
         }
      }

      String hpStr = formatHp(hp, abs);
      float hpW = HudRenderUtil.getTextWidth(tr, hpStr);
      HudRenderUtil.drawText(context, tr, hpStr, rightEdge - hpW, 21.0F, HudRenderUtil.withAlpha(abs > 0.1F ? -11930 : accent, alpha), true);
      if (this.showArmor.isEnabled()) {
         this.drawArmorRow(context, target, contentX, 20.0F);
      } else {
         String maxStr = "/ " + Math.round(maxHp) + " HP";
         HudRenderUtil.drawText(context, tr, maxStr, contentX, 21.0F, HudRenderUtil.withAlpha(-6641476, alpha), false);
      }

      float barX = 8.0F;
      float barY = this.height - 11.0F;
      float barW = this.width - 16.0F;
      float barH = 5.0F;
      this.drawHealthBars(context, barX, barY, barW, barH, 2.5F, hp, trailHp, maxHp, abs, accent, alpha);
   }

   private void renderCompact(
      DrawContext context, MinecraftClient mc, LivingEntity target, String name, float hp, float trailHp, float maxHp, float abs, float dist, float alpha
   ) {
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 6.0F, accent, alpha);
      int faceSize = 24;
      this.drawTargetFace(context, mc, target, name, 7, 7, faceSize, accent, alpha);
      HudRenderUtil.drawRoundedOutline(context, 6.0F, 6.0F, faceSize + 2.0F, faceSize + 2.0F, 4.0F, HudRenderUtil.withAlpha(1436595404, alpha));
      TextRenderer tr = mc.textRenderer;
      float contentX = 37.0F;
      float rightEdge = this.width - 8.0F;
      String statusText = this.resolveStatusBadge(mc, target, hp, abs);
      int statusCol = this.resolveStatusColor(mc, target, hp, abs);
      String hpStr = formatHp(hp, abs) + (this.showDistance.isEnabled() ? " " + HudRenderUtil.formatTenths(dist) + "m" : "");
      float hpW = HudRenderUtil.getTextWidth(tr, hpStr);
      float stW = statusText.isEmpty() ? 0.0F : HudRenderUtil.getScaledTextWidth(tr, statusText, 0.72F) + 4.0F;
      String trimmedName = trimSmooth(tr, name, Math.max(24.0F, rightEdge - contentX - hpW - stW - 4.0F));
      HudRenderUtil.drawText(context, tr, trimmedName, contentX, 8.0F, HudRenderUtil.withAlpha(-722689, alpha), true);
      if (!statusText.isEmpty()) {
         HudRenderUtil.drawScaledText(context, tr, statusText, rightEdge - hpW - stW, 9.0F, 0.72F, HudRenderUtil.withAlpha(statusCol, alpha), true);
      }
      HudRenderUtil.drawText(context, tr, hpStr, rightEdge - hpW, 8.0F, HudRenderUtil.withAlpha(accent, alpha), true);
      this.drawHealthBars(context, contentX, 22.0F, rightEdge - contentX, 6.0F, 3.0F, hp, trailHp, maxHp, abs, accent, alpha);
   }

   private void renderPulse(
      DrawContext context, MinecraftClient mc, LivingEntity target, String name, float hp, float trailHp, float maxHp, float abs, float dist, float alpha
   ) {
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      HudRenderUtil.drawFrostedPanel(context, 0.0F, 0.0F, this.width, this.height, 6.0F, accent, alpha);
      HudRenderUtil.drawRoundedRect(context, 2.0F, 6.0F, 2.5F, this.height - 12.0F, 1.2F, HudRenderUtil.withAlpha(accent, alpha));
      int faceSize = 32;
      float fx = 9.0F;
      float fy = 12.0F;
      this.drawTargetFace(context, mc, target, name, Math.round(fx), Math.round(fy), faceSize, accent, alpha);
      HudRenderUtil.drawRoundedOutline(context, fx - 1.0F, fy - 1.0F, faceSize + 2.0F, faceSize + 2.0F, 4.0F, HudRenderUtil.withAlpha(accent, 0.7F * alpha));
      TextRenderer tr = mc.textRenderer;
      float contentX = fx + faceSize + 8.0F;
      float rightEdge = this.width - 8.0F;
      String statusText = this.resolveStatusBadge(mc, target, hp, abs);
      int statusCol = this.resolveStatusColor(mc, target, hp, abs);
      String distStr = this.showDistance.isEnabled() ? HudRenderUtil.formatTenths(dist) + "m" : "";
      float stW = statusText.isEmpty() ? 0.0F : HudRenderUtil.getTextWidth(tr, statusText) + 4.0F;
      float distW = distStr.isEmpty() ? 0.0F : HudRenderUtil.getTextWidth(tr, distStr) + 5.0F;
      String trimmedName = trimSmooth(tr, name, Math.max(28.0F, rightEdge - contentX - distW - stW));
      HudRenderUtil.drawText(context, tr, trimmedName, contentX, 9.0F, HudRenderUtil.withAlpha(-722689, alpha), true);
      float cursorR = rightEdge;
      if (!distStr.isEmpty()) {
         float dw = HudRenderUtil.getTextWidth(tr, distStr);
         cursorR -= dw;
         HudRenderUtil.drawText(context, tr, distStr, cursorR, 9.0F, HudRenderUtil.withAlpha(accent, 0.85F * alpha), false);
         cursorR -= 4.0F;
      }
      if (!statusText.isEmpty()) {
         float sw = HudRenderUtil.getTextWidth(tr, statusText);
         HudRenderUtil.drawText(context, tr, statusText, cursorR - sw, 9.0F, HudRenderUtil.withAlpha(statusCol, alpha), true);
      }

      if (this.showArmor.isEnabled()) {
         this.drawArmorRow(context, target, contentX, 22.0F);
      }

      String hpStr = formatHp(hp, abs) + " HP";
      float hpW = HudRenderUtil.getTextWidth(tr, hpStr);
      HudRenderUtil.drawText(context, tr, hpStr, rightEdge - hpW, 24.0F, HudRenderUtil.withAlpha(-722689, alpha), true);
      this.drawHealthBars(context, contentX, this.height - 14.0F, rightEdge - contentX, 6.0F, 3.0F, hp, trailHp, maxHp, abs, accent, alpha);
   }

   private String resolveStatusBadge(MinecraftClient mc, LivingEntity target, float hp, float abs) {
      if (target != null && TotemPopChamsModule.INSTANCE != null) {
         int pops = TotemPopChamsModule.INSTANCE.getPopCount(target.getId());
         if (pops > 0) {
            return "-" + pops;
         }
      }
      if (this.showStatus.isEnabled() && mc.player != null && target != mc.player) {
         float myHp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
         float theirHp = hp + abs;
         if (myHp > theirHp + 1.0F) {
            return "WIN";
         }
         if (theirHp > myHp + 1.0F) {
            return "LOSE";
         }
         return "TIE";
      }
      return "";
   }

   private int resolveStatusColor(MinecraftClient mc, LivingEntity target, float hp, float abs) {
      if (target != null && TotemPopChamsModule.INSTANCE != null && TotemPopChamsModule.INSTANCE.getPopCount(target.getId()) > 0) {
         return -11940;
      }
      if (mc.player != null) {
         float myHp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
         float theirHp = hp + abs;
         if (myHp > theirHp + 1.0F) {
            return -11802456;
         }
         if (theirHp > myHp + 1.0F) {
            return -41357;
         }
      }
      return -11940;
   }

   private static String trimSmooth(TextRenderer tr, String text, float maxWidth) {
      if (text != null && !text.isEmpty()) {
         if (HudRenderUtil.getTextWidth(tr, text) <= maxWidth) {
            return text;
         } else {
            int end = text.length();

            while (end > 1 && HudRenderUtil.getTextWidth(tr, text.substring(0, end) + "..") > maxWidth) {
               end--;
            }

            return text.substring(0, end) + "..";
         }
      } else {
         return "";
      }
   }

   private void drawHealthBars(
      DrawContext context, float x, float y, float w, float h, float r, float hp, float trailHp, float maxHp, float abs, int accent, float alpha
   ) {
      float hpRatio = Math.max(0.0F, Math.min(1.0F, hp / maxHp));
      float trailRatio = Math.max(hpRatio, Math.min(1.0F, trailHp / maxHp));
      int bg = HudRenderUtil.withAlpha(-16118250, 0.9F * alpha);
      HudRenderUtil.drawRoundedRect(context, x, y, w, h, r, bg);
      if (trailRatio > hpRatio + 0.005F) {
         float trailW = Math.max(h, w * trailRatio);
         HudRenderUtil.drawRoundedRect(context, x, y, trailW, h, r, HudRenderUtil.withAlpha(-1, 0.45F * alpha));
      }

      if (hpRatio > 0.005F) {
         float fillW = Math.max(h, w * hpRatio);
         int secAccent = ThemeManager.INSTANCE.getSecondaryAccentColor();
         int startColor = ThemeManager.INSTANCE.lerpColor(accent, secAccent, 0.12F);
         int endColor = ThemeManager.INSTANCE.lerpColor(secAccent, 0xFFFFFFFF, 0.18F);
         boolean smooth = dev.frostvisuals.gui.SmoothShapeRenderer.ensureInitialized();
         if (this.accentGlow.isEnabled() && smooth) {
            dev.frostvisuals.gui.SmoothShapeRenderer.drawSoftGlow(context, x, y, fillW, h, r, 2.6F, HudRenderUtil.withAlpha(accent, 0.34F * alpha));
         }

         HudRenderUtil.drawHorizontalGradientRounded(
            context, x, y, fillW, h, r, HudRenderUtil.withAlpha(startColor, alpha), HudRenderUtil.withAlpha(endColor, alpha)
         );
         if (smooth && h >= 3.0F && fillW > 6.0F) {
            dev.frostvisuals.gui.SmoothShapeRenderer.drawGlossDome(
               context, x + 0.5F, y + 0.5F, fillW - 1.0F, Math.max(2.0F, h * 0.54F), Math.max(0.8F, r - 0.5F), HudRenderUtil.withAlpha(0x48FFFFFF, alpha)
            );
            if (hpRatio > 0.04F && hpRatio < 0.985F) {
               dev.frostvisuals.gui.SmoothShapeRenderer.drawHorizGlint(
                  context, x + fillW - 1.5F, y + h * 0.5F, Math.min(10.0F, fillW * 0.4F), Math.max(3.0F, h * 0.9F), HudRenderUtil.withAlpha(0xB8FFFFFF, alpha)
               );
            }
         }
      }

      if (abs > 0.1F) {
         float absRatio = Math.max(0.0F, Math.min(1.0F, abs / maxHp));
         float absW = Math.max(4.0F, w * absRatio);
         HudRenderUtil.drawHorizontalGradientRounded(
            context, x, y, absW, Math.max(2.0F, h * 0.45F), r * 0.5F, HudRenderUtil.withAlpha(-11930, alpha), HudRenderUtil.withAlpha(-18685, alpha)
         );
      }
   }

   private void drawArmorRow(DrawContext context, LivingEntity target, float x, float y) {
      dev.frostvisuals.gui.SmoothBatcher.flush(context);
      float cursorX = x;

      for (int i = 0; i < ARMOR_SLOTS.length; i++) {
         ItemStack stack = target != null ? target.getEquippedStack(ARMOR_SLOTS[i]) : PREVIEW_ITEMS[i];
         if (stack.isEmpty() && target == null) {
            stack = PREVIEW_ITEMS[i];
         }

         if (!stack.isEmpty()) {
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(cursorX, y);
            context.getMatrices().scale(0.68F, 0.68F);
            context.drawItem(stack, 0, 0);
            context.getMatrices().popMatrix();
            cursorX += 12.5F;
         }
      }
   }

   private void drawTargetFace(
      DrawContext context, MinecraftClient mc, LivingEntity target, String fallbackName, int x, int y, int size, int accent, float alpha
   ) {
      dev.frostvisuals.gui.SmoothBatcher.flush(context);
      float hurtRatio = target != null && target.hurtTime > 0 ? Math.min(1.0F, target.hurtTime / 10.0F) : 0.0F;
      float bounceScale = 1.0F - hurtRatio * 0.08F;
      if (hurtRatio > 0.01F) {
         context.getMatrices().pushMatrix();
         context.getMatrices().translate(x + size * 0.5F, y + size * 0.5F);
         context.getMatrices().scale(bounceScale, bounceScale);
         context.getMatrices().translate(-(x + size * 0.5F), -(y + size * 0.5F));
      }

      boolean drewSkin = false;
      if (target instanceof AbstractClientPlayerEntity acp) {
         PlayerSkinDrawer.draw(context, acp.getSkin(), x, y, size);
         drewSkin = true;
      } else if (target != null && mc.getNetworkHandler() != null) {
         PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(target.getUuid());
         if (entry != null) {
            PlayerSkinDrawer.draw(context, entry.getSkinTextures(), x, y, size);
            drewSkin = true;
         }
      } else if (mc.player != null && target == null) {
         PlayerSkinDrawer.draw(context, mc.player.getSkin(), x, y, size);
         drewSkin = true;
      }

      if (!drewSkin) {
         HudRenderUtil.drawRoundedRect(
            context, x, y, size, size, 4.0F, HudRenderUtil.withAlpha(ThemeManager.INSTANCE.lerpColor(-15459546, accent, 0.22F), alpha)
         );
         String initial = fallbackName != null && !fallbackName.isEmpty() ? fallbackName.substring(0, 1).toUpperCase(Locale.ROOT) : "?";
         float tw = HudRenderUtil.getTextWidth(mc.textRenderer, initial);
         HudRenderUtil.drawText(context, mc.textRenderer, initial, x + (size - tw) / 2.0F, y + (size - 8) / 2.0F, HudRenderUtil.withAlpha(accent, alpha), true);
      }

      if (hurtRatio > 0.01F) {
         HudRenderUtil.drawRoundedRect(context, x, y, size, size, 3.0F, HudRenderUtil.withAlpha(-51128, 0.42F * hurtRatio * alpha));
         context.getMatrices().popMatrix();
      }
   }

   private static String formatHp(float hp, float abs) {
      return abs > 0.1F ? HudRenderUtil.formatTenths(hp) + "+" + HudRenderUtil.formatTenths(abs) : HudRenderUtil.formatTenths(hp);
   }
}
