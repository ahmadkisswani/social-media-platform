package com.socialmedia.market.listing;

import com.socialmedia.market.photo.PhotoDto;
import java.time.OffsetDateTime;
import java.util.List;

/** A listing as clients see it. {@code photos} are in gallery order; the first is the cover. */
public record ListingDto(
        Long id,
        Category category,
        Kind kind,
        RentPeriod rentPeriod,
        String title,
        String make,
        String model,
        Integer year,
        Integer mileageKm,
        PartType partType,
        Condition condition,
        String fitsMake,
        String fitsModel,
        long price,
        Currency currency,
        String city,
        String description,
        String phone,
        boolean whatsapp,
        ListingStatus status,
        Seller seller,
        List<PhotoDto> photos,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {

    public record Seller(Long id, String name) {
    }
}
