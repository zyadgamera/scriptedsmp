package com.beyondtheoverworld;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.CommandSender;

/** Chat helpers. Everything goes through Adventure components, so no raw colour-code characters ever show up in chat. */
public final class Msg {
    private Msg() {}

    public static void send(CommandSender to, String text, TextColor color) {
        to.sendMessage(Component.text(text, color));
    }

    public static void ok(CommandSender to, String text) {
        send(to, text, NamedTextColor.GREEN);
    }

    public static void err(CommandSender to, String text) {
        send(to, text, NamedTextColor.RED);
    }

    public static void info(CommandSender to, String text) {
        send(to, text, NamedTextColor.YELLOW);
    }
}
