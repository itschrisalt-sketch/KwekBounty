package xyz.kweknation.bounty;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;

public final class Messages {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final KwekBountyPlugin plugin;

    public Messages(KwekBountyPlugin plugin) {
        this.plugin = plugin;
    }

    public String raw(String key) {
        return plugin.getConfig().getString("messages." + key, key);
    }

    /** Replaces {key} placeholders (pairs of key, value) and parses MiniMessage. */
    public Component parse(String text, String... pairs) {
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            text = text.replace("{" + pairs[i] + "}", pairs[i + 1]);
        }
        return MM.deserialize(text);
    }

    /** Message with the prefix in front. */
    public Component msg(String key, String... pairs) {
        return parse(raw("prefix") + raw(key), pairs);
    }

    public void send(CommandSender to, String key, String... pairs) {
        to.sendMessage(msg(key, pairs));
    }

    public String money(long amount) {
        return plugin.getConfig().getString("currency-symbol", "₱") + MoneyUtil.compact(amount);
    }

    public static String players(int n) {
        return n + (n == 1 ? " player" : " players");
    }
}
