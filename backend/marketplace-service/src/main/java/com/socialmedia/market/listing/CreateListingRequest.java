package com.socialmedia.market.listing;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * A new listing. Field rules that depend on each other (cars need make, model and year;
 * parts need a type and condition; only cars can be rented) are checked in {@link ListingRules}.
 * Messages are stable codes the frontend translates.
 */
public record CreateListingRequest(
        @NotNull(message = "listing.category.required") Category category,
        @NotNull(message = "listing.kind.required") Kind kind,
        RentPeriod rentPeriod,
        @Size(max = 120, message = "listing.title.tooLong") String title,
        @Size(max = 60, message = "listing.make.tooLong") String make,
        @Size(max = 60, message = "listing.model.tooLong") String model,
        Integer year,
        @PositiveOrZero(message = "listing.mileage.invalid") Integer mileageKm,
        PartType partType,
        Condition condition,
        @Size(max = 60, message = "listing.make.tooLong") String fitsMake,
        @Size(max = 60, message = "listing.model.tooLong") String fitsModel,
        @NotNull(message = "listing.price.invalid") @Positive(message = "listing.price.invalid")
        @Max(value = 100_000_000, message = "listing.price.invalid") Long price,
        @NotNull(message = "listing.currency.invalid") Currency currency,
        @NotBlank(message = "listing.city.required") @Size(max = 60, message = "listing.city.tooLong") String city,
        @Size(max = 2000, message = "listing.description.tooLong") String description,
        String phone,
        Boolean whatsapp) {
}
