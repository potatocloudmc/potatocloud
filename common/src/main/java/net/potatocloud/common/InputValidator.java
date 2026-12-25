package net.potatocloud.common;

public final class InputValidator {

    private InputValidator() {
    }

    public static int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("must be a number");
        }
    }

    public static boolean parseBoolean(String value) {
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        throw new IllegalArgumentException("must be true or false");
    }

    public static void checkName(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("name can only contain letters, numbers, - and _");
        }
    }

    public static void checkVersionName(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_+-]+(\\.[A-Za-z0-9_+-]+)*")) {
            throw new IllegalArgumentException("name can only contain letters, numbers, -, _, + and single dots in between");
        }
    }

    public static void checkDownloadUrl(String url) {
        if (url != null && !url.startsWith("http://") && !url.startsWith("https://")) {
            throw new IllegalArgumentException("downloadUrl must start with http:// or https://");
        }
    }

    public static int checkMinServices(int minServices, int maxServices) {
        return checkRange("minServices", minServices, 0, maxServices);
    }

    public static int checkMaxServices(int maxServices, int minServices) {
        return checkRange("maxServices", maxServices, Math.max(0, minServices), Integer.MAX_VALUE);
    }

    public static int checkMaxPlayers(int maxPlayers) {
        return checkRange("maxPlayers", maxPlayers, 0, Integer.MAX_VALUE);
    }

    public static int checkMaxMemory(int maxMemory) {
        return checkRange("maxMemory", maxMemory, 1, Integer.MAX_VALUE);
    }

    public static int checkStartPercentage(int startPercentage) {
        return checkRange("startPercentage", startPercentage, -1, 100);
    }

    private static int checkRange(String name, int value, int min, int max) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(max == Integer.MAX_VALUE
                    ? name + " must be at least " + min
                    : name + " must be between " + min + " and " + max);
        }
        return value;
    }
}
