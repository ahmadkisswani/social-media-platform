import axios, { AxiosInstance } from 'axios';
import { LoginRequest, RegisterRequest, AuthResponse, Post, FeedItem, Notification, User } from '../types';

class ApiService {
  private api: AxiosInstance;
  
  constructor() {
    this.api = axios.create({
      baseURL: '/api',
      withCredentials: true, // Important for httpOnly cookies
    });
    
    // Response interceptor for global 401 handling
    this.api.interceptors.response.use(
      (response) => response,
      (error) => {
        if (error.response?.status === 401) {
          // Redirect to login on 401
          window.location.href = '/login';
        }
        return Promise.reject(error);
      }
    );
  }
  
  // Auth endpoints
  async login(data: LoginRequest): Promise<AuthResponse> {
    const response = await this.api.post<AuthResponse>('/auth/login', data);
    return response.data;
  }
  
  async register(data: RegisterRequest): Promise<AuthResponse> {
    const response = await this.api.post<AuthResponse>('/auth/register', data);
    return response.data;
  }
  
  async logout(): Promise<void> {
    await this.api.post('/auth/logout');
  }
  
  // Post endpoints
  async createPost(content: string, image?: File): Promise<Post> {
    const formData = new FormData();
    formData.append('post', JSON.stringify({ content }));
    if (image) {
      formData.append('image', image);
    }
    const response = await this.api.post<Post>('/posts', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
    return response.data;
  }
  
  async getUserPosts(userId: number, lastPostId?: number, limit: number = 20): Promise<Post[]> {
    const params = new URLSearchParams();
    if (lastPostId) params.append('lastPostId', lastPostId.toString());
    params.append('limit', limit.toString());
    const response = await this.api.get<Post[]>(`/posts/user/${userId}?${params}`);
    return response.data;
  }
  
  // Feed endpoints
  async getFeed(userId: number, lastFeedItemId?: number, limit: number = 20): Promise<FeedItem[]> {
    const params = new URLSearchParams();
    params.append('userId', userId.toString());
    if (lastFeedItemId) params.append('lastFeedItemId', lastFeedItemId.toString());
    params.append('limit', limit.toString());
    const response = await this.api.get<FeedItem[]>(`/feed?${params}`);
    return response.data;
  }
  
  // Notification endpoints
  async getNotifications(userId: number, lastNotificationId?: number, limit: number = 20): Promise<Notification[]> {
    const params = new URLSearchParams();
    params.append('userId', userId.toString());
    if (lastNotificationId) params.append('lastNotificationId', lastNotificationId.toString());
    params.append('limit', limit.toString());
    const response = await this.api.get<Notification[]>(`/notifications?${params}`);
    return response.data;
  }
  
  // User endpoints
  async getUser(id: number): Promise<User> {
    const response = await this.api.get<User>(`/users/${id}`);
    return response.data;
  }
  
  async followUser(userId: number, followerId: number): Promise<User> {
    const response = await this.api.post<User>(`/users/${userId}/follow?followerId=${followerId}`);
    return response.data;
  }
  
  async unfollowUser(userId: number, followerId: number): Promise<User> {
    const response = await this.api.post<User>(`/users/${userId}/unfollow?followerId=${followerId}`);
    return response.data;
  }
}

export const apiService = new ApiService();
