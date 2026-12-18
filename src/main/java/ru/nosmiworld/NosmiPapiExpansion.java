package ru.nosmiworld;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.text.NumberFormat;
import java.util.Locale;

public class NosmiPapiExpansion extends PlaceholderExpansion {

    private final NosmiNosmikiAndTitles plugin;

    public NosmiPapiExpansion(NosmiNosmikiAndTitles plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "nosmiki";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Nosmiworld";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.1";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";
        long bal = plugin.getNosmiki(player.getUniqueId());

        if (params.equalsIgnoreCase("balance")) {
            return String.valueOf(bal);
        }
        if (params.equalsIgnoreCase("balance_formatted")) {
            return NumberFormat.getInstance(Locale.US).format(bal).replace(",", " ");
        }
        if (params.equalsIgnoreCase("title")) {
            return plugin.getFormattedTitle(player.getUniqueId());
        }
        return null;
    }
}
