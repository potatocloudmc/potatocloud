package net.potatocloud.plugins.optional.proxy.commands;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.potatocloud.common.config.Config;
import net.potatocloud.plugins.optional.proxy.ProxyPlugin;
import net.potatocloud.plugins.shared.MessagesConfig;

import java.util.Collections;
import java.util.List;

public class ProxyCommand implements SimpleCommand {

    private final ProxyPlugin plugin;
    private final Config config;
    private final MessagesConfig messages;

    public ProxyCommand(ProxyPlugin plugin, Config config, MessagesConfig messages) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
    }

    @Override
    public void execute(Invocation invocation) {
        final CommandSource source = invocation.source();
        final String[] args = invocation.arguments();

        if (!(source instanceof Player player)) {
            return;
        }

        final String permission = config.get("permission").asString();
        if (!player.hasPermission(permission)) {
            player.sendMessage(messages.get("no-permission"));
            return;
        }

        if (args.length == 1) {
            switch (args[0].toLowerCase()) {
                case "toggle" -> {
                    final boolean state = plugin.isMaintenance();
                    final boolean newState = !state;
                    plugin.setMaintenance(newState);

                    player.sendMessage(newState
                            ? messages.get("now_maintenance")
                            : messages.get("now_not_maintenance"));
                }
                case "reload" -> {
                    config.reload();
                    player.sendMessage(messages.get("reload"));
                }
                default -> sendUsage(player);
            }
            return;
        }

        sendUsage(player);
    }

    private void sendUsage(Player player) {
        player.sendMessage(messages.get("help.toggle"));
        player.sendMessage(messages.get("help.reload"));
    }

    @Override
    public List<String> suggest(Invocation invocation) {
        final CommandSource source = invocation.source();
        final String[] args = invocation.arguments();

        if (!(source instanceof Player player)) {
            return Collections.emptyList();
        }
        final String permission = config.get("permission").asString();
        if (!player.hasPermission(permission)) {
            return Collections.emptyList();
        }

        if (args.length == 0 || args.length == 1) {
            return List.of("toggle", "reload");
        }

        return Collections.emptyList();
    }
}
