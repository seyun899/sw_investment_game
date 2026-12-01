export interface AuthResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
  userId: number
  username: string
  playerName: string
}

export interface LoginRequest {
  username: string
  password: string
}

export interface RegisterRequest {
  username: string
  password: string
  playerName: string
}

const tokenKey = 'galaxy-exchange.access-token'

export function getAccessToken(): string | null {
  try {
    return localStorage.getItem(tokenKey)
  } catch {
    return null
  }
}

export function saveAccessToken(token: string): void {
  localStorage.setItem(tokenKey, token)
}

export function clearAccessToken(): void {
  localStorage.removeItem(tokenKey)
}

async function authenticate(
  path: 'login' | 'register',
  request: LoginRequest | RegisterRequest,
): Promise<AuthResponse> {
  const response = await fetch(`/api/auth/${path}`, {
    method: 'POST',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(request),
  })

  if (!response.ok) {
    const body = await response.json().catch(() => null)
    throw new Error(body?.message ?? '인증 요청에 실패했습니다.')
  }

  const result: AuthResponse = await response.json()
  saveAccessToken(result.accessToken)

  return result
}

export function login(request: LoginRequest): Promise<AuthResponse> {
  return authenticate('login', request)
}

export function register(request: RegisterRequest): Promise<AuthResponse> {
  return authenticate('register', request)
}

export function getAuthHeaders(json = false): HeadersInit {
  const token = getAccessToken()

  return {
    Accept: 'application/json',
    ...(json ? { 'Content-Type': 'application/json' } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  }
}
