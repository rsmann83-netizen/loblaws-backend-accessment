package com.loblaws.authorhistory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Collects all records of a paginated endpoint. */
final class Paginator {

    private Paginator() {
    }

    /** Fetches page 1, then pages 2..total_pages (as reported by page 1), in order. */
    static <T> List<T> fetchAll(IntFunction<Page<T>> fetchPage) {
        Page<T> first = fetchPage.apply(1);
        List<T> records = new ArrayList<>(first.data());
        for (int page = 2; page <= first.totalPages(); page++) {
            records.addAll(fetchPage.apply(page).data());
        }
        return records;
    }
}
