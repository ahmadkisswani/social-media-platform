package com.socialmedia.market.photo;

/** Where photo bytes live. MinIO in the running system; a map in tests. */
public interface PhotoStore {

    void put(String key, byte[] bytes, String contentType);

    byte[] get(String key);

    void delete(String key);
}
