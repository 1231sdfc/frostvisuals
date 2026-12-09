package dev.frostvisuals.core;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.system.MemoryUtil;

public final class SynthSoundUtil {
   private static final int SAMPLE_RATE = 44100;
   private static final int POOL_SIZE = 6;
   private static final Map<String, Integer> PRESET_BUFFERS = new HashMap<>();
   private static final int[] SOURCE_POOL = new int[6];
   private static int poolCursor = 0;
   private static boolean poolReady = false;
   private static long cachedContext = 0L;
   private static String cachedCustomPath = null;
   private static int customBufferId = 0;

   private SynthSoundUtil() {
   }

   private static boolean ensureValidContext() {
      long ctx;
      try {
         ctx = ALC10.alcGetCurrentContext();
      } catch (Throwable var3) {
         return false;
      }

      if (ctx == 0L) {
         return false;
      } else {
         if (ctx != cachedContext) {
            PRESET_BUFFERS.clear();
            Arrays.fill(SOURCE_POOL, 0);
            poolReady = false;
            customBufferId = 0;
            cachedContext = ctx;
         }

         return true;
      }
   }

   public static void playPreset(String preset, float volume, float pitch) {
      if (ensureValidContext()) {
         try {
            ensurePool();
            int buf = PRESET_BUFFERS.computeIfAbsent(preset, SynthSoundUtil::createPresetBuffer);
            if (buf != 0) {
               playBuffer(buf, volume, pitch);
            }
         } catch (Throwable var4) {
         }
      }
   }

   public static void playCustomFile(String filePath, float volume, float pitch) {
      if (filePath != null && !filePath.isBlank() && ensureValidContext()) {
         try {
            ensurePool();
            if (!filePath.equals(cachedCustomPath) || customBufferId == 0) {
               if (customBufferId != 0) {
                  AL10.alDeleteBuffers(customBufferId);
                  customBufferId = 0;
               }

               cachedCustomPath = filePath;

               try {
                  UniversalAudioDecoder.DecodedAudio decoded = UniversalAudioDecoder.decode(Path.of(filePath));
                  if (decoded != null && decoded.pcm() != null) {
                     int id = AL10.alGenBuffers();
                     AL10.alBufferData(id, decoded.alFormat(), decoded.pcm(), decoded.sampleRate());
                     if (AL10.alGetError() == 0) {
                        customBufferId = id;
                     }
                  }
               } catch (Throwable var5) {
               }
            }

            if (customBufferId != 0) {
               playBuffer(customBufferId, volume, pitch);
            }
         } catch (Throwable var6) {
         }
      }
   }

   private static void ensurePool() {
      if (!poolReady) {
         poolReady = true;

         for (int i = 0; i < 6; i++) {
            int src = AL10.alGenSources();
            if (AL10.alGetError() == 0 && src != 0) {
               SOURCE_POOL[i] = src;
            } else {
               SOURCE_POOL[i] = 0;
            }
         }
      }
   }

   private static void playBuffer(int bufferId, float volume, float pitch) {
      int src = SOURCE_POOL[poolCursor];
      poolCursor = (poolCursor + 1) % 6;
      if (src != 0) {
         try {
            AL10.alSourceStop(src);
            AL10.alSourcei(src, 4105, bufferId);
            AL10.alSourcef(src, 4106, Math.max(0.05F, Math.min(1.5F, volume)));
            AL10.alSourcef(src, 4099, Math.max(0.4F, Math.min(2.2F, pitch)));
            AL10.alSourcei(src, 4103, 0);
            AL10.alSourcei(src, 514, 1);
            AL10.alSource3f(src, 4100, 0.0F, 0.0F, 0.0F);
            AL10.alSourcePlay(src);
            AL10.alGetError();
         } catch (Throwable var5) {
         }
      }
   }

   private static int createPresetBuffer(String preset) {
      float duration = switch (preset) {
         case "Bell" -> 0.24F;
         case "Glass" -> 0.16F;
         case "Pop" -> 0.11F;
         case "Kill" -> 0.34F;
         case "Warning" -> 0.28F;
         default -> 0.065F;
      };
      int samples = Math.max(256, Math.round(44100.0F * duration));
      ByteBuffer buf = MemoryUtil.memAlloc(samples * 2);

      int var22;
      try {
         for (int i = 0; i < samples; i++) {
            double t = i / 44100.0;
            double frac = (double)i / samples;
            double var30;
            switch (preset) {
               case "Bell": {
                  double env = Math.exp(-t * 15.0);
                  var30 = env * (0.65 * Math.sin(9852.03456165759 * t) + 0.35 * Math.sin(19704.06912331518 * t));
                  break;
               }
               case "Glass": {
                  double env = Math.exp(-t * 24.0);
                  var30 = env * (0.55 * Math.sin(15079.644737231007 * t) + 0.3 * Math.sin(24127.43157956961 * t) + 0.15 * Math.sin(32169.90877275948 * t));
                  break;
               }
               case "Pop": {
                  double env = Math.sin(frac * Math.PI) * Math.exp(-t * 18.0);
                  double freq = 260.0 + 620.0 * Math.exp(-t * 32.0);
                  var30 = env * Math.sin((Math.PI * 2) * freq * t);
                  break;
               }
               case "Kill": {
                  double env = Math.exp(-t * 9.0);
                  double freq = t < 0.11 ? 880.0 : 1318.5;
                  var30 = env * (0.65 * Math.sin((Math.PI * 2) * freq * t) + 0.35 * Math.sin((Math.PI * 2) * freq * 1.5 * t));
                  break;
               }
               case "Warning": {
                  double env = Math.exp(-t * 10.0);
                  double freq = t < 0.13 ? 740.0 : 587.0;
                  var30 = env * 0.75 * Math.sin((Math.PI * 2) * freq * t);
                  break;
               }
               default: {
                  double env = Math.exp(-t * 58.0);
                  var30 = env * (0.7 * Math.sin(7853.981633974483 * t) + 0.3 * Math.sin(18221.2373908208 * t));
               }
            }

            double val = var30;
            short s = (short)Math.max(-32767L, Math.min(32767L, Math.round(val * 28000.0)));
            buf.putShort(s);
         }

         buf.flip();
         int id = AL10.alGenBuffers();
         AL10.alBufferData(id, 4353, buf, 44100);
         var22 = AL10.alGetError() == 0 ? id : 0;
      } catch (Throwable var17) {
         var22 = 0;
      } finally {
         MemoryUtil.memFree(buf);
      }

      return var22;
   }
}
