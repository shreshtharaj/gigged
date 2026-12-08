import { useEffect, useState } from 'react'
import Brand from './Brand.jsx'
import ProfileAvatar from './ProfileAvatar.jsx'
import { updateUserProfile, uploadUserProfilePhoto } from '../api/profileApi.js'

export default function WorkspaceHeader({
  session,
  onSignOut,
  busy = false,
  onOpenArtistProfile,
  onBack,
  backLabel = 'Back',
}) {
  const [user, setUser] = useState(session.user)
  const [editingAccount, setEditingAccount] = useState(false)

  function closeMenu(event) {
    const details = event.currentTarget.closest('details')
    if (details) details.open = false
  }

  function openSettings(event) {
    closeMenu(event)
    setEditingAccount(true)
  }

  return (
    <>
      <header className="workspace-topbar">
        <Brand />
        <div className="workspace-account">
          {onBack && <button type="button" className="text-button" onClick={onBack}>{backLabel}</button>}
          <span className="role-tag">{user.role}</span>
          <details className="workspace-profile-dropdown">
            <summary className="workspace-profile-trigger" aria-label="Open profile and account settings">
              <ProfileAvatar user={user} />
              <span className="workspace-profile-label">Profile</span>
              <span className="workspace-profile-chevron" aria-hidden="true">⌄</span>
            </summary>
            <div className="workspace-profile-menu">
              <div className="workspace-profile-identity">
                <strong>{user.name}</strong>
                <span>{user.email}</span>
              </div>
              <button type="button" onClick={openSettings}>Account settings</button>
              {onOpenArtistProfile && (
                <button type="button" onClick={(event) => {
                  closeMenu(event)
                  onOpenArtistProfile()
                }}>Edit artist profile</button>
              )}
              {onSignOut && (
                <button type="button" disabled={busy} onClick={(event) => {
                  closeMenu(event)
                  onSignOut()
                }}>{busy ? 'Signing out...' : 'Sign out'}</button>
              )}
            </div>
          </details>
        </div>
      </header>
      {editingAccount && (
        <ProfileSettingsDialog
          session={session}
          user={user}
          onClose={() => setEditingAccount(false)}
          onUpdated={setUser}
        />
      )}
    </>
  )
}

function ProfileSettingsDialog({ session, user, onClose, onUpdated }) {
  const [name, setName] = useState(user.name)
  const [busy, setBusy] = useState(false)
  const [photoBusy, setPhotoBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    function closeOnEscape(event) {
      if (event.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', closeOnEscape)
    return () => window.removeEventListener('keydown', closeOnEscape)
  }, [onClose])

  async function saveName(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    setNotice('')
    try {
      const updated = await updateUserProfile(session.accessToken, { name })
      onUpdated(updated)
      setName(updated.name)
      setNotice('Account details saved.')
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  async function uploadPhoto(event) {
    const file = event.target.files?.[0]
    if (!file) return
    setError('')
    setNotice('')
    if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      setError('Choose a JPEG or PNG image smaller than 5 MB.')
      event.target.value = ''
      return
    }
    setPhotoBusy(true)
    try {
      const updated = await uploadUserProfilePhoto(session.accessToken, file)
      onUpdated(updated)
      setNotice('Profile photo updated.')
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setPhotoBusy(false)
      event.target.value = ''
    }
  }

  return (
    <div className="profile-dialog-backdrop">
      <section className="profile-settings-dialog" role="dialog" aria-modal="true" aria-labelledby="profile-settings-title">
        <button type="button" className="profile-dialog-close" aria-label="Close account settings" onClick={onClose}>×</button>
        <p className="eyebrow">YOUR ACCOUNT</p>
        <h2 id="profile-settings-title">Profile settings</h2>
        <div className="profile-settings-photo">
          <ProfileAvatar user={user} />
          <label className="secondary-button profile-photo-button">
            {photoBusy ? 'Uploading...' : 'Change photo'}
            <input type="file" accept="image/jpeg,image/png" onChange={uploadPhoto} disabled={photoBusy} />
          </label>
          <span>JPEG or PNG, up to 5 MB</span>
        </div>
        <form className="profile-settings-form" onSubmit={saveName}>
          <label className="artist-field">
            <span>Display name</span>
            <input value={name} onChange={(event) => setName(event.target.value)} maxLength={100} required />
          </label>
          <label className="artist-field">
            <span>Email address</span>
            <input value={user.email} readOnly />
          </label>
          {error && <p className="workspace-error" role="alert">{error}</p>}
          {notice && <p className="workspace-success" role="status">{notice}</p>}
          <button type="submit" className="primary-button" disabled={busy || name.trim() === ''}>
            {busy ? 'Saving...' : 'Save changes'}
          </button>
        </form>
      </section>
    </div>
  )
}
