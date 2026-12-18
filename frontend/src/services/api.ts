import axios, { AxiosError, AxiosInstance, InternalAxiosRequestConfig } from 'axios';
import {
  LoginRequest, RegisterRequest, AuthResponse, Post, FeedItem, Notification, User, LikeState, Comment,
  Listing, ListingPage, ListingFilters, ListingPhoto, NewListing, Conversation, ChatMessage, Thread,
} from '../types';

type RetriableRequest = InternalAxiosRequestConfig & { _retried?: boolean };

/** Endpoints where a 401 means "wrong credentials", not "session expired". */
const NO_REFRESH = ['/auth/login', '/auth/register', '/auth/refresh', '/auth/logout'];
const PUBLIC_PAGES = ['/login', '/register'];

class ApiService {
  private api: AxiosInstance;
  private refreshing: Promise<void> | null = null;

  constructor() {
    this.api = axios.create({
      baseURL: '/api/v1',
      withCredentials: true, // tokens live in httpOnly cookies, never in JS
    });

    this.api.interceptors.response.use(
      (response) => response,
      async (error: AxiosError) => {
        const request = error.config as RetriableRequest | undefined;
        const isAuthCall = NO_REFRESH.some((path) => request?.url?.startsWith(path));

        if (error.response?.status !== 401 || !request || request._retried || isAuthCall) {
          return Promise.reject(error);
        }

        request._retried = true;
        try {
          await this.refreshOnce();
          return this.api(request);
        } catch {
          if (!PUBLIC_PAGES.includes(window.location.pathname)) {
            window.location.assign('/login');
          }
          return Promise.reject(error);
        }
      },
    );
  }

  /** Many requests can fail at once when the access token expires; refresh only once. */
  private refreshOnce(): Promise<void> {
    if (!this.refreshing) {
      this.refreshing = this.api
        .post('/auth/refresh')
        .then(() => undefined)
        .finally(() => {
          this.refreshing = null;
        });
    }
    return this.refreshing;
  }

  // Auth
  async login(data: LoginRequest): Promise<AuthResponse> {
    return (await this.api.post<AuthResponse>('/auth/login', data)).data;
  }

  async register(data: RegisterRequest): Promise<AuthResponse> {
    return (await this.api.post<AuthResponse>('/auth/register', data)).data;
  }

  async logout(): Promise<void> {
    await this.api.post('/auth/logout');
  }

  /** The logged-in user, or null when there is no valid session. */
  async getCurrentUser(): Promise<AuthResponse | null> {
    try {
      return (await this.api.get<AuthResponse>('/auth/me')).data;
    } catch (error) {
      if (axios.isAxiosError(error) && error.response?.status === 401) {
        return null;
      }
      throw error;
    }
  }

  // Posts
  async createPost(content: string, image?: File): Promise<Post> {
    const formData = new FormData();
    formData.append('post', new Blob([JSON.stringify({ content })], { type: 'application/json' }));
    if (image) {
      formData.append('image', image);
    }
    return (await this.api.post<Post>('/posts', formData)).data;
  }

  async deletePost(postId: number): Promise<void> {
    await this.api.delete(`/posts/${postId}`);
  }

  /** Live counters and likedByMe for several posts at once (deleted ones are left out). */
  async getPostsByIds(ids: number[]): Promise<Post[]> {
    if (ids.length === 0) return [];
    return (await this.api.get<Post[]>(`/posts?ids=${ids.join(',')}`)).data;
  }

  async updatePost(postId: number, content: string): Promise<Post> {
    return (await this.api.patch<Post>(`/posts/${postId}`, { content })).data;
  }

  async likePost(postId: number): Promise<LikeState> {
    return (await this.api.put<LikeState>(`/posts/${postId}/like`)).data;
  }

  async unlikePost(postId: number): Promise<LikeState> {
    return (await this.api.delete<LikeState>(`/posts/${postId}/like`)).data;
  }

  async getComments(postId: number, afterId?: number, limit = 20): Promise<Comment[]> {
    const params = new URLSearchParams({ limit: String(limit) });
    if (afterId) params.append('afterId', String(afterId));
    return (await this.api.get<Comment[]>(`/posts/${postId}/comments?${params}`)).data;
  }

  async addComment(postId: number, content: string): Promise<Comment> {
    return (await this.api.post<Comment>(`/posts/${postId}/comments`, { content })).data;
  }

  async deleteComment(postId: number, commentId: number): Promise<void> {
    await this.api.delete(`/posts/${postId}/comments/${commentId}`);
  }

  async getUserPosts(userId: number, lastPostId?: number, limit = 20): Promise<Post[]> {
    const params = new URLSearchParams({ limit: String(limit) });
    if (lastPostId) params.append('lastPostId', String(lastPostId));
    return (await this.api.get<Post[]>(`/posts/user/${userId}?${params}`)).data;
  }

  // Feed and notifications: always the caller's own, the server knows who that is.
  async getFeed(lastFeedItemId?: number, limit = 20): Promise<FeedItem[]> {
    const params = new URLSearchParams({ limit: String(limit) });
    if (lastFeedItemId) params.append('lastFeedItemId', String(lastFeedItemId));
    return (await this.api.get<FeedItem[]>(`/feed?${params}`)).data;
  }

  async getNotifications(lastNotificationId?: number, limit = 20): Promise<Notification[]> {
    const params = new URLSearchParams({ limit: String(limit) });
    if (lastNotificationId) params.append('lastNotificationId', String(lastNotificationId));
    return (await this.api.get<Notification[]>(`/notifications?${params}`)).data;
  }

  // Users
  async getUser(id: number): Promise<User> {
    return (await this.api.get<User>(`/users/${id}`)).data;
  }

  async followUser(userId: number): Promise<User> {
    return (await this.api.post<User>(`/users/${userId}/follow`)).data;
  }

  async unfollowUser(userId: number): Promise<User> {
    return (await this.api.delete<User>(`/users/${userId}/follow`)).data;
  }

  // Marketplace
  async browseListings(filters: ListingFilters, cursor?: string): Promise<ListingPage> {
    const params = new URLSearchParams();
    Object.entries(filters).forEach(([key, value]) => {
      if (value) params.append(key, String(value));
    });
    if (cursor) params.append('cursor', cursor);
    return (await this.api.get<ListingPage>(`/market/listings?${params}`)).data;
  }

  async getListing(id: number): Promise<Listing> {
    return (await this.api.get<Listing>(`/market/listings/${id}`)).data;
  }

  async myListings(): Promise<Listing[]> {
    return (await this.api.get<Listing[]>('/market/listings/mine')).data;
  }

  async createListing(listing: NewListing): Promise<Listing> {
    return (await this.api.post<Listing>('/market/listings', listing)).data;
  }

  async closeListing(id: number): Promise<void> {
    await this.api.post(`/market/listings/${id}/close`);
  }

  async addListingPhoto(id: number, file: File): Promise<ListingPhoto> {
    const formData = new FormData();
    formData.append('file', file);
    return (await this.api.post<ListingPhoto>(`/market/listings/${id}/photos`, formData)).data;
  }

  async deleteListingPhoto(id: number, photoId: string): Promise<void> {
    await this.api.delete(`/market/listings/${id}/photos/${photoId}`);
  }

  async messageSeller(listingId: number, body: string): Promise<Conversation> {
    return (await this.api.post<Conversation>(`/market/listings/${listingId}/messages`, { body })).data;
  }

  async getConversations(): Promise<Conversation[]> {
    return (await this.api.get<Conversation[]>('/market/conversations')).data;
  }

  async getThread(conversationId: number, after?: number): Promise<Thread> {
    const params = after ? `?after=${after}` : '';
    return (await this.api.get<Thread>(`/market/conversations/${conversationId}/messages${params}`)).data;
  }

  async reply(conversationId: number, body: string): Promise<ChatMessage> {
    return (await this.api.post<ChatMessage>(`/market/conversations/${conversationId}/messages`, { body })).data;
  }
}

export const apiService = new ApiService();
