import { apiRequest } from '../../shared/api/apiClient.js'

function authorization(accessToken) {
  return { Authorization: `Bearer ${accessToken}` }
}

export function searchGigs(filters, page = 0, size = 12) {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  Object.entries(filters).forEach(([key, value]) => {
    if (value !== '' && value !== null && value !== undefined) params.set(key, String(value))
  })
  return apiRequest(`/api/gigs?${params.toString()}`)
}

export function getGig(gigId) {
  return apiRequest(`/api/gigs/${gigId}`)
}

export function getMyGigs(accessToken) {
  return apiRequest('/api/host/gigs', { headers: authorization(accessToken) })
}

export function createGig(accessToken, gig) {
  return apiRequest('/api/host/gigs', {
    method: 'POST',
    headers: authorization(accessToken),
    body: JSON.stringify(gig),
  })
}

export function updateGig(accessToken, gigId, gig) {
  return apiRequest(`/api/host/gigs/${gigId}`, {
    method: 'PUT',
    headers: authorization(accessToken),
    body: JSON.stringify(gig),
  })
}

export function closeGig(accessToken, gigId) {
  return apiRequest(`/api/host/gigs/${gigId}/close`, {
    method: 'POST',
    headers: authorization(accessToken),
  })
}

export function applyToGig(accessToken, gigId, application) {
  return apiRequest(`/api/gigs/${gigId}/applications`, {
    method: 'POST',
    headers: authorization(accessToken),
    body: JSON.stringify(application),
  })
}

export function getArtistApplications(accessToken) {
  return apiRequest('/api/artist/applications', { headers: authorization(accessToken) })
}

export function withdrawGigApplication(accessToken, gigId, applicationId) {
  return apiRequest(`/api/gigs/${gigId}/applications/${applicationId}`, {
    method: 'DELETE',
    headers: authorization(accessToken),
  })
}

export function getGigApplications(accessToken, gigId) {
  return apiRequest(`/api/host/gigs/${gigId}/applications`, {
    headers: authorization(accessToken),
  })
}

export function decideGigApplication(accessToken, gigId, applicationId, decision) {
  return apiRequest(`/api/host/gigs/${gigId}/applications/${applicationId}?decision=${decision}`, {
    method: 'PATCH',
    headers: authorization(accessToken),
  })
}
