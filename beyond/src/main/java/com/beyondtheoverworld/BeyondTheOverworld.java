package com.beyondtheoverworld;

import com.beyondtheoverworld.flower.FlowerCommands;
import com.beyondtheoverworld.flower.FlowerListener;
import com.beyondtheoverworld.flower.FlowerTasks;
import com.beyondtheoverworld.flower.FlowerWorld;
import com.beyondtheoverworld.smp.Manhunt;
import com.beyondtheoverworld.smp.Smp;
import com.beyondtheoverworld.smp.Spleef;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

/**
 * Beyond the Overworld: the ScriptedSMP tools (immortality, manhunt, spleef, ...) and the
 * Flower Dimension in one plugin.
 */
public final class BeyondTheOverworld extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        warnAboutOldJars();
        migrateLegacyConfig();

        Smp smp = new Smp(this);
        Bukkit.getPluginManager().registerEvents(smp, this);
        Bukkit.getPluginManager().registerEvents(new Manhunt(), this);
        Bukkit.getPluginManager().registerEvents(new Spleef(), this);
        Manhunt.startTask();
        PluginCommand smpCmd = getCommand("smp");
        if (smpCmd != null) {
            smpCmd.setExecutor(smp);
            smpCmd.setTabCompleter(smp);
        }

        try {
            if (FlowerWorld.load(this) == null) getLogger().severe("Could not create the flower_dimension world.");
        } catch (Throwable t) {
            getLogger().severe("Flower Dimension failed to load: " + t);
            t.printStackTrace();
        }
        Bukkit.getPluginManager().registerEvents(new FlowerListener(), this);
        FlowerTasks.start(this);
        FlowerCommands fc = new FlowerCommands(this);
        for (String name : new String[]{"fd", "findcherry", "findwithered", "findflower"}) {
            PluginCommand c = getCommand(name);
            if (c != null) {
                c.setExecutor(fc);
                c.setTabCompleter(fc);
            }
        }
        getLogger().info("Beyond the Overworld enabled.");
    }

    @Override
    public void onDisable() {
        Spleef.shutdown();
    }

    /** The two old jars would fight over /smp, /fd and the flower_dimension world. */
    private void warnAboutOldJars() {
        for (String old : new String[]{"ScriptedSMP", "FlowerDimension"}) {
            if (Bukkit.getPluginManager().getPlugin(old) != null) {
                getLogger().severe("The old '" + old + "' plugin is still installed. Remove its jar from /plugins, "
                    + "this plugin replaces it (same commands and world).");
            }
        }
    }

    /** Copies immortality / keepinv / nick / skin data from the old ScriptedSMP folder once. */
    private void migrateLegacyConfig() {
        if (getConfig().getBoolean("migrated-from-scriptedsmp", false)) return;
        File legacy = new File(getDataFolder().getParentFile(), "ScriptedSMP/config.yml");
        if (legacy.isFile()) {
            YamlConfiguration old = YamlConfiguration.loadConfiguration(legacy);
            getConfig().set("immortal", old.getStringList("immortal"));
            getConfig().set("keepinv", old.getStringList("keepinv"));
            ConfigurationSection ov = old.getConfigurationSection("overrides");
            if (ov != null) getConfig().set("overrides", ov);
            getLogger().info("Imported settings from the old ScriptedSMP config.");
        }
        getConfig().set("migrated-from-scriptedsmp", true);
        saveConfig();
    }
}
