import axios from 'axios'
import type {
  ApiErrorBody,
  AuthResponse,
  Category,
  CreateOrderRequest,
  LoginRequest,
  Order,
  Product,
  ProductSearchParams,
  RegisterRequest,
  RegisterResponse,
  SpringPage,
} from './types'
import { useStore } from './store'

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api'

export const api = axios.create({
  baseURL,
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
})

let redirectingAfterExpiry = false

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('cf_access_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      const hadBearerToken = Boolean(error.config?.headers?.Authorization)
      if (hadBearerToken) {
        useStore.getState().logout()
        const currentPath = window.location.pathname
        if (!redirectingAfterExpiry && currentPath !== '/login' && currentPath !== '/register') {
          redirectingAfterExpiry = true
          const next = `${currentPath}${window.location.search}`
          window.location.replace(`/login?expired=1&next=${encodeURIComponent(next)}`)
        }
      }
    }
    return Promise.reject(error)
  },
)

export function errorMessage(error: unknown): string {
  if (axios.isAxiosError<ApiErrorBody>(error)) {
    const body = error.response?.data
    return body?.detail || body?.message || body?.title || body?.error || error.message || 'Request failed'
  }
  return error instanceof Error ? error.message : 'Unexpected error'
}

export const endpoints = {
  register: async (body: RegisterRequest) =>
    (await api.post<RegisterResponse>('/auth/register', body)).data,
  login: async (body: LoginRequest) => (await api.post<AuthResponse>('/auth/login', body)).data,
  categories: async () => (await api.get<Category[]>('/categories')).data,
  products: async (params: ProductSearchParams) => {
    const query = Object.fromEntries(
      Object.entries(params).filter(([, value]) => value !== undefined && value !== ''),
    )
    return (await api.get<SpringPage<Product>>('/products', { params: query })).data
  },
  product: async (id: string) => (await api.get<Product>(`/products/${id}`)).data,
  createOrder: async (body: CreateOrderRequest) => (await api.post<Order>('/orders', body)).data,
  orders: async (page = 0, size = 20) =>
    (
      await api.get<SpringPage<Order>>('/orders', {
        params: { page, size, sort: 'createdAt,desc' },
      })
    ).data,
  order: async (id: string) => (await api.get<Order>(`/orders/${id}`)).data,
  cancelOrder: async (id: string) => (await api.post<Order>(`/orders/${id}/cancel`)).data,
}
