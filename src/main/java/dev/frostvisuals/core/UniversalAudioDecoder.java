package dev.frostvisuals.core;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;

public final class UniversalAudioDecoder {
   public static final String FILE_DIALOG_FILTER = "All Audio & Media (*.mp3;*.wav;*.ogg;*.flac;*.m4a;*.aac;*.opus;*.wma;*.aiff;*.weba;*.mka;*.mp4;*.webm;*.mkv;*.mov;*.avi)|*.mp3;*.wav;*.ogg;*.flac;*.m4a;*.aac;*.opus;*.wma;*.alac;*.aiff;*.aif;*.au;*.weba;*.mka;*.mp2;*.mpa;*.amr;*.ac3;*.ape;*.wv;*.mp4;*.webm;*.mkv;*.mov;*.avi;*.wmv;*.3gp;*.asf;*.adts|All Files (*.*)|*.*";
   private static final Set<String> SUPPORTED_EXTS = Set.of(
      "mp3",
      "wav",
      "ogg",
      "oga",
      "flac",
      "m4a",
      "aac",
      "opus",
      "wma",
      "alac",
      "aiff",
      "aif",
      "au",
      "weba",
      "mka",
      "mp2",
      "mpa",
      "amr",
      "ac3",
      "dts",
      "ape",
      "wv",
      "mp4",
      "webm",
      "mkv",
      "mov",
      "avi",
      "wmv",
      "3gp",
      "asf",
      "adts"
   );

   private UniversalAudioDecoder() {
   }

   public static boolean isSupportedAudioFile(Path path) {
      if (path != null && Files.isRegularFile(path)) {
         String ext = getExtension(path);
         return SUPPORTED_EXTS.contains(ext);
      } else {
         return false;
      }
   }

   private static String getExtension(Path path) {
      String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
      int dot = name.lastIndexOf(46);
      return dot >= 0 && dot + 1 < name.length() ? name.substring(dot + 1) : "";
   }

   public static UniversalAudioDecoder.DecodedAudio decode(Path path) {
      if (path != null && Files.isRegularFile(path)) {
         String ext = getExtension(path);

         try {
            if ("ogg".equals(ext) || "oga".equals(ext)) {
               UniversalAudioDecoder.DecodedAudio ogg = decodeOgg(path);
               if (ogg != null) {
                  return ogg;
               }
            } else if ("wav".equals(ext)) {
               UniversalAudioDecoder.DecodedAudio wav = decodeWav(path);
               if (wav != null) {
                  return wav;
               }
            }
         } catch (Throwable var6) {
         }

         Path cacheDir = ConfigManager.INSTANCE.getConfigDir().resolve("audio_cache");
         Path cacheFile = resolveCacheFile(cacheDir, path);
         if (cacheFile != null && Files.isRegularFile(cacheFile)) {
            UniversalAudioDecoder.DecodedAudio cached = WindowsMfDecoder.readHeaderPcmFile(cacheFile);
            if (cached != null) {
               return cached;
            }
         }

         UniversalAudioDecoder.DecodedAudio ff = decodeWithFfmpeg(path, cacheDir, cacheFile);
         if (ff != null) {
            return ff;
         } else {
            if (cacheFile != null) {
               UniversalAudioDecoder.DecodedAudio mf = WindowsMfDecoder.decodeToCache(path, cacheFile, cacheDir);
               if (mf != null) {
                  return mf;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private static Path resolveCacheFile(Path cacheDir, Path source) {
      try {
         Files.createDirectories(cacheDir);
         long size = Files.size(source);
         long mtime = Files.getLastModifiedTime(source).toMillis();
         String key = source.toAbsolutePath().toString().toLowerCase(Locale.ROOT) + "|" + size + "|" + mtime;
         long h1 = key.hashCode() & 4294967295L;
         long h2 = size * 31L + mtime & 4294967295L;
         return cacheDir.resolve(String.format(Locale.ROOT, "%08x_%08x.fvpc", h1, h2));
      } catch (Throwable var11) {
         return null;
      }
   }

   private static UniversalAudioDecoder.DecodedAudio decodeWithFfmpeg(Path path, Path cacheDir, Path cacheFile) {
      try {
         int targetRate = 44100;
         int targetChannels = 2;
         Process proc = new ProcessBuilder(
               "ffmpeg",
               "-v",
               "error",
               "-nostdin",
               "-i",
               path.toAbsolutePath().toString(),
               "-vn",
               "-f",
               "s16le",
               "-acodec",
               "pcm_s16le",
               "-ac",
               String.valueOf(2),
               "-ar",
               String.valueOf(44100),
               "pipe:1"
            )
            .start();
         ByteArrayOutputStream baos = new ByteArrayOutputStream(262144);
         byte[] header = new byte[8];
         ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).putInt(0, 44100).putInt(4, 2);
         baos.write(header);

         try (InputStream is = proc.getInputStream()) {
            byte[] buf = new byte[16384];

            int n;
            while ((n = is.read(buf)) != -1) {
               baos.write(buf, 0, n);
               if (baos.size() > 67108864) {
                  break;
               }
            }
         }

         int exit = proc.waitFor();
         byte[] all = baos.toByteArray();
         if (exit == 0 && all.length > 16) {
            if (cacheFile != null) {
               try {
                  Files.createDirectories(cacheDir);
                  Files.write(cacheFile, all);
               } catch (Throwable var12) {
               }
            }

            return fromPcm16Bytes(all, 8, all.length - 8, 2, 44100);
         } else {
            return null;
         }
      } catch (Throwable var14) {
         return null;
      }
   }

   static UniversalAudioDecoder.DecodedAudio fromPcm16Bytes(byte[] bytes, int offset, int length, int channels, int sampleRate) {
      int totalShorts = length / 2;
      if (totalShorts <= 0) {
         return null;
      } else if (channels != 1 && channels != 2) {
         int frames = totalShorts / channels;
         ShortBuffer stereo = BufferUtils.createShortBuffer(frames * 2);
         ByteBuffer bb = ByteBuffer.wrap(bytes, offset, frames * channels * 2).order(ByteOrder.LITTLE_ENDIAN);

         for (int f = 0; f < frames; f++) {
            short left = bb.getShort();
            short right = bb.getShort();

            for (int c = 2; c < channels; c++) {
               bb.getShort();
            }

            stereo.put(left);
            stereo.put(right);
         }

         stereo.flip();
         float dur = (float)frames / Math.max(1, sampleRate);
         return new UniversalAudioDecoder.DecodedAudio(stereo, 4355, 2, sampleRate, dur);
      } else {
         ShortBuffer pcm = BufferUtils.createShortBuffer(totalShorts);
         ByteBuffer bb = ByteBuffer.wrap(bytes, offset, totalShorts * 2).order(ByteOrder.LITTLE_ENDIAN);

         for (int i = 0; i < totalShorts; i++) {
            pcm.put(bb.getShort());
         }

         pcm.flip();
         int format = channels == 1 ? 4353 : 4355;
         float dur = (float)(totalShorts / channels) / Math.max(1, sampleRate);
         return new UniversalAudioDecoder.DecodedAudio(pcm, format, channels, sampleRate, dur);
      }
   }

   private static UniversalAudioDecoder.DecodedAudio decodeOgg(Path path) throws Exception {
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
               UniversalAudioDecoder.DecodedAudio var14;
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
                     int decoded = STBVorbis.stb_vorbis_get_samples_short_interleaved(decoder, channels, pcm);
                     if (decoded <= 0) {
                        var24 = null;
                        break label134;
                     }

                     pcm.limit(decoded * channels);
                     pcm.position(0);
                     int format = channels == 1 ? 4353 : 4355;
                     var14 = new UniversalAudioDecoder.DecodedAudio(pcm, format, channels, sampleRate, (float)decoded / Math.max(1, sampleRate));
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

            return (UniversalAudioDecoder.DecodedAudio)var24;
         }

         if (stack != null) {
            stack.close();
         }

         return (UniversalAudioDecoder.DecodedAudio)var23;
      }

      if (stack != null) {
         stack.close();
      }

      return (UniversalAudioDecoder.DecodedAudio)var22;
   }

   private static UniversalAudioDecoder.DecodedAudio decodeWav(Path path) throws Exception {
      byte[] bytes = Files.readAllBytes(path);
      if (bytes.length < 44) {
         return null;
      } else {
         ByteBuffer bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
         if (bb.getInt(0) == 1179011410 && bb.getInt(8) == 1163280727) {
            int audioFmt = 1;
            int channels = 1;
            int sampleRate = 44100;
            int bits = 16;
            int dataOff = -1;
            int dataLen = 0;
            int pos = 12;

            while (pos + 8 <= bytes.length) {
               int id = bb.getInt(pos);
               int sz = bb.getInt(pos + 4);
               pos += 8;
               if (sz < 0 || pos + sz > bytes.length) {
                  break;
               }

               if (id == 544501094 && sz >= 16) {
                  audioFmt = bb.getShort(pos) & '\uffff';
                  channels = bb.getShort(pos + 2) & '\uffff';
                  sampleRate = bb.getInt(pos + 4);
                  bits = bb.getShort(pos + 14) & '\uffff';
               } else if (id == 1635017060) {
                  dataOff = pos;
                  dataLen = sz;
                  break;
               }

               pos += sz + (sz & 1);
            }

            if (dataOff < 0 || dataLen <= 0 || channels < 1 || channels > 2) {
               return null;
            } else if (audioFmt == 1 && bits == 16) {
               return fromPcm16Bytes(bytes, dataOff, dataLen, channels, sampleRate);
            } else {
               ShortBuffer pcm;
               if (audioFmt == 1 && bits == 8) {
                  pcm = BufferUtils.createShortBuffer(dataLen);

                  for (int i = 0; i < dataLen; i++) {
                     pcm.put((short)((bytes[dataOff + i] & 255) - 128 << 8));
                  }

                  pcm.flip();
               } else if (audioFmt == 1 && bits == 24) {
                  int count = dataLen / 3;
                  pcm = BufferUtils.createShortBuffer(count);

                  for (int i = 0; i < count; i++) {
                     int p = dataOff + i * 3;
                     int s16 = bytes[p + 2] << 8 | bytes[p + 1] & 255;
                     pcm.put((short)s16);
                  }

                  pcm.flip();
               } else {
                  if (audioFmt != 3 || bits != 32) {
                     return null;
                  }

                  int count = dataLen / 4;
                  pcm = BufferUtils.createShortBuffer(count);

                  for (int i = 0; i < count; i++) {
                     float f = Math.max(-1.0F, Math.min(1.0F, bb.getFloat(dataOff + i * 4)));
                     pcm.put((short)Math.round(f * 32767.0F));
                  }

                  pcm.flip();
               }

               int format = channels == 1 ? 4353 : 4355;
               float dur = (float)(pcm.remaining() / channels) / Math.max(1, sampleRate);
               return new UniversalAudioDecoder.DecodedAudio(pcm, format, channels, sampleRate, dur);
            }
         } else {
            return null;
         }
      }
   }

   public record DecodedAudio(ShortBuffer pcm, int alFormat, int channels, int sampleRate, float durationSec) {
   }
}
