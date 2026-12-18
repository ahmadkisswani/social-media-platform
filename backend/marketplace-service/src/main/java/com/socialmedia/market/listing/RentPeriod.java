package com.socialmedia.market.listing;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.socialmedia.market.exception.MarketException;
import java.util.Locale;

/** The price of a rental is per day, week or month. In JSON and query strings it is written in lower case. */
public enum RentPeriod {
    DAY, WEEK, MONTH;

    @JsonValue
    public String json() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Case-insensitive; an unknown value is a 400 with a stable code. */
    @JsonCreator
    public static RentPeriod from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw MarketException.invalid("rentPeriod", "listing.rentPeriod.invalid", "Unknown rentPeriod: " + value);
        }
    }
}
