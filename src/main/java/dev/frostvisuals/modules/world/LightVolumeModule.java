package dev.frostvisuals.modules.world;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.Category;
import dev.frostvisuals.core.ColorSetting;
import dev.frostvisuals.core.ModeSetting;
import dev.frostvisuals.core.Module;
import dev.frostvisuals.core.NumberSetting;
import dev.frostvisuals.render.Render3DUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack.Entry;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public class LightVolumeModule extends Module {
   private static final Predicate<BlockState> LIGHT_PREDICATE = state -> state.getLuminance() >= 10;
   public final ModeSetting colorMode = this.addSetting(
      new ModeSetting("Color Mode", "Natural warm/soul light tones or Theme accent", "Natural", List.of("Natural", "Theme"))
   );
   public final NumberSetting intensity = this.addSetting(new NumberSetting("Intensity", "Volumetric glow brightness", 65.0, 15.0, 100.0, 5.0, "%"));
   public final NumberSetting size = this.addSetting(new NumberSetting("Bloom Size", "Light halo radius", 1.35, 0.6, 2.8, 0.1, "x"));
   public final NumberSetting range = this.addSetting(new NumberSetting("Range", "Scan radius around player", 14.0, 8.0, 22.0, 2.0));
   public final BooleanSetting shafts = this.addSetting(new BooleanSetting("Light Shafts", "Adds soft downward/upward volumetric light beams", true));
   public final ColorSetting color = this.addSetting(new ColorSetting("Color", "Custom light tint (Theme mode)", -9505281, true));
   private static final int MAX_LIGHTS = 44;
   private final List<LightVolumeModule.LightNode> cachedLights = new ArrayList<>(MAX_LIGHTS);
   private final Render3DUtil.CameraBasis camBasis = new Render3DUtil.CameraBasis();
   private int scanTickCounter = 0;
   private int lastScanX = Integer.MIN_VALUE;
   private int lastScanY = Integer.MIN_VALUE;
   private int lastScanZ = Integer.MIN_VALUE;

   public LightVolumeModule() {
      super("Volumetric Light", "Atmospheric bloom halos and volumetric light shafts around torches, lanterns & glow blocks", Category.WORLD, false);
      this.color.setVisibility(() -> "Theme".equalsIgnoreCase(this.colorMode.getValue()));
      this.range.onChange(v -> {
         this.lastScanX = Integer.MIN_VALUE;
         this.scanTickCounter = 20;
      });
   }

   @Override
   public void onDisable() {
      this.cachedLights.clear();
      this.lastScanX = Integer.MIN_VALUE;
   }

   @Override
   public void onTick(MinecraftClient client) {
      if (this.isEnabled() && client != null && client.world != null && client.player != null) {
         if (++this.scanTickCounter >= 20) {
            this.scanTickCounter = 0;
            int px = client.player.getBlockX();
            int py = client.player.getBlockY();
            int pz = client.player.getBlockZ();
            if (this.lastScanX == Integer.MIN_VALUE
               || Math.abs(px - this.lastScanX) >= 2
               || Math.abs(py - this.lastScanY) >= 2
               || Math.abs(pz - this.lastScanZ) >= 2) {
               this.lastScanX = px;
               this.lastScanY = py;
               this.lastScanZ = pz;
               this.cachedLights.clear();

               int r = this.range.getInt();
               int rSq = r * r;
               int ry = Math.min(7, r);
               int minX = px - r;
               int maxX = px + r;
               int minY = Math.max(client.world.getBottomY(), py - ry);
               int maxY = Math.min(client.world.getTopYInclusive(), py + ry);
               int minZ = pz - r;
               int maxZ = pz + r;

               int minCx = minX >> 4;
               int maxCx = maxX >> 4;
               int minCz = minZ >> 4;
               int maxCz = maxZ >> 4;
               int minSec = client.world.getSectionIndex(minY);
               int maxSec = client.world.getSectionIndex(maxY);

               for (int cx = minCx; cx <= maxCx && this.cachedLights.size() < MAX_LIGHTS; cx++) {
                  int chunkBaseX = cx << 4;
                  int lxStart = Math.max(0, minX - chunkBaseX);
                  int lxEnd = Math.min(15, maxX - chunkBaseX);
                  for (int cz = minCz; cz <= maxCz && this.cachedLights.size() < MAX_LIGHTS; cz++) {
                     WorldChunk chunk = client.world.getChunkManager().getWorldChunk(cx, cz);
                     if (chunk == null) {
                        continue;
                     }
                     ChunkSection[] sections = chunk.getSectionArray();
                     int chunkBaseZ = cz << 4;
                     int lzStart = Math.max(0, minZ - chunkBaseZ);
                     int lzEnd = Math.min(15, maxZ - chunkBaseZ);

                     for (int secIdx = Math.max(0, minSec); secIdx <= Math.min(sections.length - 1, maxSec) && this.cachedLights.size() < MAX_LIGHTS; secIdx++) {
                        ChunkSection section = sections[secIdx];
                        if (section == null || section.isEmpty() || !section.hasAny(LIGHT_PREDICATE)) {
                           continue;
                        }
                        int secBaseY = (client.world.getBottomSectionCoord() + secIdx) << 4;
                        int lyStart = Math.max(0, minY - secBaseY);
                        int lyEnd = Math.min(15, maxY - secBaseY);

                        for (int ly = lyStart; ly <= lyEnd && this.cachedLights.size() < MAX_LIGHTS; ly++) {
                           int wy = secBaseY + ly;
                           for (int lx = lxStart; lx <= lxEnd && this.cachedLights.size() < MAX_LIGHTS; lx++) {
                              int wx = chunkBaseX + lx;
                              int dx = wx - px;
                              int dxSq = dx * dx;
                              for (int lz = lzStart; lz <= lzEnd && this.cachedLights.size() < MAX_LIGHTS; lz++) {
                                 int wz = chunkBaseZ + lz;
                                 int dz = wz - pz;
                                 if (dxSq + dz * dz <= rSq) {
                                    BlockState state = section.getBlockState(lx, ly, lz);
                                    if (state.getLuminance() >= 10) {
                                       Block block = state.getBlock();
                                       int natCol = resolveLightColor(block);
                                       if (natCol != 0) {
                                          float baseR = block != Blocks.BEACON && block != Blocks.SEA_LANTERN && block != Blocks.GLOWSTONE ? 0.85F : 1.15F;
                                          this.cachedLights.add(new LightVolumeModule.LightNode(wx + 0.5, wy + 0.55, wz + 0.5, natCol, baseR));
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      } else {
         this.cachedLights.clear();
         this.lastScanX = Integer.MIN_VALUE;
      }
   }

   public void onRenderWorld(WorldRenderContext ctx) {
      if (this.isEnabled() && !this.cachedLights.isEmpty()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world != null && mc.player != null) {
            this.camBasis.update(mc.gameRenderer.getCamera());
            Vec3d camPos = Render3DUtil.getCameraPos(ctx);
            double camX = camPos.x;
            double camY = camPos.y;
            double camZ = camPos.z;
            Entry entry = ctx.matrices().peek();
            VertexConsumer vc = ctx.consumers().getBuffer(RenderLayers.lightning());
            boolean useNatural = "Natural".equalsIgnoreCase(this.colorMode.getValue());
            int themeCol = this.color.getEffectiveColor();
            float alphaBase = this.intensity.getFloat() / 100.0F * 0.34F;
            float sizeMul = this.size.getFloat();
            boolean drawShafts = this.shafts.isEnabled();
            float maxRange = this.range.getFloat() + 2.0F;
            float maxRangeSq = maxRange * maxRange;
            float invRange = 1.0F / maxRange;

            for (int i = 0; i < this.cachedLights.size(); i++) {
               LightVolumeModule.LightNode node = this.cachedLights.get(i);
               float bx = (float)(node.x - camX);
               float by = (float)(node.y - camY);
               float bz = (float)(node.z - camZ);
               if (!this.camBasis.isBehind(bx, by, bz, 1.5F)) {
                  float distSq = bx * bx + by * by + bz * bz;
                  if (!(distSq > maxRangeSq)) {
                     float distFade = Math.max(0.0F, 1.0F - (float)Math.sqrt(distSq) * invRange);
                     float alpha = alphaBase * (0.35F + 0.65F * distFade);
                     if (!(alpha <= 0.01F)) {
                        int col = useNatural ? node.naturalColor : themeCol;
                        float r = node.baseRadius * sizeMul;
                        Render3DUtil.emitGlowingOrb(vc, entry, this.camBasis, bx, by, bz, r, col, alpha);
                        if (drawShafts) {
                           float hw = r * 0.52F;
                           float shaftH = r * 1.65F;
                           float rx = this.camBasis.rx * hw;
                           float rz = this.camBasis.rz * hw;
                           int cMid = Render3DUtil.withAlpha(col, alpha * 0.55F);
                           int cZero = Render3DUtil.withAlpha(col, 0.0F);
                           vc.vertex(entry, bx - rx, by, bz - rz).color(cMid);
                           vc.vertex(entry, bx + rx, by, bz + rz).color(cMid);
                           vc.vertex(entry, bx + rx * 1.4F, by + shaftH, bz + rz * 1.4F).color(cZero);
                           vc.vertex(entry, bx - rx * 1.4F, by + shaftH, bz - rz * 1.4F).color(cZero);
                           vc.vertex(entry, bx - rx * 1.3F, by - shaftH * 0.85F, bz - rz * 1.3F).color(cZero);
                           vc.vertex(entry, bx + rx * 1.3F, by - shaftH * 0.85F, bz + rz * 1.3F).color(cZero);
                           vc.vertex(entry, bx + rx, by, bz + rz).color(cMid);
                           vc.vertex(entry, bx - rx, by, bz - rz).color(cMid);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static int resolveLightColor(Block b) {
      if (b == Blocks.TORCH || b == Blocks.WALL_TORCH || b == Blocks.LANTERN || b == Blocks.CAMPFIRE || b == Blocks.FIRE) {
         return -18332;
      } else if (b == Blocks.SOUL_TORCH
         || b == Blocks.SOUL_WALL_TORCH
         || b == Blocks.SOUL_LANTERN
         || b == Blocks.SOUL_CAMPFIRE
         || b == Blocks.SOUL_FIRE) {
         return -11802369;
      } else if (b == Blocks.SEA_LANTERN || b == Blocks.BEACON) {
         return -7539969;
      } else if (b == Blocks.GLOWSTONE || b == Blocks.SHROOMLIGHT || b == Blocks.OCHRE_FROGLIGHT || b == Blocks.JACK_O_LANTERN) {
         return -10120;
      } else if (b == Blocks.END_ROD || b == Blocks.PEARLESCENT_FROGLIGHT) {
         return -1386241;
      } else if (b == Blocks.VERDANT_FROGLIGHT) {
         return -7798859;
      } else {
         return b != Blocks.REDSTONE_LAMP && b != Blocks.LAVA && b != Blocks.MAGMA_BLOCK ? 0 : -34245;
      }
   }

   private record LightNode(double x, double y, double z, int naturalColor, float baseRadius) {
   }
}
