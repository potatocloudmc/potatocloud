package net.potatocloud.node.service.handler;

import net.potatocloud.network.NetworkServer;
import net.potatocloud.network.protocol.PacketContext;
import net.potatocloud.network.protocol.PacketHandler;
import net.potatocloud.network.packets.service.ServiceRemovePacket;
import net.potatocloud.node.service.NodeServiceManager;

public final class ServiceRemoveHandler implements PacketHandler<ServiceRemovePacket> {

    private final NodeServiceManager serviceManager;
    private final NetworkServer server;

    public ServiceRemoveHandler(NodeServiceManager serviceManager, NetworkServer server) {
        this.serviceManager = serviceManager;
        this.server = server;
    }

    @Override
    public void handle(PacketContext<ServiceRemovePacket> ctx) {
        serviceManager.find(ctx.packet().serviceName()).ifPresent(serviceManager::removeService);
        server.broadcast().connectors().exclude(ctx.connection()).send(ctx.packet());
    }
}
