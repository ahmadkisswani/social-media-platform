package com.socialmedia.gateway.filter;

/** Headers the gateway sets from a verified token. Clients can never set them. */
public final class IdentityHeaders {

    public static final String USER_ID = "X-User-Id";
    public static final String USERNAME = "X-Username";

    private IdentityHeaders() {
    }
}
