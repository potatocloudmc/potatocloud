package net.potatocloud.node.command;

import org.jline.utils.Levenshtein;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class CommandSuggestion {

    private CommandSuggestion() {
    }

    public static Optional<String> find(String input, List<String> names) {
        if (input.isEmpty()) {
            return Optional.empty();
        }

        return names.stream()
                // ignore names that are too different
                .filter(name -> distance(input, name) <= Math.min(2, Math.min(input.length(), name.length()) / 2))
                .min(Comparator.comparingInt(name -> distance(input, name)));
    }

    private static int distance(String input, String name) {
        return name.startsWith(input) ? 0 : Levenshtein.distance(input, name);
    }
}
