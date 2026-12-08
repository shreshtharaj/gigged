import { useState } from 'react'
import ArtistDirectoryPage from '../artist/ArtistDirectoryPage.jsx'
import ArtistWorkspace from '../artist/ArtistWorkspace.jsx'
import GigDirectory from '../gig/GigDirectory.jsx'
import HostGigWorkspace from '../gig/HostGigWorkspace.jsx'
import AdminWorkspace from '../trust/AdminWorkspace.jsx'
import AccountReady from './components/AccountReady.jsx'
import AuthForm from './components/AuthForm.jsx'
import StoryPanel from './components/StoryPanel.jsx'
import useAuth from './useAuth.js'
import './auth.css'

export default function AuthPage() {
  const { session, busy, notice, authenticate, signOut } = useAuth()
  const [showDirectory, setShowDirectory] = useState(false)
  const [showGigs, setShowGigs] = useState(false)
  const [authMode, setAuthMode] = useState('register')

  if (session?.user.role === 'ADMIN') {
    return <AdminWorkspace session={session} onSignOut={signOut} />
  }

  if (showGigs) {
    return (
      <GigDirectory
        session={session}
        onBack={() => setShowGigs(false)}
        onSignIn={() => { setAuthMode('login'); setShowGigs(false) }}
      />
    )
  }

  if (session?.user.role === 'HOST') {
    return <HostGigWorkspace session={session} onSignOut={signOut} />
  }

  if (session?.user.role === 'ARTIST') {
    return <ArtistWorkspace session={session} busy={busy} onSignOut={signOut} />
  }

  if (showDirectory) {
    return (
      <ArtistDirectoryPage
        session={session}
        onBack={() => setShowDirectory(false)}
        onSignIn={() => { setAuthMode('login'); setShowDirectory(false) }}
      />
    )
  }

  if (session) {
    return <AccountReady user={session.user} busy={busy} onSignOut={signOut} onBrowseArtists={() => setShowDirectory(true)} />
  }

  return (
    <main className="auth-shell">
      <StoryPanel />
      <section className="form-panel" aria-labelledby="form-title">
        <div className="auth-browse-action">
          <button type="button" className="text-button" onClick={() => setShowDirectory(true)}>Browse artists</button>
          <button type="button" className="text-button" onClick={() => setShowGigs(true)}>Browse gigs</button>
        </div>
        <AuthForm
          key={authMode}
          busy={busy}
          notice={notice}
          initialMode={authMode}
          onAuthenticate={authenticate}
        />
      </section>
    </main>
  )
}