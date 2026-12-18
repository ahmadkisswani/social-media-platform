package com.socialmedia.market.chat;

import com.socialmedia.market.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/market")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chat;

    /** Buyer to seller. 409 listing.ownListing for your own listing, 409 listing.closed once it is closed. */
    @PostMapping("/listings/{id}/messages")
    public ResponseEntity<ConversationDto> messageSeller(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable Long id,
            @RequestBody @Valid SendMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chat.messageSeller(me, id, request.body()));
    }

    /** The caller's conversations, latest activity first, each with an unread flag. */
    @GetMapping("/conversations")
    public List<ConversationDto> conversations(@AuthenticationPrincipal AuthenticatedUser me) {
        return chat.conversations(me);
    }

    @GetMapping("/conversations/{id}/messages")
    public ThreadDto messages(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable Long id,
            @RequestParam(required = false) Long after) {
        return chat.read(me, id, after);
    }

    @PostMapping("/conversations/{id}/messages")
    public ResponseEntity<MessageDto> reply(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable Long id,
            @RequestBody @Valid SendMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chat.reply(me, id, request.body()));
    }
}
