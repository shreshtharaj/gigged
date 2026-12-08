import { apiRequest } from './apiClient.js'

function authorization(accessToken) {
  return { Authorization: `Bearer ${accessToken}` }
}

export function updateUserProfile(accessToken, profile) {
  return apiRequest('/api/me/profile', {
    method: 'PUT',
    headers: authorization(accessToken),
    body: JSON.stringify(profile),
  })
}

export function uploadUserProfilePhoto(accessToken, file) {
  const body = new FormData()
  body.append('file', file)
  return apiRequest('/api/me/profile/photo', {
    method: 'POST',
    headers: authorization(accessToken),
    body,
  })
}

export function generateArtistBio(accessToken, details) {
  return apiRequest('/api/artists/me/profile/bio-draft', {
    method: 'POST',
    headers: authorization(accessToken),
    body: JSON.stringify(details),
  })
}
