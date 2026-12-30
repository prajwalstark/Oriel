package org.oriel.app;

/** What a version of the app that somebody else publishes has to change: here, in app_name, and in oriel.properties. */
final class Brand {
    static final String NAME = "Oriel";

    /**
     * "owner/repository" on GitHub, where releases, problems and the source are. While it is empty the app looks for no new
     * versions, and a report is saved or shared instead of opened as an issue.
     */
    static final String REPO = "prajwalstark/Oriel";

    /** What the engine is made from. The license asks to keep saying so. */
    static final String ENGINE = "https://github.com/everettjf/PocketNT";

    private Brand() { }

    static boolean published() {
        return !REPO.isEmpty();
    }

    static String page(String path) {
        return "https://github.com/" + REPO + path;
    }
}
