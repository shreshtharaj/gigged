import { apiRequest } from '../../shared/api/apiClient.js'

function jsonBody(value) {
  return JSON.stringify(value)
}

export function registerAccount(details) {
  return apiRequest('/api/auth/register', {
    method: 'POST',
    body: jsonBody(details),
  })
}

export function signIn(credentials) {
  return apiRequest('/api/auth/login', {
    method: 'POST',
    body: jsonBody(credentials),
  })
}

export function requestLoginOtp(request) {
  return apiRequest('/api/auth/otp/login', {
    method: 'POST',
    body: jsonBody(request),
  })
}

export function verifyOtp(verificationId, code) {
  return apiRequest('/api/auth/otp/verify', {
    method: 'POST',
    body: jsonBody({ verificationId, code }),
  })
}

export function verifyRoleAccess(role, accessToken) {
  return apiRequest(`/api/${role.toLowerCase()}/area`, {
    headers: { Authorization: `Bearer ${accessToken}` },
  })
}

export function revokeSession(accessToken) {
  return apiRequest('/api/auth/logout', {
    method: 'POST',
    headers: { Authorization: `Bearer ${accessToken}` },
  })
}