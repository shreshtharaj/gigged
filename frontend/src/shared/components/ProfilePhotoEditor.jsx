import { useEffect, useRef, useState } from 'react'
import './profile-photo-editor.css'

const PREVIEW_SIZE = 280
const OUTPUT_SIZE = 1200
const MAX_IMAGE_DIMENSION = 6000
const MAX_IMAGE_PIXELS = 16_000_000
const MAX_OUTPUT_FILE_SIZE = 5 * 1024 * 1024

function getFitScale(width, height, rotation, size) {
  const radians = (rotation * Math.PI) / 180
  const rotatedWidth = Math.abs(width * Math.cos(radians)) + Math.abs(height * Math.sin(radians))
  const rotatedHeight = Math.abs(width * Math.sin(radians)) + Math.abs(height * Math.cos(radians))
  return Math.max(size / rotatedWidth, size / rotatedHeight)
}

function getOffsetLimits(width, height, rotation, zoom, size) {
  const radians = (rotation * Math.PI) / 180
  const scale = getFitScale(width, height, rotation, size) * zoom
  return {
    x: Math.max(0, (width * Math.abs(Math.cos(radians)) + height * Math.abs(Math.sin(radians))) * scale / 2 - size / 2),
    y: Math.max(0, (width * Math.abs(Math.sin(radians)) + height * Math.abs(Math.cos(radians))) * scale / 2 - size / 2),
  }
}

function limitOffset(offset, limits) {
  return {
    x: Math.max(-limits.x, Math.min(limits.x, offset.x)),
    y: Math.max(-limits.y, Math.min(limits.y, offset.y)),
  }
}

export default function ProfilePhotoEditor({ file, busy, onCancel, onSave, onError }) {
  const stageRef = useRef(null)
  const dragRef = useRef(null)
  const [source, setSource] = useState(null)
  const [loadError, setLoadError] = useState('')
  const [exporting, setExporting] = useState(false)
  const [stageSize, setStageSize] = useState(PREVIEW_SIZE)
  const [zoom, setZoom] = useState(1)
  const [rotation, setRotation] = useState(0)
  const [flipped, setFlipped] = useState(false)
  const [brightness, setBrightness] = useState(100)
  const [offset, setOffset] = useState({ x: 0, y: 0 })

  useEffect(() => {
    let active = true
    setSource(null)
    setLoadError('')
    setZoom(1)
    setRotation(0)
    setFlipped(false)
    setBrightness(100)
    setOffset({ x: 0, y: 0 })
    const url = URL.createObjectURL(file)
    const image = new Image()
    image.src = url
    image.decode()
      .then(() => {
        if (!active) return
        if (image.naturalWidth < 1
          || image.naturalHeight < 1) {
          setLoadError('This image could not be opened. Choose a valid JPEG or PNG file.')
          return
        }
        if (image.naturalWidth > MAX_IMAGE_DIMENSION
          || image.naturalHeight > MAX_IMAGE_DIMENSION
          || image.naturalWidth * image.naturalHeight > MAX_IMAGE_PIXELS) {
          setLoadError('This image is too large. Choose an image no larger than 6000 × 6000 pixels or 16 megapixels.')
          return
        }
        setSource({ url, width: image.naturalWidth, height: image.naturalHeight })
      })
      .catch(() => {
        if (active) setLoadError('This image could not be opened. Choose a valid JPEG or PNG file.')
      })

    return () => {
      active = false
      URL.revokeObjectURL(url)
    }
  }, [file])

  useEffect(() => {
    const stage = stageRef.current
    if (!stage) return undefined
    const observer = new ResizeObserver(() => setStageSize(stage.clientWidth || PREVIEW_SIZE))
    observer.observe(stage)
    return () => observer.disconnect()
  }, [])

  const previewSize = stageSize
  const fitScale = source
    ? getFitScale(source.width, source.height, rotation, previewSize) * zoom
    : 1
  const imageStyle = source ? {
    width: source.width * fitScale,
    height: source.height * fitScale,
    left: `calc(50% + ${offset.x}px)`,
    top: `calc(50% + ${offset.y}px)`,
    filter: `brightness(${brightness}%)`,
    transform: `translate(-50%, -50%) rotate(${rotation}deg) scaleX(${flipped ? -1 : 1})`,
  } : undefined

  function updateZoom(value) {
    const nextZoom = Number(value)
    setZoom(nextZoom)
    if (!source) return
    const size = stageRef.current?.clientWidth || PREVIEW_SIZE
    setOffset((current) => limitOffset(
      current,
      getOffsetLimits(source.width, source.height, rotation, nextZoom, size),
    ))
  }

  function rotateImage(amount) {
    const nextRotation = (rotation + amount + 360) % 360
    setRotation(nextRotation)
    if (!source) return
    const size = stageRef.current?.clientWidth || PREVIEW_SIZE
    setOffset((current) => limitOffset(
      current,
      getOffsetLimits(source.width, source.height, nextRotation, zoom, size),
    ))
  }

  function startDrag(event) {
    if (!source || busy || exporting) return
    event.preventDefault()
    event.currentTarget.setPointerCapture(event.pointerId)
    dragRef.current = {
      pointerId: event.pointerId,
      x: event.clientX,
      y: event.clientY,
      offset,
    }
  }

  function moveImage(event) {
    const drag = dragRef.current
    if (!drag || drag.pointerId !== event.pointerId || !source) return
    const size = stageRef.current?.clientWidth || PREVIEW_SIZE
    setOffset(limitOffset({
      x: drag.offset.x + event.clientX - drag.x,
      y: drag.offset.y + event.clientY - drag.y,
    }, getOffsetLimits(source.width, source.height, rotation, zoom, size)))
  }

  function moveWithKeyboard(event) {
    const movements = {
      ArrowLeft: { x: -10, y: 0 },
      ArrowRight: { x: 10, y: 0 },
      ArrowUp: { x: 0, y: -10 },
      ArrowDown: { x: 0, y: 10 },
    }
    const movement = movements[event.key]
    if (!movement || !source || busy || exporting) return
    event.preventDefault()
    const size = stageRef.current?.clientWidth || PREVIEW_SIZE
    setOffset((current) => limitOffset({
      x: current.x + movement.x,
      y: current.y + movement.y,
    }, getOffsetLimits(source.width, source.height, rotation, zoom, size)))
  }

  function stopDrag(event) {
    dragRef.current = null
    if (event.currentTarget.hasPointerCapture(event.pointerId)) {
      event.currentTarget.releasePointerCapture(event.pointerId)
    }
  }

  function resetEdits() {
    setZoom(1)
    setRotation(0)
    setFlipped(false)
    setBrightness(100)
    setOffset({ x: 0, y: 0 })
  }

  async function saveCrop() {
    if (!source || busy || exporting) return
    setExporting(true)
    try {
      const image = new Image()
      image.src = source.url
      await image.decode()

      const canvas = document.createElement('canvas')
      canvas.width = OUTPUT_SIZE
      canvas.height = OUTPUT_SIZE
      const context = canvas.getContext('2d')
      if (!context) throw new Error('Image editing is not available in this browser.')

      const size = stageRef.current?.clientWidth || PREVIEW_SIZE
      const scale = OUTPUT_SIZE / size
      const imageScale = getFitScale(source.width, source.height, rotation, size) * zoom
      context.fillStyle = '#ffffff'
      context.fillRect(0, 0, OUTPUT_SIZE, OUTPUT_SIZE)
      context.filter = `brightness(${brightness}%)`
      context.translate((size / 2 + offset.x) * scale, (size / 2 + offset.y) * scale)
      context.rotate((rotation * Math.PI) / 180)
      if (flipped) context.scale(-1, 1)
      context.drawImage(
        image,
        -(source.width * imageScale * scale) / 2,
        -(source.height * imageScale * scale) / 2,
        source.width * imageScale * scale,
        source.height * imageScale * scale,
      )

      let blob = null
      for (const quality of [0.92, 0.84, 0.76]) {
        blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', quality))
        if (!blob) throw new Error('The edited image could not be prepared. Please try again.')
        if (blob.size <= MAX_OUTPUT_FILE_SIZE) break
      }
      if (!blob || blob.size > MAX_OUTPUT_FILE_SIZE) {
        throw new Error('The edited image is too large to upload. Reduce the image details or choose a different photo.')
      }
      await onSave(new File([blob], 'profile-photo.jpg', { type: 'image/jpeg' }))
    } catch (error) {
      onError(error.message || 'The edited image could not be prepared. Please try again.')
    } finally {
      setExporting(false)
    }
  }

  const controlsDisabled = busy || exporting || !source

  return (
    <section className="profile-photo-editor" aria-label="Edit profile photo">
      <h3>Crop and edit photo</h3>
      {loadError ? (
        <p className="profile-photo-editor-error" role="alert">{loadError}</p>
      ) : (
        <>
          <p className="profile-photo-editor-hint">Drag the image to position it inside the square crop.</p>
          <div
            className="profile-photo-crop-stage"
            ref={stageRef}
            onPointerDown={startDrag}
            onPointerMove={moveImage}
            onPointerUp={stopDrag}
            onPointerCancel={stopDrag}
            onKeyDown={moveWithKeyboard}
            role="group"
            tabIndex={0}
            aria-label="Square crop preview. Drag to reposition, or focus and use arrow keys."
          >
            {source
              ? <img src={source.url} alt="Profile photo crop preview" style={imageStyle} draggable="false" />
              : <span className="profile-photo-loading">Preparing preview...</span>}
          </div>
          <div className="profile-photo-editor-controls">
            <label className="profile-photo-slider">
              <span>Zoom</span>
              <input
                type="range"
                min="1"
                max="3"
                step="0.01"
                value={zoom}
                onChange={(event) => updateZoom(event.target.value)}
                disabled={controlsDisabled}
              />
            </label>
            <label className="profile-photo-slider">
              <span>Brightness</span>
              <input
                type="range"
                min="60"
                max="140"
                step="1"
                value={brightness}
                onChange={(event) => setBrightness(Number(event.target.value))}
                disabled={controlsDisabled}
              />
            </label>
          </div>
          <div className="profile-photo-editor-actions">
            <button type="button" className="secondary-button" onClick={() => rotateImage(-90)} disabled={controlsDisabled}>Rotate left</button>
            <button type="button" className="secondary-button" onClick={() => rotateImage(90)} disabled={controlsDisabled}>Rotate right</button>
            <button
              type="button"
              className="secondary-button"
              onClick={() => setFlipped((value) => !value)}
              disabled={controlsDisabled}
              aria-pressed={flipped}
            >
              Flip horizontal
            </button>
            <button type="button" className="secondary-button" onClick={resetEdits} disabled={controlsDisabled}>Reset</button>
          </div>
        </>
      )}
      <div className="profile-photo-editor-footer">
        <button type="button" className="text-button" onClick={onCancel} disabled={busy}>Cancel</button>
        <button
          type="button"
          className="primary-button"
          onClick={saveCrop}
          disabled={controlsDisabled}
        >
          {busy ? 'Uploading...' : exporting ? 'Preparing...' : 'Save photo'}
        </button>
      </div>
    </section>
  )
}
