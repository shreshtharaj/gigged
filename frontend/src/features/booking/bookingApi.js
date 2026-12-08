import { apiRequest } from '../../shared/api/apiClient.js'

function authorization(accessToken) {
  return { Authorization: `Bearer ${accessToken}` }
}

export function requestBooking(accessToken, request) {
  return apiRequest('/api/host/bookings', {
    method: 'POST',
    headers: authorization(accessToken),
    body: JSON.stringify(request),
  })
}

export function getHostBookings(accessToken) {
  return apiRequest('/api/host/bookings', { headers: authorization(accessToken) })
}

export function getArtistBookings(accessToken) {
  return apiRequest('/api/artist/bookings', { headers: authorization(accessToken) })
}

export function artistBookingStatus(accessToken, bookingId, status, reason = '') {
  return apiRequest(`/api/artist/bookings/${bookingId}?status=${status}`, {
    method: 'PATCH',
    headers: authorization(accessToken),
    body: JSON.stringify(reason ? { reason } : {}),
  })
}

export function hostBookingStatus(accessToken, bookingId, status, reason = '') {
  return apiRequest(`/api/host/bookings/${bookingId}?status=${status}`, {
    method: 'PATCH',
    headers: authorization(accessToken),
    body: JSON.stringify(reason ? { reason } : {}),
  })
}

export function getAvailability(accessToken) {
  return apiRequest('/api/artist/availability', { headers: authorization(accessToken) })
}

export function blockAvailability(accessToken, date) {
  return apiRequest(`/api/artist/availability?date=${date}`, {
    method: 'POST',
    headers: authorization(accessToken),
  })
}

export function unblockAvailability(accessToken, date) {
  return apiRequest(`/api/artist/availability?date=${date}`, {
    method: 'DELETE',
    headers: authorization(accessToken),
  })
}
