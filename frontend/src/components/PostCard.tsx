import { FeedItem } from '../types';

interface PostCardProps {
  post: FeedItem;
}

export default function PostCard({ post }: PostCardProps) {
  const timeAgo = (dateString: string) => {
    const date = new Date(dateString);
    const now = new Date();
    const seconds = Math.floor((now.getTime() - date.getTime()) / 1000);
    
    if (seconds < 60) return 'just now';
    if (seconds < 3600) return `${Math.floor(seconds / 60)}m ago`;
    if (seconds < 86400) return `${Math.floor(seconds / 3600)}h ago`;
    return `${Math.floor(seconds / 86400)}d ago`;
  };
  
  return (
    <div className="card mb-4">
      <div className="flex items-center mb-3">
        <div className="w-10 h-10 bg-gray-300 rounded-full mr-3"></div>
        <div>
          <p className="font-semibold">User {post.authorId}</p>
          <p className="text-sm text-gray-500">{timeAgo(post.createdAt)}</p>
        </div>
      </div>
      
      <p className="mb-3">{post.content}</p>
      
      {post.imageUrl && (
        <img
          src={post.imageUrl}
          alt="Post"
          className="w-full rounded-lg mb-3 max-h-96 object-cover"
        />
      )}
      
      <div className="flex space-x-4 pt-3 border-t border-gray-200 dark:border-gray-700">
        <button className="flex items-center space-x-2 text-gray-600 dark:text-gray-400 hover:text-blue-600">
          <span>👍 Like</span>
        </button>
        <button className="flex items-center space-x-2 text-gray-600 dark:text-gray-400 hover:text-blue-600">
          <span>💬 Comment</span>
        </button>
        <button className="flex items-center space-x-2 text-gray-600 dark:text-gray-400 hover:text-blue-600">
          <span>↗️ Share</span>
        </button>
      </div>
    </div>
  );
}
