import { useEffect, useMemo, useState } from 'react'
import type { FormEvent, ReactNode } from 'react'
import {
  Link,
  NavLink,
  Navigate,
  Route,
  Routes,
  useLocation,
  useNavigate,
  useParams,
  useSearchParams,
} from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { zodResolver } from '@hookform/resolvers/zod'
import { endpoints, errorMessage } from './api'
import { useStore } from './store'
import type { AuthResponse, Order, OrderStatus, Product, RegisterResponse } from './types'

const TERMINAL_ORDER_STATUSES: OrderStatus[] = [
  'INVENTORY_REJECTED',
  'CONFIRMED',
  'PAYMENT_FAILED',
  'FULFILLMENT_FAILED',
  'COMPENSATION_REQUIRED',
  'CANCELLED',
]

const isTerminalOrderStatus = (status: OrderStatus | undefined): boolean =>
  status !== undefined && TERMINAL_ORDER_STATUSES.includes(status)

const money = (value: number, currency = 'INR') =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency, maximumFractionDigits: 2 }).format(value)

function Heading({ index, title, sub }: { index: string; title: string; sub?: string }) {
  return (
    <div className="border-b-2 border-ink py-10 md:py-16">
      <p className="mono mb-4 text-[10px] uppercase tracking-[.2em] text-muted">
        {index} / SHOPCONNECT SYSTEMS
      </p>
      <h1 className="text-5xl font-black uppercase leading-[.88] tracking-[-.075em] md:text-8xl">
        {title}
      </h1>
      {sub && <p className="mono mt-6 max-w-2xl text-xs uppercase leading-6 text-muted">{sub}</p>}
    </div>
  )
}

function Notice({ children }: { children: ReactNode }) {
  return <div className="border border-ink bg-white p-4 mono text-xs leading-6">{children}</div>
}


function ProductTile({ product }: { product: Product }) {
  const add = useStore((state) => state.add)
  const [imageFailed, setImageFailed] = useState(false)

  return (
    <article className="grid-cell flex min-w-0 flex-col bg-white">
      <Link to={`/product/${product.id}`} className="group block">
        <div className="relative flex aspect-square items-center justify-center overflow-hidden border-b border-ink bg-paper p-5 text-center">
          <span className="absolute left-3 top-3 z-10 mono text-[9px] text-muted">
            {product.sku}
          </span>

          {product.imageUrl && !imageFailed ? (
            <img
              src={product.imageUrl}
              alt={product.name}
              loading="lazy"
              onError={() => setImageFailed(true)}
              className="h-full w-full object-contain mix-blend-multiply transition-transform duration-300 group-hover:scale-105"
            />
          ) : (
            <>
              <span className="break-all text-5xl font-black uppercase leading-[.85] tracking-[-.08em] text-ink md:text-7xl">
                {product.name.slice(0, 2)}
              </span>
              <span className="absolute bottom-3 right-3 mono text-[9px] uppercase text-muted">
                NO IMAGE AVAILABLE
              </span>
            </>
          )}
        </div>

        <div className="p-3 md:p-4">
          <p className="mono text-[9px] uppercase text-muted">
            {product.categoryName || 'UNCATEGORIZED'}
          </p>
          <h3 className="mt-2 min-h-10 text-base font-bold uppercase leading-tight">
            {product.name}
          </h3>
          <p className="mono mt-3 text-sm">{money(product.price)}</p>
        </div>
      </Link>

      <button
        onClick={() => add(product)}
        className="signal-button mt-auto border-t border-ink p-3 text-left"
        disabled={product.status !== 'ACTIVE'}
      >
        + ADD TO BAG
      </button>
    </article>
  )
}

function CartDrawer({ open, onClose }: { open: boolean; onClose: () => void }) {
  const cart = useStore((state) => state.cart)
  const setQuantity = useStore((state) => state.setQuantity)
  const remove = useStore((state) => state.remove)
  const subtotal = cart.reduce((sum, line) => sum + line.product.price * line.quantity, 0)

  useEffect(() => {
    if (!open) return
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [open, onClose])

  if (!open) return null
  return (
    <div className="fixed inset-0 z-50 flex justify-end" role="presentation" onMouseDown={onClose}>
      <div className="absolute inset-0 bg-ink/60" />
      <aside
        role="dialog"
        aria-modal="true"
        aria-label="Shopping cart"
        className="relative flex h-full w-full max-w-xl flex-col border-l-2 border-ink bg-paper"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <div className="flex items-center justify-between border-b-2 border-ink p-5">
          <h2 className="text-3xl font-black uppercase tracking-tighter">Your bag [{cart.reduce((sum, line) => sum + line.quantity, 0)}]</h2>
          <button className="ink-button" onClick={onClose}>CLOSE ×</button>
        </div>
        <div className="flex-1 overflow-y-auto">
          {cart.length === 0 ? (
            <div className="p-6"><Notice>YOUR BAG IS EMPTY.</Notice></div>
          ) : (
            cart.map((line) => (
              <div key={line.product.id} className="grid grid-cols-[1fr_auto] gap-4 border-b border-ink bg-white p-4">
                <div>
                  <Link onClick={onClose} to={`/product/${line.product.id}`} className="font-bold uppercase">{line.product.name}</Link>
                  <p className="mono mt-1 text-[9px] text-muted">{line.product.sku}</p>
                  <button onClick={() => remove(line.product.id)} className="mono mt-3 text-[9px] uppercase underline">REMOVE</button>
                </div>
                <div className="text-right">
                  <p className="mono text-xs">{money(line.product.price * line.quantity)}</p>
                  <div className="mt-3 flex items-center justify-end gap-3 mono text-xs">
                    <button aria-label={`Decrease ${line.product.name} quantity`} onClick={() => setQuantity(line.product.id, line.quantity - 1)}>−</button>
                    <span>{line.quantity}</span>
                    <button aria-label={`Increase ${line.product.name} quantity`} onClick={() => setQuantity(line.product.id, line.quantity + 1)}>+</button>
                  </div>
                </div>
              </div>
            ))
          )}
        </div>
        <div className="border-t-2 border-ink bg-white p-5">
          <div className="flex justify-between mono text-xs uppercase"><span>Subtotal</span><span>{money(subtotal)}</span></div>
          <div className="mt-4 grid grid-cols-2 gap-2">
            <Link onClick={onClose} to="/cart" className="ink-button text-center">VIEW BAG</Link>
            <Link onClick={onClose} to="/checkout" className="signal-button text-center">CHECKOUT →</Link>
          </div>
        </div>
      </aside>
    </div>
  )
}

function Shell({ children }: { children: ReactNode }) {
  const cart = useStore((state) => state.cart)
  const user = useStore((state) => state.user)
  const logout = useStore((state) => state.logout)
  const queryClient = useQueryClient()
  const [drawerOpen, setDrawerOpen] = useState(false)
  const [globalSearch, setGlobalSearch] = useState('')
  const navigate = useNavigate()
  const { data: categories = [], isError: categoriesError } = useQuery({
    queryKey: ['categories'],
    queryFn: endpoints.categories,
  })
  const count = cart.reduce((sum, line) => sum + line.quantity, 0)
  const handleLogout = () => {
    logout()
    queryClient.removeQueries({ queryKey: ['orders'] })
    queryClient.removeQueries({ queryKey: ['order'] })
    queryClient.removeQueries({ queryKey: ['order-status'] })
  }
  const submitSearch = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const query = globalSearch.trim()
    navigate(query ? `/shop?keyword=${encodeURIComponent(query)}` : '/shop')
  }

  return (
    <div className="min-h-screen bg-paper text-ink">
      <header className="sticky top-0 z-30 border-b border-ink bg-paper">
        <div className="mx-auto flex max-w-[1600px] flex-wrap items-center justify-between gap-4 px-4 py-4 md:px-8">
          <Link to="/" className="shrink-0 text-xl font-black tracking-tighter md:text-2xl">SHOPCONNECT</Link>
          <form className="order-3 flex w-full border-b border-ink md:order-none md:mx-6 md:max-w-md md:flex-1" onSubmit={submitSearch}>
            <input
              aria-label="Search products"
              className="w-full min-w-0 bg-transparent px-2 py-2 mono text-[10px] uppercase outline-none"
              placeholder="SEARCH THE INDEX..."
              value={globalSearch}
              onChange={(event) => setGlobalSearch(event.target.value)}
            />
            <button className="mono px-2 text-[10px]" type="submit">SEARCH ↵</button>
          </form>
          <nav className="hidden items-center gap-5 font-mono text-[10px] uppercase md:flex">
            <NavLink to="/shop">SHOP</NavLink>
            <NavLink to="/orders">ORDERS</NavLink>
          </nav>
          <div className="flex items-center gap-3 font-mono text-[10px] uppercase md:text-xs">
            {user ? (
              <>
                <Link to="/orders">ACCOUNT / {user.role}</Link>
                <button onClick={handleLogout} className="underline">EXIT</button>
              </>
            ) : <Link to="/login">SIGN IN</Link>}
            <button onClick={() => setDrawerOpen(true)} className="ink-button">CART [{count}]</button>
          </div>
        </div>
        <div className="border-t border-ink px-4 py-2 md:px-8">
          <div className="mx-auto flex max-w-[1600px] items-center gap-5 overflow-x-auto font-mono text-[9px] uppercase tracking-widest text-muted">
            <Link to="/shop" className="shrink-0">ALL INDEX</Link>
            {categories.filter((category) => category.active).map((category) => (
              <Link key={category.id} className="shrink-0 hover:bg-ink hover:text-white" to={`/shop?categoryId=${category.id}`}>
                {category.name}
              </Link>
            ))}
            {categoriesError && <span className="shrink-0">CATEGORY INDEX UNAVAILABLE</span>}
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-[1600px] px-4 md:px-8">{children}</main>
      <footer className="mt-24 border-t border-ink bg-ink px-4 py-10 text-white md:px-8">
        <div className="mx-auto flex max-w-[1600px] flex-col justify-between gap-8 md:flex-row">
          <div>
            <div className="text-3xl font-black tracking-tighter">SHOPCONNECT.</div>
            <p className="mono mt-3 max-w-md text-[10px] uppercase leading-5 text-white/70">
              A distributed commerce system. Catalogue reads are public. Order execution is authenticated. Payments are simulated by the backend.
            </p>
          </div>
          <div className="mono text-[10px] uppercase leading-6 text-white/70">
            API / SPRING CLOUD GATEWAY<br />EVENT BUS / APACHE KAFKA<br />SERVICE DISCOVERY / EUREKA<br />© SHOPCONNECT / 2026
          </div>
        </div>
      </footer>
      <CartDrawer open={drawerOpen} onClose={() => setDrawerOpen(false)} />
    </div>
  )
}

function Home() {
  const { data, isLoading, error } = useQuery({
    queryKey: ['products', 'home'],
    queryFn: () => endpoints.products({ page: 0, size: 8, status: 'ACTIVE', sort: 'createdAt,desc' }),
  })
  return (
    <>
      <section className="grid min-h-[480px] grid-cols-1 border-x border-ink md:grid-cols-[1.3fr_.7fr]">
        <div className="flex flex-col justify-between border-b border-ink p-6 md:border-b-0 md:border-r md:p-12">
          <p className="mono text-xs uppercase tracking-widest">Issue 001 / Engineered e-commerce</p>
          <h1 className="my-16 text-6xl font-black uppercase leading-[.82] tracking-[-.08em] md:text-[9rem]">Buy<br />Less<br />Guess.</h1>
          <div className="flex items-end justify-between gap-4">
            <p className="mono max-w-xs text-[10px] uppercase leading-5 text-muted">A product catalogue connected to a distributed order, inventory and payment workflow.</p>
            <Link to="/shop" className="ink-button whitespace-nowrap">ENTER CATALOG ↗</Link>
          </div>
        </div>
        <div className="flex flex-col justify-between bg-white p-6 md:p-10">
          <div className="mono text-[10px] uppercase">System / SC-001</div>
          <div className="my-12">
            <div className="border-y-2 border-ink py-5 text-center text-8xl font-black tracking-[-.1em]">SC/</div>
            <div className="mono mt-3 text-center text-[10px] uppercase tracking-[.25em]">Catalogue / Order / Event</div>
          </div>
          <div className="mono text-[10px] uppercase leading-6">NO FLOATING CARDS.<br />NO FAKE PAYMENT UI.<br />JUST THE SYSTEM.</div>
        </div>
      </section>
      <div className="flex items-center justify-between border-x border-b border-ink py-4">
        <h2 className="text-2xl font-black uppercase tracking-tighter">Latest inventory</h2>
        <Link className="mono text-[10px] underline" to="/shop">VIEW ALL ↗</Link>
      </div>
      {isLoading ? <Notice>LOADING CATALOGUE...</Notice> : error ? <Notice>CATALOGUE ERROR: {errorMessage(error)}</Notice> : data?.content.length ? (
        <div className="grid grid-cols-2 border-l border-ink md:grid-cols-4">
          {data.content.slice(0, 8).map((product) => <ProductTile key={product.id} product={product} />)}
        </div>
      ) : <Notice>NO ACTIVE PRODUCTS FOUND.</Notice>}
    </>
  )
}

function Shop() {
  const [params, setParams] = useSearchParams()
  const keyword = params.get('keyword') || ''
  const categoryId = params.get('categoryId') || ''
  const rawPage = Number(params.get('page') || 0)
  const page = Number.isInteger(rawPage) && rawPage >= 0 ? rawPage : 0
  const sort = params.get('sort') || 'createdAt,desc'
  const [search, setSearch] = useState(keyword)
  const { data: categories = [], isError: categoriesError } = useQuery({ queryKey: ['categories'], queryFn: endpoints.categories })
  const { data, isLoading, error } = useQuery({
    queryKey: ['products', keyword, categoryId, page, sort],
    queryFn: () => endpoints.products({ keyword, categoryId, status: 'ACTIVE', page, size: 12, sort }),
  })
  useEffect(() => setSearch(keyword), [keyword])
  const update = (key: string, value: string) => {
    setParams((current) => {
      const next = new URLSearchParams(current)
      if (value) next.set(key, value)
      else next.delete(key)
      if (key !== 'page') next.set('page', '0')
      return next
    })
  }

  return (
    <>
      <Heading index="01" title="CATALOG" sub="Browse the active product catalogue. Filters and pagination are mapped to the Spring Data API contract." />
      <div className="grid border-x border-b border-ink md:grid-cols-[1fr_240px_240px]">
        <form className="flex gap-2 border-b border-ink p-3 md:border-b-0 md:border-r" onSubmit={(event) => { event.preventDefault(); update('keyword', search.trim()) }}>
          <input className="min-w-0 flex-1 bg-transparent mono text-xs outline-none" aria-label="Search catalogue" placeholder="SEARCH KEYWORD..." value={search} onChange={(event) => setSearch(event.target.value)} />
          <button className="ink-button" type="submit">SEARCH</button>
        </form>
        <select aria-label="Category" className={`border-b border-ink bg-transparent px-3 py-4 mono text-[10px] uppercase md:border-b-0 md:border-r ${categoryId ? 'border-l-2 border-l-signal' : ''}`} value={categoryId} onChange={(event) => update('categoryId', event.target.value)}>
          <option value="">ALL CATEGORIES</option>
          {categories.filter((category) => category.active).map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
        </select>
        <select aria-label="Sort" className="bg-transparent px-3 py-4 mono text-[10px] uppercase" value={sort} onChange={(event) => update('sort', event.target.value)}>
          <option value="createdAt,desc">NEWEST FIRST</option>
          <option value="createdAt,asc">OLDEST FIRST</option>
          <option value="name,asc">NAME A–Z</option>
          <option value="price,asc">PRICE LOW–HIGH</option>
          <option value="price,desc">PRICE HIGH–LOW</option>
        </select>
      </div>
      {categoriesError && <div className="mt-3"><Notice>CATEGORY FILTERS COULD NOT BE LOADED.</Notice></div>}
      <div className="flex justify-between py-4 mono text-[10px] uppercase text-muted">
        <span>{data?.totalElements ?? 0} RESULTS</span>
        <span>PAGE {(data?.number ?? page) + 1} / {data?.totalPages ?? 1}</span>
      </div>
      {isLoading ? <Notice>LOADING CATALOGUE...</Notice> : error ? <Notice>API ERROR: {errorMessage(error)}</Notice> : data?.content.length ? (
        <div className="grid grid-cols-2 border-l border-ink md:grid-cols-3 lg:grid-cols-4">
          {data.content.map((product) => <ProductTile key={product.id} product={product} />)}
        </div>
      ) : <Notice>NO PRODUCTS MATCH THESE FILTERS.</Notice>}
      <div className="flex justify-between border-x border-b border-ink p-3">
        <button className="ink-button disabled:opacity-30" disabled={!data || data.first || isLoading} onClick={() => update('page', String(Math.max(0, page - 1)))}>← PREVIOUS</button>
        <button className="ink-button disabled:opacity-30" disabled={!data || data.last || isLoading} onClick={() => update('page', String(page + 1))}>NEXT →</button>
      </div>
    </>
  )
}

function ProductDetail() {
  const { id = '' } = useParams()
  const { data: product, isLoading, error } = useQuery({ queryKey: ['product', id], queryFn: () => endpoints.product(id), enabled: Boolean(id) })
  const add = useStore((state) => state.add)
  const [quantity, setQuantity] = useState(1)
  const [detailImageFailed, setDetailImageFailed] = useState(false)

  useEffect(() => {
    setDetailImageFailed(false)
  }, [id, product?.imageUrl])

  if (isLoading) return <div className="py-20 mono">LOADING PRODUCT...</div>
  if (error || !product) return <div className="py-20"><Notice>{error ? errorMessage(error) : 'PRODUCT NOT FOUND'}</Notice></div>

  return (
    <>
      <div className="py-5 mono text-[10px] uppercase"><Link to="/shop" className="underline">CATALOG</Link> / {product.sku}</div>
      <div className="grid border-x border-t border-ink md:grid-cols-2">
        <div className="relative flex aspect-square items-center justify-center overflow-hidden border-b border-ink bg-white p-6 md:border-b-0 md:border-r">
          {product.imageUrl && !detailImageFailed ? (
            <img
              src={product.imageUrl}
              alt={product.name}
              loading="eager"
              onError={() => setDetailImageFailed(true)}
              className="h-full w-full object-contain"
            />
          ) : (
            <span className="text-[10rem] font-black tracking-[-.12em] text-ink">
              {product.name.slice(0, 2).toUpperCase()}
            </span>
          )}
        </div>
        <div className="flex flex-col justify-between p-6 md:p-12">
          <div>
            <p className="mono text-xs text-muted">{product.sku} / {product.categoryName}</p>
            <h1 className="mt-8 text-5xl font-black uppercase leading-[.9] tracking-[-.07em] md:text-7xl">{product.name}</h1>
            <p className="mono mt-8 text-3xl">{money(product.price)}</p>
            <p className="mt-8 max-w-lg text-sm leading-7">{product.description || 'No technical description supplied for this item.'}</p>
          </div>
          <div className="mt-12 border-t border-ink pt-6">
            <div className="flex items-center justify-between mono text-[10px] uppercase"><span>STATUS</span><span>{product.status}</span></div>
            <div className="mt-6 flex items-center gap-4">
              <div className="flex border border-ink">
                <button aria-label="Decrease quantity" className="px-4 py-3" onClick={() => setQuantity((current) => Math.max(1, current - 1))}>−</button>
                <span className="mono px-4 py-3">{quantity}</span>
                <button aria-label="Increase quantity" className="px-4 py-3" onClick={() => setQuantity((current) => current + 1)}>+</button>
              </div>
              <button className="signal-button flex-1" disabled={product.status !== 'ACTIVE'} onClick={() => add(product, quantity)}>+ ADD TO BAG</button>
            </div>
            <p className="mono mt-4 text-[9px] uppercase text-muted">Live stock is not exposed to customer roles. Availability is validated during order processing.</p>
          </div>
        </div>
      </div>
    </>
  )
}

function Cart() {
  const cart = useStore((state) => state.cart)
  const setQuantity = useStore((state) => state.setQuantity)
  const remove = useStore((state) => state.remove)
  const total = cart.reduce((sum, line) => sum + line.product.price * line.quantity, 0)

  return (
    <>
      <Heading index="02" title="YOUR BAG" sub="Guest cart is persisted in this browser. The backend does not expose cart persistence or cart merge endpoints." />
      {!cart.length ? (
        <div className="border-x border-b border-ink p-10">
          <p className="text-2xl font-bold uppercase">Nothing in the bag.</p>
          <Link to="/shop" className="ink-button mt-6 inline-block">RETURN TO CATALOG</Link>
        </div>
      ) : (
        <div className="border-x border-b border-ink">
          <div className="grid grid-cols-[1fr_100px_110px] border-b border-ink bg-white p-3 mono text-[9px] uppercase"><span>Item</span><span>Quantity</span><span className="text-right">Total</span></div>
          {cart.map((line) => (
            <div key={line.product.id} className="grid grid-cols-[1fr_100px_110px] items-center border-b border-ink bg-white p-3">
              <div>
                <Link to={`/product/${line.product.id}`} className="font-bold uppercase">{line.product.name}</Link>
                <p className="mono mt-1 text-[9px] text-muted">{line.product.sku} / {money(line.product.price)}</p>
                <button onClick={() => remove(line.product.id)} className="mono mt-2 text-[9px] underline">REMOVE</button>
              </div>
              <div className="flex items-center gap-2">
                <button aria-label={`Decrease ${line.product.name} quantity`} onClick={() => setQuantity(line.product.id, line.quantity - 1)}>−</button>
                <span className="mono">{line.quantity}</span>
                <button aria-label={`Increase ${line.product.name} quantity`} onClick={() => setQuantity(line.product.id, line.quantity + 1)}>+</button>
              </div>
              <div className="text-right mono text-xs">{money(line.product.price * line.quantity)}</div>
            </div>
          ))}
          <div className="flex flex-col items-end gap-4 p-5">
            <p className="mono text-sm uppercase">SUBTOTAL / {money(total)}</p>
            <Link to="/checkout" className="signal-button">PROCEED TO CHECKOUT →</Link>
          </div>
        </div>
      )}
    </>
  )
}

interface AuthFormValues {
  email: string
  password: string
}

function AuthPage({ mode }: { mode: 'login' | 'register' }) {
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const setSession = useStore((state) => state.setSession)
  const [message, setMessage] = useState('')
  const schema = useMemo(
    () => z.object({
      email: z.string().trim().email().max(254),
      password: z.string().min(mode === 'register' ? 12 : 1).refine(
        (password) => mode !== 'register' || password.length <= 72,
        'Password must contain no more than 72 characters',
      ),
    }),
    [mode],
  )
  const { register, handleSubmit, formState: { errors } } = useForm<AuthFormValues>({
    resolver: zodResolver(schema),
    defaultValues: { email: '', password: '' },
  })
  const mutation = useMutation<AuthResponse | RegisterResponse, Error, AuthFormValues>({
    mutationFn: async (values) => {
      if (mode === 'login') {
        return endpoints.login(values)
      }

      return endpoints.register(values)
    },
    onSuccess: (data) => {
      if (mode === 'login') {
        if (!('accessToken' in data)) {
          setMessage('Invalid login response from server')
          return
        }

        setSession(data)

        const requestedNext = searchParams.get('next')
        const safeNext =
          requestedNext?.startsWith('/') && !requestedNext.startsWith('//')
            ? requestedNext
            : '/checkout'

        navigate(safeNext, { replace: true })
      } else {
        const next = searchParams.get('next')

        navigate(
          `/login?registered=1${next ? `&next=${encodeURIComponent(next)}` : ''}`,
          { replace: true },
        )
      }
    },
    onError: (error) => setMessage(errorMessage(error)),
  })

  return (
    <div className="mx-auto max-w-xl py-16">
      <Heading index="03" title={mode === 'login' ? 'SIGN IN' : 'REGISTER'} sub={mode === 'register' ? 'Create a customer account. Password must contain 12–72 characters.' : 'Access your customer order history and checkout.'} />
      <form className="space-y-5 border-x border-b border-ink bg-white p-6" onSubmit={handleSubmit((values) => mutation.mutate(values))}>
        <label className="block mono text-[10px] uppercase">
          Email
          <input className="industrial-input mt-2" type="email" autoComplete="email" {...register('email')} />
          {errors.email && <span className="mt-1 block text-xs normal-case">{errors.email.message}</span>}
        </label>
        <label className="block mono text-[10px] uppercase">
          Password
          <input className="industrial-input mt-2" type="password" autoComplete={mode === 'login' ? 'current-password' : 'new-password'} {...register('password')} />
          {errors.password && <span className="mt-1 block text-xs normal-case">{errors.password.message}</span>}
        </label>
        {message && <Notice>{message}</Notice>}
        {mode === 'login' && searchParams.get('expired') === '1' && <Notice>YOUR SESSION EXPIRED. SIGN IN AGAIN.</Notice>}
        {mode === 'login' && searchParams.get('registered') === '1' && <Notice>ACCOUNT CREATED. SIGN IN TO CONTINUE.</Notice>}
        <button disabled={mutation.isPending} className="ink-button w-full disabled:opacity-50">
          {mutation.isPending ? 'PROCESSING...' : mode === 'login' ? 'SIGN IN →' : 'CREATE ACCOUNT →'}
        </button>
        <p className="mono text-[10px] uppercase text-muted">
          {mode === 'login' ? 'NEW HERE?' : 'ALREADY REGISTERED?'}{' '}
          <Link className="underline" to={mode === 'login' ? `/register${searchParams.get('next') ? `?next=${encodeURIComponent(searchParams.get('next') || '')}` : ''}` : `/login${searchParams.get('next') ? `?next=${encodeURIComponent(searchParams.get('next') || '')}` : ''}`}>{mode === 'login' ? 'CREATE ACCOUNT' : 'SIGN IN'}</Link>
        </p>
      </form>
    </div>
  )
}

function Guard({ children }: { children: ReactNode }) {
  const user = useStore((state) => state.user)
  const logout = useStore((state) => state.logout)
  const location = useLocation()
  const expiresAt = user ? Date.parse(user.expiresAt) : Number.NaN
  const validSession = Boolean(user && localStorage.getItem('cf_access_token') && Number.isFinite(expiresAt) && expiresAt > Date.now())

  useEffect(() => {
    if (user && !validSession) logout()
  }, [user, validSession, logout])

  if (!validSession) {
    return <Navigate to={`/login?next=${encodeURIComponent(`${location.pathname}${location.search}`)}`} replace />
  }
  return <>{children}</>
}

function Checkout() {
  const cart = useStore((state) => state.cart)
  const clear = useStore((state) => state.clear)
  const user = useStore((state) => state.user)
  const queryClient = useQueryClient()
  const [createdOrder, setCreatedOrder] = useState<Order | null>(null)
  const [statusMessage, setStatusMessage] = useState('')
  const mutation = useMutation({
    mutationFn: () => endpoints.createOrder({
      customerId: user!.userId,
      items: cart.map((line) => ({ productId: line.product.id, quantity: line.quantity })),
    }),
    onSuccess: (order) => {
      setCreatedOrder(order)
      clear()
      void queryClient.invalidateQueries({ queryKey: ['orders'] })
    },
    onError: (error) => setStatusMessage(errorMessage(error)),
  })
  const { data: latestOrder, error: pollingError } = useQuery({
    queryKey: ['order-status', createdOrder?.id],
    queryFn: () => endpoints.order(createdOrder!.id),
    enabled: Boolean(createdOrder?.id),
    refetchInterval: (query) => {
      const status = query.state.data?.status ?? createdOrder?.status
      return isTerminalOrderStatus(status) ? false : 2500
    },
  })
  const order = latestOrder ?? createdOrder

  if (createdOrder && order) {
    const terminal = isTerminalOrderStatus(order.status)
    return (
      <div className="mx-auto max-w-3xl py-16">
        <Heading index="04" title="ORDER SUBMITTED" sub="The backend owns inventory reservation and simulated payment orchestration." />
        <div className="border-x border-b border-ink bg-white p-6">
          <p className="mono text-[10px] uppercase text-muted">ORDER REFERENCE</p>
          <p className="mt-2 break-all text-xl font-bold">{order.id}</p>
          <p className="mono mt-8 text-[10px] uppercase text-muted">WORKFLOW STATUS</p>
          <p className="mt-2 text-3xl font-black uppercase">{order.status.replaceAll('_', ' ')}</p>
          <p className="mono mt-4 text-xs text-muted">
            {terminal ? 'WORKFLOW REACHED A TERMINAL STATE.' : 'WAITING FOR INVENTORY AND PAYMENT EVENTS. STATUS REFRESHES EVERY 2.5 SECONDS.'}
          </p>
          {pollingError && <div className="mt-4"><Notice>STATUS REFRESH FAILED: {errorMessage(pollingError)}. RELOAD THE RECEIPT TO CHECK AGAIN.</Notice></div>}
          <div className="mt-8 flex flex-wrap gap-3">
            <Link className="ink-button" to={`/orders/${order.id}`}>VIEW RECEIPT</Link>
            <Link className="ink-button" to="/shop">CONTINUE SHOPPING</Link>
          </div>
        </div>
      </div>
    )
  }

  return (
    <>
      <Heading index="04" title="CHECKOUT" sub="No shipping-address or external payment fields exist in this backend contract. Order creation starts the simulated saga." />
      {!cart.length ? <Notice>YOUR BAG IS EMPTY. <Link className="underline" to="/shop">RETURN TO CATALOG.</Link></Notice> : (
        <div className="grid border-x border-b border-ink md:grid-cols-[1fr_340px]">
          <div className="border-b border-ink p-6 md:border-b-0 md:border-r">
            <h2 className="text-2xl font-black uppercase">Review items</h2>
            {cart.map((line) => (
              <div key={line.product.id} className="flex justify-between border-b border-ink py-4">
                <div><p className="font-bold uppercase">{line.product.name}</p><p className="mono text-[10px] text-muted">{line.product.sku} / QTY {line.quantity}</p></div>
                <p className="mono text-xs">{money(line.product.price * line.quantity)}</p>
              </div>
            ))}
          </div>
          <div className="flex flex-col justify-between bg-white p-6">
            <div>
              <p className="mono text-[10px] uppercase text-muted">ORDER TOTAL</p>
              <p className="my-4 text-4xl font-black">{money(cart.reduce((sum, line) => sum + line.product.price * line.quantity, 0))}</p>
              <Notice>Payment is simulated server-side. No card details are collected. Customer payment-read endpoints are restricted to ADMIN/INTERNAL; this interface follows the customer's order status.</Notice>
            </div>
            {statusMessage && <div className="mt-4"><Notice>{statusMessage}</Notice></div>}
            <button disabled={mutation.isPending || !user || cart.length > 50} onClick={() => mutation.mutate()} className="signal-button mt-8 w-full disabled:opacity-50">
              {mutation.isPending ? 'CREATING ORDER...' : 'PLACE ORDER →'}
            </button>
            {cart.length > 50 && <p className="mono mt-2 text-xs">BACKEND ACCEPTS UP TO 50 ORDER LINES.</p>}
          </div>
        </div>
      )}
    </>
  )
}

function Orders() {
  const { data, isLoading, error } = useQuery({ queryKey: ['orders'], queryFn: () => endpoints.orders() })
  return (
    <>
      <Heading index="05" title="ORDER LOG" sub="Authenticated order history returned by the Order Service." />
      {isLoading ? <Notice>LOADING ORDER HISTORY...</Notice> : error ? <Notice>{errorMessage(error)}</Notice> : !data?.content.length ? <Notice>NO ORDERS FOUND.</Notice> : (
        <div className="border-x border-b border-ink bg-white">
          {data.content.map((order) => (
            <Link key={order.id} to={`/orders/${order.id}`} className="grid grid-cols-[1fr_130px_100px] gap-3 border-b border-ink p-4 hover:bg-ink hover:text-white">
              <div><p className="break-all font-bold">{order.id}</p><p className="mono mt-1 text-[9px] uppercase">{new Date(order.createdAt).toLocaleString()}</p></div>
              <span className="mono text-[10px]">{order.status}</span>
              <span className="text-right mono text-xs">{money(order.totalAmount, order.currencyCode)}</span>
            </Link>
          ))}
        </div>
      )}
    </>
  )
}

function OrderDetail() {
  const { id = '' } = useParams()
  const queryClient = useQueryClient()
  const { data, error, isLoading } = useQuery({
    queryKey: ['order', id],
    queryFn: () => endpoints.order(id),
    enabled: Boolean(id),
    refetchInterval: (query) => isTerminalOrderStatus(query.state.data?.status) ? false : 2500,
  })
  const cancel = useMutation({
    mutationFn: () => endpoints.cancelOrder(id),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['order', id] })
      void queryClient.invalidateQueries({ queryKey: ['orders'] })
    },
  })
  if (isLoading) return <div className="py-20 mono">LOADING RECEIPT...</div>
  if (error || !data) return <div className="py-20"><Notice>{error ? errorMessage(error) : 'ORDER NOT FOUND.'}</Notice></div>

  return (
    <>
      <Heading index="06" title="RECEIPT" sub="Order item values are immutable purchase-time snapshots." />
      <div className="border-x border-b border-ink bg-white p-5">
        <p className="mono break-all text-[10px]">{data.id}</p>
        <p className="my-4 text-4xl font-black uppercase">{data.status.replaceAll('_', ' ')}</p>
        {data.items.map((item) => (
          <div key={item.id} className="flex justify-between border-t border-ink py-4">
            <div><p className="font-bold uppercase">{item.productName}</p><p className="mono text-[9px] text-muted">{item.sku} / {item.quantity} × {money(item.unitPrice, data.currencyCode)}</p></div>
            <p className="mono text-xs">{money(item.lineTotal, data.currencyCode)}</p>
          </div>
        ))}
        <div className="flex justify-between border-t-2 border-ink pt-5"><b className="uppercase">Total</b><b className="mono">{money(data.totalAmount, data.currencyCode)}</b></div>
        {data.status === 'PENDING' && <button onClick={() => cancel.mutate()} disabled={cancel.isPending} className="ink-button mt-6 disabled:opacity-50">CANCEL PENDING ORDER</button>}
        {cancel.isError && <div className="mt-4"><Notice>{errorMessage(cancel.error)}</Notice></div>}
      </div>
    </>
  )
}

export default function App() {
  const user = useStore((state) => state.user)
  useEffect(() => {
    const expiresAt = user ? Date.parse(user.expiresAt) : Number.NaN
    if (user && (!Number.isFinite(expiresAt) || expiresAt <= Date.now() || !localStorage.getItem('cf_access_token'))) {
      useStore.getState().logout()
    }
  }, [user])

  return (
    <Shell>
      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/shop" element={<Shop />} />
        <Route path="/product/:id" element={<ProductDetail />} />
        <Route path="/cart" element={<Cart />} />
        <Route path="/checkout" element={<Guard><Checkout /></Guard>} />
        <Route path="/login" element={<AuthPage mode="login" />} />
        <Route path="/register" element={<AuthPage mode="register" />} />
        <Route path="/orders" element={<Guard><Orders /></Guard>} />
        <Route path="/orders/:id" element={<Guard><OrderDetail /></Guard>} />
        <Route path="*" element={<div className="py-24"><Heading index="404" title="NOT FOUND" /><Link to="/" className="ink-button mt-6 inline-block">GO HOME</Link></div>} />
      </Routes>
    </Shell>
  )
}