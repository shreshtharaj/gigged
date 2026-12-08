import { apiRequest } from '../../shared/api/apiClient.js'

function authorization(accessToken) {
  return { Authorization: `Bearer ${accessToken}` }
}

export function submitBookingReview(accessToken, bookingId, rating, comment) {
  return apiRequest(`/api/host/bookings/${bookingId}/review`, {
    method: 'PUT',
    headers: authorization(accessToken),
    body: JSON.stringify({ rating: Number(rating), comment }),
  })
}

export function getArtistReviews(profileId) {
  return apiRequest(`/api/artists/${profileId}/reviews`)
}

export function submitReport(accessToken, targetType, targetId, reason) {
  return apiRequest('/api/reports', {
    method: 'POST',
    headers: authorization(accessToken),
    body: JSON.stringify({ targetType, targetId, reason }),
  })
}

export function getReports(accessToken, status = '') {
  const query = status ? `?status=${status}` : ''
  return apiRequest(`/api/admin/reports${query}`, { headers: authorization(accessToken) })
}

export function resolveReport(accessToken, reportId, status, hideContent, resolutionNote = '') {
  return apiRequest(`/api/admin/reports/${reportId}`, {
    method: 'PATCH',
    headers: authorization(accessToken),
    body: JSON.stringify({ status, hideContent, resolutionNote }),
  })
}
