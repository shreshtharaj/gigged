import Brand from '../../shared/components/Brand.jsx'
import ArtistDirectory from './components/ArtistDirectory.jsx'
import './artist.css'

export default function ArtistDirectoryPage({ session = null, onBack, onSignIn }) {
  return (
    <main className="public-artist-shell">
      <header className="workspace-topbar">
        <Brand />
        <div className="workspace-account">
          {session ? (
            <>
              <span>{session.user.name}</span>
              <button type="button" className="text-button" onClick={onBack}>Back to account</button>
            </>
          ) : (
            <button type="button" className="text-button" onClick={onSignIn}>Sign in</button>
          )}
        </div>
      </header>
      <div className="workspace-content public-directory-content">
        <ArtistDirectory session={session} onSignIn={onSignIn} />
      </div>
    </main>
  )
}