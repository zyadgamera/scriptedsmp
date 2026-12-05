package vexbot.voice;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.ProcessBuilder.Redirect;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.minecraft.class_11555;
import net.minecraft.class_155;
import net.minecraft.class_3264;

final class VoicePack {
   static final String NAMESPACE = "vexbot_voice";
   private static final int STREAM_BYTES = 262144;
   private static final long MAX_PACK_BYTES = 251658240L;
   private static final List<String> CONVERTIBLE = List.of("mp3", "wav", "m4a", "aac", "flac", "opus", "webm", "wma", "aif", "aiff", "mp4", "ogx");

   private VoicePack() {
   }

   static VoicePack.Built build(Path dir, int distance) throws IOException {
      List<String> notes = new ArrayList<>();
      Map<VoiceLines.Event, List<byte[]>> clips = new EnumMap<>(VoiceLines.Event.class);
      VoicePack.Tools tools = null;
      long size = 0L;

      for (VoiceLines.Event e : VoiceLines.Event.values()) {
         List<byte[]> list = new ArrayList<>();
         clips.put(e, list);
         Path sub = dir.resolve(e.key);
         if (Files.isDirectory(sub)) {
            List<Path> files;
            try (Stream<Path> s = Files.list(sub)) {
               files = s.filter(x$0 -> Files.isRegularFile(x$0))
                  .sorted((a, b) -> a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString()))
                  .toList();
            }

            for (Path f : files) {
               String name = f.getFileName().toString();
               String ext = ext(name);
               boolean ogg = ext.equals("ogg") || ext.equals("oga");
               if (ogg || CONVERTIBLE.contains(ext)) {
                  byte[] src = Files.readAllBytes(f);
                  VoicePack.Ogg kind = ogg ? oggKind(src) : VoicePack.Ogg.OTHER;
                  byte[] out = src;
                  if (kind != VoicePack.Ogg.VORBIS_MONO) {
                     if (tools == null) {
                        tools = VoicePack.Tools.find();
                     }

                     byte[] conv = tools.any() ? convert(dir, f, src, tools) : null;
                     if (conv != null && oggKind(conv) == VoicePack.Ogg.VORBIS_MONO) {
                        out = conv;
                     } else if (conv != null && kind != VoicePack.Ogg.VORBIS_STEREO) {
                        out = conv;
                        notes.add(
                           e.key
                              + "/"
                              + name
                              + ": converted to stereo only (this ffmpeg has no libvorbis, and there is no sox), so it won't get quieter with distance; upload a mono .ogg to fix that"
                        );
                     } else {
                        if (kind != VoicePack.Ogg.VORBIS_STEREO) {
                           if (tools.any()) {
                              notes.add(e.key + "/" + name + ": could not be converted; save it as a mono .ogg (Ogg Vorbis)");
                           } else {
                              notes.add(
                                 e.key
                                    + "/"
                                    + name
                                    + (
                                       kind == VoicePack.Ogg.OPUS
                                          ? ": Ogg Opus can't be played; save it as Ogg Vorbis (or install ffmpeg on the server)"
                                          : ": only .ogg files play as they are; convert it to .ogg (or install ffmpeg on the server)"
                                    )
                              );
                           }
                           continue;
                        }

                        notes.add(e.key + "/" + name + ": stereo, so it won't get quieter with distance (make it mono)");
                     }
                  }

                  if (size + out.length > 251658240L) {
                     notes.add(e.key + "/" + name + ": left out, the clips are over 240 MB together");
                  } else {
                     size += out.length;
                     list.add(out);
                  }
               }
            }
         }
      }

      if (Files.isDirectory(dir)) {
         long loose;
         try (Stream<Path> s = Files.list(dir)) {
            loose = s.filter(x$0 -> Files.isRegularFile(x$0))
               .map(fx -> ext(fx.getFileName().toString()))
               .filter(x -> x.equals("ogg") || x.equals("oga") || CONVERTIBLE.contains(x))
               .count();
         }

         if (loose > 0L) {
            notes.add(
               loose
                  + " audio file(s) are in "
                  + dir.getFileName()
                  + " itself, where they aren't played: move each into a subfolder (spawn, fight, kill, death, totem_pop or heal)"
            );
         }
      }

      Map<VoiceLines.Event, Integer> counts = new EnumMap<>(VoiceLines.Event.class);
      clips.forEach((ex, lx) -> counts.put(ex, lx.size()));
      if (counts.values().stream().allMatch(n -> n == 0)) {
         return new VoicePack.Built(null, null, counts, distance, notes);
      } else {
         JsonObject sounds = new JsonObject();
         ByteArrayOutputStream bytes = new ByteArrayOutputStream();

         try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            put(zip, "pack.mcmeta", packMeta().getBytes(StandardCharsets.UTF_8));

            for (VoiceLines.Event ex : VoiceLines.Event.values()) {
               List<byte[]> l = clips.get(ex);

               for (int i = 0; i < l.size(); i++) {
                  put(zip, "assets/vexbot_voice/sounds/" + ex.key + "/" + i + ".ogg", l.get(i));
                  JsonObject sound = new JsonObject();
                  sound.addProperty("name", "vexbot_voice:" + ex.key + "/" + i);
                  sound.addProperty("attenuation_distance", distance);
                  if (l.get(i).length > 262144) {
                     sound.addProperty("stream", true);
                  }

                  JsonArray arr = new JsonArray();
                  arr.add(sound);
                  JsonObject event = new JsonObject();
                  event.add("sounds", arr);
                  sounds.add(ex.key + "." + i, event);
               }
            }

            put(zip, "assets/vexbot_voice/sounds.json", sounds.toString().getBytes(StandardCharsets.UTF_8));
         }

         byte[] var35 = bytes.toByteArray();
         return new VoicePack.Built(var35, sha1(var35), counts, distance, notes);
      }
   }

   private static String packMeta() {
      class_11555 f = class_155.method_16673().method_70592(class_3264.field_14188);
      JsonArray v = new JsonArray();
      v.add(f.comp_4416());
      v.add(f.comp_4417());
      JsonObject pack = new JsonObject();
      pack.addProperty("description", "VexBot voice lines");
      pack.addProperty("pack_format", f.comp_4416());
      pack.add("min_format", v);
      pack.add("max_format", v);
      JsonObject root = new JsonObject();
      root.add("pack", pack);
      return root.toString();
   }

   private static void put(ZipOutputStream zip, String name, byte[] data) throws IOException {
      ZipEntry entry = new ZipEntry(name);
      entry.setTime(1767225600000L);
      zip.putNextEntry(entry);
      zip.write(data);
      zip.closeEntry();
   }

   private static VoicePack.Ogg oggKind(byte[] b) {
      if (b.length >= 64 && b[0] == 79 && b[1] == 103 && b[2] == 103 && b[3] == 83) {
         int body = 27 + (b[26] & 255);
         if (body + 12 > b.length) {
            return VoicePack.Ogg.OTHER;
         } else if (b[body] == 1 && new String(b, body + 1, 6, StandardCharsets.US_ASCII).equals("vorbis")) {
            return (b[body + 11] & 255) == 1 ? VoicePack.Ogg.VORBIS_MONO : VoicePack.Ogg.VORBIS_STEREO;
         } else {
            return new String(b, body, 8, StandardCharsets.US_ASCII).equals("OpusHead") ? VoicePack.Ogg.OPUS : VoicePack.Ogg.OTHER;
         }
      } else {
         return VoicePack.Ogg.OTHER;
      }
   }

   private static boolean runs(String... cmd) {
      try {
         Process p = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(Redirect.DISCARD).start();
         return p.waitFor(10L, TimeUnit.SECONDS) && p.exitValue() == 0;
      } catch (Exception var2) {
         return false;
      }
   }

   private static byte[] convert(Path dir, Path srcFile, byte[] src, VoicePack.Tools tools) {
      try {
         Path cache = dir.resolve(".converted");
         Files.createDirectories(cache);
         Path out = cache.resolve(sha1(src) + ".ogg");
         if (Files.isRegularFile(out)) {
            return Files.readAllBytes(out);
         } else {
            String in = srcFile.toAbsolutePath().toString();
            Path tmp = cache.resolve(out.getFileName() + ".tmp.ogg");
            Path wav = cache.resolve(out.getFileName() + ".tmp.wav");
            String t = tmp.toAbsolutePath().toString();
            String w = wav.toAbsolutePath().toString();
            List<List<List<String>>> tries = new ArrayList<>();
            if (tools.ffmpeg()) {
               tries.add(List.of(ffmpeg(in, "-ac", "1", "-c:a", "libvorbis", "-q:a", "4", t)));
            }

            if (tools.sox()) {
               tries.add(List.of(List.of("sox", in, "-C", "4", "-c", "1", t)));
            }

            if (tools.ffmpeg() && tools.sox()) {
               tries.add(List.of(ffmpeg(in, "-ac", "1", "-f", "wav", w), List.of("sox", w, "-C", "4", t)));
            }

            if (tools.ffmpeg()) {
               tries.add(List.of(ffmpeg(in, "-ac", "2", "-c:a", "vorbis", "-strict", "-2", t)));
            }

            byte[] var22;
            try {
               Iterator var12 = tries.iterator();

               boolean ok;
               do {
                  if (!var12.hasNext()) {
                     return null;
                  }

                  List<List<String>> steps = (List<List<String>>)var12.next();
                  Files.deleteIfExists(tmp);
                  ok = true;

                  for (List<String> cmd : steps) {
                     ok = ok && exec(cmd);
                  }
               } while (!ok || !Files.isRegularFile(tmp) || Files.size(tmp) <= 0L || oggKind(Files.readAllBytes(tmp)) == VoicePack.Ogg.OTHER);

               Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING);
               var22 = Files.readAllBytes(out);
            } finally {
               Files.deleteIfExists(tmp);
               Files.deleteIfExists(wav);
            }

            return var22;
         }
      } catch (Exception var21) {
         vexbot.VexBot.LOGGER.warn("[VexBot] Voice line {} could not be converted: {}", srcFile, var21.toString());
         return null;
      }
   }

   private static List<String> ffmpeg(String in, String... rest) {
      List<String> cmd = new ArrayList<>(List.of("ffmpeg", "-hide_banner", "-loglevel", "error", "-nostdin", "-y", "-i", in, "-vn"));
      cmd.addAll(List.of(rest));
      return cmd;
   }

   private static boolean exec(List<String> cmd) throws Exception {
      Process p = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(Redirect.DISCARD).start();
      if (!p.waitFor(60L, TimeUnit.SECONDS)) {
         p.destroyForcibly();
         return false;
      } else {
         return p.exitValue() == 0;
      }
   }

   private static String ext(String name) {
      int dot = name.lastIndexOf(46);
      return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
   }

   static String sha1(byte[] data) {
      try {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
      } catch (Exception var2) {
         throw new IllegalStateException(var2);
      }
   }

   record Built(byte[] zip, String sha1, Map<VoiceLines.Event, Integer> counts, int distance, List<String> notes) {
      int total() {
         return this.counts.values().stream().mapToInt(Integer::intValue).sum();
      }
   }

   private static enum Ogg {
      VORBIS_MONO,
      VORBIS_STEREO,
      OPUS,
      OTHER;
   }

   private record Tools(boolean ffmpeg, boolean sox) {
      static VoicePack.Tools find() {
         return new VoicePack.Tools(VoicePack.runs("ffmpeg", "-version"), VoicePack.runs("sox", "--version"));
      }

      boolean any() {
         return this.ffmpeg || this.sox;
      }
   }
}
