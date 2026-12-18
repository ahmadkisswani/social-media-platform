-- Removing a deleted post from every feed looks rows up by post.
CREATE INDEX idx_feed_items_post_id ON feed_items (post_id);
