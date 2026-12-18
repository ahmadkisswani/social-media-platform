package com.socialmedia.market.photo;

import com.socialmedia.market.exception.MarketException;
import com.socialmedia.market.listing.ListingService;
import com.socialmedia.market.listing.ListingStatus;
import com.socialmedia.market.listing.ListingStore;
import com.socialmedia.market.security.AuthenticatedUser;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

/**
 * The gallery of a listing: up to {@value #MAX_PHOTOS} photos, JPEG, PNG or WebP, 5 MB each.
 *
 * <p>The upload to storage happens outside the database transaction (it is slow); the
 * count is then checked again under a row lock, so two parallel uploads cannot make nine.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PhotoService {

    public static final int MAX_PHOTOS = 8;
    public static final int MAX_BYTES = 5 * 1024 * 1024;

    private final ListingStore store;
    private final ListingService listings;
    private final PhotoStore photoStore;
    private final TransactionTemplate tx;

    public PhotoDto add(AuthenticatedUser me, Long listingId, MultipartFile file) {
        checkGalleryOpen(listings.owned(me, listingId));
        if (store.photoRows(listingId).size() >= MAX_PHOTOS) {
            throw tooMany();
        }
        byte[] bytes = read(file);
        ImageType type = ImageType.detect(bytes).orElseThrow(() ->
                MarketException.invalid("file", "photo.type", "Use a JPEG, PNG or WebP photo"));

        UUID id = UUID.randomUUID();
        String key = "listings/" + listingId + "/" + id;
        photoStore.put(key, bytes, type.mimeType());
        try {
            return tx.execute(status -> {
                ListingStore.Row row = store.findForUpdate(listingId).orElseThrow();
                checkGalleryOpen(row);
                int count = store.photoRows(listingId).size();
                if (count >= MAX_PHOTOS) {
                    throw tooMany();
                }
                store.insertPhoto(id, listingId, count, type.mimeType(), bytes.length, key);
                log.info("Photo {} added to listing {} at position {}", id, listingId, count);
                return PhotoDto.of(listingId, id, count);
            });
        } catch (RuntimeException e) {
            photoStore.delete(key);
            throw e;
        }
    }

    public void delete(AuthenticatedUser me, Long listingId, UUID photoId) {
        ListingStore.PhotoRow photo = tx.execute(status -> {
            listings.owned(me, listingId);
            store.findForUpdate(listingId);
            ListingStore.PhotoRow row = store.photo(listingId, photoId)
                    .orElseThrow(() -> MarketException.notFound("Photo " + photoId));
            store.deletePhoto(listingId, photoId, row.position());
            return row;
        });
        photoStore.delete(photo.objectKey());
    }

    /** {@code photoIds} must name every photo of the listing exactly once. */
    public List<PhotoDto> reorder(AuthenticatedUser me, Long listingId, List<UUID> photoIds) {
        return tx.execute(status -> {
            listings.owned(me, listingId);
            store.findForUpdate(listingId);
            List<UUID> current = store.photoRows(listingId).stream().map(ListingStore.PhotoRow::id).toList();
            if (photoIds.size() != current.size() || !new HashSet<>(photoIds).equals(new HashSet<>(current))) {
                throw MarketException.invalid("photoIds", "photo.order.mismatch", "List every photo exactly once");
            }
            store.reorder(listingId, photoIds);
            return store.photoRows(listingId).stream()
                    .map(row -> PhotoDto.of(listingId, row.id(), row.position()))
                    .toList();
        });
    }

    /** Any signed-in user can see the photos of a listing they can open. */
    public Photo read(Long listingId, UUID photoId) {
        ListingStore.PhotoRow row = store.photo(listingId, photoId)
                .orElseThrow(() -> MarketException.notFound("Photo " + photoId));
        return new Photo(photoStore.get(row.objectKey()), row.contentType());
    }

    public record Photo(byte[] bytes, String contentType) {
    }

    private static void checkGalleryOpen(ListingStore.Row row) {
        if (row.status() != ListingStatus.ACTIVE) {
            throw MarketException.conflict("listing.closed", "This listing is closed");
        }
    }

    private static MarketException tooMany() {
        return MarketException.conflict("photo.limit", "A listing can have up to " + MAX_PHOTOS + " photos");
    }

    private static byte[] read(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw MarketException.invalid("file", "photo.required", "Choose a photo");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new MarketException(HttpStatus.PAYLOAD_TOO_LARGE, "photo.tooLarge", "file", "Photos can be up to 5 MB");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Could not read upload", e);
        }
    }
}
