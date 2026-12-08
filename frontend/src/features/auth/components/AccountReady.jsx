import Brand from '../../../shared/components/Brand.jsx'

export default function AccountReady({ user, busy, onSignOut, onBrowseArtists, onBrowseGigs }) {
  return (
    <main className="signed-in-shell">
      <header className="topbar">
        <Brand />
        <button className="text-button" type="button" onClick={onSignOut} disabled={busy}>
          {busy ? 'Signing out...' : 'Sign out'}
        </button>
      </header>
      <section className="welcome-panel" aria-labelledby="welcome-title">
        <div className="welcome-mark" aria-hidden="true">G</div>
        <p className="eyebrow">ACCOUNT READY</p>
        <h1 id="welcome-title">Good to have you, {user.name}.</h1>
        <p className="welcome-copy">
          You are signed in as a <strong>{user.role.toLowerCase()}</strong>. Your account is ready for the next Gigged feature.
        </p>
        {user.role === 'HOST' && (
          <>
            <button className="primary-button account-browse-button" type="button" onClick={onBrowseArtists}>Browse artists</button>
            {onBrowseGigs && <button className="secondary-button account-browse-button" type="button" onClick={onBrowseGigs}>Browse gigs</button>}
          </>
        )}
        <div className="account-line">
          <span>{user.email}</span>
          <span className="role-tag">{user.role}</span>
        </div>
      </section>
      <footer className="page-note">Made for the people who make an event.</footer>
    </main>
  )
}