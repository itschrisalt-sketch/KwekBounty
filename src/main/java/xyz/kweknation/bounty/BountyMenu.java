package xyz.kweknation.bounty;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class BountyMenu implements InventoryHolder {
    static final int PAGE_SIZE = 45;
    private static final int PREV = 45, POOL = 48, INFO = 49, NEXT = 53;

    private final KwekBountyPlugin plugin;
    private final Map<Integer, UUID> slots = new HashMap<>();
    private final int page;
    private final int pages;
    private final Inventory inventory;

    public BountyMenu(KwekBountyPlugin plugin, int requestedPage) {
        this.plugin = plugin;
        List<Bounty> all = plugin.manager().sorted();
        this.pages = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        this.page = Math.max(0, Math.min(requestedPage, pages - 1));
        Messages m = plugin.messages();
        this.inventory = Bukkit.createInventory(this, 54,
                m.parse(m.raw("gui-title"), "page", String.valueOf(page + 1), "pages", String.valueOf(pages)));
        build(all);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    private void build(List<Bounty> all) {
        Messages m = plugin.messages();

        ItemStack filler = named(Material.BLACK_STAINED_GLASS_PANE, Component.text(" "), List.of());
        for (int i = 45; i < 54; i++) inventory.setItem(i, filler);

        int start = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && start + i < all.size(); i++) {
            Bounty b = all.get(start + i);
            inventory.setItem(i, head(b));
            slots.put(i, b.target());
        }

        if (all.isEmpty()) {
            inventory.setItem(22, named(Material.BARRIER, m.parse("<red><bold>No active bounties"),
                    List.of(m.parse("<gray>Be the first! <yellow>/bounty \\<player> \\<amount>"))));
        }

        if (page > 0) {
            inventory.setItem(PREV, named(Material.ARROW, m.parse("<yellow>Previous page"), List.of()));
        }
        if (page < pages - 1) {
            inventory.setItem(NEXT, named(Material.ARROW, m.parse("<yellow>Next page"), List.of()));
        }

        inventory.setItem(POOL, named(Material.GOLD_INGOT, m.parse("<gold><bold>Bounty Pool"), List.of(
                m.parse("<gray>Active bounties: <yellow>" + plugin.manager().size()),
                m.parse("<gray>Total: <green>" + m.money(plugin.manager().pool())))));

        List<Component> info = new ArrayList<>();
        for (String line : plugin.getConfig().getStringList("messages.gui-info-lore")) info.add(m.parse(line));
        inventory.setItem(INFO, named(Material.OAK_SIGN, m.parse("<yellow><bold>How it works"), info));
    }

    private ItemStack head(Bounty b) {
        Messages m = plugin.messages();
        OfflinePlayer op = Bukkit.getOfflinePlayer(b.target());
        String name = plugin.nameOf(b.target());
        Map.Entry<UUID, Long> top = b.top();
        String topName = top == null ? "-" : plugin.nameOf(top.getKey());
        String topAmount = top == null ? m.money(0) : m.money(top.getValue());
        String online = Bukkit.getPlayer(b.target()) != null ? "<green>Yes" : "<red>No";

        String[] p = {
                "player", name,
                "total", m.money(b.total()),
                "placedby", Messages.players(b.contributors()),
                "top", topName,
                "topamount", topAmount,
                "online", online
        };

        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        meta.setOwningPlayer(op);
        meta.displayName(noItalic(m.parse(m.raw("gui-name"), p)));
        List<Component> lore = new ArrayList<>();
        for (String line : plugin.getConfig().getStringList("messages.gui-lore")) {
            lore.add(noItalic(m.parse(line, p)));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack named(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(noItalic(name));
        List<Component> l = new ArrayList<>();
        for (Component c : lore) l.add(noItalic(c));
        meta.lore(l);
        item.setItemMeta(meta);
        return item;
    }

    private static Component noItalic(Component c) {
        return c.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public void handleClick(Player player, int slot) {
        if (slot == PREV && page > 0) {
            open(player, page - 1);
            return;
        }
        if (slot == NEXT && page < pages - 1) {
            open(player, page + 1);
            return;
        }
        UUID target = slots.get(slot);
        if (target == null) return;

        String name = plugin.nameOf(target);
        Messages m = plugin.messages();
        Bukkit.getScheduler().runTask(plugin, () -> {
            player.closeInventory();
            player.playSound(player.getLocation(), "ui.button.click", 1f, 1.2f);
            Component msg = m.msg("click-add", "player", name)
                    .clickEvent(ClickEvent.suggestCommand("/bounty " + name + " "));
            player.sendMessage(msg);
        });
    }

    private void open(Player player, int newPage) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            player.playSound(player.getLocation(), "ui.button.click", 1f, 1f);
            player.openInventory(new BountyMenu(plugin, newPage).getInventory());
        });
    }
}
