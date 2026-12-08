import Brand from '../../shared/components/Brand.jsx'
import WorkspaceHeader from '../../shared/components/WorkspaceHeader.jsx'
import ArtistDirectory from './components/ArtistDirectory.jsx'
import './artist.css'

export default function ArtistDirectoryPage({ session = null, initialFilters = {}, onBack, onSignIn, onSignOut }) {
  return (
    <main className="public-artist-shell">
      {session
        ? <WorkspaceHeader session={session} onSignOut={onSignOut} onBack={onBack} backLabel="Back to account" />
        : <header className="workspace-topbar"><Brand /><div className="workspace-account"><button type="button" className="text-button" onClick={onSignIn}>Sign in</button></div></header>}
      <div className="workspace-content public-directory-content">
        <ArtistDirectory session={session} initialFilters={initialFilters} onSignIn={onSignIn} />
      </div>
    </main>
  )
}