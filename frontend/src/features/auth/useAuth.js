import { useState } from 'react'
import { registerAccount, revokeSession, signIn, verifyRoleAccess } from './authApi.js'

export default function useAuth() {
  const [session, setSession] = useState(null)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')

  async function authenticate(credentials) {
    setBusy(true)
    setNotice('')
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
      setNotice('Your session was cleared here, but the server could not confirm sign out.')
    } finally {
      setSession(null)
      setBusy(false)
    }
  }

  return { session, busy, notice, authenticate, signOut }
}