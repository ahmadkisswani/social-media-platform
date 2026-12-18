package com.socialmedia.market.listing;

import com.socialmedia.market.exception.MarketException;
import com.socialmedia.market.outbox.OutboxWriter;
import com.socialmedia.market.photo.PhotoDto;
import com.socialmedia.market.security.AuthenticatedUser;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creating, browsing, editing and closing listings. Only the seller can change a listing. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ListingService {

    static final int PAGE_SIZE = 20;

    private final ListingStore store;
    private final OutboxWriter outboxWriter;

    /** The listing and its {@code listing.created} event are committed together. */
    @Transactional
    public ListingDto create(AuthenticatedUser me, CreateListingRequest request) {
        ListingRules.check(request);
        String phone = ListingRules.normalizePhone(request.phone());
        boolean whatsapp = ListingRules.whatsapp(request.whatsapp(), phone);
        boolean car = request.category() == Category.CAR;

        Long id = store.insert(new ListingStore.Row(
                null, me.id(), me.username(), request.category(), request.kind(),
                request.kind() == Kind.RENT ? request.rentPeriod() : null,
                ListingRules.title(request),
                car ? trim(request.make()) : null,
                car ? trim(request.model()) : null,
                car ? request.year() : null,
                car ? request.mileageKm() : null,
                car ? null : request.partType(),
                car ? null : request.condition(),
                car ? null : trim(request.fitsMake()),
                car ? null : trim(request.fitsModel()),
                request.price(), request.currency(), request.city().trim(), trim(request.description()),
                phone, whatsapp, ListingStatus.ACTIVE, null, null));

        ListingStore.Row row = store.find(id).orElseThrow();
        outboxWriter.append(Topics.LISTING_CREATED, String.valueOf(me.id()), "listing.created",
                new ListingCreatedEvent(id, me.id(), row.category(), row.kind(), row.title(), row.price(),
                        row.currency(), row.city(), row.createdAt()));
        log.info("Listing {} created by user {} ({} {})", id, me.id(), row.category(), row.kind());
        return toDto(row, List.of());
    }

    @Transactional(readOnly = true)
    public ListingPage browse(ListingFilter filter, String cursor) {
        Cursor after = Cursor.decode(cursor);
        List<ListingStore.Row> rows = store.browse(filter,
                after == null ? null : after.createdAt(), after == null ? null : after.id(), PAGE_SIZE + 1);
        boolean more = rows.size() > PAGE_SIZE;
        List<ListingStore.Row> page = more ? rows.subList(0, PAGE_SIZE) : rows;
        ListingStore.Row last = page.isEmpty() ? null : page.get(page.size() - 1);
        return new ListingPage(withPhotos(page), more ? new Cursor(last.createdAt(), last.id()).encode() : null);
    }

    @Transactional(readOnly = true)
    public ListingDto get(Long id) {
        ListingStore.Row row = store.find(id).orElseThrow(() -> MarketException.notFound("Listing " + id));
        return withPhotos(List.of(row)).get(0);
    }

    @Transactional(readOnly = true)
    public List<ListingDto> mine(AuthenticatedUser me) {
        return withPhotos(store.bySeller(me.id()));
    }

    @Transactional
    public ListingDto update(AuthenticatedUser me, Long id, UpdateListingRequest request) {
        ListingStore.Row row = ownedActive(me, id);
        boolean changePhone = request.phone() != null;
        String phone = changePhone ? ListingRules.normalizePhone(request.phone()) : row.phone();
        Boolean whatsapp = request.whatsapp();
        if (phone == null) {
            // No phone, no WhatsApp: asking for it is an error, otherwise it simply switches off.
            whatsapp = ListingRules.whatsapp(request.whatsapp(), null);
        }
        store.update(id, trim(request.title()), request.price(), trim(request.city()), request.description(),
                row.category() == Category.CAR ? request.mileageKm() : null, changePhone, phone, whatsapp);
        log.info("Listing {} updated by its seller", id);
        return get(id);
    }

    @Transactional
    public void close(AuthenticatedUser me, Long id) {
        ListingStore.Row row = owned(me, id);
        if (row.status() == ListingStatus.ACTIVE) {
            store.close(id);
            log.info("Listing {} closed by its seller", id);
        }
    }

    /** The listing must exist and belong to the caller: 404 if it does not exist, 403 if it is someone else's. */
    public ListingStore.Row owned(AuthenticatedUser me, Long id) {
        ListingStore.Row row = store.find(id).orElseThrow(() -> MarketException.notFound("Listing " + id));
        if (!row.sellerId().equals(me.id())) {
            throw MarketException.forbidden("You can only change your own listings");
        }
        return row;
    }

    private ListingStore.Row ownedActive(AuthenticatedUser me, Long id) {
        ListingStore.Row row = owned(me, id);
        if (row.status() != ListingStatus.ACTIVE) {
            throw MarketException.conflict("listing.closed", "This listing is closed");
        }
        return row;
    }

    private List<ListingDto> withPhotos(List<ListingStore.Row> rows) {
        Map<Long, List<PhotoDto>> photos = store.photosOf(rows.stream().map(ListingStore.Row::id).toList());
        return rows.stream().map(row -> toDto(row, photos.getOrDefault(row.id(), List.of()))).toList();
    }

    static ListingDto toDto(ListingStore.Row row, List<PhotoDto> photos) {
        return new ListingDto(row.id(), row.category(), row.kind(), row.rentPeriod(), row.title(), row.make(),
                row.model(), row.year(), row.mileageKm(), row.partType(), row.condition(), row.fitsMake(),
                row.fitsModel(), row.price(), row.currency(), row.city(), row.description(), row.phone(),
                row.whatsapp(), row.status(), new ListingDto.Seller(row.sellerId(), row.sellerName()), photos,
                row.createdAt(), row.updatedAt());
    }

    private static String trim(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** Opaque paging cursor: base64url of "createdAt|id". A broken cursor is a 400, not a 500. */
    record Cursor(OffsetDateTime createdAt, Long id) {

        String encode() {
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString((createdAt + "|" + id).getBytes(StandardCharsets.UTF_8));
        }

        static Cursor decode(String cursor) {
            if (cursor == null || cursor.isBlank()) {
                return null;
            }
            try {
                String[] parts = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8).split("\\|");
                return new Cursor(OffsetDateTime.parse(parts[0]), Long.parseLong(parts[1]));
            } catch (RuntimeException e) {
                throw MarketException.invalid("cursor", "cursor.invalid", "Invalid cursor");
            }
        }
    }
}
