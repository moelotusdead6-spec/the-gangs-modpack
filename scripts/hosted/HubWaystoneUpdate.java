import java.nio.file.Path;

final class HubWaystoneUpdate {
    private static final String HUB = "gangs:hub";

    static void install(Path registry, Path journal, byte[] holidayRegistry) throws Exception {
        HubAtomicFileUpdate.update(registry, journal,
            current -> HubWaystoneRegistry.replaceWorldRecords(current, holidayRegistry, HUB));
    }

    static void restore(Path registry, Path installJournal, Path restoreJournal) throws Exception {
        byte[] originalRegistry = HubAtomicFileUpdate.verifiedOriginal(installJournal);
        HubAtomicFileUpdate.update(registry, restoreJournal,
            current -> HubWaystoneRegistry.replaceWorldRecords(current, originalRegistry, HUB));
    }
}
