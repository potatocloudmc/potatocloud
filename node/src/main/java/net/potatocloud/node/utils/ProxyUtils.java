package net.potatocloud.node.utils;

import net.potatocloud.api.group.Group;
import net.potatocloud.api.platform.Platform;
import net.potatocloud.api.property.DefaultProperties;
import net.potatocloud.node.Node;

import java.util.List;

public final class ProxyUtils {

    private ProxyUtils() {
    }

    public static Group getProxyGroup() {
        return getProxyGroups().stream().findFirst().orElse(null);
    }

    public static List<Group> getProxyGroups() {
        return Node.instance().groupManager().groups().stream()
                .filter(group -> Node.instance().platformManager().find(group.platformName()).filter(Platform::proxy).isPresent())
                .toList();
    }

    public static boolean isProxyModernForwarding() {
        final Group proxyGroup = getProxyGroup();
        return proxyGroup != null && proxyGroup.get(DefaultProperties.VELOCITY_MODERN_FORWARDING);
    }
}
