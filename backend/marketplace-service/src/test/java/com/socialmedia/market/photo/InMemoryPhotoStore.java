package com.socialmedia.market.photo;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Photo bytes in memory, for tests that should not need MinIO. */
public class InMemoryPhotoStore implements PhotoStore {

    private final Map<String, byte[]> objects = new ConcurrentHashMap<>();

    @Override
    public void put(String key, byte[] bytes, String contentType) {
        objects.put(key, bytes);
    }

    @Override
    public byte[] get(String key) {
        byte[] bytes = objects.get(key);
        if (bytes == null) {
            throw new IllegalStateException("No object " + key);
        }
        return bytes;
    }

    @Override
    public void delete(String key) {
        objects.remove(key);
    }

    public int size() {
        return objects.size();
    }
}
