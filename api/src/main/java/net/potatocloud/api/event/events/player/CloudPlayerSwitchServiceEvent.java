package net.potatocloud.api.event.events.player;

import net.potatocloud.api.event.Event;

import java.util.UUID;

/**
 * Event sent when a player connects to their first service or switches services.
 *
 * @param playerUniqueId the unique ID of the player
 * @param playerUsername the username of the player
 * @param previousServiceName the previous service name, or null on the first connection
 * @param newServiceName the name of the service the player connected to
 */
public record CloudPlayerSwitchServiceEvent(UUID playerUniqueId, String playerUsername, String previousServiceName, String newServiceName) implements Event {
}
