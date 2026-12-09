import { useEffect, useState } from 'react'
import { searchArtists } from '../artist/artistApi.js'
import { getMyGigs } from '../gig/gigApi.js'
import { getInquiries, getInquiryMessages, sendInquiryMessage, startInquiry } from './inquiryApi.js'
import './inquiry.css'

export default function InquiryInbox({ accessToken, role, currentUserId }) {
  const [conversations, setConversations] = useState([])
  const [selectedId, setSelectedId] = useState(null)
  const [messages, setMessages] = useState([])
  const [draft, setDraft] = useState('')
  const [start, setStart] = useState({ artistProfileId: '', gigId: '', firstMessage: '' })
  const [artists, setArtists] = useState([])
  const [gigs, setGigs] = useState([])
  const [error, setError] = useState('')

  async function load() {
    const result = await getInquiries(accessToken)
    setConversations(result.content)
    setSelectedId((current) => current || result.content[0]?.id || null)
  }

  useEffect(() => { load().catch((requestError) => setError(requestError.message)) }, [accessToken])

  useEffect(() => {
    if (role !== 'HOST') return
    searchArtists({}, 0, 50)
      .then((result) => setArtists(result.content))
      .catch((requestError) => setError(requestError.message))
    getMyGigs(accessToken)
      .then(setGigs)
      .catch((requestError) => setError(requestError.message))
  }, [accessToken, role])

  useEffect(() => {
    if (!selectedId) {
      setMessages([])
      return
    }
    getInquiryMessages(accessToken, selectedId)
      .then((result) => setMessages(result.content))
      .catch((requestError) => setError(requestError.message))
  }, [accessToken, selectedId])

  useEffect(() => {
    if (!selectedId) return undefined
    let active = true
    const intervalId = window.setInterval(() => {
      Promise.all([
        getInquiries(accessToken),
        getInquiryMessages(accessToken, selectedId),
      ])
        .then(([conversationPage, messagePage]) => {
          if (!active) return
          setConversations(conversationPage.content)
          setMessages(messagePage.content)
        })
        .catch((requestError) => { if (active) setError(requestError.message) })
    }, 15000)
    return () => {
      active = false
      window.clearInterval(intervalId)
    }
  }, [accessToken, selectedId])

  async function submitStart(event) {
    event.preventDefault()
    setError('')
    try {
      const conversation = await startInquiry(
        accessToken,
        start.artistProfileId,
        start.gigId || null,
        start.firstMessage,
      )
      setStart({ artistProfileId: '', gigId: '', firstMessage: '' })
      await load()
      setSelectedId(conversation.id)
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  async function submitMessage(event) {
    event.preventDefault()
    if (!draft.trim() || !selectedId) return
    setError('')
    try {
      const message = await sendInquiryMessage(accessToken, selectedId, draft.trim())
      setMessages((current) => current.some((item) => item.id === message.id) ? current : [...current, message])
      setDraft('')
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  const selected = conversations.find((conversation) => conversation.id === selectedId)

  return (
    <section className="inquiry-inbox">
      <div className="workspace-section-heading">
        <div>
          <p className="eyebrow">PRIVATE INQUIRIES</p>
          <h2>Host and artist messages</h2>
        </div>
      </div>
      {role === 'HOST' && (
        <form className="inquiry-start" onSubmit={submitStart}>
          <label>
            <span>Choose an artist</span>
            <select value={start.artistProfileId} onChange={(event) => setStart((current) => ({ ...current, artistProfileId: event.target.value }))} required>
              <option value="">Select an artist</option>
              {artists.map((artist) => <option key={artist.id} value={artist.id}>{artist.displayName} · {artist.city}</option>)}
            </select>
          </label>
          <label>
            <span>Link a gig <small>(optional)</small></span>
            <select value={start.gigId} onChange={(event) => setStart((current) => ({ ...current, gigId: event.target.value }))}>
              <option value="">No specific gig</option>
              {gigs.filter((gig) => gig.status === 'OPEN').map((gig) => <option key={gig.id} value={gig.id}>{gig.title} · {gig.eventDate}</option>)}
            </select>
          </label>
          <textarea value={start.firstMessage} onChange={(event) => setStart((current) => ({ ...current, firstMessage: event.target.value }))} placeholder="Write an inquiry" maxLength={2000} required />
          <button type="submit" className="primary-button">Start inquiry</button>
        </form>
      )}
      {error && <p className="workspace-error" role="alert">{error}</p>}
      <div className="inquiry-layout">
        <aside>
          {conversations.map((conversation) => (
            <button key={conversation.id} type="button" className={conversation.id === selectedId ? 'selected' : ''} onClick={() => setSelectedId(conversation.id)}>
              <strong>{role === 'HOST' ? conversation.artistDisplayName : conversation.hostName}</strong>
              <small>{conversation.gigTitle || 'Direct inquiry'}</small>
            </button>
          ))}
          {conversations.length === 0 && <p className="workspace-state">No inquiries yet.</p>}
        </aside>
        <div className="inquiry-thread">
          {selected ? (
            <>
              <header>
                <strong>{role === 'HOST' ? selected.artistDisplayName : selected.hostName}</strong>
                {selected.gigTitle && <span>{selected.gigTitle}</span>}
              </header>
              <div className="inquiry-history">
                {messages.map((message) => {
                  const sent = message.senderId === currentUserId
                  return (
                    <article key={message.id} className={sent ? 'sent' : 'received'}>
                      <span className="inquiry-message-sender">{sent ? 'You' : message.senderName}</span>
                      <p>{message.body}</p>
                      <time dateTime={message.sentAt}>{new Date(message.sentAt).toLocaleString()}</time>
                    </article>
                  )
                })}
              </div>
              <form onSubmit={submitMessage}>
                <textarea value={draft} onChange={(event) => setDraft(event.target.value)} maxLength={2000} placeholder="Write a reply..." />
                <button type="submit" className="primary-button" disabled={!draft.trim()}>Send</button>
              </form>
            </>
          ) : (
            <p className="workspace-state">Select an inquiry.</p>
          )}
        </div>
      </div>
    </section>
  )
}
