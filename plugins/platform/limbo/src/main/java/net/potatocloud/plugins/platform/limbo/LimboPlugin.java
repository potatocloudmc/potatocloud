package net.potatocloud.plugins.platform.limbo;

import net.kyori.adventure.text.Component;
import net.potatocloud.api.event.events.group.GroupUpdatedEvent;
import net.potatocloud.connector.utils.ServiceConnector;
import net.potatocloud.plugins.platform.limbo.listener.MaintenanceListener;
import net.potatocloud.plugins.platform.limbo.listener.MaxPlayersListener;

public final class LimboPlugin extends com.loohp.limbo.plugins.LimboPlugin {

    private ServiceConnector connector;

    @Override
    public void onLoad() {
        connector = new ServiceConnector();
    }

    @Override
    public void onEnable() {
        connector.initCurrentService();
        getServer().getEventsManager().registerEvents(this, new MaxPlayersListener(connector));
        getServer().getEventsManager().registerEvents(this, new MaintenanceListener(connector));

        connector.api().eventBus().subscribe(GroupUpdatedEvent.class, _ -> connector.currentService()
                .filter(service -> service.group().maintenance())
                .ifPresent(_ -> kickPlayers()));
    }

    private void kickPlayers() {
        getServer().getPlayers().stream()
                .filter(player -> !player.hasPermission(ServiceConnector.MAINTENANCE_BYPASS_PERMISSION))
                .forEach(player -> player.disconnect(Component.text("§c" + ServiceConnector.MAINTENANCE_MESSAGE)));
    }

    @Override
    public void onDisable() {
        connector.shutdown();
    }
}
