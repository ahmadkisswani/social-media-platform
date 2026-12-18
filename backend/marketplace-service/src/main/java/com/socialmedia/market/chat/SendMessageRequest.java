package com.socialmedia.market.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(
        @NotBlank(message = "message.required") @Size(max = 1000, message = "message.tooLong") String body) {
}
