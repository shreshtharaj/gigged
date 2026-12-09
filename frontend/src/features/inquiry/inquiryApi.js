import { apiRequest } from '../../shared/api/apiClient.js'

function authorization(accessToken) {
  return { Authorization: `Bearer ${accessToken}` }
}

export function startInquiry(accessToken, artistProfileId, gigId, firstMessage) {
  return apiRequest('/api/inquiries', {
    method: 'POST',
    headers: authorization(accessToken),
    body: JSON.stringify({
      artistProfileId,
      gigId: gigId || null,
      firstMessage,
    }),
  })
}

export function startApplicationConversation(accessToken, applicationId) {
  return apiRequest(`/api/inquiries/applications/${applicationId}`, {
    method: 'POST',
    headers: authorization(accessToken),
  })
}

export function getInquiries(accessToken, page = 0) {
  return apiRequest(`/api/inquiries?page=${page}&size=30`, {
    headers: authorization(accessToken),
  })
}

export function getInquiryMessages(accessToken, conversationId, page = 0) {
  return apiRequest(`/api/inquiries/${conversationId}/messages?page=${page}&size=100`, {
    headers: authorization(accessToken),
  })
}

export function sendInquiryMessage(accessToken, conversationId, body) {
  return apiRequest(`/api/inquiries/${conversationId}/messages`, {
    method: 'POST',
    headers: authorization(accessToken),
    body: JSON.stringify({ body }),
  })
}
