package com.socialmedia.market.listing;

import com.socialmedia.market.photo.PhotoDto;
import com.socialmedia.market.photo.PhotoService;
import com.socialmedia.market.photo.ReorderPhotosRequest;
import com.socialmedia.market.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Cars and parts for sale or rent. The seller is always the caller. */
@RestController
@RequestMapping("/api/v1/market/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listings;
    private final PhotoService photos;

    /** Active listings, newest first. Every filter is optional. */
    @GetMapping
    public ListingPage browse(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String kind,
            @RequestParam(required = false) String make,
            @RequestParam(required = false) String partType,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String cursor) {
        return listings.browse(new ListingFilter(Category.from(category), Kind.from(kind), blankToNull(make),
                PartType.from(partType), blankToNull(q)), cursor);
    }

    @PostMapping
    public ResponseEntity<ListingDto> create(
            @AuthenticationPrincipal AuthenticatedUser me, @RequestBody @Valid CreateListingRequest request) {
        ListingDto listing = listings.create(me, request);
        return ResponseEntity.created(URI.create("/api/v1/market/listings/" + listing.id())).body(listing);
    }

    @GetMapping("/mine")
    public List<ListingDto> mine(@AuthenticationPrincipal AuthenticatedUser me) {
        return listings.mine(me);
    }

    @GetMapping("/{id}")
    public ListingDto get(@PathVariable Long id) {
        return listings.get(id);
    }

    /** Seller only: 403 for anyone else, 409 listing.closed once closed. */
    @PatchMapping("/{id}")
    public ListingDto update(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable Long id,
            @RequestBody @Valid UpdateListingRequest request) {
        return listings.update(me, id, request);
    }

    /** Sold, rented or withdrawn. Closing twice is fine. */
    @PostMapping("/{id}/close")
    public ResponseEntity<Void> close(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id) {
        listings.close(me, id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ gallery

    @PostMapping(path = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PhotoDto> addPhoto(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file) {
        PhotoDto photo = photos.add(me, id, file);
        return ResponseEntity.created(URI.create(photo.url())).body(photo);
    }

    @PutMapping("/{id}/photos/order")
    public List<PhotoDto> reorderPhotos(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable Long id,
            @RequestBody @Valid ReorderPhotosRequest request) {
        return photos.reorder(me, id, request.photoIds());
    }

    @DeleteMapping("/{id}/photos/{photoId}")
    public ResponseEntity<Void> deletePhoto(
            @AuthenticationPrincipal AuthenticatedUser me, @PathVariable Long id, @PathVariable UUID photoId) {
        photos.delete(me, id, photoId);
        return ResponseEntity.noContent().build();
    }

    /** Photo bytes. A photo never changes once uploaded (a new one gets a new id), so it caches well. */
    @GetMapping("/{id}/photos/{photoId}")
    public ResponseEntity<byte[]> photo(@PathVariable Long id, @PathVariable UUID photoId) {
        PhotoService.Photo photo = photos.read(id, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .header("X-Content-Type-Options", "nosniff")
                .body(photo.bytes());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
