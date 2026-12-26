package net.potatocloud.node.command.commands;

import net.potatocloud.api.cluster.ClusterNode;
import net.potatocloud.api.group.Group;
import net.potatocloud.api.group.GroupManager;
import net.potatocloud.api.logging.Logger;
import net.potatocloud.api.property.DefaultProperties;
import net.potatocloud.api.property.PropertyKey;
import net.potatocloud.api.service.Service;
import net.potatocloud.api.service.ServiceManager;
import net.potatocloud.api.template.Template;
import net.potatocloud.common.InputValidator;
import net.potatocloud.common.PropertyUtil;
import net.potatocloud.node.Node;
import net.potatocloud.node.command.ArgumentType;
import net.potatocloud.node.command.Command;
import net.potatocloud.node.command.CommandInfo;
import net.potatocloud.node.command.SubCommand;
import net.potatocloud.node.setup.setups.GroupConfigurationSetup;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@CommandInfo(name = "group", description = "Manage groups", aliases = {"groups"})
public class GroupCommand extends Command {

    public GroupCommand(Logger logger, GroupManager groupManager, ServiceManager serviceManager) {
        final Node node = Node.instance();

        defaultExecutor(_ -> sendHelp());

        sub("create", "Create a new group")
                .executes(_ -> node.setupManager().startSetup(new GroupConfigurationSetup(
                        node.console(),
                        node.screenManager(),
                        groupManager,
                        node.platformManager(),
                        node.config().cluster().name())
                ));

        sub("delete", "Delete a group")
                .argument(ArgumentType.Group("group"))
                .executes(ctx -> {
                    final Group group = ctx.get("group");

                    groupManager.delete(group);
                    logger.info("&7Group &a" + group.name() + " &7was deleted");
                });

        sub("list", "List all groups")
                .executes(_ -> {
                    final List<Group> groups = groupManager.groups();

                    if (groups.isEmpty()) {
                        logger.info("There are &cno &7groups");
                        return;
                    }

                    logger.info("Loaded groups&8:");
                    for (Group group : groups) {
                        logger.info("&8» &a" + group.name() +
                                " &7- Platform: &a" + group.platformName() + " " + group.platformVersionName() +
                                " &7- Services: &a" + group.services().stream().filter(Service::running).count() + "&8/&a" + group.maxServices() +
                                " &7- Players: &a" + group.players().size());
                    }
                });

        sub("info", "Show details of a group")
                .argument(ArgumentType.Group("group"))
                .executes(ctx -> {
                    final Group group = ctx.get("group");

                    logger.info("&7Info for group &a" + group.name() + "&8:");
                    if (node.config().cluster().enabled() && group.node().isPresent()) {
                        logger.info("&8» &7Node: &a" + group.node().map(ClusterNode::name).orElse("Unknown"));
                    }
                    logger.info("&8» &7Platform: &a" + group.platform().name());
                    logger.info("&8» &7Version: &a" + group.platformVersion().name());
                    logger.info("&8» &7Templates: &a" + group.templates().stream()
                            .map(Template::name)
                            .collect(Collectors.joining(", ")));
                    logger.info("&8» &7Min Services: &a" + group.minServices());
                    logger.info("&8» &7Max Services: &a" + group.maxServices());
                    logger.info("&8» &7Online Players: &a" + group.players().size());
                    logger.info("&8» &7Max Players: &a" + group.maxPlayers());
                    logger.info("&8» &7Max Memory: &a" + group.maxMemory() + "MB");
                    logger.info("&8» &7Fallback: " + (group.fallback() ? "&aYes" : "&cNo"));
                    logger.info("&8» &7Maintenance: " + (group.maintenance() ? "&aYes" : "&cNo"));
                    logger.info("&8» &7Static: " + (group.staticServices() ? "&aYes" : "&cNo"));
                    logger.info("&8» &7Start Priority: &a" + group.startPriority());
                    logger.info("&8» &7Start Percentage: " + (group.startPercentage() == -1 ? "&cDisabled" : "&a" + group.startPercentage() + "%"));
                    
                    if (group.javaCommand() != null && !group.javaCommand().equals("java")) {
                        logger.info("&8» &7Java Command: &a" + group.javaCommand());
                    }
                    
                    if (!group.customJvmFlags().isEmpty()) {
                        logger.info("&8» &7JVM Flags: &a" + String.join(", ", group.customJvmFlags()));
                    }
                });

        sub("stop", "Stop all services in a group")
                .argument(ArgumentType.Group("group"))
                .executes(ctx -> {
                    final Group group = ctx.get("group");

                    serviceManager.stop(group).join();
                });

        final SubCommand propertySub = sub("property", "Manage properties of a group");

        propertySub.executes(_ -> propertySub.sendHelp());

        propertySub.sub("set")
                .argument(ArgumentType.Group("group"))
                .argument(ArgumentType.String("key"))
                .argument(ArgumentType.String("value"))
                .suggests((ctx, input, argsLength) -> {
                    if (!ctx.has("group") || argsLength != 1) {
                        return List.of();
                    }

                    final List<String> suggestions = new ArrayList<>();

                    for (PropertyKey<?> property : DefaultProperties.values()) {
                        suggestions.add(property.name());
                    }

                    suggestions.add("<custom>");

                    return suggestions.stream()
                            .filter(name -> name.startsWith(input))
                            .toList();
                })
                .executes(ctx -> {
                    final Group group = ctx.get("group");
                    final String key = ctx.get("key");
                    final String value = ctx.get("value");

                    try {
                        PropertyUtil.setString(group, key, value);
                        groupManager.update(group);
                        logger.info("Property &a" + key + " &7was set to &a" + value + " &7in group &a" + group.name());
                    } catch (Exception e) {
                        propertySub.sendHelp();
                    }
                });

        propertySub.sub("remove")
                .argument(ArgumentType.Group("group"))
                .argument(ArgumentType.String("key"))
                .suggests((ctx, input, argsLength) -> {
                    if (!ctx.has("group") || argsLength != 1) {
                        return List.of();
                    }

                    final Group group = ctx.get("group");

                    return group.properties().keySet().stream()
                            .map(PropertyKey::name)
                            .filter(name -> name.startsWith(input))
                            .toList();
                })
                .executes(ctx -> {
                    final Group group = ctx.get("group");
                    final String key = ctx.get("key");

                    final Optional<PropertyKey<?>> propertyKey = group.get(key);

                    if (propertyKey.isEmpty()) {
                        logger.info("Property &a" + key + "&7 was &cnot found &7in group &a" + group.name());
                        return;
                    }

                    group.properties().remove(propertyKey.get());
                    groupManager.update(group);
                    logger.info("Property &a" + key + " &7was removed in group &a" + group.name());
                });

        propertySub.sub("list")
                .argument(ArgumentType.Group("group"))
                .executes(ctx -> {
                    final Group group = ctx.get("group");
                    final Map<PropertyKey<?>, Object> properties = group.properties();

                    if (properties.isEmpty()) {
                        logger.info("No properties found for group &a" + group.name());
                        return;
                    }

                    logger.info("Properties of group &a" + group.name() + "&8:");
                    for (Map.Entry<PropertyKey<?>, Object> entry : properties.entrySet()) {
                        logger.info("&8» &a" + entry.getKey().name() + " &7- " + entry.getValue());
                    }
                });

        sub("edit", "Edit a group")
                .argument(ArgumentType.Group("group"))
                .argument(ArgumentType.String("key"))
                .argument(ArgumentType.String("value"))
                .suggests((ctx, input, argsLength) -> {
                    if (!ctx.has("group") || argsLength != 1) {
                        return List.of();
                    }

                    final List<String> suggestions = List.of(
                            "addTemplate",
                            "removeTemplate",
                            "addJvmFlag",
                            "minServices",
                            "maxServices",
                            "maxPlayers",
                            "maxMemory",
                            "fallback",
                            "maintenance",
                            "startPercentage",
                            "startPriority"
                    );

                    return suggestions.stream()
                            .filter(name -> name.startsWith(input))
                            .toList();
                })
                .executes(ctx -> {
                    final Group group = ctx.get("group");
                    String key = ctx.get("key");
                    final String value = ctx.get("value");

                    key = key.toLowerCase();

                    final String groupName = group.name();

                    try {
                        switch (key) {
                            case "addtemplate" -> {
                                final Template template = Template.of(value);
                                group.addTemplate(template);
                                Node.instance().templateManager().create(template);
                                groupManager.update(group);
                                logger.info("Template &a" + value + " &7was added to group &a" + groupName);
                                return;
                            }
                            case "removetemplate" -> {
                                if (group.templates().removeIf(template -> template.name().equalsIgnoreCase(value))) {
                                    groupManager.update(group);
                                    logger.info("Template &a" + value + " &7was removed from group &a" + groupName);
                                } else {
                                    logger.info("Template &a" + value + " &7was not found in group &a" + groupName);
                                }
                                return;
                            }
                            case "addjvmflag" -> {
                                group.addCustomJvmFlag(value);
                                groupManager.update(group);
                                logger.info("Added JVM flag &a" + value + " &7to group &a" + groupName);
                                return;
                            }
                            case "minservices" -> group.minServices(InputValidator.checkMinServices(InputValidator.parseInt(value), group.maxServices()));
                            case "maxservices" -> group.maxServices(InputValidator.checkMaxServices(InputValidator.parseInt(value), group.minServices()));
                            case "maxplayers" -> group.maxPlayers(InputValidator.checkMaxPlayers(InputValidator.parseInt(value)));
                            case "maxmemory" -> group.maxMemory(InputValidator.checkMaxMemory(InputValidator.parseInt(value)));
                            case "fallback" -> group.fallback(InputValidator.parseBoolean(value));
                            case "maintenance" -> group.maintenance(InputValidator.parseBoolean(value));
                            case "startpercentage" -> group.startPercentage(InputValidator.checkStartPercentage(InputValidator.parseInt(value)));
                            case "startpriority" -> group.startPriority(InputValidator.parseInt(value));

                            default -> {
                                sendHelp();
                                return;
                            }
                        }
                    } catch (Exception e) {
                        logger.info("&cInvalid value &a" + value + " &cfor key &a" + key + "&8: &7" + e.getMessage());
                        return;
                    }

                    groupManager.update(group);
                    logger.info("Updated &a" + key + " &7for group &a" + groupName + "&7 to &a" + value);
                });
    }
}
