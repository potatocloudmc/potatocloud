package net.potatocloud.node.command.commands;

import net.potatocloud.api.CloudAPI;
import net.potatocloud.api.cluster.ClusterNode;
import net.potatocloud.api.logging.Logger;
import net.potatocloud.api.utils.TimeFormatter;
import net.potatocloud.node.Node;
import net.potatocloud.node.command.Command;
import net.potatocloud.node.command.CommandInfo;
import net.potatocloud.node.utils.SystemUtils;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;

@CommandInfo(name = "info", description = "Shows system and node info", aliases = {"me"})
public final class InfoCommand extends Command {

    public InfoCommand(Logger logger) {
        defaultExecutor(_ -> {
            final Node node = Node.instance();
            final ClusterNode localNode = node.clusterManager().localNode();
            final GlobalMemory memory = SystemUtils.SYSTEM_INFO.getHardware().getMemory();
            final CentralProcessor processor = SystemUtils.SYSTEM_INFO.getHardware().getProcessor();

            logger.info("Version&8: &a" + CloudAPI.VERSION);
            logger.info("Node&8: &a" + localNode.name() + " &8(&a" + localNode.host() + "&8:&a" + localNode.port() + "&8)");
            logger.info("OS&8: &a" + System.getProperty("os.name") + " &8(&a" + System.getProperty("os.version") + "&8, &a" + System.getProperty("os.arch") + "&8)");
            logger.info("User&8: &a" + System.getProperty("user.name"));
            logger.info("Java version&8: &a" + System.getProperty("java.version") + " &8(&a" + System.getProperty("java.vendor") + "&8)");
            logger.info("Uptime&8: &a" + TimeFormatter.formatAsDuration(node.uptime()));
            logger.info("Started At&8: &a" + TimeFormatter.formatAsDateAndTime(node.startupTime()));

            final Runtime runtime = Runtime.getRuntime();
            final long usedNodeMemory = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
            final long maxNodeMemory = runtime.maxMemory() / (1024 * 1024);

            logger.info("Node Memory&8: &a" + usedNodeMemory + " MB &8/ &a" + maxNodeMemory + " MB");

            final int totalMemory = SystemUtils.ram();
            final double availableMemory = memory.getAvailable() / (1024.0 * 1024 * 1024);
            final double usedMemory = totalMemory - availableMemory;

            logger.info("System Memory&8: &a" + String.format("%.2f", usedMemory) + " GB &8/ &a" + totalMemory + " GB");

            final String cpuName = processor.getProcessorIdentifier().getName();
            final int cores = SystemUtils.cpuCores();
            final int threads = processor.getLogicalProcessorCount();

            logger.info("CPU&8: &a" + cpuName + " &8(&a" + cores + " cores&8, &a" + threads + " threads&8)");
        });
    }
}
