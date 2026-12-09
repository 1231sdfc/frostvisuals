package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.hud.HudRenderUtil;
import dev.frostvisuals.modules.hud.HudStyleRenderer;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class MaceIndicatorModule extends Module {
   public final BooleanSetting onlyWhenFalling = this.addSetting(
      new BooleanSetting("Only In Air", "Only display indicator when airborne or falling with Mace", false)
   );
   public final BooleanSetting showLethal = this.addSetting(
      new BooleanSetting("Lethal Highlight", "Highlights indicator crimson when smash will one-shot target", true)
   );
   public final NumberSetting yOffset = this.addSetting(
      new NumberSetting("Y Offset", "Vertical distance below crosshair", 24.0, 12.0, 72.0, 2.0, "px")
   );

   private float smoothProgress = 0.0F;
   private float smoothAlpha = 0.0F;
   private long lastNs = 0L;

   public MaceIndicatorModule() {
      super("Mace Indicator", "Live Mace fall distance, Density/Breach smash damage & Lethal alert", Category.VISUALS, false);
   }

   public void renderHud(DrawContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.player == null || mc.world == null || mc.options.hudHidden || mc.currentScreen != null) {
         return;
      }

      long now = System.nanoTime();
      float dt = this.lastNs == 0L ? 0.016F : Math.min(0.05F, Math.max(0.001F, (now - this.lastNs) / 1.0E9F));
      this.lastNs = now;

      ItemStack main = mc.player.getMainHandStack();
      boolean holdingMace = main.isOf(Items.MACE);
      boolean airborne = !mc.player.isOnGround() && !mc.player.isTouchingWater();
      boolean shouldShow = holdingMace && (!this.onlyWhenFalling.isEnabled() || airborne || mc.player.fallDistance > 0.2);

      this.smoothAlpha += ((shouldShow ? 1.0F : 0.0F) - this.smoothAlpha) * Math.min(1.0F, dt * 14.0F);
      if (this.smoothAlpha <= 0.02F) {
         return;
      }

      int densityLv = getEnchantLevel(main, Enchantments.DENSITY);
      int breachLv = getEnchantLevel(main, Enchantments.BREACH);

      // Estimate drop distance: current fallDistance + remaining height above ground while falling
      float fallDist = (float)Math.max(0.0, mc.player.fallDistance);
      if (airborne && mc.player.getVelocity().y < -0.05) {
         Vec3d start = mc.player.getEntityPos();
         Vec3d end = start.add(0.0, -32.0, 0.0);
         BlockHitResult hit = mc.world.raycast(new RaycastContext(start, end, ShapeType.COLLIDER, FluidHandling.NONE, mc.player));
         if (hit.getType() != Type.MISS) {
            float extra = (float)Math.max(0.0, start.y - hit.getPos().y);
            fallDist = Math.max(fallDist, fallDist + extra * 0.75F);
         }
      }

      boolean smashReady = fallDist > 1.5F;
      float bonusDmg = computeMaceBonusDamage(fallDist, densityLv);
      float totalDmg = 6.0F + bonusDmg;

      LivingEntity target = TargetTracker.INSTANCE.getCurrentTarget(10.0);
      boolean lethal = false;
      if (this.showLethal.isEnabled() && target != null && smashReady) {
         float targetHp = target.getHealth() + target.getAbsorptionAmount();
         // Estimate armor mitigation accounting for Breach (15% armor bypass per level)
         float armorPts = target.getArmor();
         float effectiveArmor = armorPts * Math.max(0.0F, 1.0F - 0.15F * breachLv);
         float reduction = Math.min(0.8F, effectiveArmor * 0.032F);
         float netDmg = totalDmg * (1.0F - reduction);
         lethal = netDmg >= targetHp;
      }

      float targetProg = Math.min(1.0F, fallDist / 12.0F);
      this.smoothProgress += (targetProg - this.smoothProgress) * Math.min(1.0F, dt * 14.0F);

      TextRenderer tr = mc.textRenderer;
      int accent = lethal ? 0xFFFF3654 : (smashReady ? 0xFF56F0B5 : ThemeManager.INSTANCE.getSmoothAccentColor());
      int accent2 = lethal ? 0xFFFF8844 : (smashReady ? ThemeManager.INSTANCE.getSmoothAccentColor() : ThemeManager.INSTANCE.getSecondaryAccentColor());

      String tag = lethal
         ? (Lang.isRussian() ? "ВАНШОТ" : "LETHAL")
         : (smashReady ? "SMASH" : (Lang.isRussian() ? "БУЛАВА" : "MACE"));
      String stats = HudRenderUtil.formatTenths(fallDist) + "m  " + HudRenderUtil.formatTenths(totalDmg) + " DMG";
      if (breachLv > 0) {
         stats += " B" + breachLv;
      }

      float w = Math.max(114.0F, tr.getWidth(tag) * 0.72F + tr.getWidth(stats) * 0.72F + 40.0F);
      float h = 23.0F;
      float px = (ctx.getScaledWindowWidth() - w) * 0.5F;
      float py = ctx.getScaledWindowHeight() * 0.5F + this.yOffset.getFloat();

      HudStyleRenderer.drawPanel(ctx, px, py, w, h, 7.5F, accent, 0.94F * this.smoothAlpha);
      HudRenderUtil.drawProgressBar(
         ctx, px + 22.0F, py + h - 5.5F, w - 28.0F, 2.8F, 1.4F,
         Math.max(0.06F, this.smoothProgress),
         HudRenderUtil.withAlpha(0x55121824, this.smoothAlpha),
         HudRenderUtil.withAlpha(accent, this.smoothAlpha),
         HudRenderUtil.withAlpha(accent2, this.smoothAlpha),
         HudRenderUtil.withAlpha(accent, 0.42F * this.smoothAlpha)
      );
      dev.frostvisuals.gui.SmoothBatcher.flush(ctx);

      // Crisp Mace icon on left
      ctx.getMatrices().pushMatrix();
      ctx.getMatrices().translate(px + 5.0F, py + 4.5F);
      ctx.getMatrices().scale(0.82F, 0.82F);
      ctx.drawItem(holdingMace ? main : new ItemStack(Items.MACE), 0, 0);
      ctx.getMatrices().popMatrix();

      HudRenderUtil.drawScaledText(ctx, tr, tag, px + 22.0F, py + 5.0F, 0.74F, HudRenderUtil.withAlpha(accent, this.smoothAlpha), false);
      float stW = tr.getWidth(stats) * 0.72F;
      HudRenderUtil.drawScaledText(ctx, tr, stats, px + w - 7.0F - stW, py + 5.0F, 0.72F, HudRenderUtil.withAlpha(HudRenderUtil.TEXT_PRIMARY, this.smoothAlpha), false);
   }

   private static float computeMaceBonusDamage(float fallDistance, int densityLevel) {
      if (fallDistance <= 1.5F) {
         return 0.0F;
      }
      float baseSmash;
      if (fallDistance <= 3.0F) {
         baseSmash = 4.0F * fallDistance;
      } else if (fallDistance <= 8.0F) {
         baseSmash = 12.0F + 2.0F * (fallDistance - 3.0F);
      } else {
         baseSmash = 22.0F + (fallDistance - 8.0F);
      }
      float densityBonus = 0.5F * densityLevel * fallDistance;
      return baseSmash + densityBonus;
   }

   private static int getEnchantLevel(ItemStack stack, net.minecraft.registry.RegistryKey<Enchantment> key) {
      ItemEnchantmentsComponent ench = stack.get(DataComponentTypes.ENCHANTMENTS);
      if (ench == null || ench.isEmpty()) {
         return 0;
      }
      for (Entry<RegistryEntry<Enchantment>> e : ench.getEnchantmentEntries()) {
         if (e.getKey().matchesKey(key)) {
            return e.getIntValue();
         }
      }
      return 0;
   }
}
