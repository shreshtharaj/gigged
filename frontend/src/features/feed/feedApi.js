import { ApiError, apiRequest } from '../../shared/api/apiClient.js'

function authorization(accessToken) {
  return { Authorization: `Bearer ${accessToken}` }
}

export function getFeed(accessToken, { followingOnly = false, page = 0, size = 20 } = {}) {
  const params = new URLSearchParams({
    followingOnly: String(followingOnly),
    page: String(page),
    size: String(size),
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

export function getFeedStories(accessToken) {
  return apiRequest('/api/feed/stories', { headers: authorization(accessToken) })
}

export function createFeedStory(accessToken, media) {
  const body = new FormData()
  body.append('media', media)
  return apiRequest('/api/feed/stories', {
    method: 'POST',
    headers: authorization(accessToken),
    body,
  })
}

export async function getFeedStoryMedia(accessToken, storyId) {
  const headers = new Headers(authorization(accessToken))
  const response = await fetch(`/api/feed/stories/${storyId}/media`, { headers })
  if (response.status === 401) {
    window.dispatchEvent(new Event('gigged:session-expired'))
  }
  if (!response.ok) {
    let message = `The server returned an error (${response.status}). Please try again.`
    try {
      const body = await response.json()
      message = body.message || message
    } catch {
      message = `The server returned an error (${response.status}). Please try again.`
    }
    throw new ApiError(message, {}, response.status)
  }
  return response.blob()
}

export function deleteFeedStory(accessToken, storyId) {
  return apiRequest(`/api/feed/stories/${storyId}`, {
    method: 'DELETE',
    headers: authorization(accessToken),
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

export function toggleFeedLike(accessToken, postId) {
  return apiRequest(`/api/feed/posts/${postId}/like`, {
    method: 'POST',
    headers: authorization(accessToken),
  })
}

export function getFeedComments(accessToken, postId, page = 0) {
  return apiRequest(`/api/feed/posts/${postId}/comments?page=${page}&size=20`, {
    headers: authorization(accessToken),
  })
}

export function addFeedComment(accessToken, postId, content) {
  return apiRequest(`/api/feed/posts/${postId}/comments`, {
    method: 'POST',
    headers: { ...authorization(accessToken), 'Content-Type': 'application/json' },
    body: JSON.stringify({ content }),
  })
}

export function recordFeedShare(accessToken, postId) {
  return apiRequest(`/api/feed/posts/${postId}/share`, {
    method: 'POST',
    headers: authorization(accessToken),
  })
}
