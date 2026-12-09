import { useCallback, useEffect, useRef, useState } from 'react'
import { searchArtists } from '../artist/artistApi.js'
import { getMyGigs } from '../gig/gigApi.js'
import {
  getInquiries,
  getInquiryMessages,
  sendInquiryMessage,
  startInquiry,
} from '../inquiry/inquiryApi.js'
import {
  getArtistConversations,
  getConversationMessages,
  sendConversationMessage,
} from '../artist/artistApi.js'
import './messages.css'

function normalizeInquiry(conversation, role) {
  return {
    ...conversation,
    type: 'INQUIRY',
    key: `INQUIRY:${conversation.id}`,
    peerName: role === 'HOST' ? conversation.artistDisplayName : conversation.hostName,
    peerImageUrl: role === 'HOST'
      ? conversation.artistProfileImageUrl
      : conversation.hostProfileImageUrl,
    context: conversation.applicationId
      ? `Application · ${conversation.gigTitle || 'Gig'}`
      : conversation.gigTitle || 'Direct message',
  }
}

function normalizeCollaboration(conversation) {
  const purposeLabels = {
    BAND_FORMATION: 'Band or group',
    ONE_OFF_EVENT: 'One-off event',
    SHORT_NOTICE_FILL_IN: 'Short-notice fill-in',
  }
  return {
    ...conversation,
    type: 'COLLABORATION',
    key: `COLLABORATION:${conversation.id}`,
    peerName: conversation.participantDisplayName,
    peerImageUrl: conversation.participantProfileImageUrl,
    context: `${purposeLabels[conversation.purpose] || 'Collaboration'}${conversation.city ? ` · ${conversation.city}` : ''}`,
  }
}

export default function MessageCenter({
  accessToken,
  currentUserId,
  role,
  initialConversationId = null,
  initialConversationType = 'INQUIRY',
  initialConversationRequest = 0,
}) {
  const [conversations, setConversations] = useState([])
  const [selected, setSelected] = useState(null)
  const [messages, setMessages] = useState([])
  const [draft, setDraft] = useState('')
  const [artists, setArtists] = useState([])
  const [gigs, setGigs] = useState([])
  const [newMessageOpen, setNewMessageOpen] = useState(false)
  const [start, setStart] = useState({ artistProfileId: '', gigId: '', firstMessage: '' })
  const [loadingList, setLoadingList] = useState(true)
  const [loadingMessages, setLoadingMessages] = useState(false)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState('')
  const lastOpenedRequest = useRef(null)

  const loadConversations = useCallback(async () => {
    const inquiryPage = await getInquiries(accessToken)
    const items = inquiryPage.content.map((conversation) => normalizeInquiry(conversation, role))
    if (role === 'ARTIST') {
      const collaborationPage = await getArtistConversations(accessToken)
      items.push(...collaborationPage.content.map(normalizeCollaboration))
    }
    items.sort((left, right) => Date.parse(right.updatedAt) - Date.parse(left.updatedAt))
    setConversations(items)
    setSelected((current) => {
      if (current && items.some((item) => item.key === `${current.type}:${current.id}`)) return current
      return items[0] ? { id: items[0].id, type: items[0].type } : null
    })
  }, [accessToken, role])

  useEffect(() => {
    let active = true
    setLoadingList(true)
    setError('')
    loadConversations()
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoadingList(false) })
    return () => { active = false }
  }, [loadConversations])

  useEffect(() => {
    if (!initialConversationId) return undefined
    let active = true
    loadConversations()
      .catch((requestError) => { if (active) setError(requestError.message) })
    return () => { active = false }
  }, [initialConversationId, initialConversationRequest, initialConversationType, loadConversations])

  useEffect(() => {
    if (!initialConversationId) return
    const requestKey = `${initialConversationRequest}:${initialConversationType}:${initialConversationId}`
    if (lastOpenedRequest.current === requestKey) return
    const targetKey = `${initialConversationType}:${initialConversationId}`
    if (conversations.some((conversation) => conversation.key === targetKey)) {
      lastOpenedRequest.current = requestKey
      setSelected({ id: initialConversationId, type: initialConversationType })
    }
  }, [conversations, initialConversationId, initialConversationRequest, initialConversationType])

  useEffect(() => {
    if (role !== 'HOST') return undefined
    let active = true
    Promise.all([searchArtists({}, 0, 50), getMyGigs(accessToken)])
      .then(([artistPage, hostGigs]) => {
        if (!active) return
        setArtists(artistPage.content)
        setGigs(hostGigs)
      })
      .catch((requestError) => { if (active) setError(requestError.message) })
    return () => { active = false }
  }, [accessToken, role])

  const loadMessages = useCallback(async (conversation) => {
    if (!conversation) return []
    const result = conversation.type === 'INQUIRY'
      ? await getInquiryMessages(accessToken, conversation.id)
      : await getConversationMessages(accessToken, conversation.id)
    return result.content
  }, [accessToken])

  useEffect(() => {
    const conversation = conversations.find((item) => item.key === `${selected?.type}:${selected?.id}`)
    if (!conversation) {
      setMessages([])
      return undefined
    }
    let active = true
    setLoadingMessages(true)
    loadMessages(conversation)
      .then((result) => { if (active) setMessages(result) })
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoadingMessages(false) })
    return () => { active = false }
  }, [conversations, loadMessages, selected])

  useEffect(() => {
    let active = true
    const intervalId = window.setInterval(() => {
      const conversation = conversations.find((item) => item.key === `${selected?.type}:${selected?.id}`)
      Promise.all([loadConversations(), loadMessages(conversation)])
        .then(([, latestMessages]) => {
          if (active && conversation && selected?.id === conversation.id && selected?.type === conversation.type) {
            setMessages(latestMessages)
          }
        })
        .catch((requestError) => { if (active) setError(requestError.message) })
    }, 15000)
    return () => {
      active = false
      window.clearInterval(intervalId)
    }
  }, [conversations, loadConversations, loadMessages, selected])

  async function submitStart(event) {
    event.preventDefault()
    setError('')
    setSending(true)
    try {
      const conversation = await startInquiry(
        accessToken,
        start.artistProfileId,
        start.gigId || null,
        start.firstMessage,
      )
      setStart({ artistProfileId: '', gigId: '', firstMessage: '' })
      setNewMessageOpen(false)
      await loadConversations()
      setSelected({ id: conversation.id, type: 'INQUIRY' })
      setMessages(await loadMessages({ id: conversation.id, type: 'INQUIRY' }))
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSending(false)
    }
  }

  async function submitMessage(event) {
    event.preventDefault()
    const body = draft.trim()
    if (!body || !selected) return
    setError('')
    setSending(true)
    try {
      const message = selected.type === 'INQUIRY'
        ? await sendInquiryMessage(accessToken, selected.id, body)
        : await sendConversationMessage(accessToken, selected.id, body)
      setMessages((current) => current.some((item) => item.id === message.id) ? current : [...current, message])
      setDraft('')
      await loadConversations()
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSending(false)
    }
  }

  const selectedConversation = conversations.find((item) => item.key === `${selected?.type}:${selected?.id}`)

  return (
    <section className="message-center" aria-labelledby="message-center-heading">
      <header className="message-center-heading">
        <div>
          <p className="eyebrow">YOUR INBOX</p>
          <h1 id="message-center-heading">Messages</h1>
          <p>Gig, application, and collaboration conversations in one place.</p>
        </div>
        {role === 'HOST' && (
          <button type="button" className="primary-button" onClick={() => setNewMessageOpen((current) => !current)}>
            {newMessageOpen ? 'Close' : 'New message'}
          </button>
        )}
      </header>

      {newMessageOpen && role === 'HOST' && (
        <form className="message-center-start" onSubmit={submitStart}>
          <label>
            <span>Artist</span>
            <select
              value={start.artistProfileId}
              onChange={(event) => setStart((current) => ({ ...current, artistProfileId: event.target.value }))}
              required
            >
              <option value="">Choose an artist</option>
              {artists.map((artist) => <option key={artist.id} value={artist.id}>{artist.displayName} · {artist.city}</option>)}
            </select>
          </label>
          <label>
            <span>Related gig <small>(optional)</small></span>
            <select
              value={start.gigId}
              onChange={(event) => setStart((current) => ({ ...current, gigId: event.target.value }))}
            >
              <option value="">No specific gig</option>
              {gigs.filter((gig) => gig.status === 'OPEN').map((gig) => <option key={gig.id} value={gig.id}>{gig.title} · {gig.eventDate}</option>)}
            </select>
          </label>
          <label className="message-center-start-full">
            <span>Message</span>
            <textarea
              value={start.firstMessage}
              onChange={(event) => setStart((current) => ({ ...current, firstMessage: event.target.value }))}
              placeholder="Introduce yourself and share what you have in mind."
              maxLength={2000}
              required
            />
          </label>
          <button type="submit" className="primary-button" disabled={sending || !start.firstMessage.trim()}>
            {sending ? 'Sending...' : 'Start conversation'}
          </button>
        </form>
      )}

      {error && <p className="workspace-error" role="alert">{error}</p>}
      <div className="message-center-layout">
        <aside className="message-center-list" aria-label="Message conversations">
          <div className="message-center-list-heading"><span>Inbox</span><span>{conversations.length}</span></div>
          {loadingList ? <p className="workspace-state">Loading messages...</p> : conversations.length === 0 ? (
            <p className="message-center-empty">No conversations yet. Message an applicant or start a conversation.</p>
          ) : conversations.map((conversation) => (
            <button
              key={conversation.key}
              type="button"
              className={`message-center-list-item ${selectedConversation?.key === conversation.key ? 'selected' : ''}`}
              onClick={() => { setSelected({ id: conversation.id, type: conversation.type }); setDraft('') }}
            >
              <span className="message-center-avatar" aria-hidden="true">
                {conversation.peerImageUrl
                  ? <img src={conversation.peerImageUrl} alt="" />
                  : conversation.peerName?.slice(0, 1).toUpperCase()}
              </span>
              <span className="message-center-list-copy">
                <strong>{conversation.peerName}</strong>
                <small>{conversation.context}</small>
              </span>
              {role === 'ARTIST' && <span className="message-center-type">{conversation.type === 'INQUIRY' ? 'Gig' : 'Artist'}</span>}
            </button>
          ))}
        </aside>

        <section className="message-center-thread" aria-label="Selected conversation">
          {!selectedConversation ? (
            <div className="message-center-placeholder">
              <p>{role === 'ARTIST' ? 'Open a conversation from an application or collaborator profile.' : 'Select a conversation or message an applicant.'}</p>
            </div>
          ) : (
            <>
              <header className="message-center-thread-heading">
                <span className="message-center-avatar large" aria-hidden="true">
                  {selectedConversation.peerImageUrl
                    ? <img src={selectedConversation.peerImageUrl} alt="" />
                    : selectedConversation.peerName?.slice(0, 1).toUpperCase()}
                </span>
                <div>
                  <h2>{selectedConversation.peerName}</h2>
                  <p>{selectedConversation.context}</p>
                </div>
              </header>
              <div className="message-center-history" aria-live="polite">
                {loadingMessages ? <p className="workspace-state">Loading messages...</p> : messages.map((message) => {
                  const sent = message.senderId === currentUserId
                  return (
                    <article key={message.id} className={`message-center-bubble ${sent ? 'sent' : 'received'}`}>
                      <span>{sent ? 'You' : message.senderName}</span>
                      <p>{message.body}</p>
                      <time dateTime={message.sentAt}>{new Date(message.sentAt).toLocaleString()}</time>
                    </article>
                  )
                })}
              </div>
              <form className="message-center-composer" onSubmit={submitMessage}>
                <label className="visually-hidden" htmlFor="message-center-draft">Write a message</label>
                <textarea
                  id="message-center-draft"
                  value={draft}
                  onChange={(event) => setDraft(event.target.value)}
                  maxLength={2000}
                  rows={2}
                  placeholder="Write a message..."
                />
                <button className="primary-button" type="submit" disabled={sending || !draft.trim()}>
                  {sending ? 'Sending...' : 'Send'}
                </button>
              </form>
            </>
          )}
        </section>
      </div>
    </section>
  )
}
