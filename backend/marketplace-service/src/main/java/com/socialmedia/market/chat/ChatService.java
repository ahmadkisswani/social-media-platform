package com.socialmedia.market.chat;

import com.socialmedia.market.exception.MarketException;
import com.socialmedia.market.listing.ListingStatus;
import com.socialmedia.market.listing.ListingStore;
import com.socialmedia.market.security.AuthenticatedUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Buyers message sellers about a listing. No payments or bookings: the app only connects people.
 * A conversation is visible to its two participants only; to anyone else it does not exist (404).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    static final int MAX_CONVERSATIONS = 50;
    static final int MAX_MESSAGES = 200;

    private final ChatStore chat;
    private final ListingStore listings;

    /** First message starts the conversation; later ones continue it. */
    @Transactional
    public ConversationDto messageSeller(AuthenticatedUser me, Long listingId, String body) {
        ListingStore.Row listing = listings.find(listingId)
                .orElseThrow(() -> MarketException.notFound("Listing " + listingId));
        if (listing.status() != ListingStatus.ACTIVE) {
            throw MarketException.conflict("listing.closed", "This listing is closed");
        }
        if (listing.sellerId().equals(me.id())) {
            throw MarketException.conflict("listing.ownListing", "This is your own listing");
        }
        String text = body.trim();
        Long conversationId = chat.upsertForBuyer(listingId, me.id(), me.username(),
                listing.sellerId(), listing.sellerName(), text);
        chat.insertMessage(conversationId, me.id(), text);
        log.info("User {} messaged the seller of listing {} (conversation {})", me.id(), listingId, conversationId);
        return toDto(chat.find(conversationId).orElseThrow(), me.id());
    }

    @Transactional
    public MessageDto reply(AuthenticatedUser me, Long conversationId, String body) {
        ChatStore.Row conversation = participantOf(me, conversationId);
        String text = body.trim();
        ChatStore.MessageRow message = chat.insertMessage(conversationId, me.id(), text);
        chat.touch(conversationId, me.id(), conversation.buyerId().equals(me.id()), text);
        return new MessageDto(message.id(), true, message.body(), message.createdAt());
    }

    @Transactional(readOnly = true)
    public List<ConversationDto> conversations(AuthenticatedUser me) {
        return chat.forUser(me.id(), MAX_CONVERSATIONS).stream().map(row -> toDto(row, me.id())).toList();
    }

    /** Reading marks the conversation read. Pass the last message id you have as {@code after} to poll for new ones. */
    @Transactional
    public ThreadDto read(AuthenticatedUser me, Long conversationId, Long after) {
        ChatStore.Row conversation = participantOf(me, conversationId);
        List<MessageDto> messages = chat.messages(conversationId, after == null ? 0 : after, MAX_MESSAGES).stream()
                .map(m -> new MessageDto(m.id(), m.senderId().equals(me.id()), m.body(), m.createdAt()))
                .toList();
        chat.markRead(conversationId, conversation.buyerId().equals(me.id()));
        return new ThreadDto(toDto(conversation, me.id()), messages);
    }

    private ChatStore.Row participantOf(AuthenticatedUser me, Long conversationId) {
        return chat.find(conversationId)
                .filter(row -> row.hasParticipant(me.id()))
                .orElseThrow(() -> MarketException.notFound("Conversation " + conversationId));
    }

    static ConversationDto toDto(ChatStore.Row row, Long me) {
        boolean buyer = row.buyerId().equals(me);
        var myLastRead = buyer ? row.buyerLastReadAt() : row.sellerLastReadAt();
        boolean unread = !row.lastSenderId().equals(me)
                && (myLastRead == null || myLastRead.isBefore(row.lastMessageAt()));
        return new ConversationDto(
                row.id(), row.listingId(), row.listingTitle(),
                buyer ? new ConversationDto.Person(row.sellerId(), row.sellerName())
                      : new ConversationDto.Person(row.buyerId(), row.buyerName()),
                buyer ? ConversationDto.Role.buyer : ConversationDto.Role.seller,
                new ConversationDto.LastMessage(row.lastMessageBody(), row.lastSenderId().equals(me), row.lastMessageAt()),
                unread);
    }
}
