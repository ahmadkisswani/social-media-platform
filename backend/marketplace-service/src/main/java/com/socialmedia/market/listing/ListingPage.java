package com.socialmedia.market.listing;

import java.util.List;

/** One page of results; pass {@code nextCursor} back as {@code cursor} for the next one (null at the end). */
public record ListingPage(List<ListingDto> items, String nextCursor) {
}
