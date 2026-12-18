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
  editedAt?: string | null;
  likeCount: number;
  commentCount: number;
  likedByMe: boolean;
}

export interface LikeState {
  postId: number;
  liked: boolean;
  likeCount: number;
}

export interface Comment {
  id: number;
  postId: number;
  userId: number;
  content: string;
  createdAt: string;
}

export interface FeedItem {
  id: number;
  postId: number;
  authorId: number;
  content: string;
  imageUrl?: string;
  createdAt: string;
  read: boolean;
}

export interface Notification {
  id: number;
  type: string;
  sourceUserId: number;
  postId?: number;
  message: string;
  read: boolean;
  createdAt: string;
}

// Marketplace
export type ListingCategory = 'car' | 'part';
export type ListingKind = 'sale' | 'rent';
export type RentPeriod = 'day' | 'week' | 'month';
export type PartType = 'wheels' | 'body' | 'engine' | 'gearbox' | 'interior' | 'electronics' | 'lights' | 'other';
export type PartCondition = 'new' | 'used';
export const CURRENCIES = ['JOD', 'SAR', 'AED', 'KWD', 'QAR', 'BHD', 'OMR', 'EGP', 'USD', 'EUR', 'GBP'] as const;
export type Currency = (typeof CURRENCIES)[number];
export const PART_TYPES: PartType[] = ['wheels', 'body', 'engine', 'gearbox', 'interior', 'electronics', 'lights', 'other'];

export interface ListingPhoto {
  id: string;
  position: number;
  url: string;
}

export interface Listing {
  id: number;
  category: ListingCategory;
  kind: ListingKind;
  rentPeriod: RentPeriod | null;
  title: string;
  make: string | null;
  model: string | null;
  year: number | null;
  mileageKm: number | null;
  partType: PartType | null;
  condition: PartCondition | null;
  fitsMake: string | null;
  fitsModel: string | null;
  price: number;
  currency: Currency;
  city: string;
  description: string | null;
  phone: string | null;
  whatsapp: boolean;
  status: 'active' | 'closed';
  seller: { id: number; name: string };
  photos: ListingPhoto[];
  createdAt: string;
  updatedAt: string;
}

export interface ListingPage {
  items: Listing[];
  nextCursor: string | null;
}

export interface ListingFilters {
  category?: ListingCategory;
  kind?: ListingKind;
  make?: string;
  partType?: PartType;
  q?: string;
}

export interface NewListing {
  category: ListingCategory;
  kind: ListingKind;
  rentPeriod?: RentPeriod;
  title?: string;
  make?: string;
  model?: string;
  year?: number;
  mileageKm?: number;
  partType?: PartType;
  condition?: PartCondition;
  fitsMake?: string;
  fitsModel?: string;
  price: number;
  currency: Currency;
  city: string;
  description?: string;
  phone?: string;
  whatsapp?: boolean;
}

export interface Conversation {
  id: number;
  listingId: number;
  listingTitle: string;
  with: { id: number; name: string };
  myRole: 'buyer' | 'seller';
  lastMessage: { body: string; fromMe: boolean; at: string };
  unread: boolean;
}

export interface ChatMessage {
  id: number;
  fromMe: boolean;
  body: string;
  createdAt: string;
}

export interface Thread {
  conversation: Conversation;
  messages: ChatMessage[];
}
