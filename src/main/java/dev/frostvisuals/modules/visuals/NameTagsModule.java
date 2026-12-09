package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.FriendsManager;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.gui.SmoothBatcher;
import dev.frostvisuals.modules.hud.HudRenderUtil;
import dev.frostvisuals.modules.hud.HudStyleRenderer;
import dev.frostvisuals.render.Render3DUtil;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class NameTagsModule extends Module {
   public final NumberSetting scale = this.addSetting(new NumberSetting("Scale", "NameTag text & pill scale", 1.0, 0.5, 2.0, 0.05, "x"));
   public final NumberSetting maxRange = this.addSetting(new NumberSetting("Range", "Maximum visibility distance", 64.0, 12.0, 128.0, 4.0, "m"));
   public final BooleanSetting showHealth = this.addSetting(new BooleanSetting("Show Health", "Show live target HP & mini health bar", true));
   public final BooleanSetting showDistance = this.addSetting(new BooleanSetting("Show Distance", "Show distance in blocks", true));
   public final BooleanSetting showPops = this.addSetting(new BooleanSetting("Show Pops", "Show enemy popped totems count", true));
   public final BooleanSetting showArmor = this.addSetting(new BooleanSetting("Show Armor", "Show crisp armor icons above player nametag", true));
   public final BooleanSetting showHeldItem = this.addSetting(new BooleanSetting("Show Held Item", "Show main-hand and off-hand items beside armor", true));
   public final BooleanSetting showDurability = this.addSetting(new BooleanSetting("Show Durability", "Show color-coded durability percentage on armor", true));
   public final BooleanSetting showEnchants = this.addSetting(new BooleanSetting("Show Enchants", "Show key enchant tags (P4, S5, U3, M, D5, B4)", true));
   public final BooleanSetting showSelf = this.addSetting(new BooleanSetting("Show Self", "Render tag above yourself in F5 third-person", false));

   private final Matrix4f scratchMatrix = new Matrix4f();
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();
   private final StringBuilder labelBuf = new StringBuilder(64);
   private final float[] projBuf = new float[2];
   private final List<ItemStack> gearBuf = new ArrayList<>(6);
   private final List<String> enchantBuf = new ArrayList<>(3);

   public NameTagsModule() {
      super("NameTags", "Liquid Frost glass player tags with HP bar, armor, enchants, durability & pops", Category.VISUALS, false);
   }

   @Override
   public void onEnable() {
      RenderHooks.customNameTags = true;
   }

   @Override
   public void onDisable() {
      RenderHooks.customNameTags = false;
   }

   @Override
   public void onTick(MinecraftClient client) {
      RenderHooks.customNameTags = this.isEnabled();
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      // Primary crisp Liquid Frost glass tags render in 2D screen-space (renderHud) when world matrices are active.
      if (!this.isEnabled() || RenderHooks.worldMatricesValid) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null || mc.player == null) {
         return;
      }
      Camera camera = mc.gameRenderer.getCamera();
      this.camBasis.update(camera);
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      TextRenderer tr = mc.textRenderer;
      float tickDelta = mc.getRenderTickCounter().getTickProgress(false);
      double maxDistSq = this.maxRange.getValue() * this.maxRange.getValue();
      float userScale = this.scale.getFloat();

      for (PlayerEntity player : mc.world.getPlayers()) {
         if (player.isAlive()
            && !player.isRemoved()
            && (player != mc.player || this.showSelf.isEnabled() && !mc.options.getPerspective().isFirstPerson())) {
            double px = player.lastRenderX + (player.getX() - player.lastRenderX) * tickDelta;
            double py = player.lastRenderY + (player.getY() - player.lastRenderY) * tickDelta;
            double pz = player.lastRenderZ + (player.getZ() - player.lastRenderZ) * tickDelta;
            double dx = px - camPos.x;
            double dy = py + player.getHeight() + 0.42 - camPos.y;
            double dz = pz - camPos.z;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (!(distSq > maxDistSq) && !this.camBasis.isBehind((float)dx, (float)dy, (float)dz, 1.0F)) {
               double dist = Math.sqrt(distSq);
               float s = (float)Math.max(0.022, Math.min(0.075, 0.016 + dist * 0.0018)) * userScale;
               boolean friend = FriendsManager.INSTANCE.isFriend(player);
               this.labelBuf.setLength(0);
               this.labelBuf.append(friend ? "§b★ §a" : "§f").append(player.getName().getString());
               if (this.showHealth.isEnabled()) {
                  float hp = Math.max(0.0F, player.getHealth());
                  this.labelBuf.append(' ').append(HudRenderUtil.formatTenths(hp));
               }
               String label = this.labelBuf.toString();
               matrices.push();
               matrices.translate(dx, dy, dz);
               matrices.multiply(camera.getRotation());
               matrices.scale(s, -s, s);
               this.scratchMatrix.set(matrices.peek().getPositionMatrix());
               tr.draw(label, -tr.getWidth(label) * 0.5F, 0.0F, 0xFFFFFFFF, true, this.scratchMatrix, consumers, TextLayerType.SEE_THROUGH, 0x99101622, 15728880);
               Render3DUtil.markDrewText();
               matrices.pop();
            }
         }
      }
   }

   public void renderHud(DrawContext ctx) {
      if (!this.isEnabled() || !RenderHooks.worldMatricesValid) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.player == null || mc.world == null || mc.options.hudHidden || mc.currentScreen != null) {
         return;
      }

      TextRenderer tr = mc.textRenderer;
      Camera camera = mc.gameRenderer.getCamera();
      Vec3d camPos = camera.getCameraPos();
      float tickDelta = mc.getRenderTickCounter().getTickProgress(false);
      int sw = ctx.getScaledWindowWidth();
      int sh = ctx.getScaledWindowHeight();
      double maxDistSq = this.maxRange.getValue() * this.maxRange.getValue();
      int accent = ThemeManager.INSTANCE.getSmoothAccentColor();
      float userScale = this.scale.getFloat();

      for (PlayerEntity player : mc.world.getPlayers()) {
         if (!player.isAlive() || player.isRemoved()) {
            continue;
         }
         if (player == mc.player && (!this.showSelf.isEnabled() || mc.options.getPerspective().isFirstPerson())) {
            continue;
         }

         double px = player.lastRenderX + (player.getX() - player.lastRenderX) * tickDelta;
         double py = player.lastRenderY + (player.getY() - player.lastRenderY) * tickDelta;
         double pz = player.lastRenderZ + (player.getZ() - player.lastRenderZ) * tickDelta;
         double wy = py + player.getHeight() + 0.36;
         double distSq = (px - camPos.x) * (px - camPos.x) + (wy - camPos.y) * (wy - camPos.y) + (pz - camPos.z) * (pz - camPos.z);
         if (distSq > maxDistSq) {
            continue;
         }

         if (!Render3DUtil.projectToScreen(px, wy, pz, camPos, sw, sh, this.projBuf)) {
            continue;
         }

         float sx = this.projBuf[0];
         float sy = this.projBuf[1];
         if (sx < -80.0F || sx > sw + 80.0F || sy < -60.0F || sy > sh + 60.0F) {
            continue;
         }

         double dist = Math.sqrt(distSq);
         float distScale = (float)Math.max(0.62, Math.min(1.0, 1.04 - dist * 0.0085)) * userScale;
         boolean friend = FriendsManager.INSTANCE.isFriend(player);
         int pillAccent = friend ? 0xFF5CF2B8 : (player.hurtTime > 0 ? 0xFFFF3654 : accent);

         // Build sleek glass NameTag pill
         String nameStr = (friend ? "★ " : "") + player.getName().getString();
         float hp = Math.max(0.0F, player.getHealth());
         float maxHp = Math.max(1.0F, player.getMaxHealth());
         float abs = Math.max(0.0F, player.getAbsorptionAmount());
         float hpRatio = Math.min(1.0F, hp / maxHp);
         int hpCol = hpRatio > 0.6F ? 0xFF66F29A : (hpRatio > 0.3F ? 0xFFFFD15C : 0xFFFF4D64);
         String hpStr = this.showHealth.isEnabled()
            ? HudRenderUtil.formatTenths(hp) + (abs > 0.1F ? "+" + Math.round(abs) : "")
            : "";
         int pops = this.showPops.isEnabled() && TotemPopChamsModule.INSTANCE != null
            ? TotemPopChamsModule.INSTANCE.getPopCount(player.getId()) : 0;
         String popStr = pops > 0 ? "-" + pops : "";
         String distStr = (this.showDistance.isEnabled() && player != mc.player) ? Math.round(dist) + "m" : "";

         float txtScale = 0.78F * distScale;
         float metaScale = 0.7F * distScale;
         float nameW = tr.getWidth(nameStr) * txtScale;
         float hpW = hpStr.isEmpty() ? 0.0F : tr.getWidth(hpStr) * metaScale + 5.0F;
         float popW = popStr.isEmpty() ? 0.0F : tr.getWidth(popStr) * metaScale + 5.0F;
         float distW = distStr.isEmpty() ? 0.0F : tr.getWidth(distStr) * metaScale + 5.0F;

         float padX = 5.5F * distScale;
         float pillW = padX * 2.0F + nameW + hpW + popW + distW;
         float pillH = (this.showHealth.isEnabled() ? 15.0F : 12.0F) * distScale;
         float pillX = sx - pillW * 0.5F;
         float pillY = sy - pillH;

         HudStyleRenderer.drawPanel(ctx, pillX, pillY, pillW, pillH, Math.max(3.5F, 5.0F * distScale), pillAccent, 0.9F);

         float curX = pillX + padX;
         float textY = pillY + 3.0F * distScale;
         HudRenderUtil.drawScaledText(ctx, tr, nameStr, curX, textY, txtScale, friend ? 0xFF7CFAC8 : 0xFFF4F8FF, false);
         curX += nameW;

         if (!hpStr.isEmpty()) {
            curX += 5.0F;
            HudRenderUtil.drawScaledText(ctx, tr, hpStr, curX, textY + 0.4F * distScale, metaScale, hpCol, false);
            curX += tr.getWidth(hpStr) * metaScale;
         }
         if (!popStr.isEmpty()) {
            curX += 5.0F;
            HudRenderUtil.drawScaledText(ctx, tr, popStr, curX, textY + 0.4F * distScale, metaScale, 0xFFFFAE42, false);
            curX += tr.getWidth(popStr) * metaScale;
         }
         if (!distStr.isEmpty()) {
            curX += 5.0F;
            HudRenderUtil.drawScaledText(ctx, tr, distStr, curX, textY + 0.4F * distScale, metaScale, 0xFF9FB2C8, false);
         }

         if (this.showHealth.isEnabled()) {
            float barY = pillY + pillH - 3.2F * distScale;
            float barW = pillW - padX * 2.0F;
            float barH = Math.max(1.4F, 1.8F * distScale);
            HudRenderUtil.drawRoundedRect(ctx, pillX + padX, barY, barW, barH, barH * 0.5F, 0x66121824);
            HudRenderUtil.drawHorizontalGradientRounded(
               ctx, pillX + padX, barY, Math.max(2.0F, barW * hpRatio), barH, barH * 0.5F,
               hpCol, ThemeManager.INSTANCE.lerpColor(hpCol, 0xFFFFFFFF, 0.3F)
            );
            if (abs > 0.1F) {
               float absW = Math.min(barW, barW * (abs / maxHp));
               HudRenderUtil.drawRoundedRect(ctx, pillX + padX, barY, Math.max(2.0F, absW), barH * 0.65F, barH * 0.5F, 0xFFFFD84D);
            }
         }

         // Render crisp Armor & Held Items row right above the glass NameTag pill
         if ((this.showArmor.isEnabled() || this.showHeldItem.isEnabled()) && dist <= 46.0) {
            this.gearBuf.clear();
            if (this.showHeldItem.isEnabled()) {
               this.addIfNotEmpty(player.getMainHandStack());
            }
            if (this.showArmor.isEnabled()) {
               this.addIfNotEmpty(player.getEquippedStack(EquipmentSlot.HEAD));
               this.addIfNotEmpty(player.getEquippedStack(EquipmentSlot.CHEST));
               this.addIfNotEmpty(player.getEquippedStack(EquipmentSlot.LEGS));
               this.addIfNotEmpty(player.getEquippedStack(EquipmentSlot.FEET));
            }
            if (this.showHeldItem.isEnabled()) {
               this.addIfNotEmpty(player.getOffHandStack());
            }
            if (!this.gearBuf.isEmpty()) {
               float iconScale = Math.max(0.55F, Math.min(0.86F, 0.9F - (float)dist * 0.01F)) * Math.min(1.2F, userScale);
               int slotStep = Math.max(12, Math.round(17.0F * iconScale));
               int totalW = this.gearBuf.size() * slotStep;
               float startX = sx - totalW * 0.5F;
               float baseY = pillY - slotStep - 5.0F;

               HudStyleRenderer.drawGlassSubPill(ctx, startX - 3.0F, baseY - 2.0F, totalW + 6.0F, slotStep + 4.0F, 4.5F, 0.72F);
               SmoothBatcher.flush(ctx);

               for (int i = 0; i < this.gearBuf.size(); i++) {
                  ItemStack item = this.gearBuf.get(i);
                  float ix = startX + i * slotStep;
                  ctx.getMatrices().pushMatrix();
                  ctx.getMatrices().translate(ix, baseY);
                  ctx.getMatrices().scale(iconScale, iconScale);
                  ctx.drawItem(item, 0, 0);
                  ctx.getMatrices().popMatrix();

                  if (this.showDurability.isEnabled() && item.isDamageable() && item.getMaxDamage() > 0) {
                     int pct = Math.max(0, Math.min(100, Math.round((item.getMaxDamage() - item.getDamage()) * 100.0F / item.getMaxDamage())));
                     int dCol = pct > 60 ? 0xFF66F29A : (pct > 30 ? 0xFFFFD15C : 0xFFFF4D64);
                     String pStr = pct + "%";
                     float pw = tr.getWidth(pStr) * 0.52F;
                     HudRenderUtil.drawScaledText(ctx, tr, pStr, ix + (slotStep - pw) * 0.5F, baseY + slotStep - 3.5F, 0.52F, dCol, true);
                  }

                  if (this.showEnchants.isEnabled()) {
                     this.collectShortEnchants(item);
                     for (int e = 0; e < this.enchantBuf.size(); e++) {
                        String tag = this.enchantBuf.get(e);
                        float ew = tr.getWidth(tag) * 0.5F;
                        float ey = baseY - 6.0F - e * 5.5F;
                        HudRenderUtil.drawScaledText(ctx, tr, tag, ix + (slotStep - ew) * 0.5F, ey, 0.5F, ThemeManager.INSTANCE.lerpColor(0xFFE8F4FF, accent, 0.35F), true);
                     }
                  }
               }
            }
         }
      }
   }

   private void addIfNotEmpty(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         this.gearBuf.add(stack);
      }
   }

   private void collectShortEnchants(ItemStack stack) {
      this.enchantBuf.clear();
      ItemEnchantmentsComponent ench = stack.get(DataComponentTypes.ENCHANTMENTS);
      if (ench == null || ench.isEmpty()) {
         return;
      }
      for (Entry<RegistryEntry<Enchantment>> e : ench.getEnchantmentEntries()) {
         if (this.enchantBuf.size() >= 3) {
            break;
         }
         RegistryEntry<Enchantment> key = e.getKey();
         int lv = e.getIntValue();
         String code = null;
         if (key.matchesKey(Enchantments.PROTECTION)) {
            code = "P" + lv;
         } else if (key.matchesKey(Enchantments.BLAST_PROTECTION)) {
            code = "BP" + lv;
         } else if (key.matchesKey(Enchantments.FIRE_PROTECTION)) {
            code = "FP" + lv;
         } else if (key.matchesKey(Enchantments.SHARPNESS)) {
            code = "S" + lv;
         } else if (key.matchesKey(Enchantments.DENSITY)) {
            code = "D" + lv;
         } else if (key.matchesKey(Enchantments.BREACH)) {
            code = "B" + lv;
         } else if (key.matchesKey(Enchantments.WIND_BURST)) {
            code = "WB" + lv;
         } else if (key.matchesKey(Enchantments.UNBREAKING)) {
            code = "U" + lv;
         } else if (key.matchesKey(Enchantments.MENDING)) {
            code = "M";
         } else if (key.matchesKey(Enchantments.FIRE_ASPECT)) {
            code = "FA" + lv;
         } else if (key.matchesKey(Enchantments.KNOCKBACK)) {
            code = "KB" + lv;
         } else if (key.matchesKey(Enchantments.THORNS)) {
            code = "T" + lv;
         } else if (key.matchesKey(Enchantments.FEATHER_FALLING)) {
            code = "FF" + lv;
         } else if (key.matchesKey(Enchantments.POWER)) {
            code = "PW" + lv;
         }
         if (code != null) {
            this.enchantBuf.add(code);
         }
      }
   }
}
