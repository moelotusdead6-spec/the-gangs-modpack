import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class HubConfigUpdate {
    static String holiday(String config) {
        return update(config, 68, 0, 61, -6);
    }

    static String restore(String config) {
        return update(config, 61, -6, 68, 0);
    }

    private static String update(String config, int fromY, int fromZ, int toY, int toZ) {
        requireSingleKey(config, "portalHubDimension");
        Pattern dimension = Pattern.compile("(?m)^[ \\t]*\"portalHubDimension\"[ \\t]*:[ \\t]*\"gangs:hub\"[ \\t]*,?[ \\t]*\\r?$");
        Matcher match = dimension.matcher(config);
        if (!match.find()) throw new IllegalStateException("Unexpected hub dimension configuration");
        requireNumber(config, "hubTeleportX", 0);
        requireNumber(config, "hubTeleportYaw", 0);
        requireNumber(config, "hubTeleportPitch", 0);
        config = replaceNumber(config, "hubTeleportY", fromY, toY);
        return replaceNumber(config, "hubTeleportZ", fromZ, toZ);
    }

    private static void requireNumber(String text, String key, int expected) {
        findNumber(text, key, expected);
    }

    private static String replaceNumber(String text, String key, int expected, int replacement) {
        Matcher match = findNumber(text, key, expected);
        return text.substring(0, match.start(1)) + replacement + text.substring(match.end(1));
    }

    private static Matcher findNumber(String text, String key, int expected) {
        requireSingleKey(text, key);
        Pattern pattern = Pattern.compile("(?m)^[ \\t]*\"" + Pattern.quote(key)
            + "\"[ \\t]*:[ \\t]*(-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?)(?=[ \\t]*,?[ \\t]*\\r?$)");
        Matcher match = pattern.matcher(text);
        if (!match.find() || new BigDecimal(match.group(1)).compareTo(BigDecimal.valueOf(expected)) != 0) {
            throw new IllegalStateException("Unexpected hub configuration: " + key);
        }
        return match;
    }

    private static void requireSingleKey(String text, String key) {
        Matcher match = Pattern.compile("(?m)^[ \\t]*\"" + Pattern.quote(key) + "\"[ \\t]*:").matcher(text);
        if (!match.find() || match.find()) throw new IllegalStateException("Missing or duplicate hub configuration: " + key);
    }
}
