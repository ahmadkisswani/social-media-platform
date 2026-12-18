import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useParams } from 'react-router-dom';
import { apiService } from '../services/api';
import { User, Post } from '../types';
import PostCard from '../components/PostCard';
import { useCurrentUser } from '../hooks/useCurrentUser';

export default function ProfilePage() {
  const { id } = useParams<{ id: string }>();
  const userId = parseInt(id!);
  const queryClient = useQueryClient();
  const { data: me } = useCurrentUser();
  const isOwnProfile = me?.id === userId;
  
  const { data: user, isLoading: userLoading } = useQuery<User>({
    queryKey: ['user', userId],
    queryFn: () => apiService.getUser(userId),
  });
  
  const { data: posts = [], isLoading: postsLoading } = useQuery<Post[]>({
    queryKey: ['userPosts', userId],
    queryFn: () => apiService.getUserPosts(userId),
  });
  
  const followMutation = useMutation({
    mutationFn: () => apiService.followUser(userId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['user', userId] });
    },
  });
  
  const unfollowMutation = useMutation({
    mutationFn: () => apiService.unfollowUser(userId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['user', userId] });
    },
  });
  
  if (userLoading) return <div>Loading...</div>;
  if (!user) return <div>User not found</div>;
  
  return (
    <div className="max-w-2xl mx-auto">
      <div className="card mb-4">
        <div className="flex items-start justify-between">
          <div className="flex items-center">
            <div className="w-20 h-20 bg-gray-300 rounded-full mr-4"></div>
            <div>
              <h2 className="text-2xl font-bold">{user.fullName || user.username}</h2>
              <p className="text-gray-600 dark:text-gray-400">@{user.username}</p>
              {user.bio && <p className="mt-2">{user.bio}</p>}
              <div className="flex space-x-4 mt-2 text-sm text-gray-600 dark:text-gray-400">
                <span>{user.followersCount} followers</span>
                <span>{user.followingCount} following</span>
              </div>
            </div>
          </div>
          
          {isOwnProfile ? null : user.isFollowing ? (
            <button
              onClick={() => unfollowMutation.mutate()}
              className="px-4 py-2 border border-gray-300 rounded-lg hover:bg-gray-100 dark:hover:bg-gray-700"
              disabled={unfollowMutation.isPending}
            >
              Unfollow
            </button>
          ) : (
            <button
              onClick={() => followMutation.mutate()}
              className="btn-primary"
              disabled={followMutation.isPending}
            >
              Follow
            </button>
          )}
        </div>
      </div>
      
      <h3 className="text-xl font-semibold mb-4">Posts</h3>
      <div className="space-y-4">
        {postsLoading ? (
          <div>Loading posts...</div>
        ) : (
          posts.map((post) => (
            <PostCard
              key={post.id}
              post={{
                postId: post.id,
                authorId: post.userId,
                content: post.content,
                imageUrl: post.imageUrl,
                createdAt: post.createdAt,
                editedAt: post.editedAt,
                likeCount: post.likeCount,
                commentCount: post.commentCount,
                likedByMe: post.likedByMe,
              }}
            />
          ))
        )}
      </div>
    </div>
  );
}
