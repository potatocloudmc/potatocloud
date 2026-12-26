package net.potatocloud.node.console;

import net.potatocloud.node.Node;
import net.potatocloud.node.command.CommandManager;
import net.potatocloud.node.screen.Screen;
import net.potatocloud.node.screen.ScreenType;
import org.jline.reader.LineReader;
import org.jline.reader.impl.DefaultHighlighter;
import org.jline.utils.AttributedString;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;

import java.util.regex.Pattern;

public final class ConsoleHighlighter extends DefaultHighlighter {

    private static final Pattern FIRST_WORD = Pattern.compile("^\\s*\\S+");

    private final CommandManager commandManager;
    private final AttributedStyle commandStyle;

    public ConsoleHighlighter(CommandManager commandManager, int primaryColorCode) {
        this.commandManager = commandManager;
        this.commandStyle = AttributedStyle.DEFAULT.foreground(primaryColorCode);
    }

    @Override
    public AttributedString highlight(LineReader reader, String buffer) {
        final AttributedString line = super.highlight(reader, buffer);

        final Screen currentScreen = Node.instance().screenManager().current();
        if (currentScreen == null || currentScreen.type() != ScreenType.NODE) {
            return line;
        }

        final String firstWord = buffer.trim().split(" ")[0];
        if (commandManager.getCommand(firstWord) == null) {
            return line;
        }

        return new AttributedStringBuilder()
                .append(line)
                .styleMatches(FIRST_WORD, commandStyle)
                .toAttributedString();
    }
}
