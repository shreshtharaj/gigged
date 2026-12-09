import { apiRequest } from '../../shared/api/apiClient.js'

function authorization(accessToken) {
  return { Authorization: `Bearer ${accessToken}` }
}

export function getFeed(accessToken, { followingOnly = false, page = 0 } = {}) {
  const params = new URLSearchParams({
    followingOnly: String(followingOnly),
    page: String(page),
    size: '20',
  })
  return apiRequest(`/api/feed/posts?${params}`, { headers: authorization(accessToken) })
}

export function createFeedPost(accessToken, post, media) {
  const body = new FormData()
  body.append('post', new Blob([JSON.stringify(post)], { type: 'application/json' }))
  if (media) body.append('media', media)
  return apiRequest('/api/feed/posts', {
    method: 'POST',
    headers: authorization(accessToken),
    body,
  })
}

export function deleteFeedPost(accessToken, postId) {
  return apiRequest(`/api/feed/posts/${postId}`, {
    method: 'DELETE',
    headers: authorization(accessToken),
  })
}

export function followUser(accessToken, userId) {
  return apiRequest(`/api/follows/${userId}`, {
    method: 'POST',
    headers: authorization(accessToken),
  })
}

export function unfollowUser(accessToken, userId) {
  return apiRequest(`/api/follows/${userId}`, {
    method: 'DELETE',
    headers: authorization(accessToken),
  })
}

export function getFollowSummary(accessToken) {
  return apiRequest('/api/follows/summary', { headers: authorization(accessToken) })
}

export function getFollowList(accessToken, direction, page = 0) {
  const params = new URLSearchParams({
    direction,
    page: String(page),
    size: '30',
  })
  return apiRequest(`/api/follows?${params}`, { headers: authorization(accessToken) })
}
