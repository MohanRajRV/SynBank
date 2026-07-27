package com.mohan.synbank.dto;

import java.util.List;

// Generic page wrapper for cursor pagination.
//   items      - the rows in this page
//   nextCursor - pass this back as ?cursor=... to get the next page;
//                null means there are no more pages.
//   hasMore    - convenience flag for clients (true if nextCursor != null)
public record PagedResponse<T>(
        List<T> items,
        String nextCursor,
        boolean hasMore
) {
    public static <T> PagedResponse<T> of(List<T> items, String nextCursor) {
        return new PagedResponse<>(items, nextCursor, nextCursor != null);
    }
}
