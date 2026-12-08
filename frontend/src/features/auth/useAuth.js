import { useEffect, useState } from 'react'
import { registerAccount, revokeSession, signIn, verifyRoleAccess } from './authApi.js'

const sessionExpiredMessage = 'Your session expired. Please sign in again.'

export default function useAuth() {
  const [session, setSession] = useState(null)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  const [sessionExpired, setSessionExpired] = useState(false)

  useEffect(() => {
    function expireSession() {
      setSession(null)
      setBusy(false)
      setNotice(sessionExpiredMessage)
      setSessionExpired(true)
    }
    window.addEventListener('gigged:session-expired', expireSession)
    return () => window.removeEventListener('gigged:session-expired', expireSession)
  }, [])

  async function authenticate(credentials) {
    setBusy(true)
    setNotice('')
    setSessionExpired(false)
    try {
      const result = credentials.mode === 'register'
        ? await registerAccount({
            name: credentials.name,
            email: credentials.email,
            password: credentials.password,
            role: credentials.role,
          })
        : await signIn({ email: credentials.email, password: credentials.password })

      await verifyRoleAccess(result.user.role, result.accessToken)
      setSession(result)
      return { ok: true }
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

  async function signOut() {
    if (!session) return
    setBusy(true)
    setNotice('')
    try {
      await revokeSession(session.accessToken)
    } catch {
      setNotice('Your session was cleared locally. Sign in again to continue.')
    } finally {
      setSession(null)
      setBusy(false)
    }
  }

  return { session, busy, notice, sessionExpired, authenticate, signOut }
}