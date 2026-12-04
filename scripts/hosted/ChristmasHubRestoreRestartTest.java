import java.nio.file.Files;
import java.nio.file.Path;

public final class ChristmasHubRestoreRestartTest {
    public static void main(String[] args) throws Throwable {
        try {
            ChristmasHubRestoreRestart.main(new String[0]);
            throw new AssertionError("Restore launcher started without a world");
        } catch (IllegalStateException expected) {
            if (!expected.getMessage().equals("Missing or invalid world lock")) throw expected;
        }
        try (var files = Files.list(Path.of("."))) {
            if (files.findAny().isPresent()) throw new AssertionError("Failed preflight modified the fixture");
        }
        System.out.println("PASS: packaged restore resources load and missing world prevents startup.");
    }
}
