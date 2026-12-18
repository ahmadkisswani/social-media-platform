package com.socialmedia.market.listing;

import com.socialmedia.market.exception.MarketException;
import java.time.Year;
import java.util.regex.Pattern;

/** Rules that depend on more than one field, and phone clean-up. Pure functions, easy to unit test. */
public final class ListingRules {

    private static final Pattern PHONE = Pattern.compile("\\+?\\d{7,15}");
    private static final Pattern PHONE_SEPARATORS = Pattern.compile("[\\s\\-().]");

    private ListingRules() {
    }

    public static void check(CreateListingRequest request) {
        if (request.kind() == Kind.RENT && request.category() != Category.CAR) {
            throw MarketException.invalid("kind", "listing.rent.carsOnly", "Only cars can be rented");
        }
        if (request.kind() == Kind.RENT && request.rentPeriod() == null) {
            throw MarketException.invalid("rentPeriod", "listing.rentPeriod.required", "Say per day, week or month");
        }
        if (request.category() == Category.CAR) {
            require(request.make(), "make", "listing.make.required");
            require(request.model(), "model", "listing.model.required");
            int maxYear = Year.now().getValue() + 1;
            if (request.year() == null || request.year() < 1886 || request.year() > maxYear) {
                throw MarketException.invalid("year", "listing.year.invalid", "Year must be 1886-" + maxYear);
            }
        } else {
            require(request.title(), "title", "listing.title.required");
            if (request.partType() == null) {
                throw MarketException.invalid("partType", "listing.partType.required", "Choose the kind of part");
            }
            if (request.condition() == null) {
                throw MarketException.invalid("condition", "listing.condition.required", "New or used?");
            }
        }
    }

    /** Cars get a title from their details when the seller leaves it empty. */
    public static String title(CreateListingRequest request) {
        if (request.title() != null && !request.title().isBlank()) {
            return request.title().trim();
        }
        return request.year() + " " + request.make().trim() + " " + request.model().trim();
    }

    /**
     * Removes spaces, dashes, dots and brackets and checks what is left: an optional leading +
     * and 7-15 digits. Blank means "no phone".
     */
    public static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String cleaned = PHONE_SEPARATORS.matcher(phone).replaceAll("");
        if (!PHONE.matcher(cleaned).matches()) {
            throw MarketException.invalid("phone", "listing.phone.invalid", "Use 7 to 15 digits, with an optional +");
        }
        return cleaned;
    }

    public static boolean whatsapp(Boolean requested, String phone) {
        if (Boolean.TRUE.equals(requested) && phone == null) {
            throw MarketException.invalid("whatsapp", "listing.whatsapp.needsPhone", "Add a phone number for WhatsApp");
        }
        return Boolean.TRUE.equals(requested);
    }

    private static void require(String value, String field, String code) {
        if (value == null || value.isBlank()) {
            throw MarketException.invalid(field, code, field + " is required");
        }
    }
}
