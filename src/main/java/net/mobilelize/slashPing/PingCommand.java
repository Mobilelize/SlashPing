package net.mobilelize.slashPing;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class PingCommand implements CommandExecutor {

    private final SlashPing plugin;

    public PingCommand(SlashPing plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {

        // ── Vanish settings ──
        String seePerm           = plugin.getConfig().getString("vanish.see-permission", "slashping.vanish.see");
        String vanishPlaceholder = plugin.getConfig().getString("vanish.placeholder", "%someplugin_vanish%");
        String vanishValue       = plugin.getConfig().getString("vanish.value", "true");

        // ── Message template ──
        String yourPingText = plugin.getConfig().getString(
                "your-ping-text",
                "&#F4B000Your ping is currently %ping%&#F4B000 ms."
        );

        String pingText = plugin.getConfig().getString(
                "ping-text",
                "%player%&#F4B000's ping is currently %ping%&#F4B000 ms."
        );
        String notFound = plugin.getConfig().getString(
                "not-found",
                "&cNo player matching &e%name%&c is connected to this server."
        );

        // ── Ping thresholds ──
        ConfigurationSection pingSection = plugin.getConfig().getConfigurationSection("ping");

        // ── Default color if no thresholds match ──
        String defaultColor = plugin.getConfig().getString("default-color", "&a");

        if (args.length == 0) {
            if (sender instanceof Player player) {
                int pingValue = player.getPing();
                String color = getPingColor(pingValue, pingSection, defaultColor);
                String formatted = yourPingText.replace("%ping%", color + pingValue);
                sender.sendMessage(mobColors.applyColors(formatted));
            } else {
                sender.sendMessage(mobColors.applyColors("&cOnly players can see their own ping."));
                return true;
            }
        } else {
            Player player = Bukkit.getPlayerExact(args[0]);
            String noneFound = mobColors.applyColors(notFound.replace("%name%", args[0]));
            if (player == null) {
                sender.sendMessage(noneFound);
                return true;
            }
            String result = PlaceholderAPI.setPlaceholders(player, vanishPlaceholder);

            boolean isVanished = result.equalsIgnoreCase(vanishValue);
            boolean canSee = sender.hasPermission(seePerm);
            boolean isSelf = (sender instanceof Player) && ((Player) sender).getUniqueId().equals(player.getUniqueId());

            if (!isVanished || canSee || isSelf) {
                int pingValue = player.getPing();
                String color = getPingColor(pingValue, pingSection, defaultColor);
                String formatted = pingText.replace("%ping%", color + pingValue);
                sender.sendMessage(mobColors.applyColors(PlaceholderAPI.setPlaceholders(player, formatted)));
            } else {
                sender.sendMessage(noneFound);
                return true;
            }
        }

        return true;
    }

    /**
     * Iterate thresholds from highest to lowest. Return the first color where ping >= threshold.
     * If none match, return the configured defaultColor.
     */
    private String getPingColor(int ping,
                                ConfigurationSection pingSection,
                                String defaultColor) {
        if (pingSection == null) {
            return defaultColor;
        }

        // Parse all keys as integers and sort descending
        List<Integer> thresholds = pingSection.getKeys(false).stream()
                .map(key -> {
                    try {
                        return Integer.parseInt(key);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.reverseOrder())
                .toList();

        if (thresholds.isEmpty()) {
            return defaultColor;
        }

        // Check from highest to lowest
        for (int threshold : thresholds) {
            if (ping >= threshold) {
                String colorCode = pingSection.getString(String.valueOf(threshold));
                if (colorCode != null) {
                    return colorCode;
                }
            }
        }

        // If no threshold matched, return defaultColor
        return defaultColor;
    }
}
