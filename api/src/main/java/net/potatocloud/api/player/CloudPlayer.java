package net.potatocloud.api.player;

import net.potatocloud.api.property.PropertyHolder;
import net.potatocloud.api.service.Service;

import java.util.Optional;
import java.util.UUID;

/**
 * Represents a player connected to the cloud.
 */
public interface CloudPlayer extends PropertyHolder {

    /**
     * Gets the unique ID of the player.
     *
     * @return the unique ID of the player
     */
    UUID uniqueId();

    /**
     * Gets the username of the player.
     *
     * @return the username of the player
     */
    String username();

    /**
     * Gets the Minecraft protocol version used by the client for this session.
     *
     * @return the client protocol version number
     */
    int protocolVersion();

    /**
     * Gets the connected proxy of the player.
     *
     * @return the connected proxy of the player
     * @throws IllegalStateException if the assigned proxy cannot be resolved
     */
    Service proxy();

    /**
     * Gets the connected service of the player.
     *
     * @return the connected service, or an empty optional if not connected
     */
    Optional<Service> service();

}
