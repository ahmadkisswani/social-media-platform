package com.socialmedia.market.listing;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.socialmedia.market.exception.MarketException;
import java.util.Locale;

/** What is being listed: a whole car or a part. In JSON and query strings it is written in lower case. */
public enum Category {
    CAR, PART;

    @JsonValue
    public String json() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Case-insensitive; an unknown value is a 400 with a stable code. */
    @JsonCreator
    public static Category from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw MarketException.invalid("category", "listing.category.invalid", "Unknown category: " + value);
        }
    }
}
