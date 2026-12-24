import { useEffect, useRef, useState } from 'react'
import ImageEditor from '../../shared/components/ImageEditor.jsx'
import { createFeedStory, deleteFeedStory, getFeedStories, getFeedStoryMedia } from './feedApi.js'
import { isValidMedia, mediaError } from './feedMedia.js'

const IMAGE_STORY_DURATION_MS = 5000
const STORY_IMAGE_RATIOS = [
  { label: 'Story 9:16', value: 9 / 16 },
  { label: 'Original', value: 'original' },
  { label: 'Square', value: 1 },
]

function StoryAvatar({ imageUrl, name, className = '' }) {
  return (
    <span className={`feed-story-avatar ${className}`.trim()} aria-hidden="true">
      {imageUrl
        ? <img src={imageUrl} alt="" />
        : (name?.slice(0, 1).toUpperCase() || '?')}
    </span>
  )
}

function nextPosition(groups, position) {
  const group = groups[position.groupIndex]
  if (position.storyIndex + 1 < group.stories.length) {
    return { ...position, storyIndex: position.storyIndex + 1 }
  }
  if (position.groupIndex + 1 < groups.length) {
    return { groupIndex: position.groupIndex + 1, storyIndex: 0 }
  }
  return null
}

function previousPosition(groups, position) {
  if (position.storyIndex > 0) {
    return { ...position, storyIndex: position.storyIndex - 1 }
  }
  if (position.groupIndex > 0) {
    const groupIndex = position.groupIndex - 1
    return { groupIndex, storyIndex: groups[groupIndex].stories.length - 1 }
  }
  return position
}

function StoryViewer({ groups, initialGroupIndex, accessToken, onClose, onDeleted, onError }) {
  const [position, setPosition] = useState({ groupIndex: initialGroupIndex, storyIndex: 0 })
  const [mediaUrl, setMediaUrl] = useState('')
  const [mediaErrorText, setMediaErrorText] = useState('')
  const [muted, setMuted] = useState(true)
  const [busy, setBusy] = useState(false)
  const currentGroup = groups[position.groupIndex]
  const currentStory = currentGroup?.stories[position.storyIndex]

  useEffect(() => {
    if (!currentStory) return undefined
    let active = true
    let objectUrl = ''
    setMediaUrl('')
    setMediaErrorText('')
    getFeedStoryMedia(accessToken, currentStory.id)
      .then((blob) => {
        if (!active) return
        objectUrl = URL.createObjectURL(blob)
        setMediaUrl(objectUrl)
      })
      .catch((error) => {
        if (active) setMediaErrorText(error.message)
      })
    return () => {
      active = false
      if (objectUrl) URL.revokeObjectURL(objectUrl)
    }
  }, [accessToken, currentStory])

  useEffect(() => {
    function onKeyDown(event) {
      if (event.key === 'Escape') onClose()
      if (event.key === 'ArrowRight') moveNext()
      if (event.key === 'ArrowLeft') setPosition((current) => previousPosition(groups, current))
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  })

  useEffect(() => {
    if (!mediaUrl || !currentStory || currentStory.mediaType.startsWith('video/')) return undefined
    const timer = window.setTimeout(() => {
      const next = nextPosition(groups, position)
      if (next) setPosition(next)
      else onClose()
    }, IMAGE_STORY_DURATION_MS)
    return () => window.clearTimeout(timer)
  }, [currentStory, groups, mediaUrl, onClose, position])

  function moveNext() {
    const next = nextPosition(groups, position)
    if (next) setPosition(next)
    else onClose()
  }

  async function removeCurrentStory() {
    if (!currentGroup.mine || busy) return
    setBusy(true)
    try {
      await deleteFeedStory(accessToken, currentStory.id)
      onDeleted(currentStory.id)
    } catch (error) {
      onError(error.message)
    } finally {
      setBusy(false)
    }
  }

  if (!currentGroup || !currentStory) return null

  return (
    <div className="feed-story-viewer-backdrop" role="presentation" onMouseDown={(event) => {
      if (event.target === event.currentTarget) onClose()
    }}>
      <section className="feed-story-viewer" role="dialog" aria-modal="true" aria-label={`${currentGroup.authorName}'s story`}>
        <div className="feed-story-progress" aria-hidden="true">
          {currentGroup.stories.map((story, index) => (
            <span key={story.id} className={index < position.storyIndex ? 'complete' : index === position.storyIndex ? 'current' : ''}>
              {index === position.storyIndex && !currentStory.mediaType.startsWith('video/') && mediaUrl && (
                <i style={{ animationDuration: `${IMAGE_STORY_DURATION_MS}ms` }} />
              )}
            </span>
          ))}
        </div>
        <header className="feed-story-viewer-header">
          <StoryAvatar imageUrl={currentGroup.authorProfileImageUrl} name={currentGroup.authorName} />
          <div>
            <strong>{currentGroup.authorName}</strong>
            <time dateTime={currentStory.createdAt}>{new Date(currentStory.createdAt).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' })}</time>
          </div>
          {currentGroup.mine && <button type="button" onClick={removeCurrentStory} disabled={busy} aria-label="Delete this story">{busy ? '…' : 'Delete'}</button>}
          {currentStory.mediaType.startsWith('video/') && (
            <button type="button" onClick={() => setMuted((current) => !current)} aria-label={muted ? 'Unmute story video' : 'Mute story video'}>
              {muted ? 'Sound off' : 'Sound on'}
            </button>
          )}
          <button type="button" className="feed-story-close" onClick={onClose} aria-label="Close story">×</button>
        </header>
        <div className="feed-story-viewer-media">
          {mediaErrorText
            ? <p role="alert">{mediaErrorText}</p>
            : mediaUrl && (currentStory.mediaType.startsWith('video/')
              ? <video key={currentStory.id} src={mediaUrl} autoPlay playsInline muted={muted} onEnded={moveNext} onError={() => setMediaErrorText('This story video could not be played.')} />
              : <img key={currentStory.id} src={mediaUrl} alt={`Story by ${currentGroup.authorName}`} />)}
          <button type="button" className="feed-story-hitbox previous" onClick={() => setPosition((current) => previousPosition(groups, current))} aria-label="Previous story" />
          <button type="button" className="feed-story-hitbox next" onClick={moveNext} aria-label="Next story" />
        </div>
      </section>
    </div>
  )
}

export default function FeedStories({ session }) {
  const fileRef = useRef(null)
  const [groups, setGroups] = useState([])
  const [viewerGroupIndex, setViewerGroupIndex] = useState(null)
  const [imageToEdit, setImageToEdit] = useState(null)
  const [loading, setLoading] = useState(true)
  const [uploading, setUploading] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  async function refreshStories() {
    setGroups(await getFeedStories(session.accessToken))
  }

  useEffect(() => {
    let active = true
    function loadStories() {
      getFeedStories(session.accessToken)
        .then((result) => { if (active) setGroups(result) })
        .catch((requestError) => { if (active) setError(requestError.message) })
        .finally(() => { if (active) setLoading(false) })
    }
    loadStories()
    window.addEventListener('gigged:following-changed', loadStories)
    return () => {
      active = false
      window.removeEventListener('gigged:following-changed', loadStories)
    }
  }, [session.accessToken])

  useEffect(() => {
    if (!imageToEdit) return undefined
    function closeEditorOnEscape(event) {
      if (event.key === 'Escape' && !uploading) setImageToEdit(null)
    }
    window.addEventListener('keydown', closeEditorOnEscape)
    return () => window.removeEventListener('keydown', closeEditorOnEscape)
  }, [imageToEdit, uploading])

  const ownGroup = groups.find((group) => group.mine)
  const otherGroups = groups.filter((group) => !group.mine)

  async function publishStory(file) {
    setUploading(true)
    setError('')
    setNotice('')
    try {
      await createFeedStory(session.accessToken, file)
      setImageToEdit(null)
      await refreshStories()
      setNotice('Your story is live for 24 hours.')
    } finally {
      setUploading(false)
    }
  }

  async function addStory(event) {
    const file = event.target.files?.[0]
    if (!file) return
    event.target.value = ''
    setError('')
    setNotice('')
    if (!isValidMedia(file)) {
      setError(mediaError(file))
      return
    }
    if (file.type.startsWith('image/')) {
      setImageToEdit(file)
      return
    }
    try {
      await publishStory(file)
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  function handleStoryDeleted() {
    setViewerGroupIndex(null)
    refreshStories().catch((requestError) => setError(requestError.message))
  }

  return (
    <>
      <section className="feed-stories" aria-label="Stories from people you follow">
        <div className="feed-stories-list">
          <div className="feed-story-tile own">
            <button
              type="button"
              className="feed-story-open"
              onClick={() => {
                const index = groups.findIndex((group) => group.mine)
                if (index >= 0) setViewerGroupIndex(index)
                else fileRef.current?.click()
              }}
              aria-label={ownGroup ? 'View your story' : 'Add your story'}
            >
              <span className="feed-story-ring">
                <StoryAvatar imageUrl={session.user.profileImageUrl} name={session.user.name} />
              </span>
              <span className="feed-story-name">Your story</span>
            </button>
            <button type="button" className="feed-story-add" onClick={() => fileRef.current?.click()} disabled={uploading || Boolean(imageToEdit)} aria-label="Add a story">
              {uploading ? '…' : '+'}
            </button>
          </div>
          {otherGroups.map((group) => {
            const groupIndex = groups.findIndex((item) => item.authorId === group.authorId)
            return (
              <button
                type="button"
                className="feed-story-tile"
                key={group.authorId}
                onClick={() => setViewerGroupIndex(groupIndex)}
                aria-label={`View ${group.authorName}'s story`}
              >
                <span className="feed-story-ring">
                  <StoryAvatar imageUrl={group.authorProfileImageUrl} name={group.authorName} />
                </span>
                <span className="feed-story-name">{group.authorName}</span>
              </button>
            )
          })}
        </div>
        <input
          ref={fileRef}
          className="feed-file-input"
          type="file"
          accept="image/jpeg,image/png,video/mp4,video/webm"
          onChange={addStory}
          disabled={uploading || Boolean(imageToEdit)}
          aria-label="Choose a photo or video for your story"
        />
        {loading && <span className="feed-stories-status">Loading stories...</span>}
        {!loading && otherGroups.length === 0 && <span className="feed-stories-status">Follow members to see their stories here.</span>}
        {error && <p className="feed-stories-message" role="alert">{error}</p>}
        {notice && <p className="feed-stories-message success" role="status">{notice}</p>}
      </section>
      {viewerGroupIndex !== null && groups[viewerGroupIndex] && (
        <StoryViewer
          groups={groups}
          initialGroupIndex={viewerGroupIndex}
          accessToken={session.accessToken}
          onClose={() => setViewerGroupIndex(null)}
          onDeleted={handleStoryDeleted}
          onError={setError}
        />
      )}
      {imageToEdit && (
        <div className="feed-composer-dialog-backdrop">
          <section className="feed-composer-dialog image-editor-dialog" role="dialog" aria-modal="true" aria-label="Edit story photo">
            <ImageEditor
              file={imageToEdit}
              busy={uploading}
              onCancel={() => setImageToEdit(null)}
              onSave={publishStory}
              onError={setError}
              errorMessage={error}
              aspectRatios={STORY_IMAGE_RATIOS}
              defaultAspectRatio={9 / 16}
              outputName="story-photo.jpg"
              title="Crop and edit story photo"
            />
          </section>
        </div>
      )}
    </>
  )
}
