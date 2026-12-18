package com.socialmedia.market.chat;

import java.time.OffsetDateTime;

public record MessageDto(Long id, boolean fromMe, String body, OffsetDateTime createdAt) {
}
