package com.socialmedia.market.chat;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** SQL for conversations and messages. */
@Repository
@RequiredArgsConstructor
public class ChatStore {

    private static final String SELECT = """
            SELECT c.id, c.listing_id, l.title AS listing_title, c.buyer_id, c.buyer_name, c.seller_id, c.seller_name,
                   c.last_message_at, c.last_message_body, c.last_sender_id, c.buyer_last_read_at, c.seller_last_read_at
              FROM conversations c JOIN listings l ON l.id = c.listing_id""";

    private final NamedParameterJdbcTemplate jdbc;

    public record Row(
            Long id, Long listingId, String listingTitle, Long buyerId, String buyerName, Long sellerId,
            String sellerName, OffsetDateTime lastMessageAt, String lastMessageBody, Long lastSenderId,
            OffsetDateTime buyerLastReadAt, OffsetDateTime sellerLastReadAt) {

        public boolean hasParticipant(Long userId) {
            return buyerId.equals(userId) || sellerId.equals(userId);
        }
    }

    /**
     * Starts the buyer's conversation about a listing, or continues it: one per buyer per
     * listing, enforced by a unique key, so two quick taps cannot open two conversations.
     */
    public Long upsertForBuyer(Long listingId, Long buyerId, String buyerName, Long sellerId, String sellerName,
                               String body) {
        return jdbc.queryForObject("""
                INSERT INTO conversations (listing_id, buyer_id, buyer_name, seller_id, seller_name,
                                           last_message_at, last_message_body, last_sender_id, buyer_last_read_at)
                VALUES (:listingId, :buyerId, :buyerName, :sellerId, :sellerName, now(), :body, :buyerId, now())
                ON CONFLICT (listing_id, buyer_id) DO UPDATE SET
                    last_message_at = now(), last_message_body = :body, last_sender_id = :buyerId,
                    buyer_last_read_at = now()
                RETURNING id
                """, new MapSqlParameterSource()
                .addValue("listingId", listingId).addValue("buyerId", buyerId).addValue("buyerName", buyerName)
                .addValue("sellerId", sellerId).addValue("sellerName", sellerName).addValue("body", body), Long.class);
    }

    public void touch(Long conversationId, Long senderId, boolean senderIsBuyer, String body) {
        String readColumn = senderIsBuyer ? "buyer_last_read_at" : "seller_last_read_at";
        jdbc.update("UPDATE conversations SET last_message_at = now(), last_message_body = :body,"
                        + " last_sender_id = :senderId, " + readColumn + " = now() WHERE id = :id",
                Map.of("id", conversationId, "senderId", senderId, "body", body));
    }

    public MessageRow insertMessage(Long conversationId, Long senderId, String body) {
        return jdbc.queryForObject("""
                INSERT INTO messages (conversation_id, sender_id, body) VALUES (:conversationId, :senderId, :body)
                RETURNING id, sender_id, body, created_at
                """, Map.of("conversationId", conversationId, "senderId", senderId, "body", body), ChatStore::mapMessage);
    }

    public Optional<Row> find(Long id) {
        return jdbc.query(SELECT + " WHERE c.id = :id", Map.of("id", id), ChatStore::map).stream().findFirst();
    }

    /** Two index-backed queries (as buyer, as seller) merged by time, instead of one OR that cannot use either index. */
    public List<Row> forUser(Long userId, int limit) {
        Map<String, Object> params = Map.of("userId", userId, "limit", limit);
        List<Row> rows = new java.util.ArrayList<>(jdbc.query(
                SELECT + " WHERE c.buyer_id = :userId ORDER BY c.last_message_at DESC LIMIT :limit", params, ChatStore::map));
        rows.addAll(jdbc.query(
                SELECT + " WHERE c.seller_id = :userId ORDER BY c.last_message_at DESC LIMIT :limit", params, ChatStore::map));
        rows.sort((a, b) -> b.lastMessageAt().compareTo(a.lastMessageAt()));
        return rows.size() > limit ? rows.subList(0, limit) : rows;
    }

    /** Messages after {@code afterId} (0 for all), oldest first. */
    public List<MessageRow> messages(Long conversationId, long afterId, int limit) {
        return jdbc.query("""
                SELECT id, sender_id, body, created_at FROM messages
                 WHERE conversation_id = :conversationId AND id > :afterId
                 ORDER BY id LIMIT :limit
                """, Map.of("conversationId", conversationId, "afterId", afterId, "limit", limit), ChatStore::mapMessage);
    }

    public void markRead(Long conversationId, boolean asBuyer) {
        String readColumn = asBuyer ? "buyer_last_read_at" : "seller_last_read_at";
        jdbc.update("UPDATE conversations SET " + readColumn + " = now() WHERE id = :id", Map.of("id", conversationId));
    }

    public record MessageRow(Long id, Long senderId, String body, OffsetDateTime createdAt) {
    }

    private static MessageRow mapMessage(ResultSet rs, int i) throws SQLException {
        return new MessageRow(rs.getLong("id"), rs.getLong("sender_id"), rs.getString("body"),
                rs.getObject("created_at", OffsetDateTime.class));
    }

    private static Row map(ResultSet rs, int i) throws SQLException {
        return new Row(rs.getLong("id"), rs.getLong("listing_id"), rs.getString("listing_title"),
                rs.getLong("buyer_id"), rs.getString("buyer_name"), rs.getLong("seller_id"), rs.getString("seller_name"),
                rs.getObject("last_message_at", OffsetDateTime.class), rs.getString("last_message_body"),
                rs.getLong("last_sender_id"), rs.getObject("buyer_last_read_at", OffsetDateTime.class),
                rs.getObject("seller_last_read_at", OffsetDateTime.class));
    }
}
