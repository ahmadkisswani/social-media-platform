package com.socialmedia.market.listing;

import com.socialmedia.market.photo.PhotoDto;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/**
 * SQL for listings and their photos. Plain JDBC: the queries (keyset paging, partial
 * indexes, row locks) are the point, so they are written out rather than generated.
 */
@Repository
@RequiredArgsConstructor
public class ListingStore {

    private static final String COLUMNS = """
            id, seller_id, seller_name, category, kind, rent_period, title, make, model, year, mileage_km,
            part_type, condition, fits_make, fits_model, price, currency, city, description, phone, whatsapp,
            status, created_at, updated_at""";

    private final NamedParameterJdbcTemplate jdbc;

    /** A listing without its photos; the service adds them in one query per page. */
    public record Row(
            Long id, Long sellerId, String sellerName, Category category, Kind kind, RentPeriod rentPeriod,
            String title, String make, String model, Integer year, Integer mileageKm, PartType partType,
            Condition condition, String fitsMake, String fitsModel, long price, Currency currency, String city,
            String description, String phone, boolean whatsapp, ListingStatus status,
            OffsetDateTime createdAt, OffsetDateTime updatedAt) {
    }

    public Long insert(Row row) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("sellerId", row.sellerId())
                .addValue("sellerName", row.sellerName())
                .addValue("category", row.category().name())
                .addValue("kind", row.kind().name())
                .addValue("rentPeriod", row.rentPeriod() == null ? null : row.rentPeriod().name())
                .addValue("title", row.title())
                .addValue("make", row.make())
                .addValue("model", row.model())
                .addValue("year", row.year())
                .addValue("mileageKm", row.mileageKm())
                .addValue("partType", row.partType() == null ? null : row.partType().name())
                .addValue("condition", row.condition() == null ? null : row.condition().name())
                .addValue("fitsMake", row.fitsMake())
                .addValue("fitsModel", row.fitsModel())
                .addValue("price", row.price())
                .addValue("currency", row.currency().name())
                .addValue("city", row.city())
                .addValue("description", row.description())
                .addValue("phone", row.phone())
                .addValue("whatsapp", row.whatsapp());
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update("""
                INSERT INTO listings (seller_id, seller_name, category, kind, rent_period, title, make, model, year,
                                      mileage_km, part_type, condition, fits_make, fits_model, price, currency, city,
                                      description, phone, whatsapp)
                VALUES (:sellerId, :sellerName, :category, :kind, :rentPeriod, :title, :make, :model, :year,
                        :mileageKm, :partType, :condition, :fitsMake, :fitsModel, :price, :currency, :city,
                        :description, :phone, :whatsapp)
                """, params, keys, new String[] {"id"});
        return keys.getKeyAs(Long.class);
    }

    public Optional<Row> find(Long id) {
        return jdbc.query("SELECT " + COLUMNS + " FROM listings WHERE id = :id",
                Map.of("id", id), ListingStore::map).stream().findFirst();
    }

    /** Locks the listing row for this transaction, e.g. while counting its photos. */
    public Optional<Row> findForUpdate(Long id) {
        return jdbc.query("SELECT " + COLUMNS + " FROM listings WHERE id = :id FOR UPDATE",
                Map.of("id", id), ListingStore::map).stream().findFirst();
    }

    /**
     * Active listings, newest first. Keyset paging on (created_at, id): page 50 costs the same
     * as page 1, and new listings never shift what the next page shows.
     */
    public List<Row> browse(ListingFilter filter, OffsetDateTime afterCreatedAt, Long afterId, int limit) {
        StringBuilder where = new StringBuilder("status = 'ACTIVE'");
        MapSqlParameterSource params = new MapSqlParameterSource("limit", limit);
        if (filter.category() != null) {
            where.append(" AND category = :category");
            params.addValue("category", filter.category().name());
        }
        if (filter.kind() != null) {
            where.append(" AND kind = :kind");
            params.addValue("kind", filter.kind().name());
        }
        if (filter.make() != null) {
            // A make matches cars of that make and parts that fit it.
            where.append(" AND (lower(make) = :make OR lower(fits_make) = :make)");
            params.addValue("make", filter.make().trim().toLowerCase());
        }
        if (filter.partType() != null) {
            where.append(" AND part_type = :partType");
            params.addValue("partType", filter.partType().name());
        }
        if (filter.q() != null) {
            where.append(" AND title ILIKE :q ESCAPE '\\'");
            params.addValue("q", "%" + filter.q().trim().replaceAll("([\\\\%_])", "\\\\$1") + "%");
        }
        if (afterCreatedAt != null) {
            where.append(" AND (created_at, id) < (:afterCreatedAt, :afterId)");
            params.addValue("afterCreatedAt", afterCreatedAt).addValue("afterId", afterId);
        }
        return jdbc.query("SELECT " + COLUMNS + " FROM listings WHERE " + where
                + " ORDER BY created_at DESC, id DESC LIMIT :limit", params, ListingStore::map);
    }

    public List<Row> bySeller(Long sellerId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM listings WHERE seller_id = :sellerId"
                + " ORDER BY created_at DESC LIMIT 100", Map.of("sellerId", sellerId), ListingStore::map);
    }

    public void update(Long id, String title, Long price, String city, String description, Integer mileageKm,
                       boolean changePhone, String phone, Boolean whatsapp) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("title", title)
                .addValue("price", price)
                .addValue("city", city)
                .addValue("description", description)
                .addValue("mileageKm", mileageKm)
                .addValue("changePhone", changePhone)
                .addValue("phone", phone)
                .addValue("whatsapp", whatsapp);
        jdbc.update("""
                UPDATE listings SET
                    title       = COALESCE(:title, title),
                    price       = COALESCE(:price, price),
                    city        = COALESCE(:city, city),
                    description = COALESCE(:description, description),
                    mileage_km  = COALESCE(:mileageKm, mileage_km),
                    phone       = CASE WHEN :changePhone THEN :phone ELSE phone END,
                    whatsapp    = COALESCE(:whatsapp, whatsapp),
                    updated_at  = now()
                WHERE id = :id
                """, params);
    }

    public void close(Long id) {
        jdbc.update("UPDATE listings SET status = 'CLOSED', closed_at = now(), updated_at = now()"
                + " WHERE id = :id AND status = 'ACTIVE'", Map.of("id", id));
    }

    // ------------------------------------------------------------------ photos

    public record PhotoRow(UUID id, Long listingId, int position, String contentType, String objectKey) {
    }

    /** Photos of many listings in one query (no N+1), grouped by listing in gallery order. */
    public Map<Long, List<PhotoDto>> photosOf(Collection<Long> listingIds) {
        Map<Long, List<PhotoDto>> byListing = new HashMap<>();
        if (listingIds.isEmpty()) {
            return byListing;
        }
        jdbc.query("SELECT id, listing_id, position FROM listing_photos WHERE listing_id IN (:ids)"
                        + " ORDER BY listing_id, position",
                Map.of("ids", listingIds),
                rs -> {
                    Long listingId = rs.getLong("listing_id");
                    byListing.computeIfAbsent(listingId, k -> new ArrayList<>())
                            .add(PhotoDto.of(listingId, rs.getObject("id", UUID.class), rs.getInt("position")));
                });
        return byListing;
    }

    public List<PhotoRow> photoRows(Long listingId) {
        return jdbc.query("SELECT id, listing_id, position, content_type, object_key FROM listing_photos"
                + " WHERE listing_id = :listingId ORDER BY position", Map.of("listingId", listingId), ListingStore::mapPhoto);
    }

    public Optional<PhotoRow> photo(Long listingId, UUID photoId) {
        return jdbc.query("SELECT id, listing_id, position, content_type, object_key FROM listing_photos"
                        + " WHERE listing_id = :listingId AND id = :id",
                Map.of("listingId", listingId, "id", photoId), ListingStore::mapPhoto).stream().findFirst();
    }

    public void insertPhoto(UUID id, Long listingId, int position, String contentType, int size, String objectKey) {
        jdbc.update("""
                INSERT INTO listing_photos (id, listing_id, position, content_type, size_bytes, object_key)
                VALUES (:id, :listingId, :position, :contentType, :size, :objectKey)
                """, new MapSqlParameterSource()
                .addValue("id", id).addValue("listingId", listingId).addValue("position", position)
                .addValue("contentType", contentType).addValue("size", size).addValue("objectKey", objectKey));
    }

    /** Removes a photo and closes the gap so positions stay 0..n-1. */
    public void deletePhoto(Long listingId, UUID photoId, int position) {
        jdbc.update("DELETE FROM listing_photos WHERE id = :id", Map.of("id", photoId));
        jdbc.update("UPDATE listing_photos SET position = position - 1 WHERE listing_id = :listingId AND position > :position",
                Map.of("listingId", listingId, "position", position));
    }

    /** New positions in list order. The unique constraint is deferred, so swaps are fine. */
    public void reorder(Long listingId, List<UUID> photoIds) {
        Map<String, Object>[] batch = new Map[photoIds.size()];
        for (int i = 0; i < photoIds.size(); i++) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", photoIds.get(i));
            row.put("listingId", listingId);
            row.put("position", i);
            batch[i] = row;
        }
        jdbc.batchUpdate("UPDATE listing_photos SET position = :position WHERE id = :id AND listing_id = :listingId", batch);
    }

    private static PhotoRow mapPhoto(ResultSet rs, int i) throws SQLException {
        return new PhotoRow(rs.getObject("id", UUID.class), rs.getLong("listing_id"), rs.getInt("position"),
                rs.getString("content_type"), rs.getString("object_key"));
    }

    private static Row map(ResultSet rs, int i) throws SQLException {
        return new Row(
                rs.getLong("id"),
                rs.getLong("seller_id"),
                rs.getString("seller_name"),
                Category.valueOf(rs.getString("category")),
                Kind.valueOf(rs.getString("kind")),
                enumOrNull(RentPeriod.class, rs.getString("rent_period")),
                rs.getString("title"),
                rs.getString("make"),
                rs.getString("model"),
                (Integer) rs.getObject("year"),
                (Integer) rs.getObject("mileage_km"),
                enumOrNull(PartType.class, rs.getString("part_type")),
                enumOrNull(Condition.class, rs.getString("condition")),
                rs.getString("fits_make"),
                rs.getString("fits_model"),
                rs.getLong("price"),
                Currency.valueOf(rs.getString("currency").trim()),
                rs.getString("city"),
                rs.getString("description"),
                rs.getString("phone"),
                rs.getBoolean("whatsapp"),
                ListingStatus.valueOf(rs.getString("status")),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class));
    }

    private static <E extends Enum<E>> E enumOrNull(Class<E> type, String value) {
        return value == null ? null : Enum.valueOf(type, value);
    }
}
