package vexbot.net;

import net.minecraft.class_2540;
import net.minecraft.class_2960;
import net.minecraft.class_8710;
import net.minecraft.class_9139;
import net.minecraft.class_8710.class_9154;

public record SettingsClick(String key, boolean forward, boolean big) implements class_8710 {
   public static final class_2960 CHANNEL = class_2960.method_60654("vexbot:settings_click");
   public static final class_9154<SettingsClick> TYPE = new class_9154(CHANNEL);
   public static final class_9139<class_2540, SettingsClick> CODEC = class_8710.method_56484((payload, buf) -> {
      buf.method_10788(payload.key(), 64);
      buf.method_52964(payload.forward());
      buf.method_52964(payload.big());
   }, buf -> new SettingsClick(buf.method_10800(64), buf.readBoolean(), buf.readBoolean()));

   public class_9154<? extends class_8710> method_56479() {
      return TYPE;
   }
}
