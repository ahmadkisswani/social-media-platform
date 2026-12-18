package com.socialmedia.market.photo;

import java.util.UUID;

/** One gallery photo. {@code url} is served by this service to signed-in users. */
public record PhotoDto(UUID id, int position, String url) {

    public static PhotoDto of(Long listingId, UUID id, int position) {
        return new PhotoDto(id, position, "/api/v1/market/listings/" + listingId + "/photos/" + id);
    }
}
