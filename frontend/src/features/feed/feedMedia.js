export const MAX_IMAGE_BYTES = 5 * 1024 * 1024
export const MAX_VIDEO_BYTES = 25 * 1024 * 1024

export function isValidMedia(file) {
  if (!file) return true
  if (['image/jpeg', 'image/png'].includes(file.type)) return file.size <= MAX_IMAGE_BYTES
  if (['video/mp4', 'video/webm'].includes(file.type)) return file.size <= MAX_VIDEO_BYTES
  return false
}

export function mediaError(file) {
  if (['image/jpeg', 'image/png'].includes(file.type) && file.size > MAX_IMAGE_BYTES) {
    return 'Images must be 5 MB or smaller.'
  }
  if (['video/mp4', 'video/webm'].includes(file.type) && file.size > MAX_VIDEO_BYTES) {
    return 'Videos must be 25 MB or smaller.'
  }
  return 'Choose a JPEG or PNG image, or an MP4 or WebM video.'
}
