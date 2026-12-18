package com.socialmedia.market.listing;

import java.time.OffsetDateTime;

/** Payload of {@code listing.created}. Has no phone number: contact details never leave the service. */
public record ListingCreatedEvent(
        Long listingId, Long sellerId, Category category, Kind kind, String title,
        long price, Currency currency, String city, OffsetDateTime createdAt) {
}
