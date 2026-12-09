import { useState } from 'react'
import WorkspaceHeader from '../../shared/components/WorkspaceHeader.jsx'
import ArtistConversations from './components/ArtistConversations.jsx'
import ArtistDirectory from './components/ArtistDirectory.jsx'
import ArtistProfileEditor from './components/ArtistProfileEditor.jsx'
import GigDirectory from '../gig/GigDirectory.jsx'
import ArtistApplications from '../gig/ArtistApplications.jsx'
import ArtistBookings from '../booking/ArtistBookings.jsx'
import InquiryInbox from '../inquiry/InquiryInbox.jsx'
import './artist.css'

const views = [
  ['profile', 'My profile'],
  ['collaborators', 'Find collaborators'],
  ['messages', 'Messages'],
  ['gigs', 'Open gigs'],
  ['applications', 'My applications'],
  ['bookings', 'Bookings'],
  ['inquiries', 'Inquiries'],
]

export default function ArtistWorkspace({
  session,
  busy,
  onSignOut,
  initialGigId = null,
  onApplicationIntentHandled = () => {},
}) {
  const [view, setView] = useState('profile')
  const [selectedConversationId, setSelectedConversationId] = useState(null)
  const [applicationGigId, setApplicationGigId] = useState(initialGigId)

  function handleProfileLoaded(exists) {
    if (exists && applicationGigId) setView('gigs')
  }

  function handleProfileSaved() {
    if (applicationGigId) setView('gigs')
  }

  function handleApplicationIntentHandled() {
    setApplicationGigId(null)
    onApplicationIntentHandled()
  }

  function openConversation(conversationId) {
    setSelectedConversationId(conversationId)
    setView('messages')
  }

  return (
    <main className="artist-workspace-shell">
      <WorkspaceHeader
        session={session}
        onSignOut={onSignOut}
        busy={busy}
        onOpenArtistProfile={() => setView('profile')}
      />
      <nav className="workspace-tabs" role="tablist" aria-label="Artist workspace">
        {views.map(([value, label]) => (
          <button key={value} type="button" role="tab" aria-selected={view === value} className={view === value ? 'active' : ''} onClick={() => setView(value)}>
            {label}
          </button>
        ))}
      </nav>
      <div className="workspace-content">
        {view === 'profile' && (
          <ArtistProfileEditor
            accessToken={session.accessToken}
            pendingApplicationGigId={applicationGigId}
            onProfileLoaded={handleProfileLoaded}
            onProfileSaved={handleProfileSaved}
          />
        )}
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
          <GigDirectory
            session={session}
            initialApplyGigId={applicationGigId}
            onApplicationIntentHandled={handleApplicationIntentHandled}
            onBack={() => setView('profile')}
            onSignIn={(gigId) => {
              if (gigId) setApplicationGigId(gigId)
              setView('profile')
            }}
            showHeader={false}
          />
        )}
        {view === 'applications' && <ArtistApplications accessToken={session.accessToken} />}
        {view === 'bookings' && (
          <ArtistBookings accessToken={session.accessToken} />
        )}
        {view === 'inquiries' && (
          <InquiryInbox accessToken={session.accessToken} role="ARTIST" currentUserId={session.user.id} />
        )}
      </div>
    </main>
  )
}