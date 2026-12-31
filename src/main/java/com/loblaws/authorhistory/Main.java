package com.loblaws.authorhistory;

/**
 * Command-line entry point: prints the author's history, one entry per line.
 * Wiring only, no logic; excluded from JaCoCo coverage (see pom.xml).
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        var service = new AuthorHistoryService(new HackerRankArticleClient(HackerRankArticleClient.DEFAULT_BASE_URI));
        service.getAuthorHistory(String.join(" ", args)).forEach(System.out::println);
    }
}
