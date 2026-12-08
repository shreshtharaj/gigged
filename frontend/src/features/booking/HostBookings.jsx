import { useEffect, useState } from 'react'
import { searchArtists } from '../artist/artistApi.js'
import { getHostBookings, hostBookingStatus, requestBooking } from './bookingApi.js'
import { submitBookingReview } from '../trust/trustApi.js'
import './booking.css'

export default function HostBookings({ accessToken }) {
  const [bookings, setBookings] = useState([])
  const [artists, setArtists] = useState([])
  const [request, setRequest] = useState({ artistProfileId: '', eventDate: '', location: '', proposedPricePaise: '' })
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [review, setReview] = useState({ bookingId: '', rating: '5', comment: '' })

  async function load() {
    setBookings(await getHostBookings(accessToken))
  }

  useEffect(() => {
    load().catch((requestError) => setError(requestError.message))
    searchArtists({}, 0, 50)
      .then((result) => setArtists(result.content))
      .catch((requestError) => setError(requestError.message))
  }, [])

  function update(event) {
    setRequest((current) => ({ ...current, [event.target.name]: event.target.value }))
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    try {
      await requestBooking(accessToken, {
        artistProfileId: request.artistProfileId,
        eventDate: request.eventDate,
        location: request.location,
        proposedPricePaise: request.proposedPricePaise === '' ? null : Math.round(Number(request.proposedPricePaise) * 100),
      })
      setRequest({ artistProfileId: '', eventDate: '', location: '', proposedPricePaise: '' })
      setSuccess('Booking request sent.')
      await load()
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  async function action(booking, status) {
    setError('')
    try {
      await hostBookingStatus(accessToken, booking.id, status)
      await load()
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  async function leaveReview(event) {
    event.preventDefault()
    setError('')
    setSuccess('')
    try {
      await submitBookingReview(accessToken, review.bookingId, review.rating, review.comment)
      setSuccess('Review submitted.')
      setReview({ bookingId: '', rating: '5', comment: '' })
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  return (
    <section className="booking-section">
      <h2>Bookings</h2>
      <form className="booking-request-form" onSubmit={submit}>
        <label>
          <span>Choose an artist</span>
          <select name="artistProfileId" value={request.artistProfileId} onChange={update} required>
            <option value="">Select an artist</option>
            {artists.map((artist) => <option key={artist.id} value={artist.id}>{artist.displayName} · {artist.city}</option>)}
          </select>
        </label>
        <label><span>Event date</span><input name="eventDate" type="date" value={request.eventDate} onChange={update} required /></label>
        <label><span>Location</span><input name="location" value={request.location} onChange={update} required maxLength={200} /></label>
        <label><span>Proposed price (INR)</span><input name="proposedPricePaise" type="number" min="0" value={request.proposedPricePaise} onChange={update} /></label>
        <button type="submit" className="primary-button">Request booking</button>
      </form>
      {error && <p className="workspace-error" role="alert">{error}</p>}
      {success && <p className="workspace-success" role="status">{success}</p>}
      {bookings.some((booking) => booking.status === 'COMPLETED') && (
        <form className="review-controls" onSubmit={leaveReview}>
          <select value={review.bookingId} onChange={(event) => setReview((current) => ({ ...current, bookingId: event.target.value }))} required>
            <option value="">Completed booking</option>
            {bookings.filter((booking) => booking.status === 'COMPLETED').map((booking) => (
              <option key={booking.id} value={booking.id}>{booking.artistDisplayName} · {booking.eventDate}</option>
            ))}
          </select>
          <select aria-label="Rating" value={review.rating} onChange={(event) => setReview((current) => ({ ...current, rating: event.target.value }))}>
            {[1, 2, 3, 4, 5].map((rating) => <option key={rating} value={rating}>{rating} star</option>)}
          </select>
          <input value={review.comment} onChange={(event) => setReview((current) => ({ ...current, comment: event.target.value }))} maxLength={1500} placeholder="Review comment" />
          <button type="submit" className="primary-button">Submit review</button>
        </form>
      )}
      <div className="booking-list">
        {bookings.map((booking) => (
          <article key={booking.id} className="booking-card">
            <div><strong>{booking.artistDisplayName}</strong><span className="booking-status">{booking.status}</span></div>
            <p>{booking.eventDate} · {booking.location}</p>
            {booking.proposedPricePaise != null && <p>₹{(booking.proposedPricePaise / 100).toLocaleString('en-IN')}</p>}
            <div className="gig-actions">
              {['REQUESTED', 'ACCEPTED'].includes(booking.status) && (
                <button type="button" className="secondary-button" onClick={() => action(booking, 'CANCELLED')}>Cancel</button>
              )}
              {booking.status === 'ACCEPTED' && (
                <button type="button" className="primary-button" onClick={() => action(booking, 'COMPLETED')}>Mark complete</button>
              )}
            </div>
          </article>
        ))}
        {bookings.length === 0 && <p className="workspace-state">No booking requests yet.</p>}
      </div>
    </section>
  )
}
