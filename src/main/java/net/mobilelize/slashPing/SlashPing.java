package net.mobilelize.slashPing;

import org.bukkit.plugin.java.JavaPlugin;

public final class SlashPing extends JavaPlugin {

    @Override
    public void onEnable() {
        // Plugin startup logic
        saveDefaultConfig();

        // Register command
        getCommand("ping").setExecutor(new PingCommand(this));
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }
}
