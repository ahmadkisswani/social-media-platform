package com.socialmedia.market.photo;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/** Every photo of the listing, in the new order. The first becomes the cover. */
public record ReorderPhotosRequest(@NotNull(message = "photo.order.required") List<UUID> photoIds) {
}
