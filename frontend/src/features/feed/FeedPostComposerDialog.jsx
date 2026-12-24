import { useEffect, useRef, useState } from 'react'
import ImageEditor from '../../shared/components/ImageEditor.jsx'
import { createFeedPost } from './feedApi.js'
import { isValidMedia, mediaError } from './feedMedia.js'

const POST_IMAGE_RATIOS = [
  { label: 'Original', value: 'original' },
  { label: 'Square', value: 1 },
  { label: 'Portrait 4:5', value: 4 / 5 },
  { label: 'Landscape 16:9', value: 16 / 9 },
]

function localDateValue(date = new Date()) {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}

export default function FeedPostComposerDialog({ session, onClose, onCreated }) {
  const fileRef = useRef(null)
  const [content, setContent] = useState('')
  const [type, setType] = useState('UPDATE')
  const [eventDate, setEventDate] = useState('')
  const [media, setMedia] = useState(null)
  const [imageToEdit, setImageToEdit] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    function closeOnEscape(event) {
      if (event.key === 'Escape' && !busy) onClose()
    }
    window.addEventListener('keydown', closeOnEscape)
    return () => window.removeEventListener('keydown', closeOnEscape)
  }, [busy, onClose])

  function chooseMedia(event) {
    const file = event.target.files?.[0] || null
    event.target.value = ''
    setError('')
    if (!file) return
    if (file && !isValidMedia(file)) {
      setMedia(null)
      setImageToEdit(null)
      setError(mediaError(file))
      return
    }
    if (file.type.startsWith('image/')) {
      setMedia(null)
      setImageToEdit(file)
      return
    }
    setImageToEdit(null)
    setMedia(file)
  }

  function useEditedImage(file) {
    setMedia(file)
    setImageToEdit(null)
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const post = await createFeedPost(session.accessToken, {
        content: content.trim(),
        type,
        eventDate: type === 'EVENT' ? eventDate : null,
      }, media)
      onCreated(post)
      onClose()
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div
      className="feed-composer-dialog-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !busy) onClose()
      }}
    >
      <section className="feed-composer-dialog" role="dialog" aria-modal="true" aria-labelledby="feed-composer-title">
        <button type="button" className="feed-dialog-close" onClick={onClose} disabled={busy} aria-label="Close post composer">×</button>
        <p className="eyebrow">SHARE WITH YOUR COMMUNITY</p>
        <h2 id="feed-composer-title">Create a post</h2>
        <form className="feed-composer-dialog-form" onSubmit={submit}>
          <label>
            <span>Caption</span>
            <textarea
              value={content}
              onChange={(event) => setContent(event.target.value)}
              maxLength={2000}
              rows={4}
              required={!media || type === 'EVENT'}
              placeholder={session.user.role === 'HOST'
                ? 'Tell artists about your upcoming event, venue, or what you are looking for.'
                : 'Share a performance, rehearsal, new release, or collaboration update.'}
            />
          </label>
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
            ref={fileRef}
            className="feed-file-input"
            type="file"
            accept="image/jpeg,image/png,video/mp4,video/webm"
            onChange={chooseMedia}
            disabled={busy || Boolean(imageToEdit)}
            aria-label="Choose a photo or video"
          />
          <div className="feed-composer-dialog-media">
            <button type="button" className="secondary-button" onClick={() => fileRef.current?.click()} disabled={busy || Boolean(imageToEdit)}>
              <span aria-hidden="true">＋</span> Add photo or video
            </button>
            {media && (
              <span>
                {media.name}
                <button type="button" onClick={() => { setMedia(null); if (fileRef.current) fileRef.current.value = '' }} aria-label="Remove selected media">×</button>
              </span>
            )}
          </div>
          {imageToEdit && (
            <ImageEditor
              file={imageToEdit}
              busy={busy}
              onCancel={() => setImageToEdit(null)}
              onSave={useEditedImage}
              onError={setError}
              aspectRatios={POST_IMAGE_RATIOS}
              defaultAspectRatio="original"
              outputName="feed-photo.jpg"
              title="Crop and edit post photo"
            />
          )}
          <p className="feed-media-hint">JPEG/PNG up to 5 MB · MP4/WebM up to 25 MB</p>
          {error && <p className="feed-error" role="alert">{error}</p>}
          <button
            type="submit"
            className="primary-button"
            disabled={busy || Boolean(imageToEdit) || (!content.trim() && !media) || (type === 'EVENT' && (!content.trim() || !eventDate))}
          >
            {busy ? 'Sharing...' : 'Share post'}
          </button>
        </form>
      </section>
    </div>
  )
}
