import { create } from 'zustand'
import { createJSONStorage, persist } from 'zustand/middleware'
import type { AuthResponse, CartLine, Product, UserSession } from './types'

interface Store {
  cart: CartLine[]
  user: UserSession | null
  add: (product: Product, quantity?: number) => void
  setQuantity: (productId: string, quantity: number) => void
  remove: (productId: string) => void
  clear: () => void
  setSession: (auth: AuthResponse) => void
  logout: () => void
}

function normalizeQuantity(quantity: number): number {
  if (!Number.isFinite(quantity)) return 0
  return Math.max(0, Math.floor(quantity))
}

export const useStore = create<Store>()(
  persist(
    (set) => ({
      cart: [],
      user: null,
      add: (product, quantity = 1) => {
        if (product.status !== 'ACTIVE') return
        const amount = normalizeQuantity(quantity)
        if (amount < 1) return
        set((state) => {
          const existing = state.cart.find((line) => line.product.id === product.id)
          if (existing) {
            return {
              cart: state.cart.map((line) =>
                line.product.id === product.id
                  ? { ...line, product, quantity: line.quantity + amount }
                  : line,
              ),
            }
          }
          if (state.cart.length >= 50) return state
          return { cart: [...state.cart, { product, quantity: amount }] }
        })
      },
      setQuantity: (productId, quantity) => {
        const amount = normalizeQuantity(quantity)
        set((state) => ({
          cart:
            amount < 1
              ? state.cart.filter((line) => line.product.id !== productId)
              : state.cart.map((line) =>
                  line.product.id === productId ? { ...line, quantity: amount } : line,
                ),
        }))
      },
      remove: (productId) =>
        set((state) => ({ cart: state.cart.filter((line) => line.product.id !== productId) })),
      clear: () => set({ cart: [] }),
      setSession: (auth) => {
        localStorage.setItem('cf_access_token', auth.accessToken)
        set({
          user: { userId: auth.userId, role: auth.role, expiresAt: auth.expiresAt },
        })
      },
      logout: () => {
        localStorage.removeItem('cf_access_token')
        set({ user: null })
      },
    }),
    {
      name: 'commerceflow-store',
      storage: createJSONStorage(() => localStorage),
      partialize: (state) => ({ cart: state.cart, user: state.user }),
    },
  ),
)
