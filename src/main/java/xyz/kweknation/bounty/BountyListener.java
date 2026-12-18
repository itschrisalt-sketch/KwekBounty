package xyz.kweknation.bounty;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

public final class BountyListener implements Listener {
    private final KwekBountyPlugin plugin;

    public BountyListener(KwekBountyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) return;

        Bounty bounty = plugin.manager().get(victim.getUniqueId());
        if (bounty == null) return;

        Economy eco = plugin.economy();
        if (eco == null) return;

        Messages m = plugin.messages();
        long total = bounty.total();
        double taxPercent = Math.max(0, Math.min(100, plugin.getConfig().getDouble("claim-tax-percent", 0)));
        long payout = total - Math.round(total * taxPercent / 100.0);

        plugin.manager().remove(victim.getUniqueId());
        eco.depositPlayer(killer, (double) payout);

        String amount = m.money(payout);
        if (plugin.getConfig().getBoolean("broadcast-on-claim", true)) {
            Bukkit.broadcast(m.msg("broadcast-claimed", "killer", killer.getName(),
                    "player", victim.getName(), "amount", amount));
        } else {
            m.send(killer, "broadcast-claimed", "killer", killer.getName(),
                    "player", victim.getName(), "amount", amount);
        }

        killer.showTitle(Title.title(
                m.parse(m.raw("claimed-title")),
                m.parse(m.raw("claimed-subtitle"), "amount", amount)));
        killer.playSound(killer.getLocation(), "entity.player.levelup", 1f, 1f);

        if (plugin.getConfig().getBoolean("reward-head", true)) {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(victim);
            head.setItemMeta(meta);
            killer.getInventory().addItem(head).values()
                    .forEach(left -> killer.getWorld().dropItemNaturally(killer.getLocation(), left));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.getConfig().getBoolean("notify-on-join", true)) return;
        Player p = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline()) return;
            Bounty b = plugin.manager().get(p.getUniqueId());
            if (b == null) return;
            plugin.messages().send(p, "join-notify", "total", plugin.messages().money(b.total()));
        }, 60L);
    }
}
