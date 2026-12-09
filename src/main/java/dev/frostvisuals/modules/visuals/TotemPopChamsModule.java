package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.Lang;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.modules.hud.NotificationsModule;
import dev.frostvisuals.modules.hud.SessionStatsHudModule;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;

public class TotemPopChamsModule extends Module {
   public static TotemPopChamsModule INSTANCE;
   public final NumberSetting duration = this.addSetting(new NumberSetting("Duration", "How long the spirit ghost stays visible", 1.7, 0.6, 3.5, 0.1, "s"));
   public final BooleanSetting riseUp = this.addSetting(new BooleanSetting("Rise Up", "Ghost silhouette floats upward as it fades", true));
   public final BooleanSetting showCounter = this.addSetting(new BooleanSetting("Pop Counter", "Shows total popped totems above enemy players", true));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Ghost glow color", -10148, false));
   private final Int2IntOpenHashMap popCounts = new Int2IntOpenHashMap();
   private final Int2BooleanOpenHashMap hadTotemOffhand = new Int2BooleanOpenHashMap();
   private final List<TotemPopChamsModule.PopGhost> ghosts = new ArrayList<>();
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();

   public TotemPopChamsModule() {
      super("Totem Pop Chams", "Glowing translucent 3D spirit silhouette, particles & counter on totem pop", Category.VISUALS, false);
      INSTANCE = this;
   }

   public void onSelfTotemPop() {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null && mc.player != null) {
            this.recordPop(mc.player);
         }
      }
   }

   public int getPopCount(int entityId) {
      return this.popCounts.get(entityId);
   }

   private void recordPop(PlayerEntity player) {
      int id = player.getId();
      int count = this.popCounts.get(id) + 1;
      this.popCounts.put(id, count);
      if (this.isEnabled()) {
         this.ghosts.add(new PopGhost(player.getX(), player.getY(), player.getZ(), player.getWidth(), player.getHeight(), player.bodyYaw, this.duration.getFloat()));
         if (this.ghosts.size() > 10) {
            this.ghosts.remove(0);
         }
      }

      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && player != mc.player) {
         SessionStatsHudModule.onEnemyTotemPop();
      }
      if (mc != null && player != mc.player && NotificationsModule.INSTANCE != null && NotificationsModule.INSTANCE.onTotemPop.isEnabled()) {
         String sub = Lang.isRussian() ? "Снял тотем (#" + count + ")" : "Popped totem (#" + count + ")";
         NotificationsModule.push(player.getName().getString(), sub, -11940);
      }
   }

   @Override
   public void onTick(MinecraftClient client) {
      if (client != null && client.world != null && client.player != null) {
         for (PlayerEntity p : client.world.getPlayers()) {
            if (p != client.player) {
               int id = p.getId();
               if (!p.isAlive()) {
                  this.popCounts.remove(id);
                  this.hadTotemOffhand.remove(id);
               } else {
                  boolean holdingTotem = p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) || p.getMainHandStack().isOf(Items.TOTEM_OF_UNDYING);
                  boolean previouslyHad = this.hadTotemOffhand.put(id, holdingTotem);
                  if (previouslyHad && !holdingTotem && p.hurtTime > 0 && p.getAbsorptionAmount() > 0.0F) {
                     this.recordPop(p);
                  }
               }
            }
         }
      }
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null) {
         return;
      }
      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      Camera camera = mc.gameRenderer.getCamera();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      this.camBasis.update(camera);
      int col = this.color.getEffectiveColor();
      int col2 = Render3DUtil.brighten(col, 0.5F);
      long now = System.currentTimeMillis();

      for (int i = this.ghosts.size() - 1; i >= 0; i--) {
         PopGhost g = this.ghosts.get(i);
         if ((float)(now - g.startMs) / g.durationMs >= 1.0F) {
            this.ghosts.remove(i);
         }
      }

      // Pass 1: Anatomical 3D player spirit silhouette (legs, torso, arms, head) + expanding rings
      for (PopGhost g : this.ghosts) {
         float prog = (float)(now - g.startMs) / g.durationMs;
         float fade = 1.0F - prog;
         float ease = 1.0F - fade * fade;
         double lift = this.riseUp.isEnabled() ? ease * 1.25 : 0.0;
         double y0 = g.y + lift;

         int fillCol = Render3DUtil.withAlpha(col, fade * 0.26F);
         int lineCol = Render3DUtil.withAlpha(col2, fade * 0.92F);

         double yawRad = Math.toRadians(g.yaw);
         double rx = -Math.cos(yawRad);
         double rz = -Math.sin(yawRad);

         // Legs
         drawPartBox(matrices, consumers, camPos, g.x - rx * 0.12, y0, g.z - rz * 0.12, 0.11, 0.72, fillCol, lineCol);
         drawPartBox(matrices, consumers, camPos, g.x + rx * 0.12, y0, g.z + rz * 0.12, 0.11, 0.72, fillCol, lineCol);
         // Torso
         drawPartBox(matrices, consumers, camPos, g.x, y0 + 0.72, g.z, 0.24, 0.68, fillCol, lineCol);
         // Arms
         drawPartBox(matrices, consumers, camPos, g.x - rx * 0.34, y0 + 0.74, g.z - rz * 0.34, 0.1, 0.64, fillCol, lineCol);
         drawPartBox(matrices, consumers, camPos, g.x + rx * 0.34, y0 + 0.74, g.z + rz * 0.34, 0.1, 0.64, fillCol, lineCol);
         // Head
         drawPartBox(matrices, consumers, camPos, g.x, y0 + 1.4, g.z, 0.22, 0.44, fillCol, lineCol);

         // Twin expanding spirit rings
         Render3DUtil.drawGradientPolygonRing(
            matrices, consumers, camPos, g.x, g.y + 0.08 + lift * 0.35, g.z,
            0.42F + ease * 1.55F, 0.065F * fade, 32, prog * 3.4F, col, col2, fade * 0.9F
         );
         Render3DUtil.drawPolygonRing(
            matrices, consumers, camPos, g.x, g.y + 0.28 + lift * 0.65, g.z,
            0.3F + ease * 1.1F, 0.04F * fade, 24, -prog * 4.2F, ThemeManager.INSTANCE.lerpColor(col, 0xFF56F0B5, 0.45F), fade * 0.65F, true
         );
      }

      // Pass 2: Floating golden/accent spirit stars & aura halo via TargetEspAtlas
      if (!this.ghosts.isEmpty()) {
         VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, false);
         if (spriteVc != null) {
            Entry entry = matrices.peek();
            for (PopGhost g : this.ghosts) {
               float prog = (float)(now - g.startMs) / g.durationMs;
               float fade = 1.0F - prog;
               float ease = 1.0F - fade * fade;
               double lift = this.riseUp.isEnabled() ? ease * 1.25 : 0.0;
               float cx = (float)(g.x - camPos.x);
               float cy = (float)(g.y + lift + g.height * 0.55 - camPos.y);
               float cz = (float)(g.z - camPos.z);
               TargetEspAtlas.emitGlowOrb(spriteVc, entry, this.camBasis, cx, cy, cz, 1.15F * fade, col, fade * 0.42F);
               for (int k = 0; k < 8; k++) {
                  double a = prog * 4.2 + (Math.PI * 2) * k / 8.0;
                  float r = 0.42F + ease * 0.65F;
                  float py = (float)(g.y + 0.25 + lift + prog * 1.3 + (k % 3) * 0.28 - camPos.y);
                  int sc = k % 2 == 0 ? col2 : 0xFF88FFC4;
                  TargetEspAtlas.emitStarFlare(spriteVc, entry, this.camBasis, cx + (float)Math.cos(a) * r, py, cz + (float)Math.sin(a) * r, 0.22F * fade, prog * 5.0F + k, sc, fade * 0.92F);
               }
            }
         }
      }

      if (this.showCounter.isEnabled() && !this.popCounts.isEmpty()) {
         float tickDelta = Render3DUtil.getTickDelta();
         for (Int2IntMap.Entry e : this.popCounts.int2IntEntrySet()) {
            if (mc.world.getEntityById(e.getIntKey()) instanceof PlayerEntity p && p != mc.player && p.isAlive()) {
               Vec3d pos = Render3DUtil.lerpPos(p, tickDelta);
               Render3DUtil.drawBillboardText(
                  matrices, consumers, camera, camPos, pos.x, pos.y + p.getHeight() + 0.55, pos.z, "Totems: -" + e.getIntValue(), col, 0.022F
               );
            }
         }
      }
   }

   private static void drawPartBox(
      MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos,
      double cx, double minY, double cz, double halfW, double h, int fillCol, int lineCol
   ) {
      Render3DUtil.drawOutlinedBoxCoords(
         matrices, consumers, camPos, cx - halfW, minY, cz - halfW, cx + halfW, minY + h, cz + halfW, fillCol, lineCol, 1.7F
      );
   }

   private static final class PopGhost {
      final double x;
      final double y;
      final double z;
      final float width;
      final float height;
      final float yaw;
      final long startMs;
      final float durationMs;

      PopGhost(double x, double y, double z, float width, float height, float yaw, float durationSec) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.width = width;
         this.height = height;
         this.yaw = yaw;
         this.startMs = System.currentTimeMillis();
         this.durationMs = durationSec * 1000.0F;
      }
   }
}
