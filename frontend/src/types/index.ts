export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
  fullName?: string;
}

export interface AuthResponse {
  id: number;
  username: string;
  email: string;
  fullName?: string;
  profilePictureUrl?: string;
}

export interface User {
  id: number;
  username: string;
  /** Only present on your own profile. */
  email?: string;
  fullName?: string;
  bio?: string;
  profilePictureUrl?: string;
  followersCount: number;
  followingCount: number;
  isFollowing: boolean;
  createdAt: string;
}

export interface Post {
  id: number;
  userId: number;
  content: string;
  imageUrl?: string;
  createdAt: string;
}

export interface FeedItem {
  id: number;
  userId: number;
  postId: number;
  authorId: number;
  content: string;
  imageUrl?: string;
  createdAt: string;
  read: boolean;
}

export interface Notification {
  id: number;
  userId: number;
  type: string;
  sourceUserId: number;
  postId?: number;
  message: string;
  read: boolean;
  createdAt: string;
}
