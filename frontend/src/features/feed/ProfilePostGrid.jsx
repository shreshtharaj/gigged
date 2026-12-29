import { useEffect, useRef, useState } from 'react'
import './profile-post-grid.css'

function formatPostDate(value) {
  if (!value) return ''
  return new Date(value).toLocaleString(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  })
}

export default function ProfilePostGrid({ posts }) {
  const [selectedPost, setSelectedPost] = useState(null)
  const closeButtonRef = useRef(null)

  useEffect(() => {
    if (!selectedPost) return undefined
    closeButtonRef.current?.focus()
    function closeOnEscape(event) {
      if (event.key === 'Escape') setSelectedPost(null)
    }
    window.addEventListener('keydown', closeOnEscape)
    return () => window.removeEventListener('keydown', closeOnEscape)
  }, [selectedPost])

  return (
    <>
      <div className="artist-profile-post-grid">
        {posts.map((post) => (
          <article key={post.id} className="artist-profile-post">
            <button
              type="button"
              className="artist-profile-post-open"
              onClick={() => setSelectedPost(post)}
              aria-label={`Open post${post.authorName ? ` by ${post.authorName}` : ''}${post.content ? `: ${post.content}` : ''}`}
            >
              {post.mediaUrl
                ? post.mediaType?.startsWith('video/')
                  ? <video src={post.mediaUrl} preload="metadata" playsInline aria-hidden="true" />
                  : <img src={post.mediaUrl} alt="" loading="lazy" />
                : <span className="artist-profile-text-post">{post.content}</span>}
              {post.mediaUrl && post.content && <span className="artist-profile-post-caption">{post.content}</span>}
            </button>
          </article>
        ))}
      </div>
      {selectedPost && (
        <div
          className="profile-post-viewer-backdrop"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) setSelectedPost(null)
          }}
        >
          <section className="profile-post-viewer" role="dialog" aria-modal="true" aria-labelledby="profile-post-viewer-title">
            <button
              ref={closeButtonRef}
              type="button"
              className="profile-post-viewer-close"
              onClick={() => setSelectedPost(null)}
              aria-label="Close post"
            >
              ×
            </button>
            <h2 id="profile-post-viewer-title">{selectedPost.authorName || 'Your post'}</h2>
            {selectedPost.createdAt && <time dateTime={selectedPost.createdAt}>{formatPostDate(selectedPost.createdAt)}</time>}
            {selectedPost.mediaUrl && (
              selectedPost.mediaType?.startsWith('video/')
                ? <video className="profile-post-viewer-media" src={selectedPost.mediaUrl} controls playsInline preload="metadata" />
                : <img className="profile-post-viewer-media" src={selectedPost.mediaUrl} alt={selectedPost.content || 'Post photo'} />
            )}
            {selectedPost.content && <p className="profile-post-viewer-caption">{selectedPost.content}</p>}
            {selectedPost.type === 'EVENT' && selectedPost.eventDate && (
              <p className="profile-post-viewer-event">Upcoming event · {new Date(`${selectedPost.eventDate}T12:00:00`).toLocaleDateString()}</p>
            )}
          </section>
        </div>
      )}
    </>
  )
}
