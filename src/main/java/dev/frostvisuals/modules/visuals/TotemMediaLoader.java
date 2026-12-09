package dev.frostvisuals.modules.visuals;

import dev.frostvisuals.core.ConfigManager;
import dev.frostvisuals.core.UniversalAudioDecoder;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;

final class TotemMediaLoader {
   static final Identifier CUSTOM_TOTEM_TEX_ID = Identifier.of("frostvisuals", "custom_totem_image");
   private volatile boolean pickerBusy = false;
   private NativeImageBackedTexture loadedTexture = null;
   private boolean textureReady = false;
   private int texWidth = 128;
   private int texHeight = 128;
   private int activeAlSource = 0;
   private int activeAlBuffer = 0;

   boolean isTextureReady() {
      return this.textureReady;
   }

   int getTexWidth() {
      return this.texWidth;
   }

   int getTexHeight() {
      return this.texHeight;
   }

   Path getTotemDir() {
      return ConfigManager.INSTANCE.getConfigDir().resolve("totem");
   }

   void ensureTotemDir() {
      try {
         Files.createDirectories(this.getTotemDir());
      } catch (Exception var2) {
      }
   }

   void openFilePickerAsync(String title, String filter, Consumer<String> onSelected) {
      if (!this.pickerBusy) {
         this.pickerBusy = true;
         Thread t = new Thread(() -> {
            try {
               this.ensureTotemDir();
               String chosen = this.runWindowsFileDialog(title, filter);
               if (chosen != null && !chosen.isBlank()) {
                  MinecraftClient mc = MinecraftClient.getInstance();
                  if (mc != null) {
                     mc.execute(() -> onSelected.accept(chosen));
                  }
               }
            } finally {
               this.pickerBusy = false;
            }
         }, "FrostVisuals-TotemPicker");
         t.setDaemon(true);
         t.start();
      }
   }

   void openTotemFolderAsync() {
      this.ensureTotemDir();
      Thread t = new Thread(() -> {
         try {
            new ProcessBuilder("explorer.exe", this.getTotemDir().toAbsolutePath().toString()).start();
         } catch (Exception var2) {
         }
      }, "FrostVisuals-OpenFolder");
      t.setDaemon(true);
      t.start();
   }

   private String runWindowsFileDialog(String title, String filter) {
      try {
         String initDir = this.getTotemDir().toAbsolutePath().toString().replace("'", "''");
         String safeTitle = title.replace("'", "''");
         String safeFilter = filter.replace("'", "''");
         String script = "Add-Type -AssemblyName System.Windows.Forms; $d = New-Object System.Windows.Forms.OpenFileDialog; $d.Title = '"
            + safeTitle
            + "'; $d.Filter = '"
            + safeFilter
            + "'; $d.InitialDirectory = '"
            + initDir
            + "'; $top = New-Object System.Windows.Forms.Form; $top.TopMost = $true; if ($d.ShowDialog($top) -eq [System.Windows.Forms.DialogResult]::OK) { Write-Output $d.FileName }";
         Process proc = new ProcessBuilder("powershell.exe", "-NoProfile", "-STA", "-Command", script).redirectErrorStream(true).start();

         String var11;
         try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
            String result = null;

            String line;
            while ((line = br.readLine()) != null) {
               if (!line.isBlank()) {
                  result = line.trim();
               }
            }

            proc.waitFor();
            var11 = result;
         }

         return var11;
      } catch (Exception var14) {
         var14.printStackTrace();
         return null;
      }
   }

   Path resolveEffectiveImagePath(String configuredPath) {
      if (configuredPath != null && !configuredPath.isBlank()) {
         Path p = Path.of(configuredPath.trim());
         if (Files.isRegularFile(p)) {
            return p;
         }
      }

      try {
         Path var3;
         try (Stream<Path> stream = Files.list(this.getTotemDir())) {
            var3 = stream.filter(x$0 -> Files.isRegularFile(x$0)).filter(p -> {
               String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
               return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg");
            }).findFirst().orElse(null);
         }

         return var3;
      } catch (Exception var7) {
         return null;
      }
   }

   Path resolveEffectiveSoundPath(String configuredPath) {
      if (configuredPath != null && !configuredPath.isBlank()) {
         Path p = Path.of(configuredPath.trim());
         if (Files.isRegularFile(p)) {
            return p;
         }
      }

      try {
         Path var3;
         try (Stream<Path> stream = Files.list(this.getTotemDir())) {
            var3 = stream.filter(UniversalAudioDecoder::isSupportedAudioFile).findFirst().orElse(null);
         }

         return var3;
      } catch (Exception var7) {
         return null;
      }
   }

   void reloadTexture(MinecraftClient mc, String configuredPath) {
      this.textureReady = false;
      Path path = this.resolveEffectiveImagePath(configuredPath);
      if (path != null) {
         try {
            BufferedImage img = ImageIO.read(path.toFile());
            if (img == null) {
               return;
            }

            int w = Math.min(1024, img.getWidth());
            int h = Math.min(1024, img.getHeight());
            NativeImage nativeImg = new NativeImage(w, h, true);

            for (int y = 0; y < h; y++) {
               int srcY = y * img.getHeight() / h;

               for (int x = 0; x < w; x++) {
                  int srcX = x * img.getWidth() / w;
                  nativeImg.setColorArgb(x, y, img.getRGB(srcX, srcY));
               }
            }

            if (this.loadedTexture != null) {
               try {
                  mc.getTextureManager().destroyTexture(CUSTOM_TOTEM_TEX_ID);
               } catch (Throwable var12) {
               }
            }

            this.loadedTexture = new NativeImageBackedTexture(() -> "frostvisuals_custom_totem", nativeImg);
            mc.getTextureManager().registerTexture(CUSTOM_TOTEM_TEX_ID, this.loadedTexture);
            this.texWidth = w;
            this.texHeight = h;
            this.textureReady = true;
         } catch (Exception var13) {
            var13.printStackTrace();
         }
      }
   }

   void playSoundAsync(String configuredPath, float volume01) {
      Path path = this.resolveEffectiveSoundPath(configuredPath);
      if (path != null && !(volume01 <= 0.01F)) {
         float clampedVol = Math.max(0.0F, Math.min(1.0F, volume01));
         Thread t = new Thread(() -> {
            try {
               UniversalAudioDecoder.DecodedAudio decoded = UniversalAudioDecoder.decode(path);
               if (decoded == null) {
                  return;
               }

               MinecraftClient mc = MinecraftClient.getInstance();
               if (mc != null) {
                  mc.execute(() -> this.playOpenAl(new TotemMediaLoader.DecodedPcm(decoded.pcm(), decoded.alFormat(), decoded.sampleRate()), clampedVol));
               }
            } catch (Throwable var5x) {
            }
         }, "FrostVisuals-TotemDecode");
         t.setDaemon(true);
         t.start();
      }
   }

   void tickCleanupOpenAl() {
      if (this.activeAlSource != 0) {
         try {
            if (ALC10.alcGetCurrentContext() == 0L) {
               this.activeAlSource = 0;
               this.activeAlBuffer = 0;
               return;
            }

            int state = AL10.alGetSourcei(this.activeAlSource, 4112);
            if (state != 4114) {
               this.cleanupActiveOpenAl();
            }
         } catch (Throwable var2) {
            this.activeAlSource = 0;
            this.activeAlBuffer = 0;
         }
      }
   }

   private void cleanupActiveOpenAl() {
      try {
         if (this.activeAlSource != 0) {
            AL10.alSourceStop(this.activeAlSource);
            AL10.alSourcei(this.activeAlSource, 4105, 0);
            AL10.alDeleteSources(this.activeAlSource);
            this.activeAlSource = 0;
         }

         if (this.activeAlBuffer != 0) {
            AL10.alDeleteBuffers(this.activeAlBuffer);
            this.activeAlBuffer = 0;
         }
      } catch (Throwable var2) {
         this.activeAlSource = 0;
         this.activeAlBuffer = 0;
      }
   }

   private void playOpenAl(TotemMediaLoader.DecodedPcm audio, float vol) {
      try {
         if (ALC10.alcGetCurrentContext() == 0L) {
            return;
         }

         this.cleanupActiveOpenAl();
         int buf = AL10.alGenBuffers();
         int src = AL10.alGenSources();
         if (buf == 0 || src == 0) {
            return;
         }

         AL10.alBufferData(buf, audio.alFormat(), audio.pcm(), audio.sampleRate());
         AL10.alSourcei(src, 4105, buf);
         AL10.alSourcei(src, 514, 1);
         AL10.alSource3f(src, 4100, 0.0F, 0.0F, 0.0F);
         AL10.alSourcef(src, 4106, vol);
         AL10.alSourcef(src, 4099, 1.0F);
         AL10.alSourcePlay(src);
         this.activeAlBuffer = buf;
         this.activeAlSource = src;
      } catch (Throwable var5) {
      }
   }

   private static TotemMediaLoader.DecodedPcm decodeOgg(Path path) throws Exception {
      byte[] bytes = Files.readAllBytes(path);
      ByteBuffer data = BufferUtils.createByteBuffer(bytes.length);
      data.put(bytes).flip();
      MemoryStack stack = MemoryStack.stackPush();

      Object var22;
      label132: {
         Object var23;
         label133: {
            Object var24;
            label134: {
               TotemMediaLoader.DecodedPcm var14;
               try {
                  IntBuffer err = stack.mallocInt(1);
                  long decoder = STBVorbis.stb_vorbis_open_memory(data, err, null);
                  if (decoder == 0L) {
                     var22 = null;
                     break label132;
                  }

                  try {
                     STBVorbisInfo info = STBVorbisInfo.malloc(stack);
                     STBVorbis.stb_vorbis_get_info(decoder, info);
                     int channels = info.channels();
                     int sampleRate = info.sample_rate();
                     int totalSamples = STBVorbis.stb_vorbis_stream_length_in_samples(decoder);
                     if (totalSamples <= 0) {
                        var23 = null;
                        break label133;
                     }

                     ShortBuffer pcm = BufferUtils.createShortBuffer(totalSamples * channels);
                     int decodedSamples = STBVorbis.stb_vorbis_get_samples_short_interleaved(decoder, channels, pcm);
                     if (decodedSamples <= 0) {
                        var24 = null;
                        break label134;
                     }

                     pcm.limit(decodedSamples * channels);
                     pcm.position(0);
                     int format = channels == 1 ? 4353 : 4355;
                     var14 = new TotemMediaLoader.DecodedPcm(pcm, format, sampleRate);
                  } finally {
                     STBVorbis.stb_vorbis_close(decoder);
                  }
               } catch (Throwable var21) {
                  if (stack != null) {
                     try {
                        stack.close();
                     } catch (Throwable var19) {
                        var21.addSuppressed(var19);
                     }
                  }

                  throw var21;
               }

               if (stack != null) {
                  stack.close();
               }

               return var14;
            }

            if (stack != null) {
               stack.close();
            }

            return (TotemMediaLoader.DecodedPcm)var24;
         }

         if (stack != null) {
            stack.close();
         }

         return (TotemMediaLoader.DecodedPcm)var23;
      }

      if (stack != null) {
         stack.close();
      }

      return (TotemMediaLoader.DecodedPcm)var22;
   }

   private static TotemMediaLoader.DecodedPcm decodeWav(Path path) throws Exception {
      byte[] bytes = Files.readAllBytes(path);
      if (bytes.length < 44) {
         return null;
      } else {
         ByteBuffer bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
         if (bb.getInt(0) == 1179011410 && bb.getInt(8) == 1163280727) {
            int channels = 1;
            int sampleRate = 44100;
            int bitsPerSample = 16;
            int dataOffset = -1;
            int dataLen = 0;
            int pos = 12;

            while (pos + 8 <= bytes.length) {
               int chunkId = bb.getInt(pos);
               int chunkSize = bb.getInt(pos + 4);
               pos += 8;
               if (chunkSize < 0 || pos + chunkSize > bytes.length) {
                  break;
               }

               if (chunkId == 544501094 && chunkSize >= 16) {
                  int audioFormat = bb.getShort(pos) & '\uffff';
                  if (audioFormat != 1) {
                     return null;
                  }

                  channels = bb.getShort(pos + 2) & '\uffff';
                  sampleRate = bb.getInt(pos + 4);
                  bitsPerSample = bb.getShort(pos + 14) & '\uffff';
               } else if (chunkId == 1635017060) {
                  dataOffset = pos;
                  dataLen = chunkSize;
                  break;
               }

               pos += chunkSize + (chunkSize & 1);
            }

            if (dataOffset >= 0 && dataLen > 0 && (channels == 1 || channels == 2)) {
               ShortBuffer pcm;
               if (bitsPerSample == 16) {
                  int sampleCount = dataLen / 2;
                  pcm = BufferUtils.createShortBuffer(sampleCount);

                  for (int i = 0; i < sampleCount; i++) {
                     pcm.put(bb.getShort(dataOffset + i * 2));
                  }

                  pcm.flip();
               } else {
                  if (bitsPerSample != 8) {
                     return null;
                  }

                  pcm = BufferUtils.createShortBuffer(dataLen);

                  for (int i = 0; i < dataLen; i++) {
                     int u8 = bytes[dataOffset + i] & 255;
                     pcm.put((short)(u8 - 128 << 8));
                  }

                  pcm.flip();
               }

               int format = channels == 1 ? 4353 : 4355;
               return new TotemMediaLoader.DecodedPcm(pcm, format, sampleRate);
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private record DecodedPcm(ShortBuffer pcm, int alFormat, int sampleRate) {
   }
}
