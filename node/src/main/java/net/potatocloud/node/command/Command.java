package net.potatocloud.node.command;

import net.potatocloud.api.logging.Logger;
import net.potatocloud.node.Node;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class Command {

    private final String name;
    private final String description;
    private final List<String> aliases;

    private final List<SubCommand> subCommands = new ArrayList<>();
    private Consumer<CommandContext> defaultExecutor;

    protected Command() {
        final CommandInfo info = this.getClass().getAnnotation(CommandInfo.class);
        if (info == null) {
            throw new IllegalStateException("CommandInfo annotation missing in Command: " + getClass().getSimpleName());
        }

        this.name = info.name();
        this.description = info.description();
        this.aliases = Arrays.asList(info.aliases());
    }

    public void defaultExecutor(Consumer<CommandContext> executor) {
        this.defaultExecutor = executor;
    }

    public SubCommand sub(String name) {
        return sub(name, null);
    }

    public SubCommand sub(String name, String description) {
        final SubCommand sub = new SubCommand(name, description, this);
        subCommands.add(sub);
        return sub;
    }

    public void execute(String[] args) {
        final CommandContext ctx = new CommandContext();

        if (args.length == 0) {
            if (defaultExecutor != null) {
                defaultExecutor.accept(ctx);
            }
            return;
        }

        final String arg = args[0];
        for (SubCommand sub : subCommands) {
            if (sub.name().equalsIgnoreCase(arg)) {
                sub.execute(args, 1, ctx);
                return;
            }
        }

        final Optional<String> suggestion = CommandSuggestion.find(arg.toLowerCase(), subCommands.stream().map(SubCommand::name).toList());
        if (suggestion.isPresent()) {
            final Logger logger = Node.instance().logger();
            logger.info("Command &a" + name + " " + arg + " &7does not exist");
            logger.info("&8» &7Did you mean &a" + name + " " + suggestion.get() + "&7?");
            return;
        }

        if (defaultExecutor != null) {
            defaultExecutor.accept(ctx);
        }
    }

    protected void sendHelp() {
        final Logger logger = Node.instance().logger();
        for (SubCommand sub : subCommands) {
            logger.info("&8» &a" + name + " " + sub.name() + " &8- &7" + (sub.description() != null ? sub.description() : ""));
        }
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public List<String> aliases() {
        return aliases;
    }

    public List<SubCommand> subCommands() {
        return subCommands;
    }
}
