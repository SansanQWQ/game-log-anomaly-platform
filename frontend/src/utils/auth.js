const TOKEN_KEY = 'gamelog_token'
const USER_KEY = 'gamelog_user'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function getUser() {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch (e) {
    return null
  }
}

export function setAuth(token, user) {
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(USER_KEY, JSON.stringify(user || {}))
}

export function clearAuth() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

const ROLE_PERMISSIONS = {
  ADMIN: [
    'log:read', 'log:write', 'log:delete',
    'server:read', 'server:write',
    'anomaly:read', 'anomaly:handle',
    'rule:read', 'rule:write'
  ],
  ANALYST: ['log:read', 'log:write', 'server:read', 'anomaly:read', 'anomaly:handle', 'rule:read'],
  VIEWER: ['log:read', 'server:read', 'anomaly:read', 'rule:read']
}

export function can(permission) {
  const role = getUser()?.role || 'VIEWER'
  if (role === 'ADMIN') return true
  return (ROLE_PERMISSIONS[role] || []).includes(permission)
}

export function isAdmin() {
  return getUser()?.role === 'ADMIN'
}

export function roleLabel(role) {
  return { ADMIN: '管理员', ANALYST: '分析师', VIEWER: '观察员' }[role] || role || '-'
}
