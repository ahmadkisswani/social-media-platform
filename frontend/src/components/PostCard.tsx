import { useEffect, useState, type FormEvent } from 'react';
import { useInfiniteQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { apiService } from '../services/api';
import { useCurrentUser } from '../hooks/useCurrentUser';

/** What a card needs; feed items and posts both map onto it. */
export interface PostCardData {
  postId: number;
  authorId: number;
  content: string;
  imageUrl?: string;
  createdAt: string;
  editedAt?: string | null;
  likeCount: number;
  commentCount: number;
  likedByMe: boolean;
}

interface PostCardProps {
  post: PostCardData;
}

const COMMENTS_PAGE = 20;

function timeAgo(dateString: string) {
  const seconds = Math.floor((Date.now() - new Date(dateString).getTime()) / 1000);
  if (seconds < 60) return 'just now';
  if (seconds < 3600) return `${Math.floor(seconds / 60)}m ago`;
  if (seconds < 86400) return `${Math.floor(seconds / 3600)}h ago`;
  return `${Math.floor(seconds / 86400)}d ago`;
}

export default function PostCard({ post }: PostCardProps) {
  const queryClient = useQueryClient();
  const { data: me } = useCurrentUser();
  const isMine = me?.id === post.authorId;

  // Optimistic like: the screen changes at once; the server's answer settles it, or it rolls back.
  const [liked, setLiked] = useState(post.likedByMe);
  const [likeCount, setLikeCount] = useState(post.likeCount);
  const [commentCount, setCommentCount] = useState(post.commentCount);
  const [showComments, setShowComments] = useState(false);
  const [draft, setDraft] = useState('');

  const likeMutation = useMutation({
    mutationFn: (like: boolean) => (like ? apiService.likePost(post.postId) : apiService.unlikePost(post.postId)),
    onMutate: (like) => {
      const previous = { liked, likeCount };
      setLiked(like);
      setLikeCount((count) => Math.max(0, count + (like ? 1 : -1)));
      return previous;
    },
    onError: (_error, _like, previous) => {
      if (previous) {
        setLiked(previous.liked);
        setLikeCount(previous.likeCount);
      }
    },
    onSuccess: (state) => {
      setLiked(state.liked);
      setLikeCount(state.likeCount);
    },
  });

  // Live counters can arrive after the first render (feed batch); adopt them unless a like is in flight.
  useEffect(() => {
    if (likeMutation.isPending) return;
    setLiked(post.likedByMe);
    setLikeCount(post.likeCount);
    setCommentCount(post.commentCount);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [post.likedByMe, post.likeCount, post.commentCount]);

  const comments = useInfiniteQuery({
    queryKey: ['comments', post.postId],
    queryFn: ({ pageParam }) => apiService.getComments(post.postId, pageParam, COMMENTS_PAGE),
    initialPageParam: undefined as number | undefined,
    getNextPageParam: (lastPage) =>
      lastPage.length === COMMENTS_PAGE ? lastPage[lastPage.length - 1].id : undefined,
    enabled: showComments,
  });

  const addComment = useMutation({
    mutationFn: (content: string) => apiService.addComment(post.postId, content),
    onSuccess: () => {
      setDraft('');
      setCommentCount((count) => count + 1);
      queryClient.invalidateQueries({ queryKey: ['comments', post.postId] });
    },
  });

  const deleteComment = useMutation({
    mutationFn: (commentId: number) => apiService.deleteComment(post.postId, commentId),
    onSuccess: () => {
      setCommentCount((count) => Math.max(0, count - 1));
      queryClient.invalidateQueries({ queryKey: ['comments', post.postId] });
    },
  });

  const deletePost = useMutation({
    mutationFn: () => apiService.deletePost(post.postId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['feed'] });
      queryClient.invalidateQueries({ queryKey: ['posts'] });
      queryClient.invalidateQueries({ queryKey: ['userPosts'] });
    },
  });

  function submitComment(event: FormEvent) {
    event.preventDefault();
    const content = draft.trim();
    if (content) addComment.mutate(content);
  }

  const allComments = comments.data?.pages.flat() ?? [];

  return (
    <article className="card mb-4">
      <div className="flex items-center mb-3">
        <div className="w-10 h-10 bg-gray-300 rounded-full mr-3" aria-hidden="true"></div>
        <div className="flex-1">
          <p className="font-semibold">User {post.authorId}</p>
          <p className="text-sm text-gray-500">
            {timeAgo(post.createdAt)}
            {post.editedAt && ' · edited'}
          </p>
        </div>
        {isMine && (
          <button
            type="button"
            className="text-sm text-gray-500 hover:text-red-600"
            disabled={deletePost.isPending}
            onClick={() => {
              if (window.confirm('Delete this post? This cannot be undone.')) deletePost.mutate();
            }}
          >
            Delete
          </button>
        )}
      </div>

      <p className="mb-3 whitespace-pre-line">{post.content}</p>

      {post.imageUrl && (
        <img src={post.imageUrl} alt="" className="w-full rounded-lg mb-3 max-h-96 object-cover" />
      )}

      <div className="flex space-x-4 pt-3 border-t border-gray-200 dark:border-gray-700">
        <button
          type="button"
          aria-pressed={liked}
          className={`flex items-center space-x-2 hover:text-blue-600 ${liked ? 'text-blue-600 font-semibold' : 'text-gray-600 dark:text-gray-400'}`}
          onClick={() => likeMutation.mutate(!liked)}
        >
          <span>{liked ? 'Liked' : 'Like'}</span>
          <span>{likeCount}</span>
        </button>
        <button
          type="button"
          aria-expanded={showComments}
          className="flex items-center space-x-2 text-gray-600 dark:text-gray-400 hover:text-blue-600"
          onClick={() => setShowComments((open) => !open)}
        >
          <span>Comments</span>
          <span>{commentCount}</span>
        </button>
      </div>

      {showComments && (
        <section className="mt-3 space-y-3" aria-label="Comments">
          {comments.isLoading && <p className="text-sm text-gray-500">Loading comments…</p>}
          {comments.isError && <p className="text-sm text-red-500">Comments could not be loaded.</p>}
          {allComments.map((comment) => (
            <div key={comment.id} className="flex items-start justify-between text-sm">
              <p>
                <span className="font-semibold">User {comment.userId}</span> {comment.content}
              </p>
              {me?.id === comment.userId && (
                <button
                  type="button"
                  className="ml-2 text-gray-500 hover:text-red-600"
                  onClick={() => deleteComment.mutate(comment.id)}
                >
                  Delete
                </button>
              )}
            </div>
          ))}
          {comments.hasNextPage && (
            <button
              type="button"
              className="text-sm text-blue-600"
              disabled={comments.isFetchingNextPage}
              onClick={() => comments.fetchNextPage()}
            >
              Show more comments
            </button>
          )}
          <form onSubmit={submitComment} className="flex gap-2">
            <label htmlFor={`comment-${post.postId}`} className="sr-only">
              Write a comment
            </label>
            <input
              id={`comment-${post.postId}`}
              className="input-field flex-1"
              placeholder="Write a comment"
              maxLength={2000}
              value={draft}
              onChange={(event) => setDraft(event.target.value)}
            />
            <button type="submit" className="btn-primary" disabled={addComment.isPending || !draft.trim()}>
              Send
            </button>
          </form>
          {addComment.isError && <p className="text-sm text-red-500">Your comment was not sent. Try again.</p>}
        </section>
      )}
    </article>
  );
}
