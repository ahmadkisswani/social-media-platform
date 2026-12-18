import { useCallback, useEffect } from 'react';
import { useInfiniteQuery, useMutation, useQueries, useQueryClient } from '@tanstack/react-query';
import { Post } from '../types';
import { apiService } from '../services/api';
import PostCard from '../components/PostCard';
import CreatePost from '../components/CreatePost';
import LoadingSkeleton from '../components/LoadingSkeleton';

export default function FeedPage() {
  const queryClient = useQueryClient();
  
  const {
    data,
    fetchNextPage,
    hasNextPage,
    isFetchingNextPage,
    isLoading,
    error,
  } = useInfiniteQuery({
    queryKey: ['feed'],
    queryFn: async ({ pageParam }) => {
      const feed = await apiService.getFeed(pageParam, 20);
      return {
        feed,
        nextCursor: feed.length > 0 ? feed[feed.length - 1].id : undefined,
      };
    },
    getNextPageParam: (lastPage) => lastPage.nextCursor ?? undefined,
    initialPageParam: undefined as number | undefined,
  });
  
  const createPostMutation = useMutation({
    mutationFn: ({ content, image }: { content: string; image?: File }) =>
      apiService.createPost(content, image),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['feed'] });
    },
  });
  
  const handleScroll = useCallback(() => {
    if (
      window.innerHeight + document.documentElement.scrollTop >=
      document.documentElement.offsetHeight - 100 &&
      hasNextPage &&
      !isFetchingNextPage
    ) {
      fetchNextPage();
    }
  }, [hasNextPage, isFetchingNextPage, fetchNextPage]);
  
  useEffect(() => {
    window.addEventListener('scroll', handleScroll, { passive: true });
    return () => window.removeEventListener('scroll', handleScroll);
  }, [handleScroll]);
  
  // Feed items are copies; live counters and likedByMe come from post-service, one batch per feed page.
  const pageIds = (data?.pages ?? []).map((page) => page.feed.map((item) => item.postId));
  const stats = useQueries({
    queries: pageIds.map((ids) => ({
      queryKey: ['posts', 'batch', ids],
      queryFn: () => apiService.getPostsByIds(ids),
      enabled: ids.length > 0,
      staleTime: 30_000,
    })),
  });
  const livePosts = new Map<number, Post>();
  const loadedPages = new Set<number>();
  stats.forEach((result, index) => {
    if (!result.data) return;
    loadedPages.add(index);
    result.data.forEach((post) => livePosts.set(post.id, post));
  });

  if (isLoading) return <LoadingSkeleton />;
  if (error) return <div className="text-red-500">Failed to load feed</div>;
  
  // A post missing from a loaded batch was deleted, so its card is hidden right away.
  const allFeedItems = (data?.pages ?? []).flatMap((page, index) =>
    page.feed.filter((item) => !loadedPages.has(index) || livePosts.has(item.postId)),
  );
  
  return (
    <div className="max-w-2xl mx-auto">
      <CreatePost
        onSubmit={(content, image) => createPostMutation.mutate({ content, image })}
        isLoading={createPostMutation.isPending}
      />
      
      <div className="space-y-4 mt-4">
        {allFeedItems.map((item) => (
          <PostCard
            key={item.id}
            post={{
              postId: item.postId,
              authorId: item.authorId,
              content: livePosts.get(item.postId)?.content ?? item.content,
              imageUrl: item.imageUrl,
              createdAt: item.createdAt,
              editedAt: livePosts.get(item.postId)?.editedAt,
              likeCount: livePosts.get(item.postId)?.likeCount ?? 0,
              commentCount: livePosts.get(item.postId)?.commentCount ?? 0,
              likedByMe: livePosts.get(item.postId)?.likedByMe ?? false,
            }}
          />
        ))}
      </div>
      
      {isFetchingNextPage && <div className="text-center py-4">Loading more...</div>}
      
      {!hasNextPage && allFeedItems.length > 0 && (
        <div className="text-center py-4 text-gray-500">No more posts</div>
      )}
    </div>
  );
}
