export interface Category {
  id: string
  name: string
  slug: string
  description: string | null
  active: boolean
  createdAt: string 
  updatedAt: string
}

export type ProductStatus = 'ACTIVE' | 'INACTIVE' | 'ARCHIVED'

export interface Product {
  id: string
  sku: string
  name: string
  description: string | null
  price: number
  status: ProductStatus
  categoryId: string
  categoryName: string
  imageUrl: string | null
  createdAt: string
  updatedAt: string
}

export interface SpringPage<T> {
  content: T[]
  pageable: {
    pageNumber: number
    pageSize: number
    sort: { sorted: boolean; unsorted?: boolean; empty?: boolean }
  }
  totalElements: number
  totalPages: number
  last: boolean
  first: boolean
  size: number
  number: number
  numberOfElements: number
  empty: boolean
}

export interface ProductSearchParams {
  keyword?: string
  categoryId?: string
  status?: ProductStatus
  page?: number
  size?: number
  sort?: string
}

export interface RegisterRequest {
  email: string
  password: string
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterResponse {
  message: string
}

export interface AuthResponse {
  accessToken: string
  tokenType: 'Bearer'
  expiresAt: string
  userId: string
  role: string
}

export interface UserSession {
  userId: string
  role: string
  expiresAt: string
}

export interface CartLine {
  product: Product
  quantity: number
}

export interface CreateOrderItemRequest {
  productId: string
  quantity: number
}

export interface CreateOrderRequest {
  customerId: string
  items: CreateOrderItemRequest[]
}

export type OrderStatus =
  | 'PENDING'
  | 'INVENTORY_RESERVED'
  | 'INVENTORY_REJECTED'
  | 'CONFIRMED'
  | 'PAYMENT_FAILED'
  | 'FULFILLMENT_FAILED'
  | 'COMPENSATION_REQUIRED'
  | 'CANCELLED'

export interface OrderItem {
  id: string
  productId: string
  sku: string
  productName: string
  unitPrice: number
  quantity: number
  lineTotal: number
}

export interface Order {
  id: string
  customerId: string
  status: OrderStatus
  currencyCode: string
  totalAmount: number
  items: OrderItem[]
  createdAt: string
  updatedAt: string
}

export interface ApiErrorBody {
  message?: string
  detail?: string
  title?: string
  error?: string
  status?: number
  timestamp?: string
}
