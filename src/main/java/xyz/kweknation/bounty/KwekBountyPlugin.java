package xyz.kweknation.bounty;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

public final class KwekBountyPlugin extends JavaPlugin {
    private BountyManager manager;
    private Messages messages;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        messages = new Messages(this);
        manager = new BountyManager(this);
        manager.load();

        BountyCommand command = new BountyCommand(this);
        PluginCommand pc = getCommand("bounty");
        if (pc != null) {
            pc.setExecutor(command);
            pc.setTabCompleter(command);
        }
        Bukkit.getPluginManager().registerEvents(new BountyListener(this), this);
        Bukkit.getPluginManager().registerEvents(new MenuListener(), this);

        // Economy providers can register slightly after us, so check on the first tick.
        Bukkit.getScheduler().runTask(this, () -> {
            if (economy() == null) {
                getLogger().severe("No Vault economy found! Install Vault + an economy plugin (EssentialsX, CMI, ...).");
            }
        });
        getLogger().info("KwekBounty enabled with " + manager.size() + " active bounties.");
    }

    @Override
    public void onDisable() {
        if (manager != null) manager.save();
    }

    public BountyManager manager() {
        return manager;
    }

    public Messages messages() {
        return messages;
    }

    public Economy economy() {
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        return rsp == null ? null : rsp.getProvider();
    }

    public String nameOf(UUID id) {
        OfflinePlayer op = Bukkit.getOfflinePlayer(id);
        String n = op.getName();
        return n == null ? "Unknown" : n;
    }
}
