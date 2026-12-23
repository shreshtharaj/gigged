import { useEffect, useRef, useState } from 'react'
import WorkspaceHeader, { HomeIcon } from '../../shared/components/WorkspaceHeader.jsx'
import ProfileAvatar from '../../shared/components/ProfileAvatar.jsx'
import ArtistDirectory from './components/ArtistDirectory.jsx'
import ArtistProfileEditor from './components/ArtistProfileEditor.jsx'
import ExploreWorkspace from './ExploreWorkspace.jsx'
import GigDirectory from '../gig/GigDirectory.jsx'
import ArtistApplications from '../gig/ArtistApplications.jsx'
import ArtistBookings from '../booking/ArtistBookings.jsx'
import MessageCenter from '../messaging/MessageCenter.jsx'
import FeedWorkspace from '../feed/FeedWorkspace.jsx'
import FeedPostComposerDialog from '../feed/FeedPostComposerDialog.jsx'
import { getFeed, getFollowSummary } from '../feed/feedApi.js'
import './artist.css'

const bottomViews = [
  ['feed', 'Home', null],
  ['gigs', 'Gigs', 'G'],
  ['collaborators', 'Find collaborators', '⌕'],
  ['applications', 'Applications', '▱'],
  ['profile', 'Profile', null],
]

export default function ArtistWorkspace({
  session,
  busy,
  onSignOut,
  onProfileSetupComplete = () => {},
  initialGigId = null,
  onApplicationIntentHandled = () => {},
}) {
  const [view, setView] = useState('feed')
  const [selectedConversationId, setSelectedConversationId] = useState(null)
  const [selectedConversationType, setSelectedConversationType] = useState('INQUIRY')
  const [messageSelectionRequest, setMessageSelectionRequest] = useState(0)
  const [applicationGigId, setApplicationGigId] = useState(initialGigId)
  const viewRef = useRef(view)
  viewRef.current = view

  useEffect(() => {
    function openFeed() {
      setView('feed')
    }
    window.addEventListener('gigged-open-feed', openFeed)
    return () => window.removeEventListener('gigged-open-feed', openFeed)
  }, [])

  useEffect(() => {
    const workspaceHistoryState = { giggedWorkspace: true, workspace: 'artist' }
    if (window.history.state?.workspace !== 'artist') {
      window.history.pushState(workspaceHistoryState, '', window.location.href)
    }
    function returnHome() {
      if (viewRef.current !== 'feed') {
        setView('feed')
        window.history.pushState(workspaceHistoryState, '', `${window.location.pathname}${window.location.search}`)
      }
    }
    window.addEventListener('popstate', returnHome)
    return () => window.removeEventListener('popstate', returnHome)
  }, [])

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

  if (session.requiresArtistProfileSetup) {
    return (
      <main className="artist-workspace-shell">
        <WorkspaceHeader session={session} onSignOut={onSignOut} busy={busy} />
        <div className="workspace-content">
          <section className="artist-profile-setup" aria-labelledby="profile-setup-title">
            <p className="eyebrow">FINISH SETTING UP</p>
            <h1 id="profile-setup-title">Create your artist profile</h1>
            <p className="workspace-intro">Save your profile to continue to the feed.</p>
            <ArtistProfileEditor
              accessToken={session.accessToken}
              pendingApplicationGigId={applicationGigId}
              onProfileLoaded={handleProfileLoaded}
              onProfileSaved={() => {
                onProfileSetupComplete()
                if (applicationGigId) setView('gigs')
                else setView('feed')
              }}
            />
          </section>
        </div>
      </main>
    )
  }

  return (
    <main className="artist-workspace-shell">
      <WorkspaceHeader
        session={session}
        onSignOut={onSignOut}
        busy={busy}
        onHome={() => setView('feed')}
        onOpenMessages={() => setView('messages')}
        homeActive={view === 'feed'}
        messagesActive={view === 'messages'}
        onOpenArtistProfile={() => setView('profile')}
      />
      <div className="workspace-content">
        {view === 'profile' && (
          <ArtistProfileDashboard
            session={session}
            applicationGigId={applicationGigId}
            onProfileLoaded={handleProfileLoaded}
            onProfileSaved={handleProfileSaved}
            onBackToFeed={() => setView('feed')}
            onOpenGigs={() => setView('gigs')}
          />
        )}
        {view === 'collaborators' && (
          <ArtistDirectory
            session={session}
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
            onBack={() => setView('feed')}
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
      </div>
      <nav className="artist-bottom-nav" aria-label="Primary artist navigation">
        {bottomViews.map(([value, label, icon]) => (
          <button
            key={value}
            type="button"
            aria-label={label}
            aria-current={view === value ? 'page' : undefined}
            className={view === value ? 'active' : ''}
            onClick={() => setView(value)}
          >
            {value === 'feed'
              ? <span className="bottom-nav-icon bottom-nav-home"><HomeIcon /></span>
              : value === 'profile'
              ? <ProfileAvatar user={session.user} className="bottom-nav-avatar" />
              : <span className={`bottom-nav-icon bottom-nav-${value}`} aria-hidden="true">{icon}</span>}
            <span className="bottom-nav-label">{label}</span>
          </button>
        ))}
      </nav>
    </main>
  )
}

function ArtistProfileDashboard({ session, applicationGigId, onProfileLoaded, onProfileSaved, onBackToFeed, onOpenGigs }) {
  const [profileTab, setProfileTab] = useState('posts')
  const [followSummary, setFollowSummary] = useState({ followers: 0, following: 0 })
  const [posts, setPosts] = useState([])
  const [composerOpen, setComposerOpen] = useState(false)
  const [loadingPosts, setLoadingPosts] = useState(true)
  const [profileError, setProfileError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([
      getFollowSummary(session.accessToken),
      getFeed(session.accessToken, { followingOnly: false, page: 0, size: 50 }),
    ]).then(([summary, feed]) => {
      if (!active) return
      setFollowSummary(summary)
      setPosts(feed.content.filter((post) => post.authorId === session.user.id))
    }).catch((error) => {
      if (active) setProfileError(error.message)
    }).finally(() => {
      if (active) setLoadingPosts(false)
    })
    return () => { active = false }
  }, [session.accessToken, session.user.id])

  if (profileTab === 'edit') {
    return (
      <section className="artist-profile-dashboard">
        <button type="button" className="artist-profile-back" onClick={onBackToFeed}>← Back to feed</button>
        <ArtistProfileEditor
          accessToken={session.accessToken}
          pendingApplicationGigId={applicationGigId}
          onProfileLoaded={onProfileLoaded}
          onProfileSaved={(saved) => {
            onProfileSaved(saved)
            setProfileTab('posts')
          }}
        />
      </section>
    )
  }

  return (
    <section className="artist-profile-dashboard" aria-label="My profile">
      {profileError && <p className="workspace-error" role="alert">{profileError}</p>}
      <header className="artist-profile-card">
        <ProfileAvatar user={session.user} className="artist-profile-avatar-large" />
        <div className="artist-profile-identity">
          <h1>{session.user.name}</h1>
          <p>{session.user.role === 'ARTIST' ? 'Artist' : 'Member'}</p>
        </div>
        <div className="artist-profile-social">
          <button type="button"><strong>{followSummary.followers}</strong><span>Followers</span></button>
          <button type="button"><strong>{followSummary.following}</strong><span>Following</span></button>
        </div>
        <button
          type="button"
          className="artist-profile-create-post"
          onClick={() => setComposerOpen(true)}
          aria-label="Create post"
          title="Create post"
        >
          +
        </button>
        <button type="button" className="artist-profile-edit" onClick={() => setProfileTab('edit')}>Edit artist profile</button>
      </header>

      <div className="artist-profile-tabs" role="tablist" aria-label="Profile sections">
        <button type="button" role="tab" aria-selected={profileTab === 'posts'} className={profileTab === 'posts' ? 'active' : ''} onClick={() => setProfileTab('posts')}>Posts</button>
        <button type="button" role="tab" aria-selected={profileTab === 'bookings'} className={profileTab === 'bookings' ? 'active' : ''} onClick={() => setProfileTab('bookings')}>Bookings</button>
      </div>

      {profileTab === 'posts' && (
        <div className="artist-profile-posts">
          {loadingPosts ? <p className="workspace-state">Loading your posts...</p> : posts.length === 0 ? (
            <div className="artist-profile-empty">
              <span aria-hidden="true">◎</span>
              <strong>Your public posts will appear here</strong>
              <p>Share a performance, rehearsal or collaboration update on the feed.</p>
              <button type="button" className="primary-button" onClick={() => setComposerOpen(true)}>Create your first post</button>
            </div>
          ) : (
            <div className="artist-profile-post-grid">
              {posts.map((post) => (
                <article key={post.id} className="artist-profile-post">
                  {post.mediaUrl
                    ? post.mediaType?.startsWith('video/')
                      ? <video src={post.mediaUrl} controls preload="metadata" />
                      : <img src={post.mediaUrl} alt={post.content || 'My post'} />
                    : <div className="artist-profile-text-post">{post.content}</div>}
                  {post.mediaUrl && post.content && <p>{post.content}</p>}
                </article>
              ))}
            </div>
          )}
        </div>
      )}
      {profileTab === 'bookings' && (
        <div className="artist-profile-bookings">
          <ArtistBookings accessToken={session.accessToken} />
        </div>
      )}
      {composerOpen && (
        <FeedPostComposerDialog
          session={session}
          onClose={() => setComposerOpen(false)}
          onCreated={(post) => setPosts((current) => [post, ...current].slice(0, 50))}
        />
      )}
    </section>
  )
}