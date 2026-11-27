import AccountReady from './components/AccountReady.jsx'
import AuthForm from './components/AuthForm.jsx'
import StoryPanel from './components/StoryPanel.jsx'
import useAuth from './useAuth.js'
import './auth.css'

export default function AuthPage() {
  const { session, busy, notice, authenticate, signOut } = useAuth()

  if (session) {
    return <AccountReady user={session.user} busy={busy} onSignOut={signOut} />
  }

  return (
    <main className="auth-shell">
      <StoryPanel />
      <section className="form-panel" aria-labelledby="form-title">
        <AuthForm busy={busy} notice={notice} onAuthenticate={authenticate} />
      </section>
    </main>
  )
}