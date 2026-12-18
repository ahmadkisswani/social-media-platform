package com.socialmedia.market.listing;

/** Browse filters; every one is optional. {@code q} searches the title. */
public record ListingFilter(Category category, Kind kind, String make, PartType partType, String q) {
}
