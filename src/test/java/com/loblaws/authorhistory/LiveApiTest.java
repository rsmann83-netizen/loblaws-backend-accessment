package com.loblaws.authorhistory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke tests against the real jsonmock API. Needs network access.
 * Tagged {@code live} and excluded from the default build; run with {@code mvn test -Plive}.
 * Expected values were taken from the live API (see README "Live API validation").
 */
@Tag("live")
class LiveApiTest {

    private final AuthorHistoryService service =
            new AuthorHistoryService(new HackerRankArticleClient(HackerRankArticleClient.DEFAULT_BASE_URI));

    @Test
    @DisplayName("epaga: about first, then 3 titles from a single page")
    void epaga() {
        var history = service.getAuthorHistory("epaga");

        assertEquals(4, history.size());
        assertTrue(history.getFirst().startsWith("Java developer / team leader"));
        assertEquals(List.of(
                "A Message to Our Customers",
                "“Was isolated from 1999 to 2006 with a 486. Built my own late 80s OS”",
                "Apple’s declining software quality"), history.subList(1, 4));
    }

    @Test
    @DisplayName("coloneltcb: 14 articles over 2 pages, one via story_title fallback")
    void coloneltcbSpansTwoPages() {
        var history = service.getAuthorHistory("coloneltcb");

        assertEquals(15, history.size()); // about + 14 titles
        assertEquals("AMP for email is a terrible idea", history.get(10));           // last of page 1
        assertEquals("How Uber Used Secret “Greyball” Tool to Deceive Authorities Worldwide",
                history.get(11));                                                     // page 2, story_title
        assertEquals("Hijack of Amazon’s domain service used to reroute web traffic for two hours",
                history.getLast());
    }

    @Test
    @DisplayName("WisNorCan: story_title fallback, and an article with empty title and null story_title is skipped")
    void wisNorCan() {
        assertEquals(List.of("bayesian optimist", "Switch from Chrome to Firefox"),
                service.getAuthorHistory("WisNorCan"));
    }

    @Test
    @DisplayName("saintamh: empty about is skipped")
    void saintamh() {
        assertEquals(List.of("Google Is Eating Our Mail", "Why I’m Suing the US Government"),
                service.getAuthorHistory("saintamh"));
    }

    @Test
    @DisplayName("unknown author: empty history")
    void unknownAuthor() {
        assertEquals(List.of(), service.getAuthorHistory("nobody_xyz_123"));
    }
}
