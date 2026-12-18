package com.socialmedia.market.listing;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.socialmedia.market.exception.MarketException;
import java.util.Locale;

/** Currencies a price can be in: the region's first, then the common international ones. */
public enum Currency {
    JOD, SAR, AED, KWD, QAR, BHD, OMR, EGP, USD, EUR, GBP;

    @JsonCreator
    public static Currency from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw MarketException.invalid("currency", "listing.currency.invalid", "Unknown currency: " + value);
        }
    }
}
