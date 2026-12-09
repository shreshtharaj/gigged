import { useEffect, useState } from 'react'
import { followUser, getFollowList, unfollowUser } from './feedApi.js'
import './feed.css'

export default function FollowListDialog({ session, direction, onClose, onUpdated }) {
  const [result, setResult] = useState(null)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [pendingId, setPendingId] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    getFollowList(session.accessToken, direction, page)
      .then((response) => { if (active) setResult(response) })
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [direction, page, session.accessToken])

  useEffect(() => {
    function closeOnEscape(event) {
      if (event.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', closeOnEscape)
    return () => window.removeEventListener('keydown', closeOnEscape)
  }, [onClose])

  async function toggleFollow(member) {
    setPendingId(member.userId)
    setError('')
    try {
      const response = member.following
        ? await unfollowUser(session.accessToken, member.userId)
        : await followUser(session.accessToken, member.userId)
      setResult((current) => {
        if (!current) return current
        const content = direction === 'FOLLOWING' && !response.following
          ? current.content.filter((item) => item.userId !== member.userId)
          : current.content.map((item) => item.userId === member.userId
            ? { ...item, following: response.following }
            : item)
        const totalElements = direction === 'FOLLOWING' && !response.following
          ? Math.max(0, current.totalElements - 1)
          : current.totalElements
        const totalPages = Math.ceil(totalElements / current.size)
        return {
          ...current,
          content,
          totalElements,
          totalPages,
          last: page + 1 >= totalPages,
        }
      })
      if (direction === 'FOLLOWING' && !response.following && result?.content.length === 1 && page > 0) {
        setPage((current) => current - 1)
      }
      onUpdated()
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setPendingId(null)
    }
  }

  const title = direction === 'FOLLOWERS' ? 'Followers' : 'Following'

  return (
    <div
      className="feed-dialog-backdrop"
      onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}
    >
      <section className="feed-follow-dialog" role="dialog" aria-modal="true" aria-labelledby="feed-follow-title">
        <header className="feed-follow-dialog-heading">
          <div>
            <p className="eyebrow">YOUR COMMUNITY</p>
            <h2 id="feed-follow-title">{title}</h2>
          </div>
          <button type="button" className="feed-dialog-close" onClick={onClose} aria-label="Close followers and following" autoFocus>x</button>
        </header>

        {error && <p className="feed-error" role="alert">{error}</p>}
        {loading ? <p className="feed-dialog-state">Loading {title.toLowerCase()}...</p> : result?.content.length ? (
          <div className="feed-member-list">
            {result.content.map((member) => (
              <article className="feed-member-row" key={member.userId}>
                <span className="feed-avatar" aria-hidden="true">
                  {member.profileImageUrl
                    ? <img src={member.profileImageUrl} alt="" />
                    : member.name.slice(0, 1).toUpperCase()}
                </span>
                <div className="feed-member-copy">
                  <strong>{member.name}</strong>
                  <span>{member.role === 'HOST' ? 'Host' : 'Artist'}</span>
                </div>
                <button
                  type="button"
                  className={member.following ? 'feed-follow-button following' : 'feed-follow-button'}
                  disabled={pendingId === member.userId}
                  onClick={() => toggleFollow(member)}
                >
                  {pendingId === member.userId ? 'Saving...' : member.following ? 'Following' : 'Follow'}
                </button>
              </article>
            ))}
          </div>
        ) : (
          <p className="feed-dialog-state">
            {direction === 'FOLLOWERS'
              ? 'No followers yet. Share your work to help more members find you.'
              : 'You are not following anyone yet. Explore the feed and follow members you like.'}
          </p>
        )}

        {result && result.totalPages > 1 && (
          <footer className="feed-follow-pagination">
            <button type="button" disabled={page === 0 || loading} onClick={() => setPage((current) => current - 1)}>Previous</button>
            <span>Page {page + 1} of {result.totalPages}</span>
            <button type="button" disabled={page + 1 >= result.totalPages || loading} onClick={() => setPage((current) => current + 1)}>Next</button>
          </footer>
        )}
      </section>
    </div>
  )
}
