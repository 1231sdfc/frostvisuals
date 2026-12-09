package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.RenderHooks;
import dev.frostvisuals.core.TargetTracker;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DUtil;
import dev.frostvisuals.render.TargetEspAtlas;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class TargetEspModule extends Module {
   private static final int HURT_CRIMSON = 0xFFFF2438;

   public final ModeSetting mode = this.addSetting(
      new ModeSetting(
         "Mode",
         "Target visual geometry & particle style",
         "Square",
         List.of("Square", "Ghosts", "Marker", "Quad", "Jello", "Souls", "Bloom", "Spiral", "Vortex", "Chains", "Box")
      )
         .addAlias("Ring", "Jello")
         .addAlias("Crown", "Ghosts")
         .addAlias("Rhombus", "Square")
         .addAlias("Runes", "Jello")
         .addAlias("Pentagram", "Quad")
   );
   public final ModeSetting colorMode = this.addSetting(
      new ModeSetting("Color Mode", "Dynamic coloring mode", "Theme", List.of("Theme", "Health", "Rainbow", "Dual"))
   );
   public final NumberSetting range = this.addSetting(new NumberSetting("Range", "Maximum target distance", 4.5, 2.0, 12.0, 0.5));
   public final NumberSetting speed = this.addSetting(new NumberSetting("Speed", "Animation & rotation speed", 1.0, 0.2, 3.0, 0.1, "x"));
   public final NumberSetting scale = this.addSetting(new NumberSetting("Scale", "Radius and effect scale", 1.0, 0.5, 2.0, 0.05, "x"));
   public final NumberSetting volumeDepth = this.addSetting(
      new NumberSetting("3D Volume", "Volumetric 3D depth, layered shells & glow spread", 1.35, 0.5, 2.5, 0.05, "x")
   );
   public final NumberSetting thickness = this.addSetting(new NumberSetting("Thickness", "Ring, beam, and ribbon thickness", 1.2, 0.5, 2.5, 0.05, "x"));
   public final NumberSetting density = this.addSetting(
      new NumberSetting("Density", "Element count (ghosts, souls, rings, vortex arms, orbiters)", 4.0, 2.0, 8.0, 1.0)
   );
   public final NumberSetting heightOffset = this.addSetting(new NumberSetting("Height Offset", "Vertical offset of the Target ESP", 0.0, -0.5, 0.8, 0.05));
   public final NumberSetting glowIntensity = this.addSetting(new NumberSetting("Glow Intensity", "Bloom and alpha intensity", 90.0, 10.0, 100.0, 5.0, "%"));
   public final BooleanSetting hurtColor = this.addSetting(
      new BooleanSetting("Hurt Color", "Tints Target ESP crimson red when the target takes damage", true)
   );
   public final BooleanSetting throughWalls = this.addSetting(
      new BooleanSetting("Through Walls", "Renders Target ESP visible through walls", false)
   );
   public final BooleanSetting bloom = this.addSetting(new BooleanSetting("Bloom Aura", "Adds soft radial glow bloom around the target", true));
   public final NumberSetting bloomPower = this.addSetting(new NumberSetting("Bloom Power", "Soft bloom aura strength", 70.0, 0.0, 100.0, 5.0, "%"));
   public final BooleanSetting pulseWave = this.addSetting(new BooleanSetting("Pulse Wave", "Expanding volumetric energy wave around the target", false));
   public final BooleanSetting hitPulse = this.addSetting(new BooleanSetting("Hit Pulse", "Pulses size, brightness and spin on landing a hit", true));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Effect color (syncs with theme accent)", -9505281, true));

   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();
   private LivingEntity renderTarget;
   private float fadeAlpha = 0.0F;
   private float hitFlash = 0.0F;
   private float hurtBlend = 0.0F;
   private float hitSpinVel = 0.0F;
   private float hitSpinAngle = 0.0F;
   private boolean hasSmoothPos = false;
   private double smoothX = 0.0;
   private double smoothY = 0.0;
   private double smoothZ = 0.0;
   private double animTime = 0.0;
   private long lastFrameNs = System.nanoTime();
   private long lastVisCheckMs = 0L;
   private int lastVisTargetId = -1;
   private boolean cachedTargetVisible = true;
   private final TargetEspOrbitalRenderers.ColorResolver cachedColorResolver = this::resolveElementColor;
   private TargetEspOrbitalRenderers.EspStyle cachedStyle;
   private float lastStyleDepth = -1.0F;
   private float lastStyleThick = -1.0F;
   private int lastStyleDensity = -1;
   private boolean lastStylePulse = false;
   private boolean lastStyleWalls = false;
   private boolean lastStyleOnTop = false;
   private boolean lastStyleLow = false;

   public TargetEspModule() {
      super("Target ESP", "CIS-grade 3D target indicators with unified Ghosts plasma rendering (11 styles)", Category.VISUALS, true);
      this.bloomPower.setVisibility(() -> this.bloom.isEnabled() || "Bloom".equalsIgnoreCase(this.mode.getValue()));
      this.color.setVisibility(() -> !"Rainbow".equalsIgnoreCase(this.colorMode.getValue()) && !"Health".equalsIgnoreCase(this.colorMode.getValue()));
      TargetTracker.INSTANCE.addHitListener((entity, crit) -> {
         if (this.isEnabled() && entity != null) {
            if (entity == this.renderTarget || entity == TargetTracker.INSTANCE.getCurrentTarget(this.range.getValue())) {
               this.hitFlash = crit ? 1.25F : 1.0F;
               if (this.hitPulse.isEnabled()) {
                  this.hitSpinVel = Math.min(14.0F, this.hitSpinVel + (crit ? 7.8F : 5.2F));
               }
            }
         }
      });
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || mc.world == null) {
         return;
      }

      long nowNs = System.nanoTime();
      float dt = Math.min(0.1F, Math.max(0.001F, (float)(nowNs - this.lastFrameNs) / 1.0E9F));
      this.lastFrameNs = nowNs;
      this.hitFlash = Math.max(0.0F, this.hitFlash - dt * 3.4F);

      if (this.hitSpinVel > 0.01F) {
         this.hitSpinAngle += this.hitSpinVel * dt;
         this.hitSpinVel *= (float)Math.exp(-dt * 6.5);
      } else {
         this.hitSpinVel = 0.0F;
      }

      LivingEntity tracked = TargetTracker.INSTANCE.getCurrentTarget(this.range.getValue());
      boolean acquiring;
      if (tracked != null && tracked != mc.player && tracked.isAlive() && !tracked.isRemoved()) {
         if (this.renderTarget == null) {
            this.hasSmoothPos = false;
         }
         this.renderTarget = tracked;
         this.fadeAlpha = Math.min(1.0F, this.fadeAlpha + dt * 7.5F);
         acquiring = true;
      } else {
         acquiring = false;
         this.fadeAlpha = Math.max(0.0F, this.fadeAlpha - dt * 5.8F);
         if (this.fadeAlpha <= 0.005F || this.renderTarget == null || this.renderTarget.isRemoved()) {
            this.renderTarget = null;
            this.hasSmoothPos = false;
            this.hurtBlend = 0.0F;
            this.lastVisTargetId = -1;
            return;
         }
      }

      float hurtGoal = 0.0F;
      if (this.hurtColor.isEnabled() && this.renderTarget != null) {
         float ht = Math.max(0.0F, Math.min(1.0F, this.renderTarget.hurtTime / 10.0F));
         hurtGoal = Math.max(ht, Math.min(1.0F, this.hitFlash * 0.85F));
      }
      float hurtRate = hurtGoal > this.hurtBlend ? 22.0F : 9.5F;
      this.hurtBlend += (hurtGoal - this.hurtBlend) * Math.min(1.0F, dt * hurtRate);
      if (this.hurtBlend < 0.004F) {
         this.hurtBlend = 0.0F;
      }

      float popScale = acquiring ? easeOutBackScale(this.fadeAlpha) : (0.55F + 0.45F * this.fadeAlpha * this.fadeAlpha);
      float pulseFactor = this.hitPulse.isEnabled() ? this.hitFlash : 0.0F;
      float tickDelta = Render3DUtil.getTickDelta();
      Vec3d rawPos = Render3DUtil.lerpPos(this.renderTarget, tickDelta);
      double goalX = rawPos.x;
      double goalY = rawPos.y + this.heightOffset.getValue();
      double goalZ = rawPos.z;
      if (!this.hasSmoothPos) {
         this.smoothX = goalX;
         this.smoothY = goalY;
         this.smoothZ = goalZ;
         this.hasSmoothPos = true;
      } else {
         double dx = goalX - this.smoothX;
         double dy = goalY - this.smoothY;
         double dz = goalZ - this.smoothZ;
         if (dx * dx + dy * dy + dz * dz > 36.0) {
            this.smoothX = goalX;
            this.smoothY = goalY;
            this.smoothZ = goalZ;
         } else {
            double follow = 1.0 - Math.exp(-dt * 24.0);
            this.smoothX += dx * follow;
            this.smoothY += dy * follow;
            this.smoothZ += dz * follow;
         }
      }

      float width = this.renderTarget.getWidth();
      float height = this.renderTarget.getHeight();
      float scaleVal = this.scale.getFloat() * popScale;
      float baseRadius = Math.max(0.55F, width * 0.85F) * scaleVal * (1.0F + pulseFactor * 0.16F);
      float intensity = Math.min(1.25F, this.glowIntensity.getFloat() / 100.0F * this.fadeAlpha * (1.0F + pulseFactor * 0.22F));
      this.animTime += dt * this.speed.getValue();
      if (this.animTime > 100000.0) {
         this.animTime -= 100000.0;
      }

      double timeSec = this.animTime;
      double spinTime = timeSec + this.hitSpinAngle * 0.35;
      MatrixStack matrices = ctx.matrices();
      VertexConsumerProvider consumers = ctx.consumers();
      Camera camera = mc.gameRenderer.getCamera();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      float bx = (float)(this.smoothX - camPos.x);
      float byBase = (float)(this.smoothY - camPos.y);
      float bz = (float)(this.smoothZ - camPos.z);
      float distSq = bx * bx + byBase * byBase + bz * bz;

      String selectedMode = this.mode.getValue();
      boolean isReticleMode = "Square".equalsIgnoreCase(selectedMode)
         || "Marker".equalsIgnoreCase(selectedMode)
         || "Quad".equalsIgnoreCase(selectedMode);

      boolean tw = this.throughWalls.isEnabled();
      boolean markerOnTop = tw;
      if (isReticleMode && !tw) {
         markerOnTop = this.isTargetVisibleFromCamera(mc, camPos, this.smoothX, this.smoothY, this.smoothZ, height);
      }

      boolean lowDetail = RenderHooks.optimizerLowFpsActive || distSq > 196.0F;
      float vd = this.volumeDepth.getFloat();
      float th = this.thickness.getFloat();
      int dn = this.density.getInt();
      boolean pw = this.pulseWave.isEnabled();
      if (this.cachedStyle == null
         || vd != this.lastStyleDepth
         || th != this.lastStyleThick
         || dn != this.lastStyleDensity
         || pw != this.lastStylePulse
         || tw != this.lastStyleWalls
         || markerOnTop != this.lastStyleOnTop
         || lowDetail != this.lastStyleLow) {
         this.lastStyleDepth = vd;
         this.lastStyleThick = th;
         this.lastStyleDensity = dn;
         this.lastStylePulse = pw;
         this.lastStyleWalls = tw;
         this.lastStyleOnTop = markerOnTop;
         this.lastStyleLow = lowDetail;
         this.cachedStyle = new TargetEspOrbitalRenderers.EspStyle(vd, th, dn, pw, tw, markerOnTop, lowDetail);
      }

      TargetEspOrbitalRenderers.EspStyle style = this.cachedStyle;
      TargetEspOrbitalRenderers.ColorResolver colors = this.cachedColorResolver;
      float bPowSetting = this.bloomPower.getFloat() / 100.0F;

      this.camBasis.update(camera);
      Entry entry = matrices.peek();

      if ("Square".equalsIgnoreCase(selectedMode)) {
         TargetEspSigilRenderers.renderSquare(
            consumers, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, timeSec, pulseFactor, this.hitSpinAngle, style, colors
         );
         float bPow = this.bloom.isEnabled() ? bPowSetting * 0.55F : 0.0F;
         if (bPow > 0.02F || pw) {
            VertexConsumer overlayVc = TargetEspAtlas.getBuffer(consumers, tw);
            TargetEspBloomRenderer.renderOverlayBloomAndVolume(
               overlayVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, timeSec, pulseFactor, bPow, style, colors
            );
         }
         return;
      }

      boolean spriteSeeThrough = isReticleMode ? markerOnTop : tw;
      VertexConsumer spriteVc = TargetEspAtlas.getBuffer(consumers, spriteSeeThrough);
      if (spriteVc == null) {
         return;
      }

      switch (selectedMode) {
         case "Ghosts":
            TargetEspOrbitalRenderers.renderGhosts(
               spriteVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, spinTime, pulseFactor, style, colors
            );
            break;
         case "Marker":
            TargetEspSigilRenderers.renderMarker(
               spriteVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, timeSec, pulseFactor, this.hitSpinAngle, style, colors
            );
            break;
         case "Quad":
            TargetEspSigilRenderers.renderQuad(
               spriteVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, timeSec, pulseFactor, this.hitSpinAngle, style, colors
            );
            break;
         case "Jello":
            TargetEspOrbitalRenderers.renderJello(
               spriteVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, spinTime, pulseFactor, style, colors
            );
            break;
         case "Souls":
            TargetEspOrbitalRenderers.renderSouls(
               spriteVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, spinTime, pulseFactor, style, colors
            );
            break;
         case "Bloom":
            TargetEspBloomRenderer.renderBloomMode(
               spriteVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, spinTime, pulseFactor, bPowSetting, style, colors
            );
            break;
         case "Spiral":
            TargetEspOrbitalRenderers.renderSpiral(
               spriteVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, spinTime, pulseFactor, style, colors
            );
            break;
         case "Vortex":
            TargetEspOrbitalRenderers.renderVortex(
               spriteVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, spinTime, pulseFactor, style, colors
            );
            break;
         case "Chains":
            TargetEspOrbitalRenderers.renderChains(
               spriteVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, spinTime, pulseFactor, style, colors
            );
            break;
         case "Box":
            TargetEspSigilRenderers.renderBox(
               spriteVc, entry, this.camBasis, bx, byBase, bz, width, height, scaleVal, intensity, spinTime, pulseFactor, style, colors
            );
            break;
         default:
            TargetEspOrbitalRenderers.renderGhosts(
               spriteVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, spinTime, pulseFactor, style, colors
            );
      }

      if (!"Bloom".equalsIgnoreCase(selectedMode)) {
         float bPow = this.bloom.isEnabled() ? bPowSetting : 0.0F;
         if (isReticleMode) {
            bPow *= 0.55F;
         }
         if (bPow > 0.02F || pw) {
            // Reuse the already-open spriteVc for zero extra draw calls when depth mode matches
            VertexConsumer overlayVc = spriteSeeThrough == tw ? spriteVc : TargetEspAtlas.getBuffer(consumers, tw);
            TargetEspBloomRenderer.renderOverlayBloomAndVolume(
               overlayVc, entry, this.camBasis, bx, byBase, bz, baseRadius, height, scaleVal, intensity, timeSec, pulseFactor, bPow, style, colors
            );
         }
      }
   }

   private boolean isTargetVisibleFromCamera(MinecraftClient mc, Vec3d camPos, double tx, double ty, double tz, float height) {
      long now = System.currentTimeMillis();
      int tid = this.renderTarget != null ? this.renderTarget.getId() : -1;
      if (tid == this.lastVisTargetId && now - this.lastVisCheckMs < 50L) {
         return this.cachedTargetVisible;
      }
      this.lastVisTargetId = tid;
      this.lastVisCheckMs = now;

      BlockHitResult midHit = mc.world.raycast(
         new RaycastContext(camPos, new Vec3d(tx, ty + height * 0.52, tz), ShapeType.VISUAL, FluidHandling.NONE, mc.player)
      );
      if (midHit.getType() == Type.MISS) {
         this.cachedTargetVisible = true;
         return true;
      }

      BlockHitResult upperHit = mc.world.raycast(
         new RaycastContext(camPos, new Vec3d(tx, ty + height * 0.85, tz), ShapeType.VISUAL, FluidHandling.NONE, mc.player)
      );
      this.cachedTargetVisible = upperHit.getType() == Type.MISS;
      return this.cachedTargetVisible;
   }

   private static float easeOutBackScale(float t) {
      float clamped = Math.max(0.0F, Math.min(1.0F, t));
      float c1 = 1.45F;
      float c3 = c1 + 1.0F;
      float u = clamped - 1.0F;
      float eased = 1.0F + c3 * u * u * u + c1 * u * u;
      return 0.45F + 0.55F * eased;
   }

   private int resolveElementColor(double timeSec, float phaseOffset, float pulseFactor) {
      int base = this.color.getEffectiveColor();
      String cm = this.colorMode.getValue();
      int chosen;
      if ("Health".equalsIgnoreCase(cm) && this.renderTarget != null) {
         float hp = this.renderTarget.getHealth() + this.renderTarget.getAbsorptionAmount();
         float maxHp = Math.max(1.0F, this.renderTarget.getMaxHealth());
         float frac = Math.max(0.0F, Math.min(1.0F, hp / maxHp));
         chosen = frac > 0.5F
            ? ThemeManager.INSTANCE.lerpColor(-14267, -11731045, (frac - 0.5F) * 2.0F)
            : ThemeManager.INSTANCE.lerpColor(-49067, -14267, frac * 2.0F);
      } else if ("Rainbow".equalsIgnoreCase(cm)) {
         chosen = Render3DUtil.rainbow((float)(timeSec * 0.22) + phaseOffset, 1.0F);
      } else if ("Dual".equalsIgnoreCase(cm)) {
         int secondary = Render3DUtil.shiftHue(base, 0.16F);
         float blend = 0.5F + 0.5F * (float)Math.sin(timeSec * 2.2 + phaseOffset * Math.PI * 2.0);
         chosen = ThemeManager.INSTANCE.lerpColor(base, secondary, blend);
      } else {
         int secondary = this.color.isSyncTheme()
            ? ThemeManager.INSTANCE.getSecondaryAccentColor()
            : Render3DUtil.shiftHue(base, 0.12F);
         float blend = 0.5F + 0.5F * (float)Math.sin(timeSec * 1.85 + phaseOffset * Math.PI * 2.0);
         chosen = ThemeManager.INSTANCE.lerpColor(base, secondary, blend * 0.85F);
      }

      if (this.hurtBlend > 0.01F) {
         chosen = ThemeManager.INSTANCE.lerpColor(chosen, HURT_CRIMSON, Math.min(0.92F, this.hurtBlend * 0.92F));
      }

      return pulseFactor > 0.01F ? Render3DUtil.brighten(chosen, Math.min(0.55F, pulseFactor * 0.36F)) : chosen;
   }
}
