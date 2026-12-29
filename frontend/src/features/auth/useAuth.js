import { useEffect, useState } from 'react'
import { registerAccount, requestLoginOtp, revokeSession, signIn, verifyOtp, verifyRoleAccess } from './authApi.js'

const sessionExpiredMessage = 'Your session expired. Please sign in again.'
const sessionStorageKey = 'gigged.session'
const profileSetupStorageKey = (userId) => `gigged.artist-profile-setup.${userId}`

function loadStoredSession() {
  const storedSession = window.sessionStorage.getItem(sessionStorageKey)
  if (!storedSession) return null

  try {
    const session = JSON.parse(storedSession)
    if (session?.accessToken && session?.user?.role) return session
  } catch {
    // Discard invalid session data and return to the signed-out state.
  }

  window.sessionStorage.removeItem(sessionStorageKey)
  return null
}

export default function useAuth() {
  const [session, setSession] = useState(loadStoredSession)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  const [sessionExpired, setSessionExpired] = useState(false)

  useEffect(() => {
    function expireSession() {
      window.sessionStorage.removeItem(sessionStorageKey)
      setSession(null)
      setBusy(false)
      setNotice(sessionExpiredMessage)
      setSessionExpired(true)
    }
    window.addEventListener('gigged:session-expired', expireSession)
    return () => window.removeEventListener('gigged:session-expired', expireSession)
  }, [])

  async function finishAuthentication(result, registration) {
    await verifyRoleAccess(result.user.role, result.accessToken)
    if (registration && result.user.role === 'ARTIST') {
      window.localStorage.setItem(profileSetupStorageKey(result.user.id), 'true')
    }
    const requiresArtistProfileSetup = result.user.role === 'ARTIST'
      && window.localStorage.getItem(profileSetupStorageKey(result.user.id)) === 'true'
    const authenticatedSession = requiresArtistProfileSetup
      ? { ...result, requiresArtistProfileSetup: true }
      : result
    window.sessionStorage.setItem(sessionStorageKey, JSON.stringify(authenticatedSession))
    setSession(authenticatedSession)
    return { ok: true }
  }

  async function authenticate(credentials) {
    setBusy(true)
    setNotice('')
    setSessionExpired(false)
    try {
      const result = await signIn({ email: credentials.email, password: credentials.password })
      return await finishAuthentication(result, false)
    } catch (error) {
      return {
        ok: false,
        message: error.message,
        fieldErrors: error.fieldErrors || {},
      }
    } finally {
      setBusy(false)
    }
  }

  async function requestOtp(credentials) {
    setBusy(true)
    setNotice('')
    setSessionExpired(false)
    try {
      const challenge = credentials.mode === 'register'
        ? await registerAccount({
            name: credentials.name,
            email: credentials.email,
            phoneNumber: credentials.phoneNumber || null,
            password: credentials.password,
            role: credentials.role,
            channel: credentials.channel,
          })
        : await requestLoginOtp({
            channel: credentials.channel,
            identifier: credentials.channel === 'EMAIL' ? credentials.email : credentials.phoneNumber,
          })
      return { ok: true, challenge }
    } catch (error) {
      return { ok: false, message: error.message, fieldErrors: error.fieldErrors || {} }
    } finally {
      setBusy(false)
    }
  }

  async function completeOtp(verificationId, code, registration) {
    setBusy(true)
    setNotice('')
    setSessionExpired(false)
    try {
      const result = await verifyOtp(verificationId, code)
      return await finishAuthentication(result, registration)
    } catch (error) {
      return { ok: false, message: error.message, fieldErrors: error.fieldErrors || {} }
    } finally {
      setBusy(false)
    }
  }

  async function signOut() {
    if (!session) return
    setBusy(true)
    setNotice('')
    try {
      await revokeSession(session.accessToken)
    } catch {
      setNotice('Your session was cleared locally. Sign in again to continue.')
    } finally {
      window.sessionStorage.removeItem(sessionStorageKey)
      setSession(null)
      setBusy(false)
    }
  }

  function completeArtistProfileSetup() {
    if (!session?.requiresArtistProfileSetup) return
    window.localStorage.removeItem(profileSetupStorageKey(session.user.id))
    const updatedSession = { ...session, requiresArtistProfileSetup: false }
    window.sessionStorage.setItem(sessionStorageKey, JSON.stringify(updatedSession))
    setSession(updatedSession)
  }

  return { session, busy, notice, sessionExpired, authenticate, requestOtp, completeOtp, signOut, completeArtistProfileSetup }
}