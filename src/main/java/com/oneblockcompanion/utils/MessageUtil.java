package com.oneblockcompanion.utils;

import org.bukkit.ChatColor;

public final class MessageUtil {

    private MessageUtil() {}

    private static final String PREFIX = ChatColor.DARK_AQUA + "[OBC] " + ChatColor.RESET;

    public static String prefix(String message) {
        return PREFIX + message;
    }

    public static String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    public static String info(String message) {
        return prefix(ChatColor.WHITE + message);
    }

    public static String error(String message) {
        return prefix(ChatColor.RED + message);
    }

    public static String value(String label, Object value) {
        return prefix(ChatColor.GRAY + label + ": " + ChatColor.WHITE + value);
    }
}