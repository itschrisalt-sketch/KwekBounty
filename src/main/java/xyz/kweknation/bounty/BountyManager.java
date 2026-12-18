package xyz.kweknation.bounty;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public final class BountyManager {
    private final KwekBountyPlugin plugin;
    private final File file;
    private final Map<UUID, Bounty> bounties = new LinkedHashMap<>();

    public BountyManager(KwekBountyPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "bounties.yml");
    }

    public void load() {
        bounties.clear();
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("bounties");
        if (root == null) return;
        for (String targetKey : root.getKeys(false)) {
            try {
                UUID target = UUID.fromString(targetKey);
                ConfigurationSection sec = root.getConfigurationSection(targetKey);
                if (sec == null) continue;
                Bounty b = new Bounty(target);
                for (String placerKey : sec.getKeys(false)) {
                    long amount = sec.getLong(placerKey);
                    if (amount > 0) b.add(UUID.fromString(placerKey), amount);
                }
                if (b.total() > 0) bounties.put(target, b);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Skipping invalid entry in bounties.yml: " + targetKey);
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Bounty b : bounties.values()) {
            for (Map.Entry<UUID, Long> e : b.contributions().entrySet()) {
                yaml.set("bounties." + b.target() + "." + e.getKey(), e.getValue());
            }
        }
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not save bounties.yml", ex);
        }
    }

    public Bounty get(UUID target) {
        return bounties.get(target);
    }

    public Bounty add(UUID target, UUID placer, long amount) {
        Bounty b = bounties.computeIfAbsent(target, Bounty::new);
        b.add(placer, amount);
        save();
        return b;
    }

    public Bounty remove(UUID target) {
        Bounty b = bounties.remove(target);
        if (b != null) save();
        return b;
    }

    public List<Bounty> sorted() {
        List<Bounty> list = new ArrayList<>(bounties.values());
        list.sort(Comparator.comparingLong(Bounty::total).reversed());
        return list;
    }

    public long pool() {
        long sum = 0;
        for (Bounty b : bounties.values()) sum += b.total();
        return sum;
    }

    public int size() {
        return bounties.size();
    }
}
