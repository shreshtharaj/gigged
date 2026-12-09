import { useEffect, useState } from 'react'
import { getArtistConversations, getConversationMessages, sendConversationMessage } from '../artistApi.js'

const purposeLabels = {
  BAND_FORMATION: 'Band or group',
  ONE_OFF_EVENT: 'One-off event',
  SHORT_NOTICE_FILL_IN: 'Short-notice fill-in',
}

export default function ArtistConversations({ accessToken, currentUserId, initialConversationId = null }) {
  const [conversations, setConversations] = useState([])
  const [selectedId, setSelectedId] = useState(initialConversationId)
  const [messages, setMessages] = useState([])
  const [draft, setDraft] = useState('')
  const [loadingList, setLoadingList] = useState(true)
  const [loadingMessages, setLoadingMessages] = useState(false)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (initialConversationId) setSelectedId(initialConversationId)
  }, [initialConversationId])

  useEffect(() => {
    let active = true
    setLoadingList(true)
    getArtistConversations(accessToken)
      .then((result) => {
        if (!active) return
        setConversations(result.content)
        setSelectedId((current) => current || result.content[0]?.id || null)
      })
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoadingList(false) })
    return () => { active = false }
  }, [accessToken])

  useEffect(() => {
    if (!selectedId) {
      setMessages([])
      return undefined
    }
    let active = true
    setLoadingMessages(true)
    setError('')
    getConversationMessages(accessToken, selectedId)
      .then((result) => { if (active) setMessages(result.content) })
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoadingMessages(false) })
    return () => { active = false }
  }, [accessToken, selectedId])

  useEffect(() => {
    if (!selectedId) return undefined
    let active = true
    const intervalId = window.setInterval(() => {
      Promise.all([
        getArtistConversations(accessToken),
        getConversationMessages(accessToken, selectedId),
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

  async function submit(event) {
    event.preventDefault()
    const body = draft.trim()
    if (!body || !selectedId) return
    setSending(true)
    setError('')
    try {
      const message = await sendConversationMessage(accessToken, selectedId, body)
      setMessages((current) => current.some((item) => item.id === message.id) ? current : [...current, message])
      setDraft('')
      setConversations((current) => current
        .map((conversation) => conversation.id === selectedId
          ? { ...conversation, updatedAt: message.sentAt }
          : conversation)
        .sort((left, right) => Date.parse(right.updatedAt) - Date.parse(left.updatedAt)))
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSending(false)
    }
  }

  const selectedConversation = conversations.find((conversation) => conversation.id === selectedId)

  return (
    <section className="conversation-workspace" aria-labelledby="messages-heading">
      <header className="workspace-heading-row conversation-heading">
        <div>
          <p className="eyebrow">DIRECT CONTACT</p>
          <h1 id="messages-heading">Artist conversations</h1>
        </div>
      </header>
      <div className="conversation-layout">
        <aside className="conversation-list" aria-label="Conversations">
          <div className="conversation-list-heading"><span>Inbox</span><span>{conversations.length}</span></div>
          {loadingList ? <p className="workspace-state">Loading inbox...</p> : conversations.length === 0 ? (
            <p className="conversation-empty">No conversations yet.</p>
          ) : conversations.map((conversation) => (
            <button
              key={conversation.id}
              type="button"
              className={`conversation-list-item ${selectedId === conversation.id ? 'selected' : ''}`}
              onClick={() => setSelectedId(conversation.id)}
            >
              <span className="conversation-avatar" aria-hidden="true">{conversation.participantDisplayName.slice(0, 1).toUpperCase()}</span>
              <span className="conversation-list-copy">
                <strong>{conversation.participantDisplayName}</strong>
                <small>{purposeLabels[conversation.purpose] || 'Collaboration'}{conversation.city ? ` · ${conversation.city}` : ''}</small>
              </span>
            </button>
          ))}
        </aside>

        <section className="conversation-thread" aria-label="Message thread">
          {!selectedConversation ? (
            <div className="thread-placeholder"><p>Select an artist conversation.</p></div>
          ) : (
            <>
              <header className="thread-header">
                <div className="conversation-avatar large" aria-hidden="true">{selectedConversation.participantDisplayName.slice(0, 1).toUpperCase()}</div>
                <div>
                  <h2>{selectedConversation.participantDisplayName}</h2>
                  <p>{purposeLabels[selectedConversation.purpose] || 'Collaboration'}{selectedConversation.city ? ` · ${selectedConversation.city}` : ''}</p>
                </div>
              </header>
              {error && <p className="workspace-error thread-error" role="alert">{error}</p>}
              <div className="message-history">
                {loadingMessages ? <p className="workspace-state">Loading messages...</p> : messages.map((message) => {
                  const sent = message.senderId === currentUserId
                  return (
                    <article key={message.id} className={`message-bubble ${sent ? 'sent' : 'received'}`}>
                      <span className="message-sender">{sent ? 'You' : message.senderName}</span>
                      <p>{message.body}</p>
                      <time dateTime={message.sentAt}>{new Date(message.sentAt).toLocaleString()}</time>
                    </article>
                  )
                })}
              </div>
              <form className="message-composer" onSubmit={submit}>
                <label className="visually-hidden" htmlFor="artist-message-draft">Write a message</label>
                <textarea id="artist-message-draft" value={draft} onChange={(event) => setDraft(event.target.value)} maxLength={2000} rows={2} placeholder="Write a message..." />
                <button className="primary-button" type="submit" disabled={sending || draft.trim().length === 0}>{sending ? 'Sending...' : 'Send'}</button>
              </form>
            </>
          )}
        </section>
      </div>
    </section>
  )
}