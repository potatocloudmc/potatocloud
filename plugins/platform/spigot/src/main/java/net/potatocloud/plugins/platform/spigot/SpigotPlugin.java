package net.potatocloud.plugins.platform.spigot;

import net.potatocloud.api.event.events.group.GroupUpdatedEvent;
import net.potatocloud.connector.utils.ServiceConnector;
import net.potatocloud.plugins.platform.spigot.listener.MaintenanceListener;
import net.potatocloud.plugins.platform.spigot.listener.MaxPlayersListener;
import org.bukkit.plugin.java.JavaPlugin;

public final class SpigotPlugin extends JavaPlugin {

    private ServiceConnector connector;

    @Override
    public void onLoad() {
        connector = new ServiceConnector();
    }

    @Override
    public void onEnable() {
        connector.initCurrentService();
        getServer().getPluginManager().registerEvents(new MaxPlayersListener(connector), this);
        getServer().getPluginManager().registerEvents(new MaintenanceListener(connector), this);

        connector.api().eventBus().subscribe(GroupUpdatedEvent.class, _ -> connector.currentService()
                .filter(service -> service.group().maintenance())
                .ifPresent(_ -> getServer().getScheduler().runTask(this, this::kickPlayers)));
    }

    private void kickPlayers() {
        getServer().getOnlinePlayers().stream()
                .filter(player -> !player.hasPermission(ServiceConnector.MAINTENANCE_BYPASS_PERMISSION))
                .forEach(player -> player.kickPlayer("§c" + ServiceConnector.MAINTENANCE_MESSAGE));
    }

    @Override
    public void onDisable() {
        connector.shutdown();
    }
}
