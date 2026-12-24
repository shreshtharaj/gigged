import { useEffect, useState } from 'react'
import Brand from './Brand.jsx'
import ProfileAvatar from './ProfileAvatar.jsx'
import ImageEditor from './ImageEditor.jsx'
import { updateUserProfile, uploadUserProfilePhoto } from '../api/profileApi.js'

export default function WorkspaceHeader({
  session,
  onSignOut,
  busy = false,
  onOpenArtistProfile,
  onHome,
  onOpenMessages,
  homeActive = false,
  messagesActive = false,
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
          {(onHome || onOpenMessages) && (
            <nav className="workspace-quick-nav" aria-label="Workspace navigation">
              {onHome && (
                <button
                  type="button"
                  className={homeActive ? 'workspace-quick-button active' : 'workspace-quick-button'}
                  aria-label="Home - feed"
                  title="Home - feed"
                  aria-current={homeActive ? 'page' : undefined}
                  onClick={onHome}
                >
                  <HomeIcon />
                </button>
              )}
              {onOpenMessages && (
                <button
                  type="button"
                  className={messagesActive ? 'workspace-quick-button workspace-messages-button active' : 'workspace-quick-button workspace-messages-button'}
                  aria-label="Messages"
                  aria-current={messagesActive ? 'page' : undefined}
                  onClick={onOpenMessages}
                >
                  <MessagesIcon />
                  <span>Messages</span>
                </button>
              )}
            </nav>
          )}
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

export function HomeIcon() {
  return (
    <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <path d="m3 10 9-7 9 7v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1V10Z" stroke="currentColor" strokeWidth="1.8" strokeLinejoin="round" />
    </svg>
  )
}

function MessagesIcon() {
  return (
    <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <path d="M4 5.5h16v12H9l-5 3v-15Z" stroke="currentColor" strokeWidth="1.8" strokeLinejoin="round" />
      <path d="M8 10h8M8 14h5" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
    </svg>
  )
}

function ProfileSettingsDialog({ session, user, onClose, onUpdated }) {
  const [name, setName] = useState(user.name)
  const [busy, setBusy] = useState(false)
  const [photoBusy, setPhotoBusy] = useState(false)
  const [photoFile, setPhotoFile] = useState(null)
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

  function selectPhoto(event) {
    const file = event.target.files?.[0]
    if (!file) return
    setError('')
    setNotice('')
    if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      setError('Choose a JPEG or PNG image smaller than 5 MB.')
      event.target.value = ''
      return
    }
    setPhotoFile(file)
    event.target.value = ''
  }

  async function uploadPhoto(file) {
    setError('')
    setPhotoBusy(true)
    try {
      const updated = await uploadUserProfilePhoto(session.accessToken, file)
      onUpdated(updated)
      setPhotoFile(null)
      setNotice('Profile photo updated.')
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setPhotoBusy(false)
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
            Change photo
            <input type="file" accept="image/jpeg,image/png" onChange={selectPhoto} disabled={photoBusy} />
          </label>
          <span>JPEG or PNG, up to 5 MB</span>
        </div>
        {photoFile && (
          <ImageEditor
            file={photoFile}
            busy={photoBusy}
            onCancel={() => setPhotoFile(null)}
            onSave={uploadPhoto}
            onError={setError}
            aspectRatios={[{ label: 'Square', value: 1 }]}
            outputName="profile-photo.jpg"
            title="Crop and edit profile photo"
          />
        )}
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
