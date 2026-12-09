package dev.frostvisuals.modules.cosmetics;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import dev.frostvisuals.core.ActionSetting;
import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.FriendsManager;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.core.StringSetting;
import dev.frostvisuals.core.ThemeManager;
import dev.frostvisuals.render.Render3DShapes;
import dev.frostvisuals.render.Render3DUtil;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class CapeModule extends Module {
   private static final Identifier CUSTOM_CAPE_TEX_ID = Identifier.of("frostvisuals", "custom_cape_hd");
   private static RenderPipeline capePipeline;
   private static RenderLayer capeLayer;
   private static volatile boolean textureInvalidated = false;

   public final ModeSetting style = this.addSetting(
      new ModeSetting("Style", "Cape visual pattern or HD custom PNG/JPG/GIF image", "Frost", List.of("Frost", "Galaxy", "Sakura", "Custom Image"))
   );
   public final StringSetting imageFile = this.addSetting(new StringSetting("Cape Image", "Local PNG/JPG/GIF image for HD Custom Cape", ""));
   public final ActionSetting browseBtn = this.addSetting(new ActionSetting("Choose Cape", "Browse Image (PNG/JPG/GIF)...", this::browseImage));
   public final NumberSetting waveAmount = this.addSetting(new NumberSetting("Wave Physics", "Cloth wave ripple intensity", 1.0, 0.2, 2.2, 0.1, "x"));
   public final BooleanSetting glowRim = this.addSetting(new BooleanSetting("Glow Trim", "Luminous accent edge around the cape", true));
   public final BooleanSetting showOnFriends = this.addSetting(new BooleanSetting("Show on Friends", "Also renders this cape on players in your Friends list", false));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Cape accent color", -9505281, true));

   private static final int GRID_X = 8;
   private static final int GRID_Y = 14;
   private final float[][] vx = new float[15][9];
   private final float[][] vy = new float[15][9];
   private final float[][] vz = new float[15][9];

   private NativeImageBackedTexture dynamicTex = null;
   private final List<GifFrame> gifFrames = new ArrayList<>();
   private int currentGifFrame = 0;
   private long lastGifStepMs = 0L;
   private boolean hdTextureReady = false;
   private String loadedPath = "";

   public CapeModule() {
      super("Cape", "Flowing 3D cloth-physics cape with HD PNG/GIF support, friends & glowing trim", Category.COSMETICS, false);
   }

   public static RenderLayer getTexturedCapeLayer() {
      return capeLayer;
   }

   public static void invalidateTexture() {
      textureInvalidated = true;
   }

   private static boolean ensurePipeline() {
      try {
         if (capePipeline == null) {
            capePipeline = RenderPipelines.register(
               RenderPipeline.builder(RenderPipelines.POSITION_TEX_COLOR_SNIPPET)
                  .withLocation(Identifier.of("frostvisuals", "pipeline/custom_cape_hd"))
                  .withBlend(BlendFunction.TRANSLUCENT)
                  .withCull(false)
                  .withDepthWrite(true)
                  .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                  .build()
            );
         }
         if (capeLayer == null) {
            capeLayer = RenderLayer.of(
               "frost_custom_cape_hd",
               RenderSetup.builder(capePipeline).texture("Sampler0", CUSTOM_CAPE_TEX_ID).translucent().build()
            );
         }
         return true;
      } catch (Throwable t) {
         return false;
      }
   }

   private void browseImage() {
      Thread t = new Thread(
         () -> {
            try {
               ProcessBuilder pb = new ProcessBuilder(
                  "powershell.exe",
                  "-NoProfile",
                  "-STA",
                  "-Command",
                  "Add-Type -AssemblyName System.Windows.Forms; $d = New-Object System.Windows.Forms.OpenFileDialog; $d.Filter = 'Images (*.png;*.jpg;*.jpeg;*.gif)|*.png;*.jpg;*.jpeg;*.gif'; if ($d.ShowDialog() -eq 'OK') { Write-Output $d.FileName }"
               );
               Process p = pb.start();
               String out = new String(p.getInputStream().readAllBytes()).trim();
               p.waitFor();
               if (!out.isEmpty()) {
                  MinecraftClient mc = MinecraftClient.getInstance();
                  if (mc != null) {
                     mc.execute(() -> {
                        this.imageFile.setValue(out);
                        this.style.setValue("Custom Image");
                        this.loadHdMedia(out);
                     });
                  }
               }
            } catch (Throwable ignored) {
            }
         },
         "FrostVisuals-CapePicker"
      );
      t.setDaemon(true);
      t.start();
   }

   private void loadHdMedia(String path) {
      this.hdTextureReady = false;
      this.gifFrames.clear();
      this.currentGifFrame = 0;
      this.loadedPath = path != null ? path : "";
      if (path == null || path.isBlank()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc == null || mc.getTextureManager() == null || !ensurePipeline()) {
         return;
      }

      File file = new File(path);
      if (!file.exists() || !file.isFile()) {
         return;
      }

      try {
         String lower = path.toLowerCase(Locale.ROOT);
         if (lower.endsWith(".gif")) {
            this.loadGifFrames(file);
            if (!this.gifFrames.isEmpty()) {
               this.uploadImage(mc, this.gifFrames.get(0).image);
               this.lastGifStepMs = System.currentTimeMillis();
               this.hdTextureReady = true;
               return;
            }
         }
         BufferedImage img = ImageIO.read(file);
         if (img != null) {
            BufferedImage scaled = resizeIfHuge(img, 256, 512);
            this.uploadImage(mc, scaled);
            this.hdTextureReady = true;
         }
      } catch (Throwable ignored) {
         this.hdTextureReady = false;
      }
   }

   private void loadGifFrames(File file) {
      try (ImageInputStream iis = ImageIO.createImageInputStream(file)) {
         Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
         if (!readers.hasNext()) {
            return;
         }
         ImageReader reader = readers.next();
         try {
            reader.setInput(iis, false);
            int num = Math.min(reader.getNumImages(true), 64);
            if (num <= 0) {
               return;
            }
            BufferedImage master = null;
            Graphics2D g = null;
            for (int i = 0; i < num; i++) {
               BufferedImage frame = reader.read(i);
               if (frame == null) {
                  continue;
               }
               int delayMs = 80;
               int ox = 0;
               int oy = 0;
               try {
                  IIOMetadata meta = reader.getImageMetadata(i);
                  if (meta != null) {
                     Node root = meta.getAsTree("javax_imageio_gif_image_1.0");
                     NodeList children = root.getChildNodes();
                     for (int c = 0; c < children.getLength(); c++) {
                        Node n = children.item(c);
                        if ("GraphicControlExtension".equals(n.getNodeName()) && n.getAttributes() != null) {
                           Node dt = n.getAttributes().getNamedItem("delayTime");
                           if (dt != null) {
                              int d = Integer.parseInt(dt.getNodeValue()) * 10;
                              delayMs = Math.max(25, Math.min(2000, d > 0 ? d : 80));
                           }
                        } else if ("ImageDescriptor".equals(n.getNodeName()) && n.getAttributes() != null) {
                           NamedNodeMap attrs = n.getAttributes();
                           Node lx = attrs.getNamedItem("imageLeftPosition");
                           Node ty = attrs.getNamedItem("imageTopPosition");
                           if (lx != null) {
                              ox = Integer.parseInt(lx.getNodeValue());
                           }
                           if (ty != null) {
                              oy = Integer.parseInt(ty.getNodeValue());
                           }
                        }
                     }
                  }
               } catch (Throwable ignored) {
               }

               if (master == null) {
                  master = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_ARGB);
                  g = master.createGraphics();
               }
               g.drawImage(frame, ox, oy, null);
               BufferedImage copy = resizeIfHuge(master, 160, 256);
               this.gifFrames.add(new GifFrame(copy, delayMs));
            }
            if (g != null) {
               g.dispose();
            }
         } finally {
            reader.dispose();
         }
      } catch (Throwable ignored) {
      }
   }

   private static BufferedImage resizeIfHuge(BufferedImage src, int maxW, int maxH) {
      int w = src.getWidth();
      int h = src.getHeight();
      if (w <= maxW && h <= maxH && src.getType() == BufferedImage.TYPE_INT_ARGB) {
         BufferedImage copy = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
         Graphics2D g = copy.createGraphics();
         g.drawImage(src, 0, 0, null);
         g.dispose();
         return copy;
      }
      double scale = Math.min(1.0, Math.min((double)maxW / Math.max(1, w), (double)maxH / Math.max(1, h)));
      int nw = Math.max(1, (int)Math.round(w * scale));
      int nh = Math.max(1, (int)Math.round(h * scale));
      BufferedImage out = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = out.createGraphics();
      g.drawImage(src, 0, 0, nw, nh, null);
      g.dispose();
      return out;
   }

   private void uploadImage(MinecraftClient mc, BufferedImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      if (this.dynamicTex != null) {
         NativeImage existing = this.dynamicTex.getImage();
         if (existing != null && existing.getWidth() == w && existing.getHeight() == h) {
            copyToNative(img, existing);
            this.dynamicTex.upload();
            return;
         }
      }
      NativeImage ni = new NativeImage(w, h, false);
      copyToNative(img, ni);
      this.dynamicTex = new NativeImageBackedTexture(() -> "frost_custom_cape_hd", ni);
      mc.getTextureManager().registerTexture(CUSTOM_CAPE_TEX_ID, this.dynamicTex);
   }

   private static void copyToNative(BufferedImage src, NativeImage dst) {
      int w = src.getWidth();
      int h = src.getHeight();
      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            dst.setColorArgb(x, y, src.getRGB(x, y));
         }
      }
   }

   private void tickGifAnimation(MinecraftClient mc) {
      if (this.gifFrames.size() > 1 && this.hdTextureReady) {
         long now = System.currentTimeMillis();
         GifFrame cur = this.gifFrames.get(this.currentGifFrame);
         if (now - this.lastGifStepMs >= cur.delayMs) {
            this.lastGifStepMs = now;
            this.currentGifFrame = (this.currentGifFrame + 1) % this.gifFrames.size();
            this.uploadImage(mc, this.gifFrames.get(this.currentGifFrame).image);
         }
      }
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (!this.isEnabled()) {
         return;
      }
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || mc.world == null) {
         return;
      }

      if (textureInvalidated) {
         textureInvalidated = false;
         this.loadedPath = "";
         this.hdTextureReady = false;
      }

      String styleVal = this.style.getValue();
      if ("Custom Image".equals(styleVal)) {
         if (!this.imageFile.getValue().equals(this.loadedPath)) {
            this.loadHdMedia(this.imageFile.getValue());
         }
         this.tickGifAnimation(mc);
      }

      float tickDelta = Render3DUtil.getTickDelta();
      Vec3d camPos = Render3DUtil.getCameraPos(ctx);
      double timeSec = System.currentTimeMillis() % 1000000L / 1000.0;

      if (!mc.options.getPerspective().isFirstPerson()) {
         this.renderCapeForPlayer(ctx, mc.player, camPos, tickDelta, timeSec, styleVal);
      }

      if (this.showOnFriends.isEnabled()) {
         for (PlayerEntity other : mc.world.getPlayers()) {
            if (other != mc.player && other.isAlive() && !other.isRemoved()
               && FriendsManager.INSTANCE.isFriend(other)
               && mc.player.squaredDistanceTo(other) <= 2304.0) {
               this.renderCapeForPlayer(ctx, other, camPos, tickDelta, timeSec, styleVal);
            }
         }
      }
   }

   private void renderCapeForPlayer(WorldRenderContext ctx, PlayerEntity player, Vec3d camPos, float tickDelta, double timeSec, String styleVal) {
      Vec3d pos = Render3DUtil.lerpPos(player, tickDelta);
      float bodyYawDeg = player.lastBodyYaw + (player.bodyYaw - player.lastBodyYaw) * tickDelta;
      double yawRad = Math.toRadians(bodyYawDeg);
      float fwdX = (float)(-Math.sin(yawRad));
      float fwdZ = (float)Math.cos(yawRad);
      float rightX = (float)(-Math.cos(yawRad));
      float rightZ = (float)(-Math.sin(yawRad));
      double horizSpeed = Math.hypot(player.getVelocity().x, player.getVelocity().z);
      float billow = Math.min(0.68F, (float)horizSpeed * 2.1F) + (player.isSneaking() ? 0.14F : 0.0F);
      float waveMul = this.waveAmount.getFloat();
      float topX = (float)(pos.x - camPos.x) - fwdX * 0.17F;
      float topY = (float)(pos.y + player.getHeight() * 0.77 - camPos.y);
      float topZ = (float)(pos.z - camPos.z) - fwdZ * 0.17F;
      float capeW = 0.56F;
      float capeH = 1.02F;
      float[][] vx = this.vx;
      float[][] vy = this.vy;
      float[][] vz = this.vz;
      double rippleTime = timeSec * (4.2 + horizSpeed * 12.0);

      for (int r = 0; r <= GRID_Y; r++) {
         float v = (float)r / GRID_Y;
         float backCurve = 0.08F + v * (0.2F + billow * 0.75F);
         float dropY = v * capeH * (1.0F - billow * 0.25F);

         for (int c = 0; c <= GRID_X; c++) {
            float u = (float)c / GRID_X - 0.5F;
            float ripple = (float)Math.sin(rippleTime - v * 4.5 + u * 3.0) * 0.045F * v * waveMul;
            float back = backCurve + ripple;
            vx[r][c] = topX + rightX * (u * capeW) - fwdX * back;
            vy[r][c] = topY - dropY;
            vz[r][c] = topZ + rightZ * (u * capeW) - fwdZ * back;
         }
      }

      int accent = this.color.getEffectiveColor();
      VertexConsumerProvider consumers = ctx.consumers();
      Entry entry = ctx.matrices().peek();

      boolean useHdTex = "Custom Image".equals(styleVal) && this.hdTextureReady && capeLayer != null;
      if (useHdTex) {
         VertexConsumer tvc = consumers.getBuffer(capeLayer);
         Render3DUtil.markDrew(Render3DUtil.LAYER_CUSTOM_CAPE);
         for (int r = 0; r < GRID_Y; r++) {
            float v0 = (float)r / GRID_Y;
            float v1 = (float)(r + 1) / GRID_Y;
            for (int c = 0; c < GRID_X; c++) {
               float u0 = (float)c / GRID_X;
               float u1 = (float)(c + 1) / GRID_X;
               emitTexturedQuad(
                  tvc, entry,
                  vx[r][c], vy[r][c], vz[r][c], u0, v0,
                  vx[r][c + 1], vy[r][c + 1], vz[r][c + 1], u1, v0,
                  vx[r + 1][c + 1], vy[r + 1][c + 1], vz[r + 1][c + 1], u1, v1,
                  vx[r + 1][c], vy[r + 1][c], vz[r + 1][c], u0, v1,
                  0xFFFFFFFF
               );
            }
         }
      } else {
         int styleKind = "Galaxy".equals(styleVal) ? 1 : ("Sakura".equals(styleVal) ? 2 : 3);
         VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
         Render3DUtil.markDrewLightning();
         for (int r = 0; r < GRID_Y; r++) {
            float v = (r + 0.5F) / GRID_Y;
            for (int c = 0; c < GRID_X; c++) {
               float u = (c + 0.5F) / GRID_X;
               int cellRgb = switch (styleKind) {
                  case 1 -> ThemeManager.INSTANCE.lerpColor(-15397322, -6529793, 0.5F + 0.5F * (float)Math.sin(v * 4.0 + u * 3.0 - timeSec * 1.6));
                  case 2 -> ThemeManager.INSTANCE.lerpColor(-13954012, -27966, v);
                  default -> ThemeManager.INSTANCE.lerpColor(-15852757, accent, 0.25F + 0.65F * v);
               };
               int argb = Render3DUtil.withAlpha(cellRgb, 0.86F);
               emitDoubleQuad(
                  vc, entry,
                  vx[r][c], vy[r][c], vz[r][c],
                  vx[r][c + 1], vy[r][c + 1], vz[r][c + 1],
                  vx[r + 1][c + 1], vy[r + 1][c + 1], vz[r + 1][c + 1],
                  vx[r + 1][c], vy[r + 1][c], vz[r + 1][c],
                  argb
               );
            }
         }
      }

      if (this.glowRim.isEnabled()) {
         VertexConsumer vc = consumers.getBuffer(RenderLayers.lightning());
         Render3DUtil.markDrewLightning();
         for (int r = 0; r < GRID_Y; r++) {
            Render3DShapes.emitGlowBeam(vc, entry, vx[r][0], vy[r][0], vz[r][0], vx[r + 1][0], vy[r + 1][0], vz[r + 1][0], 0.018F, accent, 0.9F);
            Render3DShapes.emitGlowBeam(vc, entry, vx[r][GRID_X], vy[r][GRID_X], vz[r][GRID_X], vx[r + 1][GRID_X], vy[r + 1][GRID_X], vz[r + 1][GRID_X], 0.018F, accent, 0.9F);
         }
         for (int c = 0; c < GRID_X; c++) {
            Render3DShapes.emitGlowBeam(vc, entry, vx[GRID_Y][c], vy[GRID_Y][c], vz[GRID_Y][c], vx[GRID_Y][c + 1], vy[GRID_Y][c + 1], vz[GRID_Y][c + 1], 0.02F, accent, 0.95F);
         }
      }
   }

   private static void emitTexturedQuad(
      VertexConsumer vc, Entry entry,
      float x1, float y1, float z1, float u1, float v1,
      float x2, float y2, float z2, float u2, float v2,
      float x3, float y3, float z3, float u3, float v3,
      float x4, float y4, float z4, float u4, float v4,
      int col
   ) {
      vc.vertex(entry, x1, y1, z1).texture(u1, v1).color(col);
      vc.vertex(entry, x2, y2, z2).texture(u2, v2).color(col);
      vc.vertex(entry, x3, y3, z3).texture(u3, v3).color(col);
      vc.vertex(entry, x4, y4, z4).texture(u4, v4).color(col);
   }

   private static void emitDoubleQuad(
      VertexConsumer vc, Entry entry,
      float x1, float y1, float z1,
      float x2, float y2, float z2,
      float x3, float y3, float z3,
      float x4, float y4, float z4,
      int col
   ) {
      vc.vertex(entry, x1, y1, z1).color(col);
      vc.vertex(entry, x2, y2, z2).color(col);
      vc.vertex(entry, x3, y3, z3).color(col);
      vc.vertex(entry, x4, y4, z4).color(col);
      vc.vertex(entry, x4, y4, z4).color(col);
      vc.vertex(entry, x3, y3, z3).color(col);
      vc.vertex(entry, x2, y2, z2).color(col);
      vc.vertex(entry, x1, y1, z1).color(col);
   }

   private record GifFrame(BufferedImage image, int delayMs) {
   }
}
