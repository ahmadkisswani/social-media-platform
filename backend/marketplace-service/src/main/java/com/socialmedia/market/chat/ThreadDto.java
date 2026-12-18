package com.socialmedia.market.chat;

import java.util.List;

/** A conversation and its messages, oldest first. */
public record ThreadDto(ConversationDto conversation, List<MessageDto> messages) {
}
