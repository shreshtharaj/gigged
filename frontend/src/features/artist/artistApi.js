import { apiRequest } from '../../shared/api/apiClient.js'

function authorization(accessToken) {
  return { Authorization: `Bearer ${accessToken}` }
}

function jsonBody(value) {
  return JSON.stringify(value)
}

export function getMyArtistProfile(accessToken) {
  return apiRequest('/api/artists/me/profile', {
    headers: authorization(accessToken),
  })
}

export function getArtistProfile(profileId) {
  return apiRequest(`/api/artists/${profileId}`)
}

export function saveMyArtistProfile(accessToken, profile) {
  return apiRequest('/api/artists/me/profile', {
    method: 'PUT',
    headers: authorization(accessToken),
    body: jsonBody(profile),
  })
}

export function searchArtists(filters, page = 0, size = 12) {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  Object.entries(filters).forEach(([key, value]) => {
    if (value !== '' && value !== null && value !== undefined && value !== false) {
      params.set(key, String(value))
    }
  })
  return apiRequest(`/api/artists?${params.toString()}`)
}

export function startArtistConversation(accessToken, details) {
  return apiRequest('/api/artist-collaborations', {
    method: 'POST',
    headers: authorization(accessToken),
    body: jsonBody(details),
  })
}

export function getArtistConversations(accessToken, page = 0) {
  return apiRequest(`/api/artist-collaborations?page=${page}&size=30`, {
    headers: authorization(accessToken),
  })
}

export function getConversationMessages(accessToken, conversationId, page = 0) {
  return apiRequest(`/api/artist-collaborations/${conversationId}/messages?page=${page}&size=100`, {
    headers: authorization(accessToken),
  })
}

export function sendConversationMessage(accessToken, conversationId, body) {
  return apiRequest(`/api/artist-collaborations/${conversationId}/messages`, {
    method: 'POST',
    headers: authorization(accessToken),
    body: jsonBody({ body }),
  })
}
