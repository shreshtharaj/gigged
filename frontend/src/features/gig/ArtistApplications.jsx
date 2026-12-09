import { useEffect, useState } from 'react'
import { getArtistApplications, withdrawGigApplication } from './gigApi.js'
import { startApplicationConversation } from '../inquiry/inquiryApi.js'

export default function ArtistApplications({ accessToken, onOpenMessage = () => {} }) {
  const [applications, setApplications] = useState([])
  const [loading, setLoading] = useState(true)
  const [withdrawingId, setWithdrawingId] = useState(null)
  const [messagingId, setMessagingId] = useState(null)
  const [confirmId, setConfirmId] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    let active = true
    getArtistApplications(accessToken)
      .then((result) => { if (active) setApplications(result) })
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [accessToken])

  async function withdraw(application) {
    setWithdrawingId(application.id)
    setError('')
    setNotice('')
    try {
      await withdrawGigApplication(accessToken, application.gig.id, application.id)
      setApplications((current) => current.map((item) => item.id === application.id
        ? { ...item, status: 'WITHDRAWN' }
        : item))
      setConfirmId(null)
      setNotice(`Your application for ${application.gig.title} was withdrawn.`)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setWithdrawingId(null)
    }
  }

  async function messageHost(application) {
    setMessagingId(application.id)
    setError('')
    try {
      const conversation = await startApplicationConversation(accessToken, application.id)
      onOpenMessage(conversation.id)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setMessagingId(null)
    }
  }

  return (
    <section className="artist-applications" aria-labelledby="artist-applications-heading">
      <div className="workspace-heading-row">
        <div>
          <p className="eyebrow">YOUR OPPORTUNITIES</p>
          <h1 id="artist-applications-heading">My applications</h1>
        </div>
      </div>
      <p className="workspace-intro">Keep track of your applications, quotes, and host decisions.</p>
      {error && <p className="workspace-error" role="alert">{error}</p>}
      {notice && <p className="workspace-success" role="status">{notice}</p>}
      {loading ? <p className="workspace-state">Loading your applications...</p> : applications.length === 0 ? (
        <p className="workspace-state">You have not applied to any gigs yet.</p>
      ) : (
        <div className="artist-application-list">
          {applications.map((application) => (
            <article key={application.id} className="artist-application-card">
              <div className="artist-application-heading">
                <div>
                  <p className="eyebrow">{application.gig.category} · {application.gig.city}</p>
                  <h2>{application.gig.title}</h2>
                </div>
                <span className={`application-status status-${application.status.toLowerCase()}`}>{application.status}</span>
              </div>
              <dl>
                <div><dt>Event date</dt><dd>{application.gig.eventDate}</dd></div>
                <div><dt>Event type</dt><dd>{application.gig.eventType}</dd></div>
                {application.quotedPricePaise != null && (
                  <div><dt>Your quote</dt><dd>₹{(application.quotedPricePaise / 100).toLocaleString('en-IN')}</dd></div>
                )}
              </dl>
              {application.note && <p className="artist-application-note">{application.note}</p>}
              <p className="artist-application-date">Applied {new Date(application.createdAt).toLocaleDateString()}</p>
              <button
                type="button"
                className="secondary-button"
                disabled={messagingId === application.id}
                onClick={() => messageHost(application)}
              >
                {messagingId === application.id ? 'Opening message...' : 'Message host'}
              </button>
              {application.status === 'PENDING' && (
                confirmId === application.id ? (
                  <div className="application-confirmation" role="group" aria-label={`Confirm withdrawal for ${application.gig.title}`}>
                    <span>Withdraw this application?</span>
                    <button type="button" className="text-button" onClick={() => setConfirmId(null)}>Keep application</button>
                    <button type="button" className="secondary-button" disabled={withdrawingId === application.id} onClick={() => withdraw(application)}>
                      {withdrawingId === application.id ? 'Withdrawing...' : 'Confirm withdrawal'}
                    </button>
                  </div>
                ) : (
                  <button type="button" className="secondary-button" onClick={() => setConfirmId(application.id)}>Withdraw application</button>
                )
              )}
            </article>
          ))}
        </div>
      )}
    </section>
  )
}
