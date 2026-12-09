package dev.frostvisuals.modules.cosmetics;

import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DShapes;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.math.Vec3d;

public class OrbitPetModule extends Module {
   public final ModeSetting petType = this.addSetting(
      new ModeSetting("Pet Style", "3D companion geometry", "Crystal", List.of("Crystal", "Snowflake", "Mini Ghost", "Cyber Cube"))
   );
   public final NumberSetting size = this.addSetting(new NumberSetting("Scale", "Pet size multiplier", 1.0, 0.5, 1.8, 0.05, "x"));
   public final NumberSetting orbitSpeed = this.addSetting(new NumberSetting("Speed", "Orbit and spin speed", 1.0, 0.2, 2.5, 0.1, "x"));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Pet glow color", -9505281, true));
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();
   private final float[] scratchCx = new float[4];
   private final float[] scratchCz = new float[4];
   private float hitFlash = 0.0F;
   private long lastNs = System.nanoTime();

   public OrbitPetModule() {
      super("Orbit Pet", "Glowing 3D crystal/snowflake/ghost companion with plasma tail orbiting you", Category.COSMETICS, false);
      TargetTracker.INSTANCE.addHitListener((entity, crit) -> {
         if (this.isEnabled()) {
            this.hitFlash = crit ? 1.2F : 0.85F;
         }
      });
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || mc.world == null || mc.options.getPerspective().isFirstPerson()) {
         return;
      }
      long now = System.nanoTime();
      float dt = Math.min(0.05F, Math.max(0.001F, (float)(now - this.lastNs) / 1.0E9F));
      this.lastNs = now;
      this.hitFlash = Math.max(0.0F, this.hitFlash - dt * 3.0F);
      float tickDelta = Render3DUtil.getTickDelta();
      Vec3d pos = Render3DUtil.lerpPos(mc.player, tickDelta);
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      Camera camera = mc.gameRenderer.getCamera();
      this.camBasis.update(camera);
      double t = System.currentTimeMillis() % 1000000L / 1000.0 * this.orbitSpeed.getValue();
      double orbR = 0.78;
      float px = (float)(pos.x + Math.cos(t * 1.45) * orbR - camPos.x);
      float py = (float)(pos.y + mc.player.getHeight() * 0.84 + Math.sin(t * 2.9) * 0.14 - camPos.y);
      float pz = (float)(pos.z + Math.sin(t * 1.45) * orbR - camPos.z);
      float s = 0.16F * this.size.getFloat() * (1.0F + this.hitFlash * 0.35F);
      int baseCol = this.color.getEffectiveColor();
      int secCol = this.color.isSyncTheme() ? ThemeManager.INSTANCE.getSecondaryAccentColor() : Render3DUtil.shiftHue(baseCol, 0.14F);
      int col = this.hitFlash > 0.05F ? Render3DUtil.brighten(baseCol, Math.min(0.75F, this.hitFlash * 0.6F)) : baseCol;
      VertexConsumerProvider consumers = ctx.consumers();
      Entry entry = ctx.matrices().peek();
      float rot = (float)(t * 2.6);
      String style = this.petType.getValue();

      // Pass 1: 3D wireframe geometry + rotating mini-halo
      if (!"Mini Ghost".equals(style) && !"Snowflake".equals(style)) {
         VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
         Render3DUtil.markDrewLightning();
         float[] cx = this.scratchCx;
         float[] cz = this.scratchCz;
         for (int i = 0; i < 4; i++) {
            float a = rot + i * (float)(Math.PI / 2);
            cx[i] = px + (float)Math.cos(a) * s;
            cz[i] = pz + (float)Math.sin(a) * s;
         }
         if ("Cyber Cube".equals(style)) {
            for (int i = 0; i < 4; i++) {
               int n = i + 1 & 3;
               Render3DShapes.emitGlowBeam(vc, entry, cx[i], py + s, cz[i], cx[n], py + s, cz[n], 0.016F, col, 0.95F);
               Render3DShapes.emitGlowBeam(vc, entry, cx[i], py - s, cz[i], cx[n], py - s, cz[n], 0.016F, secCol, 0.95F);
               Render3DShapes.emitGlowBeam(vc, entry, cx[i], py - s, cz[i], cx[i], py + s, cz[i], 0.016F, col, 0.95F);
            }
         } else {
            for (int i = 0; i < 4; i++) {
               int n = i + 1 & 3;
               Render3DShapes.emitGlowBeam(vc, entry, px, py + s * 1.48F, pz, cx[i], py, cz[i], 0.018F, col, 0.96F);
               Render3DShapes.emitGlowBeam(vc, entry, px, py - s * 1.48F, pz, cx[i], py, cz[i], 0.018F, secCol, 0.96F);
               Render3DShapes.emitGlowBeam(vc, entry, cx[i], py, cz[i], cx[n], py, cz[n], 0.018F, -1, 0.9F);
            }
         }
      }

      // Pass 2: Smooth orbiting plasma tail + HD core sprite
      VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, false);
      if (spriteVc != null) {
         for (int k = 1; k <= 10; k++) {
            float frac = 1.0F - k / 11.0F;
            double lt = t - k * 0.045;
            float tx = (float)(pos.x + Math.cos(lt * 1.45) * orbR - camPos.x);
            float ty = (float)(pos.y + mc.player.getHeight() * 0.84 + Math.sin(lt * 2.9) * 0.14 - camPos.y);
            float tz = (float)(pos.z + Math.sin(lt * 1.45) * orbR - camPos.z);
            int tc = ThemeManager.INSTANCE.lerpColor(secCol, col, frac);
            TargetEspAtlas.emitGlowOrb(spriteVc, entry, this.camBasis, tx, ty, tz, s * (0.45F + 0.95F * frac), tc, frac * frac * 0.65F);
         }

         TargetEspAtlas.emitGlowOrb(spriteVc, entry, this.camBasis, px, py, pz, s * 2.5F, col, 0.42F + this.hitFlash * 0.25F);
         if ("Snowflake".equals(style)) {
            TargetEspAtlas.emitSnowflake(spriteVc, entry, this.camBasis, px, py, pz, s * 1.7F, rot * 0.75F, Render3DUtil.brighten(col, 0.55F), 0.98F);
         } else if ("Mini Ghost".equals(style)) {
            TargetEspAtlas.emitWisp(spriteVc, entry, this.camBasis, px, py, pz, s * 1.55F, Render3DUtil.brighten(col, 0.6F), 0.98F);
            TargetEspAtlas.emitStarFlare(spriteVc, entry, this.camBasis, px, py, pz, s * 1.25F, rot, 0xFFFFFFFF, 0.72F);
         } else {
            TargetEspAtlas.emitWisp(spriteVc, entry, this.camBasis, px, py, pz, s * 0.85F, Render3DUtil.brighten(col, 0.65F), 0.9F);
         }
      }
   }
}
