import { useEffect, useState } from 'react'
import ProfileAvatar from '../../shared/components/ProfileAvatar.jsx'
import FeedPostComposerDialog from './FeedPostComposerDialog.jsx'
import { getFeed, getFollowSummary } from './feedApi.js'

export default function MyFeedProfile({ session }) {
  const [posts, setPosts] = useState([])
  const [followSummary, setFollowSummary] = useState({ followers: 0, following: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [composerOpen, setComposerOpen] = useState(false)

  useEffect(() => {
    let active = true
    Promise.all([
      getFeed(session.accessToken, { page: 0, size: 50 }),
      getFollowSummary(session.accessToken),
    ]).then(([feed, summary]) => {
      if (!active) return
      setPosts(feed.content.filter((post) => post.authorId === session.user.id))
      setFollowSummary(summary)
    }).catch((requestError) => {
      if (active) setError(requestError.message)
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [session.accessToken, session.user.id])

  function addPost(post) {
    setPosts((current) => [post, ...current].slice(0, 50))
  }

  return (
    <section className="my-feed-profile" aria-label="My profile and posts">
      <header className="my-feed-profile-card">
        <ProfileAvatar user={session.user} className="artist-profile-avatar-large" />
        <div className="my-feed-profile-identity">
          <p className="eyebrow">MY PROFILE</p>
          <h1>{session.user.name}</h1>
          <span>{session.user.role === 'HOST' ? 'Host' : 'Artist'}</span>
        </div>
        <div className="my-feed-profile-stats">
          <span><strong>{followSummary.followers}</strong> Followers</span>
          <span><strong>{followSummary.following}</strong> Following</span>
        </div>
        <button
          type="button"
          className="my-feed-create-post"
          onClick={() => setComposerOpen(true)}
          aria-label="Create post"
          title="Create post"
        >
          +
        </button>
      </header>
      <div className="my-feed-profile-heading">
        <h2>Posts</h2>
        <button type="button" className="secondary-button" onClick={() => setComposerOpen(true)}>
          <span aria-hidden="true">＋</span> Create post
        </button>
      </div>
      {error && <p className="workspace-error" role="alert">{error}</p>}
      {loading ? <p className="workspace-state">Loading your posts...</p> : posts.length === 0 ? (
        <div className="my-feed-profile-empty">
          <span aria-hidden="true">＋</span>
          <strong>Your posts will appear here</strong>
          <p>Share a performance, event, rehearsal, or collaboration update.</p>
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
      {composerOpen && (
        <FeedPostComposerDialog
          session={session}
          onClose={() => setComposerOpen(false)}
          onCreated={addPost}
        />
      )}
    </section>
  )
}
