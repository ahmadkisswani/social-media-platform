import { useState, useCallback } from 'react';
import { useInfiniteQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { apiService } from '../services/api';
import { FeedItem } from '../types';
import PostCard from '../components/PostCard';
import CreatePost from '../components/CreatePost';
import LoadingSkeleton from '../components/LoadingSkeleton';

export default function FeedPage() {
  const queryClient = useQueryClient();
  const [userId] = useState(1); // TODO: Get from auth context
  
  const {
    data,
    fetchNextPage,
    hasNextPage,
    isFetchingNextPage,
    isLoading,
    error,
  } = useInfiniteQuery({
    queryKey: ['feed', userId],
    queryFn: async ({ pageParam }) => {
      const feed = await apiService.getFeed(userId, pageParam, 20);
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
      queryClient.invalidateQueries({ queryKey: ['feed', userId] });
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
  
  useState(() => {
    window.addEventListener('scroll', handleScroll);
    return () => window.removeEventListener('scroll', handleScroll);
  });
  
  if (isLoading) return <LoadingSkeleton />;
  if (error) return <div className="text-red-500">Failed to load feed</div>;
  
  const allFeedItems = data?.pages.flatMap((page) => page.feed) ?? [];
  
  return (
    <div className="max-w-2xl mx-auto">
      <CreatePost
        onSubmit={(content, image) => createPostMutation.mutate({ content, image })}
        isLoading={createPostMutation.isPending}
      />
      
      <div className="space-y-4 mt-4">
        {allFeedItems.map((item) => (
          <PostCard key={item.id} post={item} />
        ))}
      </div>
      
      {isFetchingNextPage && <div className="text-center py-4">Loading more...</div>}
      
      {!hasNextPage && allFeedItems.length > 0 && (
        <div className="text-center py-4 text-gray-500">No more posts</div>
      )}
    </div>
  );
}
