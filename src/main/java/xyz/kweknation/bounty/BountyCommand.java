package xyz.kweknation.bounty;

import net.kyori.adventure.text.Component;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;

public final class BountyCommand implements CommandExecutor, TabCompleter {
    private final KwekBountyPlugin plugin;

    public BountyCommand(KwekBountyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("kwekbounty.use")) {
            plugin.messages().send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            help(sender);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> help(sender);
            case "list" -> list(sender);
            case "check" -> check(sender, args);
            case "remove" -> remove(sender, args);
            case "reload" -> reload(sender);
            default -> place(sender, args);
        }
        return true;
    }

    private void help(CommandSender sender) {
        Messages m = plugin.messages();
        for (String line : plugin.getConfig().getStringList("messages.help")) {
            sender.sendMessage(m.parse(line));
        }
        if (sender.hasPermission("kwekbounty.admin")) {
            sender.sendMessage(m.parse("<yellow>/bounty remove \\<player> <gray>- remove a bounty and refund (admin)"));
            sender.sendMessage(m.parse("<yellow>/bounty reload <gray>- reload config (admin)"));
        }
    }

    private void list(CommandSender sender) {
        if (!(sender instanceof Player p)) {
            plugin.messages().send(sender, "players-only");
            return;
        }
        p.playSound(p.getLocation(), "ui.button.click", 1f, 1f);
        p.openInventory(new BountyMenu(plugin, 0).getInventory());
    }

    private void check(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (args.length < 2) {
            m.send(sender, "usage");
            return;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            m.send(sender, "player-not-found", "player", args[1]);
            return;
        }
        Bounty b = plugin.manager().get(target.getUniqueId());
        String name = plugin.nameOf(target.getUniqueId());
        if (b == null) {
            m.send(sender, "no-bounty", "player", name);
            return;
        }
        m.send(sender, "check", "player", name, "total", m.money(b.total()),
                "placedby", Messages.players(b.contributors()));
    }

    private void remove(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (!sender.hasPermission("kwekbounty.admin")) {
            m.send(sender, "no-permission");
            return;
        }
        if (args.length < 2) {
            m.send(sender, "usage");
            return;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            m.send(sender, "player-not-found", "player", args[1]);
            return;
        }
        Bounty b = plugin.manager().remove(target.getUniqueId());
        String name = plugin.nameOf(target.getUniqueId());
        if (b == null) {
            m.send(sender, "no-bounty", "player", name);
            return;
        }
        Economy eco = plugin.economy();
        if (eco != null) {
            for (Map.Entry<UUID, Long> e : b.contributions().entrySet()) {
                eco.depositPlayer(Bukkit.getOfflinePlayer(e.getKey()), (double) e.getValue());
            }
        }
        m.send(sender, "removed", "player", name, "placedby", Messages.players(b.contributors()));
    }

    private void reload(CommandSender sender) {
        if (!sender.hasPermission("kwekbounty.admin")) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        plugin.reloadConfig();
        plugin.messages().send(sender, "reloaded");
    }

    private void place(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (!(sender instanceof Player placer)) {
            m.send(sender, "players-only");
            return;
        }
        if (args.length < 2) {
            m.send(sender, "usage");
            return;
        }

        OfflinePlayer target = resolve(args[0]);
        if (target == null) {
            m.send(sender, "player-not-found", "player", args[0]);
            return;
        }
        if (!plugin.getConfig().getBoolean("allow-self", false)
                && target.getUniqueId().equals(placer.getUniqueId())) {
            m.send(sender, "cannot-self");
            return;
        }

        OptionalLong parsed = MoneyUtil.parse(args[1]);
        if (parsed.isEmpty()) {
            m.send(sender, "invalid-amount");
            return;
        }
        long amount = parsed.getAsLong();
        long min = plugin.getConfig().getLong("min-amount", 1000);
        long max = plugin.getConfig().getLong("max-amount", 0);
        if (amount < min) {
            m.send(sender, "too-low", "min", m.money(min));
            return;
        }
        if (max > 0 && amount > max) {
            m.send(sender, "too-high", "max", m.money(max));
            return;
        }

        Economy eco = plugin.economy();
        if (eco == null) {
            m.send(sender, "economy-missing");
            return;
        }
        if (!eco.has(placer, (double) amount)) {
            m.send(sender, "not-enough-money", "amount", m.money(amount));
            return;
        }
        EconomyResponse response = eco.withdrawPlayer(placer, (double) amount);
        if (!response.transactionSuccess()) {
            m.send(sender, "payment-failed", "error", String.valueOf(response.errorMessage));
            return;
        }

        UUID targetId = target.getUniqueId();
        Bounty b = plugin.manager().add(targetId, placer.getUniqueId(), amount);
        String targetName = plugin.nameOf(targetId);
        String total = m.money(b.total());

        m.send(placer, "placed", "amount", m.money(amount), "player", targetName, "total", total);
        placer.playSound(placer.getLocation(), "entity.experience_orb.pickup", 1f, 1f);

        Player online = target.getPlayer();
        if (online != null && !online.equals(placer)) {
            m.send(online, "placed-target", "total", total);
            online.playSound(online.getLocation(), "block.note_block.bass", 1f, 0.7f);
        }

        if (plugin.getConfig().getBoolean("broadcast-on-place", true)) {
            Component broadcast = m.msg("broadcast-placed", "placer", placer.getName(),
                    "amount", m.money(amount), "player", targetName, "total", total);
            for (Player pl : Bukkit.getOnlinePlayers()) {
                if (!pl.equals(placer)) pl.sendMessage(broadcast);
            }
            Bukkit.getConsoleSender().sendMessage(broadcast);
        }
    }

    private OfflinePlayer resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        OfflinePlayer off = Bukkit.getOfflinePlayerIfCached(name);
        if (off != null && off.hasPlayedBefore()) return off;
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("kwekbounty.use")) return out;
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> options = new ArrayList<>(List.of("list", "check", "help"));
            if (sender.hasPermission("kwekbounty.admin")) {
                options.add("remove");
                options.add("reload");
            }
            for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName());
            for (String o : options) if (o.toLowerCase(Locale.ROOT).startsWith(prefix)) out.add(o);
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> options = new ArrayList<>();
            if (sub.equals("check") || sub.equals("remove")) {
                for (Bounty b : plugin.manager().sorted()) options.add(plugin.nameOf(b.target()));
            } else if (!sub.equals("list") && !sub.equals("help") && !sub.equals("reload")) {
                options.addAll(List.of("1000", "5000", "10000", "50k", "100k", "1m"));
            }
            for (String o : options) if (o.toLowerCase(Locale.ROOT).startsWith(prefix)) out.add(o);
        }
        return out;
    }
}
