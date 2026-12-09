import { useState } from 'react'
import WorkspaceHeader from '../../shared/components/WorkspaceHeader.jsx'
import ArtistDirectory from './components/ArtistDirectory.jsx'
import ArtistProfileEditor from './components/ArtistProfileEditor.jsx'
import ExploreWorkspace from './ExploreWorkspace.jsx'
import GigDirectory from '../gig/GigDirectory.jsx'
import ArtistApplications from '../gig/ArtistApplications.jsx'
import ArtistBookings from '../booking/ArtistBookings.jsx'
import MessageCenter from '../messaging/MessageCenter.jsx'
import FeedWorkspace from '../feed/FeedWorkspace.jsx'
import './artist.css'

const views = [
  ['profile', 'My profile'],
  ['collaborators', 'Find collaborators'],
  ['messages', 'Messages'],
  ['feed', 'Feed'],
  ['explore', 'Explore'],
  ['gigs', 'Open gigs'],
  ['applications', 'My applications'],
  ['bookings', 'Bookings'],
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
  const [selectedConversationType, setSelectedConversationType] = useState('INQUIRY')
  const [messageSelectionRequest, setMessageSelectionRequest] = useState(0)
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

  function openConversation(conversationId, type = 'COLLABORATION') {
    setSelectedConversationId(conversationId)
    setSelectedConversationType(type)
    setMessageSelectionRequest((current) => current + 1)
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
          <MessageCenter
            accessToken={session.accessToken}
            currentUserId={session.user.id}
            initialConversationId={selectedConversationId}
            initialConversationType={selectedConversationType}
            initialConversationRequest={messageSelectionRequest}
            role="ARTIST"
          />
        )}
        {view === 'feed' && <FeedWorkspace session={session} onExplore={() => setView('explore')} />}
        {view === 'explore' && <ExploreWorkspace session={session} />}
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
        {view === 'applications' && (
          <ArtistApplications
            accessToken={session.accessToken}
            onOpenMessage={(conversationId) => openConversation(conversationId, 'INQUIRY')}
          />
        )}
        {view === 'bookings' && (
          <ArtistBookings accessToken={session.accessToken} />
        )}
      </div>
    </main>
  )
}