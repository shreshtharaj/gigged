import { useEffect, useState } from 'react'
import LandingPage from './LandingPage.jsx'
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
  const { session, busy, notice, sessionExpired, authenticate, requestOtp, completeOtp, signOut, completeArtistProfileSetup } = useAuth()
  const [showDirectory, setShowDirectory] = useState(false)
  const [showGigs, setShowGigs] = useState(false)
  const [showLanding, setShowLanding] = useState(true)
  const [authMode, setAuthMode] = useState('register')
  const [authRole, setAuthRole] = useState('ARTIST')
  const [directoryFilters, setDirectoryFilters] = useState({})
  const [pendingApplicationGigId, setPendingApplicationGigId] = useState(null)

  async function handleSignOut() {
    setPendingApplicationGigId(null)
    await signOut()
  }

  function beginArtistSignIn(gigId = null) {
    setPendingApplicationGigId(gigId)
    setAuthMode('login')
    setAuthRole('ARTIST')
    setShowGigs(false)
    setShowLanding(false)
  }

  useEffect(() => {
    if (!sessionExpired) return
    setAuthMode('login')
    setShowDirectory(false)
    setShowGigs(false)
    setShowLanding(false)
  }, [sessionExpired])

  if (session?.user.role === 'ADMIN') {
    return <AdminWorkspace session={session} onSignOut={signOut} />
  }

  if (showGigs) {
    return (
      <GigDirectory
        session={session}
        onSignOut={handleSignOut}
        onBack={() => { setPendingApplicationGigId(null); setShowGigs(false); setShowLanding(true) }}
        onSignIn={beginArtistSignIn}
      />
    )
  }

  if (session?.user.role === 'HOST') {
    return <HostGigWorkspace session={session} onSignOut={handleSignOut} />
  }

  if (session?.user.role === 'ARTIST') {
    return (
      <ArtistWorkspace
        session={session}
        busy={busy}
        onSignOut={handleSignOut}
        onProfileSetupComplete={completeArtistProfileSetup}
        initialGigId={pendingApplicationGigId}
        onApplicationIntentHandled={() => setPendingApplicationGigId(null)}
      />
    )
  }

  if (showDirectory) {
    return (
      <ArtistDirectoryPage
        session={session}
        onSignOut={handleSignOut}
        initialFilters={directoryFilters}
        onBack={() => { setShowDirectory(false); setShowLanding(true) }}
        onSignIn={() => { setAuthMode('login'); setAuthRole('ARTIST'); setShowDirectory(false); setShowLanding(false) }}
      />
    )
  }

  if (session) {
    return <AccountReady user={session.user} busy={busy} onSignOut={handleSignOut} onBrowseArtists={() => setShowDirectory(true)} />
  }

  if (showLanding) {
    return (
      <LandingPage
        onBrowseArtists={(filters = {}) => { setDirectoryFilters(filters); setShowDirectory(true); setShowLanding(false) }}
        onBrowseGigs={() => { setShowGigs(true); setShowLanding(false) }}
        onSignIn={() => { setAuthMode('login'); setAuthRole('ARTIST'); setShowLanding(false) }}
        onGetStarted={(role) => { setAuthMode('register'); setAuthRole(role); setShowLanding(false) }}
      />
    )
  }

  return (
    <main className="auth-shell">
      <StoryPanel />
      <section className="form-panel" aria-labelledby="form-title">
        <button type="button" className="auth-back-button" onClick={() => { setPendingApplicationGigId(null); setShowLanding(true) }}>← Back to Gigged</button>
        <AuthForm
          key={`${authMode}-${authRole}`}
          busy={busy}
          notice={notice}
          initialMode={authMode}
          initialRole={authRole}
          onAuthenticate={authenticate}
          onRequestOtp={requestOtp}
          onCompleteOtp={completeOtp}
        />
      </section>
    </main>
  )
}