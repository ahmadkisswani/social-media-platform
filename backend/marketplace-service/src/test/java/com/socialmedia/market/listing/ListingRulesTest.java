package com.socialmedia.market.listing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.socialmedia.market.exception.MarketException;
import org.junit.jupiter.api.Test;

class ListingRulesTest {

    @Test
    void phoneSeparatorsAreRemovedAndTheNumberChecked() {
        assertThat(ListingRules.normalizePhone("+962 79-123 4567")).isEqualTo("+962791234567");
        assertThat(ListingRules.normalizePhone("(079) 123.4567")).isEqualTo("0791234567");
        assertThat(ListingRules.normalizePhone("  ")).isNull();
        assertCode(() -> ListingRules.normalizePhone("12345"), "listing.phone.invalid");
        assertCode(() -> ListingRules.normalizePhone("call me"), "listing.phone.invalid");
        assertCode(() -> ListingRules.normalizePhone("++9627912345"), "listing.phone.invalid");
    }

    @Test
    void whatsappNeedsAPhone() {
        assertThat(ListingRules.whatsapp(true, "+962791234567")).isTrue();
        assertThat(ListingRules.whatsapp(null, null)).isFalse();
        assertCode(() -> ListingRules.whatsapp(true, null), "listing.whatsapp.needsPhone");
    }

    @Test
    void onlyCarsCanBeRentedAndRentalsNeedAPeriod() {
        assertCode(() -> ListingRules.check(part(Kind.RENT)), "listing.rent.carsOnly");
        assertCode(() -> ListingRules.check(car(Kind.RENT, null)), "listing.rentPeriod.required");
        ListingRules.check(car(Kind.RENT, RentPeriod.DAY));
    }

    @Test
    void carsGetATitleFromTheirDetails() {
        assertThat(ListingRules.title(car(Kind.SALE, null))).isEqualTo("2019 Mazda MX-5");
    }

    private static CreateListingRequest car(Kind kind, RentPeriod period) {
        return new CreateListingRequest(Category.CAR, kind, period, null, "Mazda", "MX-5", 2019, 42000,
                null, null, null, null, 15000L, Currency.JOD, "Amman", null, null, null);
    }

    private static CreateListingRequest part(Kind kind) {
        return new CreateListingRequest(Category.PART, kind, null, "BBS wheels", null, null, null, null,
                PartType.WHEELS, Condition.USED, "BMW", null, 900L, Currency.JOD, "Irbid", null, null, null);
    }

    private static void assertCode(Runnable call, String code) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(MarketException.class, e -> assertThat(e.code()).isEqualTo(code));
    }
}
