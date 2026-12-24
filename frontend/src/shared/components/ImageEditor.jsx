import { useEffect, useRef, useState } from 'react'
import './image-editor.css'

const PREVIEW_WIDTH = 280
const OUTPUT_WIDTH = 1200
const MAX_IMAGE_DIMENSION = 6000
const MAX_IMAGE_PIXELS = 16_000_000
const MAX_OUTPUT_FILE_SIZE = 5 * 1024 * 1024

function getFitScale(width, height, rotation, stageWidth, stageHeight) {
  const radians = (rotation * Math.PI) / 180
  const rotatedWidth = Math.abs(width * Math.cos(radians)) + Math.abs(height * Math.sin(radians))
  const rotatedHeight = Math.abs(width * Math.sin(radians)) + Math.abs(height * Math.cos(radians))
  return Math.max(stageWidth / rotatedWidth, stageHeight / rotatedHeight)
}

function getOffsetLimits(width, height, rotation, zoom, stageWidth, stageHeight) {
  const radians = (rotation * Math.PI) / 180
  const rotatedWidth = Math.abs(width * Math.cos(radians)) + Math.abs(height * Math.sin(radians))
  const rotatedHeight = Math.abs(width * Math.sin(radians)) + Math.abs(height * Math.cos(radians))
  const scale = getFitScale(width, height, rotation, stageWidth, stageHeight) * zoom
  return {
    x: Math.max(0, rotatedWidth * scale / 2 - stageWidth / 2),
    y: Math.max(0, rotatedHeight * scale / 2 - stageHeight / 2),
  }
}

function limitOffset(offset, limits) {
  return {
    x: Math.max(-limits.x, Math.min(limits.x, offset.x)),
    y: Math.max(-limits.y, Math.min(limits.y, offset.y)),
  }
}

export default function ImageEditor({
  file,
  busy,
  onCancel,
  onSave,
  onError,
  errorMessage = '',
  aspectRatios = [{ label: 'Square', value: 1 }],
  defaultAspectRatio = 1,
  outputName = 'edited-image.jpg',
  title = 'Crop and edit photo',
}) {
  const stageRef = useRef(null)
  const dragRef = useRef(null)
  const [source, setSource] = useState(null)
  const [loadError, setLoadError] = useState('')
  const [exporting, setExporting] = useState(false)
  const [stageSize, setStageSize] = useState({ width: PREVIEW_WIDTH, height: PREVIEW_WIDTH })
  const [aspectRatio, setAspectRatio] = useState(defaultAspectRatio)
  const [zoom, setZoom] = useState(1)
  const [rotation, setRotation] = useState(0)
  const [flipped, setFlipped] = useState(false)
  const [brightness, setBrightness] = useState(100)
  const [offset, setOffset] = useState({ x: 0, y: 0 })

  useEffect(() => {
    let active = true
    setSource(null)
    setLoadError('')
    setAspectRatio(defaultAspectRatio)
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
  }, [defaultAspectRatio, file])

  useEffect(() => {
    const stage = stageRef.current
    if (!stage) return undefined
    const observer = new ResizeObserver(() => setStageSize({
      width: stage.clientWidth || PREVIEW_WIDTH,
      height: stage.clientHeight || PREVIEW_WIDTH,
    }))
    observer.observe(stage)
    return () => observer.disconnect()
  }, [])

  const cropRatio = aspectRatio === 'original'
    ? (source ? source.width / source.height : 1)
    : Number(aspectRatio)
  const stageWidth = stageSize.width
  const stageHeight = stageSize.height
  const fitScale = source
    ? getFitScale(source.width, source.height, rotation, stageWidth, stageHeight) * zoom
    : 1
  const imageStyle = source ? {
    width: source.width * fitScale,
    height: source.height * fitScale,
    left: `calc(50% + ${offset.x}px)`,
    top: `calc(50% + ${offset.y}px)`,
    filter: `brightness(${brightness}%)`,
    transform: `translate(-50%, -50%) rotate(${rotation}deg) scaleX(${flipped ? -1 : 1})`,
  } : undefined

  function getStageDimensions(ratio = cropRatio) {
    const width = stageRef.current?.clientWidth || PREVIEW_WIDTH
    return {
      width,
      height: width / ratio,
    }
  }

  function updateZoom(value) {
    const nextZoom = Number(value)
    setZoom(nextZoom)
    if (!source) return
    const size = getStageDimensions()
    setOffset((current) => limitOffset(
      current,
      getOffsetLimits(source.width, source.height, rotation, nextZoom, size.width, size.height),
    ))
  }

  function rotateImage(amount) {
    const nextRotation = (rotation + amount + 360) % 360
    setRotation(nextRotation)
    if (!source) return
    const size = getStageDimensions()
    setOffset((current) => limitOffset(
      current,
      getOffsetLimits(source.width, source.height, nextRotation, zoom, size.width, size.height),
    ))
  }

  function selectAspectRatio(value) {
    setAspectRatio(value)
    if (!source) return
    const ratio = value === 'original' ? source.width / source.height : Number(value)
    const size = getStageDimensions(ratio)
    setStageSize(size)
    setOffset((current) => limitOffset(
      current,
      getOffsetLimits(source.width, source.height, rotation, zoom, size.width, size.height),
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
    const size = getStageDimensions()
    setOffset(limitOffset({
      x: drag.offset.x + event.clientX - drag.x,
      y: drag.offset.y + event.clientY - drag.y,
    }, getOffsetLimits(source.width, source.height, rotation, zoom, size.width, size.height)))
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
    const size = getStageDimensions()
    setOffset((current) => limitOffset({
      x: current.x + movement.x,
      y: current.y + movement.y,
    }, getOffsetLimits(source.width, source.height, rotation, zoom, size.width, size.height)))
  }

  function stopDrag(event) {
    dragRef.current = null
    if (event.currentTarget.hasPointerCapture(event.pointerId)) {
      event.currentTarget.releasePointerCapture(event.pointerId)
    }
  }

  function resetEdits() {
    setAspectRatio(defaultAspectRatio)
    if (source) {
      const ratio = defaultAspectRatio === 'original'
        ? source.width / source.height
        : Number(defaultAspectRatio)
      setStageSize(getStageDimensions(ratio))
    }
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
      const size = getStageDimensions()
      const outputScale = OUTPUT_WIDTH / Math.max(size.width, size.height)
      const outputWidth = Math.max(1, Math.round(size.width * outputScale))
      const outputHeight = Math.max(1, Math.round(size.height * outputScale))
      const scaleX = outputWidth / size.width
      const scaleY = outputHeight / size.height
      canvas.width = outputWidth
      canvas.height = outputHeight
      const context = canvas.getContext('2d')
      if (!context) throw new Error('Image editing is not available in this browser.')

      const imageScale = getFitScale(source.width, source.height, rotation, size.width, size.height) * zoom
      context.fillStyle = '#ffffff'
      context.fillRect(0, 0, outputWidth, outputHeight)
      context.filter = `brightness(${brightness}%)`
      context.translate((size.width / 2 + offset.x) * scaleX, (size.height / 2 + offset.y) * scaleY)
      context.rotate((rotation * Math.PI) / 180)
      if (flipped) context.scale(-1, 1)
      context.drawImage(
        image,
        -(source.width * imageScale * scaleX) / 2,
        -(source.height * imageScale * scaleY) / 2,
        source.width * imageScale * scaleX,
        source.height * imageScale * scaleY,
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
      await onSave(new File([blob], outputName, { type: 'image/jpeg' }))
    } catch (error) {
      onError(error.message || 'The edited image could not be prepared. Please try again.')
    } finally {
      setExporting(false)
    }
  }

  const controlsDisabled = busy || exporting || !source

  return (
    <section className="image-editor" aria-label={title}>
      <h3>{title}</h3>
      {loadError ? (
        <p className="image-editor-error" role="alert">{loadError}</p>
      ) : (
        <>
          <p className="image-editor-hint">Drag the image to position it inside the crop.</p>
          {errorMessage && <p className="image-editor-error" role="alert">{errorMessage}</p>}
          {aspectRatios.length > 1 && (
            <div className="image-editor-ratios" role="group" aria-label="Crop aspect ratio">
              {aspectRatios.map((option) => (
                <button
                  key={option.label}
                  type="button"
                  className="secondary-button"
                  onClick={() => selectAspectRatio(option.value)}
                  disabled={controlsDisabled}
                  aria-pressed={aspectRatio === option.value}
                >
                  {option.label}
                </button>
              ))}
            </div>
          )}
          <div
            className="image-editor-crop-stage"
            ref={stageRef}
            style={{ aspectRatio: cropRatio }}
            onPointerDown={startDrag}
            onPointerMove={moveImage}
            onPointerUp={stopDrag}
            onPointerCancel={stopDrag}
            onKeyDown={moveWithKeyboard}
            role="group"
            tabIndex={0}
            aria-label="Image crop preview. Drag to reposition, or focus and use arrow keys."
          >
            {source
              ? <img src={source.url} alt="Image crop preview" style={imageStyle} draggable="false" />
              : <span className="image-editor-loading">Preparing preview...</span>}
          </div>
          <div className="image-editor-controls">
            <label className="image-editor-slider">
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
            <label className="image-editor-slider">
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
          <div className="image-editor-actions">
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
      <div className="image-editor-footer">
        <button type="button" className="text-button" onClick={onCancel} disabled={busy || exporting}>Cancel</button>
        <button
          type="button"
          className="primary-button"
          onClick={saveCrop}
          disabled={controlsDisabled}
        >
          {busy ? 'Uploading...' : exporting ? 'Preparing...' : 'Use image'}
        </button>
      </div>
    </section>
  )
}
