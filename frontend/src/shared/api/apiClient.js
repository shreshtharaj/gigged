export class ApiError extends Error {
  constructor(message, fieldErrors = {}, status = null, code = null) {
    super(message)
    this.name = 'ApiError'
    this.fieldErrors = fieldErrors
    this.status = status
    this.code = code
  }
}

export async function apiRequest(path, options = {}) {
  const headers = new Headers(options.headers)
  if (options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }

  const response = await fetch(path, { ...options, headers })
  if (response.status === 204) return null

  const responseText = await response.text()
  let body = null
  if (responseText) {
    try {
      body = JSON.parse(responseText)
    } catch {
      body = null
    }
  }

  if (!response.ok) {
    throw new ApiError(
      body?.message || `The server returned an error (${response.status}). Please try again.`,
      body?.fieldErrors || {},
      response.status,
      body?.code || null,
    )
  }
  if (body === null) {
    throw new ApiError('The server returned an unreadable response. Please try again.')
  }
  return body
}