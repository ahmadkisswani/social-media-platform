package com.socialmedia.market.exception;

import org.springframework.http.HttpStatus;

/**
 * A business error with a stable {@code code} clients can switch on, for example
 * {@code listing.closed} or {@code photo.type}. Optional {@code field} names the input at fault.
 */
public class MarketException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final String field;

    public MarketException(HttpStatus status, String code, String field, String message) {
        super(message);
        this.status = status;
        this.code = code;
        this.field = field;
    }

    public static MarketException notFound(String what) {
        return new MarketException(HttpStatus.NOT_FOUND, "not_found", null, what + " not found");
    }

    public static MarketException forbidden(String message) {
        return new MarketException(HttpStatus.FORBIDDEN, "forbidden", null, message);
    }

    public static MarketException conflict(String code, String message) {
        return new MarketException(HttpStatus.CONFLICT, code, null, message);
    }

    public static MarketException invalid(String field, String code, String message) {
        return new MarketException(HttpStatus.BAD_REQUEST, code, field, message);
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public String field() {
        return field;
    }
}
