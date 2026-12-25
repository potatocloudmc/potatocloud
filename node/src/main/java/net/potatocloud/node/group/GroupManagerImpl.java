package net.potatocloud.node.group;

import net.potatocloud.api.CloudAPI;
import net.potatocloud.api.cluster.ClusterNode;
import net.potatocloud.api.event.EventBus;
import net.potatocloud.api.event.events.group.GroupCreatedEvent;
import net.potatocloud.api.event.events.group.GroupDeletedEvent;
import net.potatocloud.api.event.events.group.GroupUpdatedEvent;
import net.potatocloud.api.group.Group;
import net.potatocloud.api.group.GroupManager;
import net.potatocloud.api.logging.Logger;
import net.potatocloud.api.template.Template;
import net.potatocloud.common.FileUtils;
import net.potatocloud.network.NetworkServer;
import net.potatocloud.network.packets.group.GroupAddPacket;
import net.potatocloud.network.packets.group.GroupDeletePacket;
import net.potatocloud.network.packets.group.GroupUpdatePacket;
import net.potatocloud.network.packets.group.RequestGroupsPacket;
import net.potatocloud.node.Node;
import net.potatocloud.node.cluster.ClusterManagerImpl;
import net.potatocloud.node.group.config.GroupStorage;
import net.potatocloud.network.packets.group.GroupsResponsePacket;
import net.potatocloud.node.group.handlers.GroupAddHandler;
import net.potatocloud.node.group.handlers.GroupDeleteHandler;
import net.potatocloud.node.group.handlers.GroupUpdateHandler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public final class GroupManagerImpl implements GroupManager {

    private final List<Group> groups = new ArrayList<>();

    private final Path groupsPath;

    private final NetworkServer server;
    private final Logger logger;
    private final ClusterManagerImpl clusterManager;
    private final EventBus eventBus;

    public GroupManagerImpl(Path groupsPath, NetworkServer server, Logger logger, ClusterManagerImpl clusterManager, EventBus eventBus) {
        this.groupsPath = groupsPath;
        this.server = server;
        this.logger = logger;
        this.clusterManager = clusterManager;
        this.eventBus = eventBus;

        server.on(RequestGroupsPacket.class, ctx -> ctx.reply(new GroupsResponsePacket(groups())));
        server.on(GroupUpdatePacket.class, new GroupUpdateHandler(this, server, clusterManager, eventBus));
        server.on(GroupAddPacket.class, new GroupAddHandler(this, server, clusterManager, eventBus));
        server.on(GroupDeletePacket.class, new GroupDeleteHandler(this, server, clusterManager, eventBus));

        loadGroups();
    }

    @Override
    public Optional<Group> find(String name) {
        return groups.stream()
                .filter(group -> group.name().equalsIgnoreCase(name))
                .findFirst();
    }

    @Override
    public List<Group> groups() {
        return Collections.unmodifiableList(groups);
    }

    @Override
    public void create(Group group) {
        if (exists(group.name())) {
            return;
        }

        addGroup(group);

        server.broadcast().connectors().send(new GroupAddPacket(group));
        clusterManager.broadcast(new GroupAddPacket(group));
        eventBus.publish(new GroupCreatedEvent(group.name()));

        logger.info("Group &a" + group.name() + " &7was successfully created");
    }

    public void addGroup(Group group) {
        if (group == null || exists(group.name())) {
            return;
        }

        if (isLocal(group)) {
            for (Template template : group.templates()) {
                Node.instance().templateManager().create(template);
            }
            GroupStorage.save(group, groupsPath);
        }
        groups.add(group);
    }

    public void registerGroup(Group group) {
        if (group == null || exists(group.name())) {
            return;
        }
        groups.add(group);
    }

    public void unregisterGroup(String name) {
        groups.removeIf(group -> group.name().equalsIgnoreCase(name));
    }

    @Override
    public void delete(Group group) {
        if (!exists(group.name())) {
            return;
        }

        clusterManager.broadcast(new GroupDeletePacket(group.name()));
        deleteLocal(group).join();

        server.broadcast().connectors().send(new GroupDeletePacket(group.name()));
        eventBus.publish(new GroupDeletedEvent(group.name()));
    }

    public CompletableFuture<Void> deleteLocal(Group group) {
        final CompletableFuture<Void> stopped = isLocal(group)
                ? CloudAPI.instance().serviceManager().stop(group)
                : CompletableFuture.completedFuture(null);
                
        groups.remove(group);

        final Path filePath = groupsPath.resolve(group.name() + ".yml");
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            logger.error("Failed to delete group file for: " + group.name());
        }
        return stopped;
    }

    @Override
    public void update(Group group) {
        if (isLocal(group)) {
            GroupStorage.save(group, groupsPath);
        }

        final GroupUpdatePacket updatePacket = GroupUpdatePacket.of(group);
        server.broadcast().connectors().send(updatePacket);
        clusterManager.broadcast(updatePacket);
        eventBus.publish(new GroupUpdatedEvent(group.name()));
    }

    public boolean isLocal(Group group) {
        return clusterManager.isLocal(group.node().map(ClusterNode::name).orElse(null));
    }

    private void loadGroups() {
        if (Files.notExists(groupsPath)) {
            return;
        }

        FileUtils.list(groupsPath).stream()
                .filter(Files::isRegularFile)
                .filter(path -> path.toString().endsWith(".yml"))
                .forEach(path -> {
                    try {
                        groups.add(GroupStorage.load(path));
                    } catch (Exception e) {
                        logger.error("Failed to load group file &a" + path.getFileName() + "&8: &c" + e.getMessage());
                    }
                });
    }

    public Path groupsPath() {
        return groupsPath;
    }
}
