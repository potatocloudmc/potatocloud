package net.potatocloud.plugins.platform.velocity.listener;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.KickedFromServerEvent;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.proxy.ProxyServer;
import net.potatocloud.api.service.Service;
import net.potatocloud.connector.ConnectorAPI;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FallbackListener {

    private final ProxyServer server;
    private final ConnectorAPI api;
    
    // services to skip when looking for a fallback
    private final Map<UUID, Set<String>> rejectedServices = new ConcurrentHashMap<>();

    public FallbackListener(ProxyServer server, ConnectorAPI api) {
        this.server = server;
        this.api = api;
    }

    @Subscribe
    public void onPlayerChooseInitialServer(PlayerChooseInitialServerEvent event) {
        final Optional<Service> fallback = api.serviceManager().findBestFallback();
        if (fallback.isEmpty()) {
            return;
        }

        server.getServer(fallback.get().name()).ifPresent(event::setInitialServer);
    }

    @Subscribe
    public void onKicked(KickedFromServerEvent event) {
        // the player only failed to switch servers, so velocity keeps them on their current one
        if (event.kickedDuringServerConnect()) {
            return;
        }

        final Set<String> rejected = rejectedServices.computeIfAbsent(event.getPlayer().getUniqueId(), _ -> ConcurrentHashMap.newKeySet());
        rejected.add(event.getServer().getServerInfo().getName());

        final Optional<Service> fallback = api.serviceManager().fallbackServices().stream()
                .filter(service -> !rejected.contains(service.name()))
                .filter(Service::running)
                .filter(service -> !service.full())
                .filter(service -> !service.group().maintenance())
                .min(Comparator.comparingInt(Service::playerCount));

        if (fallback.isEmpty()) {
            return;
        }

        server.getServer(fallback.get().name())
                .ifPresent(fallbackServer -> event.setResult(KickedFromServerEvent.RedirectPlayer.create(fallbackServer)));
    }

    @Subscribe
    public void onServerPostConnect(ServerPostConnectEvent event) {
        rejectedServices.remove(event.getPlayer().getUniqueId());
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        rejectedServices.remove(event.getPlayer().getUniqueId());
    }
}
