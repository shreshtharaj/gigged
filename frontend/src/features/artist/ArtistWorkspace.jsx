import { useState } from 'react'
import Brand from '../../shared/components/Brand.jsx'
import ArtistConversations from './components/ArtistConversations.jsx'
import ArtistDirectory from './components/ArtistDirectory.jsx'
import ArtistProfileEditor from './components/ArtistProfileEditor.jsx'
import GigDirectory from '../gig/GigDirectory.jsx'
import ArtistBookings from '../booking/ArtistBookings.jsx'
import InquiryInbox from '../inquiry/InquiryInbox.jsx'
import './artist.css'

const views = [
  ['profile', 'My profile'],
  ['collaborators', 'Find collaborators'],
  ['messages', 'Messages'],
  ['gigs', 'Open gigs'],
  ['bookings', 'Bookings'],
  ['inquiries', 'Inquiries'],
]

export default function ArtistWorkspace({ session, busy, onSignOut }) {
  const [view, setView] = useState('profile')
  const [selectedConversationId, setSelectedConversationId] = useState(null)

  function openConversation(conversationId) {
    setSelectedConversationId(conversationId)
    setView('messages')
  }

  return (
    <main className="artist-workspace-shell">
      <header className="workspace-topbar">
        <Brand />
        <div className="workspace-account">
          <span>{session.user.name}</span>
          <span className="role-tag">ARTIST</span>
          <button type="button" className="text-button" onClick={onSignOut} disabled={busy}>
            {busy ? 'Signing out...' : 'Sign out'}
          </button>
        </div>
      </header>
      <nav className="workspace-tabs" role="tablist" aria-label="Artist workspace">
        {views.map(([value, label]) => (
          <button key={value} type="button" role="tab" aria-selected={view === value} className={view === value ? 'active' : ''} onClick={() => setView(value)}>
            {label}
          </button>
        ))}
      </nav>
      <div className="workspace-content">
        {view === 'profile' && <ArtistProfileEditor accessToken={session.accessToken} />}
        {view === 'collaborators' && (
          <ArtistDirectory
            session={session}
            initialCollaboratorsOnly
            onOpenConversation={openConversation}
          />
        )}
        {view === 'messages' && (
          <ArtistConversations
            accessToken={session.accessToken}
            currentUserId={session.user.id}
            initialConversationId={selectedConversationId}
          />
        )}
        {view === 'gigs' && (
          <GigDirectory session={session} onBack={() => setView('profile')} onSignIn={() => setView('profile')} />
        )}
        {view === 'bookings' && (
          <ArtistBookings accessToken={session.accessToken} />
        )}
        {view === 'inquiries' && (
          <InquiryInbox accessToken={session.accessToken} role="ARTIST" />
        )}
      </div>
    </main>
  )
}