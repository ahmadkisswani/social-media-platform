package com.socialmedia.market.listing;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Partial update by the seller: only the fields that are present change. Send an empty
 * {@code phone} to remove the number (WhatsApp is switched off with it).
 */
public record UpdateListingRequest(
        @Size(min = 1, max = 120, message = "listing.title.tooLong") String title,
        @Positive(message = "listing.price.invalid") @Max(value = 100_000_000, message = "listing.price.invalid") Long price,
        @Size(min = 1, max = 60, message = "listing.city.required") String city,
        @Size(max = 2000, message = "listing.description.tooLong") String description,
        @PositiveOrZero(message = "listing.mileage.invalid") Integer mileageKm,
        String phone,
        Boolean whatsapp) {
}
