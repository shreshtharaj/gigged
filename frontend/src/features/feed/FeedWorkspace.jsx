import { useEffect, useRef, useState } from 'react'
import { createFeedPost, deleteFeedPost, followUser, getFeed, getFollowSummary, unfollowUser } from './feedApi.js'
import FollowListDialog from './FollowListDialog.jsx'
import './feed.css'

const MAX_IMAGE_BYTES = 5 * 1024 * 1024
const MAX_VIDEO_BYTES = 25 * 1024 * 1024

const sampleArtistPosts = [
  {
    name: 'Aarav Menon',
    detail: 'Vocalist · Bengaluru',
    category: 'Live music',
    initial: 'A',
    content: 'A quiet rehearsal room, a new set list, and a song that finally sounds the way it felt in my head.',
  },
  {
    name: 'The Paper Moons',
    detail: 'Indie band · Pune',
    category: 'Behind the scenes',
    initial: 'P',
    content: 'We are putting together a stripped-back set for smaller rooms. Always happy to meet artists who love sharing a stage.',
  },
  {
    name: 'Ishita Banerjee',
    detail: 'Contemporary dancer · Kolkata',
    category: 'Performance',
    initial: 'I',
    content: 'Exploring how movement changes when the music is live. This week has been full of lovely surprises.',
  },
]

function isValidMedia(file) {
  if (!file) return true
  if (['image/jpeg', 'image/png'].includes(file.type)) return file.size <= MAX_IMAGE_BYTES
  if (['video/mp4', 'video/webm'].includes(file.type)) return file.size <= MAX_VIDEO_BYTES
  return false
}

function mediaError(file) {
  if (['image/jpeg', 'image/png'].includes(file.type) && file.size > MAX_IMAGE_BYTES) {
    return 'Images must be 5 MB or smaller.'
  }
  if (['video/mp4', 'video/webm'].includes(file.type) && file.size > MAX_VIDEO_BYTES) {
    return 'Videos must be 25 MB or smaller.'
  }
  return 'Choose a JPEG or PNG image, or an MP4 or WebM video.'
}

function displayDate(value) {
  if (!value) return ''
  return new Date(`${value}T12:00:00`).toLocaleDateString(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  })
}

function localDateValue(date = new Date()) {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}

export default function FeedWorkspace({ session, onExplore = () => {} }) {
  const mediaInputRef = useRef(null)
  const [posts, setPosts] = useState([])
  const [pageInfo, setPageInfo] = useState(null)
  const [page, setPage] = useState(0)
  const [followingOnly, setFollowingOnly] = useState(false)
  const [followSummary, setFollowSummary] = useState({ followers: 0, following: 0 })
  const [followListDirection, setFollowListDirection] = useState(null)
  const [content, setContent] = useState('')
  const [type, setType] = useState('UPDATE')
  const [eventDate, setEventDate] = useState('')
  const [media, setMedia] = useState(null)
  const [mediaInputKey, setMediaInputKey] = useState(0)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [pendingFollowId, setPendingFollowId] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    let active = true
    getFollowSummary(session.accessToken)
      .then((summary) => { if (active) setFollowSummary(summary) })
      .catch((requestError) => { if (active) setError(requestError.message) })
    return () => { active = false }
  }, [session.accessToken])

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    getFeed(session.accessToken, { followingOnly, page })
      .then((result) => {
        if (!active) return
        setPosts(result.content)
        setPageInfo(result)
      })
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [followingOnly, page, session.accessToken])

  function chooseMedia(event) {
    const file = event.target.files?.[0] || null
    setError('')
    if (file && !isValidMedia(file)) {
      setMedia(null)
      setMediaInputKey((current) => current + 1)
      event.target.value = ''
      setError(mediaError(file))
      return
    }
    setMedia(file)
  }

  function removeMedia() {
    setMedia(null)
    setMediaInputKey((current) => current + 1)
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setNotice('')
    setBusy(true)
    try {
      const newPost = await createFeedPost(session.accessToken, {
        content: content.trim(),
        type,
        eventDate: type === 'EVENT' ? eventDate : null,
      }, media)
      setContent('')
      setType('UPDATE')
      setEventDate('')
      removeMedia()
      setFollowingOnly(false)
      setPage(0)
      if (page === 0 && !followingOnly) {
        setPosts((current) => [newPost, ...current].slice(0, 20))
        setPageInfo((current) => {
          if (!current) return current
          const totalElements = current.totalElements + 1
          const totalPages = Math.ceil(totalElements / current.size)
          return { ...current, totalElements, totalPages, first: true, last: totalPages <= 1 }
        })
      }
      setNotice('Your post is live on the public feed.')
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  async function toggleFollow(post) {
    setError('')
    setPendingFollowId(post.authorId)
    try {
      const result = post.following
        ? await unfollowUser(session.accessToken, post.authorId)
        : await followUser(session.accessToken, post.authorId)
      setFollowSummary((current) => ({
        ...current,
        following: Math.max(0, current.following + (result.following ? 1 : -1)),
      }))
      setPosts((current) => current.map((item) => item.authorId === result.userId
        ? { ...item, following: result.following }
        : item).filter((item) => !(followingOnly && item.authorId === result.userId && !result.following)))
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setPendingFollowId(null)
    }
  }

  async function removePost(post) {
    setError('')
    try {
      await deleteFeedPost(session.accessToken, post.id)
      setPosts((current) => current.filter((item) => item.id !== post.id))
      setNotice('Post deleted.')
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  return (
    <section className="feed-workspace" aria-labelledby="feed-heading">
      <header className="workspace-heading-row">
        <div>
          <p className="eyebrow">THE GIGGED COMMUNITY</p>
          <h1 id="feed-heading">The feed</h1>
        </div>
        <span className="role-tag">VISIBLE TO ALL MEMBERS</span>
      </header>
      <p className="workspace-intro">Share your work, discover artists and events, and follow people you want to keep up with.</p>

      <div className="feed-community-bar">
        <div className="feed-current-member">
          <span className="feed-avatar current" aria-hidden="true">
            {session.user.profileImageUrl
              ? <img src={session.user.profileImageUrl} alt="" />
              : session.user.name.slice(0, 1).toUpperCase()}
          </span>
          <span><strong>{session.user.name}</strong><small>Keep your community in the loop</small></span>
        </div>
        <div className="feed-social-stats" aria-label="Your community">
          <button type="button" onClick={() => setFollowListDirection('FOLLOWERS')} aria-label={`${followSummary.followers} followers`}>
            <strong>{followSummary.followers.toLocaleString()}</strong><span>Followers</span>
          </button>
          <button type="button" onClick={() => setFollowListDirection('FOLLOWING')} aria-label={`${followSummary.following} following`}>
            <strong>{followSummary.following.toLocaleString()}</strong><span>Following</span>
          </button>
        </div>
      </div>

      <form className="feed-composer" onSubmit={submit}>
        <div className="feed-composer-main">
          <span className="feed-avatar current" aria-hidden="true">
            {session.user.profileImageUrl
              ? <img src={session.user.profileImageUrl} alt="" />
              : session.user.name.slice(0, 1).toUpperCase()}
          </span>
          <label className="feed-composer-input">
            <span className="feed-composer-label">Share something with the community</span>
            <textarea
              id="feed-content"
              value={content}
              onChange={(event) => setContent(event.target.value)}
              maxLength={2000}
              rows={3}
              required={!media || type === 'EVENT'}
              placeholder={session.user.role === 'HOST'
                ? 'Tell artists about your upcoming event, venue, or what you are looking for.'
                : 'Share a performance, rehearsal, new release, or collaboration update.'}
            />
          </label>
        </div>
        <div className="feed-composer-options">
          {session.user.role === 'HOST' && (
            <label>
              <span>Post type</span>
              <select value={type} onChange={(event) => setType(event.target.value)}>
                <option value="UPDATE">Community update</option>
                <option value="EVENT">Upcoming event</option>
              </select>
            </label>
          )}
          {session.user.role === 'HOST' && type === 'EVENT' && (
            <label>
              <span>Event date</span>
              <input type="date" min={localDateValue()} value={eventDate} onChange={(event) => setEventDate(event.target.value)} required />
            </label>
          )}
          <input
            ref={mediaInputRef}
            key={mediaInputKey}
            className="feed-file-input"
            type="file"
            accept="image/jpeg,image/png,video/mp4,video/webm"
            onChange={chooseMedia}
            aria-label="Choose a photo or video"
          />
          <button type="button" className="feed-media-add" onClick={() => mediaInputRef.current?.click()}>
            <span className="feed-media-plus" aria-hidden="true">+</span>
            <span>Add photo or video</span>
          </button>
          <button
            type="submit"
            className="primary-button"
            disabled={busy || (!content.trim() && !media) || (type === 'EVENT' && (!content.trim() || !eventDate))}
          >
            {busy ? 'Sharing...' : 'Share post'}
          </button>
        </div>
        <p className="feed-media-hint">Add a caption or photo/video to share. JPEG/PNG up to 5 MB · MP4/WebM up to 25 MB</p>
        {media && (
          <div className="feed-selected-media">
            <span aria-hidden="true">{media.type.startsWith('video/') ? 'VIDEO' : 'PHOTO'}</span>
            <span>{media.name}</span>
            <button type="button" onClick={removeMedia} aria-label="Remove selected media">×</button>
          </div>
        )}
      </form>

      {error && <p className="workspace-error" role="alert">{error}</p>}
      {notice && <p className="workspace-success" role="status">{notice}</p>}

      <div className="feed-filter" role="group" aria-label="Feed filter">
        <button type="button" className={!followingOnly ? 'selected' : ''} aria-pressed={!followingOnly} onClick={() => { setFollowingOnly(false); setPage(0) }}>Everyone</button>
        <button type="button" className={followingOnly ? 'selected' : ''} aria-pressed={followingOnly} onClick={() => { setFollowingOnly(true); setPage(0) }}>Following</button>
      </div>

      {loading ? <p className="workspace-state">Loading the feed...</p> : posts.length === 0 ? (
        followingOnly ? (
          <div className="feed-empty">
            <span className="feed-empty-icon" aria-hidden="true">+</span>
            <strong>Your Following feed is ready to grow</strong>
            <p>Explore everyone’s posts and follow members to see their updates here.</p>
            <div className="feed-empty-actions">
              <button type="button" className="secondary-button" onClick={() => { setFollowingOnly(false); setPage(0) }}>Explore everyone</button>
              <button type="button" className="primary-button" onClick={onExplore}>Explore artists</button>
            </div>
          </div>
        ) : (
          <section className="feed-sample-section" aria-labelledby="feed-sample-heading">
            <div className="feed-sample-intro">
              <span className="feed-empty-icon" aria-hidden="true">✦</span>
              <div>
                <strong id="feed-sample-heading">Your community starts here</strong>
                <p>Example posts show what artists share. These sample profiles are fictional, not real members.</p>
              </div>
              <button type="button" className="secondary-button" onClick={onExplore}>Explore artists</button>
            </div>
            <div className="feed-post-list">
              {sampleArtistPosts.map((post) => (
                <article key={post.name} className="feed-post feed-sample-post">
                  <header className="feed-post-header">
                    <span className="feed-avatar" aria-hidden="true">{post.initial}</span>
                    <div className="feed-post-author">
                      <strong>{post.name}</strong>
                      <span>{post.detail} · Example artist</span>
                    </div>
                    <span className="feed-sample-label">Sample</span>
                  </header>
                  <span className="feed-post-kind">{post.category}</span>
                  <p className="feed-post-content">{post.content}</p>
                  <footer className="feed-post-actions">Example post · Explore artists to find real profiles</footer>
                </article>
              ))}
            </div>
          </section>
        )
      ) : (
        <div className="feed-post-list">
          {posts.map((post) => (
            <article key={post.id} className="feed-post">
              <header className="feed-post-header">
                <span className="feed-avatar" aria-hidden="true">
                  {post.authorProfileImageUrl
                    ? <img src={post.authorProfileImageUrl} alt="" />
                    : post.authorName.slice(0, 1).toUpperCase()}
                </span>
                <div className="feed-post-author">
                  <strong>{post.authorName}</strong>
                  <span>{post.authorRole === 'HOST' ? 'Host' : 'Artist'} · {new Date(post.createdAt).toLocaleDateString()}</span>
                </div>
                <div className="feed-post-header-actions">
                  {post.authorId !== session.user.id && (
                    <button
                      type="button"
                      className={post.following ? 'feed-follow-button following' : 'feed-follow-button'}
                      disabled={pendingFollowId === post.authorId}
                      onClick={() => toggleFollow(post)}
                    >
                      {pendingFollowId === post.authorId ? 'Saving...' : post.following ? 'Following' : 'Follow'}
                    </button>
                  )}
                  {post.authorId === session.user.id && (
                    <button type="button" className="feed-post-delete" onClick={() => removePost(post)}>Delete</button>
                  )}
                </div>
              </header>
              <span className={`feed-post-kind ${post.type === 'EVENT' ? 'event' : ''}`}>
                {post.type === 'EVENT' ? 'Upcoming event' : 'Community update'}
              </span>
              {post.content && <p className="feed-post-content">{post.content}</p>}
              {post.type === 'EVENT' && <p className="feed-event-date">Event date · {displayDate(post.eventDate)}</p>}
              {post.mediaUrl && (
                post.mediaType?.startsWith('video/')
                  ? <video className="feed-post-media" src={post.mediaUrl} controls preload="metadata">Your browser does not support embedded video.</video>
                  : <img className="feed-post-media" src={post.mediaUrl} alt={`Media shared by ${post.authorName}`} loading="lazy" />
              )}
              <footer className="feed-post-actions">
                <span>{post.authorRole === 'HOST' ? 'Open to connecting with artists' : 'Shared with the Gigged community'}</span>
              </footer>
            </article>
          ))}
        </div>
      )}

      {pageInfo && pageInfo.totalPages > 1 && (
        <div className="pagination-controls">
          <button type="button" className="secondary-button" onClick={() => setPage((current) => Math.max(0, current - 1))} disabled={pageInfo.first}>Previous</button>
          <span>Page {pageInfo.page + 1} of {pageInfo.totalPages}</span>
          <button type="button" className="secondary-button" onClick={() => setPage((current) => current + 1)} disabled={pageInfo.last}>Next</button>
        </div>
      )}
      {followListDirection && (
        <FollowListDialog
          session={session}
          direction={followListDirection}
          onClose={() => setFollowListDirection(null)}
          onUpdated={async () => {
            try {
              setFollowSummary(await getFollowSummary(session.accessToken))
            } catch (requestError) {
              setError(requestError.message)
            }
          }}
        />
      )}
    </section>
  )
}
