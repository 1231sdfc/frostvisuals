package dev.frostvisuals.core;

import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;

public final class OpenAlAudioEngine {
   public static final OpenAlAudioEngine INSTANCE = new OpenAlAudioEngine();
   private int sourceId = 0;
   private int bufferId = 0;
   private boolean playing = false;
   private boolean paused = false;
   private volatile boolean decoding = false;
   private boolean loopForever = false;
   private int remainingRepeats = 0;
   private float segmentDurationSec = 0.0F;
   private float currentVolume = 0.75F;
   private long playStartMs = 0L;
   private long pauseAccumMs = 0L;
   private long pausedAtMs = 0L;
   private String currentTrackName = "";
   private String activeTriggerLabel = "";

   private OpenAlAudioEngine() {
   }

   public boolean isPlaying() {
      return this.playing && !this.paused;
   }

   public boolean isActive() {
      return this.playing || this.decoding;
   }

   public boolean isDecoding() {
      return this.decoding;
   }

   public boolean isPaused() {
      return this.paused;
   }

   public String getCurrentTrackName() {
      return this.currentTrackName;
   }

   public String getActiveTriggerLabel() {
      return this.activeTriggerLabel;
   }

   public float getSegmentDurationSec() {
      return this.segmentDurationSec;
   }

   public float getElapsedSec() {
      if (this.playing && !(this.segmentDurationSec <= 0.01F)) {
         long now = this.paused ? this.pausedAtMs : System.currentTimeMillis();
         float sec = Math.max(0.0F, (float)(now - this.playStartMs - this.pauseAccumMs) / 1000.0F);
         return Math.min(this.segmentDurationSec, sec);
      } else {
         return 0.0F;
      }
   }

   public float getProgress() {
      return this.segmentDurationSec <= 0.01F ? 0.0F : Math.max(0.0F, Math.min(1.0F, this.getElapsedSec() / this.segmentDurationSec));
   }

   public void setVolume(float vol01) {
      this.currentVolume = Math.max(0.0F, Math.min(1.0F, vol01));
      if (this.sourceId != 0 && hasOpenAlContext()) {
         try {
            AL10.alSourcef(this.sourceId, 4106, this.currentVolume);
         } catch (Throwable var3) {
         }
      }
   }

   public void togglePause() {
      if (this.playing && this.sourceId != 0 && hasOpenAlContext()) {
         try {
            if (this.paused) {
               AL10.alSourcePlay(this.sourceId);
               this.pauseAccumMs = this.pauseAccumMs + (System.currentTimeMillis() - this.pausedAtMs);
               this.paused = false;
            } else {
               AL10.alSourcePause(this.sourceId);
               this.pausedAtMs = System.currentTimeMillis();
               this.paused = true;
            }
         } catch (Throwable var2) {
         }
      }
   }

   public void stop() {
      this.decoding = false;
      this.playing = false;
      this.paused = false;
      this.remainingRepeats = 0;
      this.loopForever = false;
      this.cleanupResources();
   }

   public void tick() {
      if (this.playing && !this.paused && this.sourceId != 0) {
         if (!hasOpenAlContext()) {
            this.stop();
         } else {
            try {
               int state = AL10.alGetSourcei(this.sourceId, 4112);
               if (state != 4114) {
                  if (!this.loopForever && this.remainingRepeats <= 0) {
                     this.stop();
                  } else {
                     if (!this.loopForever) {
                        this.remainingRepeats--;
                     }

                     AL10.alSourcePlay(this.sourceId);
                     this.playStartMs = System.currentTimeMillis();
                     this.pauseAccumMs = 0L;
                  }
               }
            } catch (Throwable var2) {
               this.stop();
            }
         }
      }
   }

   public void playSegmentAsync(Path path, float startSec, float endSec, int repeats, boolean loop, float volume01, String triggerLabel) {
      if (path != null && Files.isRegularFile(path)) {
         String fileName = path.getFileName().toString();
         float clampedVol = Math.max(0.0F, Math.min(1.0F, volume01));
         int extraRepeats = Math.max(0, repeats - 1);
         this.currentTrackName = stripExt(fileName);
         this.activeTriggerLabel = triggerLabel != null ? triggerLabel : "";
         this.decoding = true;
         Thread t = new Thread(() -> {
            try {
               UniversalAudioDecoder.DecodedAudio raw = UniversalAudioDecoder.decode(path);
               if (raw == null) {
                  this.decoding = false;
                  return;
               }

               UniversalAudioDecoder.DecodedAudio trimmed = slicePcm(raw, startSec, endSec);
               if (trimmed == null) {
                  this.decoding = false;
                  return;
               }

               MinecraftClient mc = MinecraftClient.getInstance();
               if (mc != null) {
                  mc.execute(() -> this.startOnOpenAl(trimmed, fileName, triggerLabel, extraRepeats, loop, clampedVol));
               } else {
                  this.decoding = false;
               }
            } catch (Throwable var12) {
               this.decoding = false;
            }
         }, "FrostVisuals-MediaDecode");
         t.setDaemon(true);
         t.start();
      }
   }

   private void startOnOpenAl(UniversalAudioDecoder.DecodedAudio audio, String trackName, String triggerLabel, int extraRepeats, boolean loop, float vol) {
      this.decoding = false;
      if (hasOpenAlContext()) {
         this.cleanupResources();

         try {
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
            this.bufferId = buf;
            this.sourceId = src;
            this.currentVolume = vol;
            this.remainingRepeats = extraRepeats;
            this.loopForever = loop;
            this.segmentDurationSec = Math.max(0.1F, audio.durationSec());
            this.currentTrackName = stripExt(trackName);
            this.activeTriggerLabel = triggerLabel != null ? triggerLabel : "";
            this.playStartMs = System.currentTimeMillis();
            this.pauseAccumMs = 0L;
            this.playing = true;
            this.paused = false;
         } catch (Throwable var9) {
            this.cleanupResources();
         }
      }
   }

   private void cleanupResources() {
      if (!hasOpenAlContext()) {
         this.sourceId = 0;
         this.bufferId = 0;
      } else {
         try {
            if (this.sourceId != 0) {
               AL10.alSourceStop(this.sourceId);
               AL10.alSourcei(this.sourceId, 4105, 0);
               AL10.alDeleteSources(this.sourceId);
               this.sourceId = 0;
            }

            if (this.bufferId != 0) {
               AL10.alDeleteBuffers(this.bufferId);
               this.bufferId = 0;
            }
         } catch (Throwable var2) {
            this.sourceId = 0;
            this.bufferId = 0;
         }
      }
   }

   private static boolean hasOpenAlContext() {
      try {
         return ALC10.alcGetCurrentContext() != 0L;
      } catch (Throwable var1) {
         return false;
      }
   }

   private static UniversalAudioDecoder.DecodedAudio slicePcm(UniversalAudioDecoder.DecodedAudio raw, float startSec, float endSec) {
      int channels = Math.max(1, raw.channels());
      int totalFrames = raw.pcm().remaining() / channels;
      if (totalFrames <= 0) {
         return null;
      } else {
         int startFrame = Math.max(0, Math.min(totalFrames - 1, Math.round(Math.max(0.0F, startSec) * raw.sampleRate())));
         int endFrame = endSec > startSec + 0.1F ? Math.max(startFrame + 1, Math.min(totalFrames, Math.round(endSec * raw.sampleRate()))) : totalFrames;
         int sliceFrames = endFrame - startFrame;
         if (sliceFrames <= 0) {
            return null;
         } else {
            int sliceSamples = sliceFrames * channels;
            ShortBuffer sliced = BufferUtils.createShortBuffer(sliceSamples);
            int baseIdx = startFrame * channels;

            for (int i = 0; i < sliceSamples; i++) {
               sliced.put(raw.pcm().get(baseIdx + i));
            }

            sliced.flip();
            float durSec = (float)sliceFrames / Math.max(1, raw.sampleRate());
            return new UniversalAudioDecoder.DecodedAudio(sliced, raw.alFormat(), channels, raw.sampleRate(), durSec);
         }
      }
   }

   private static String stripExt(String name) {
      int dot = name.lastIndexOf(46);
      return dot > 0 ? name.substring(0, dot) : name;
   }
}
