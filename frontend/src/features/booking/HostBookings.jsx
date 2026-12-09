import { useEffect, useState } from 'react'
import { getHostBookings, hostBookingStatus } from './bookingApi.js'
import { submitBookingReview } from '../trust/trustApi.js'
import './booking.css'

export default function HostBookings({ accessToken, refreshKey = 0 }) {
  const [bookings, setBookings] = useState([])
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [review, setReview] = useState({ bookingId: '', rating: '5', comment: '' })

  async function load() {
    setBookings(await getHostBookings(accessToken))
  }

  useEffect(() => {
    load().catch((requestError) => setError(requestError.message))
  }, [accessToken, refreshKey])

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
      <p className="booking-automation-note">Accepting an application creates a booking with its artist and gig date automatically. The artist still needs to confirm the booking.</p>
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
        {bookings.length === 0 && <p className="workspace-state">No bookings yet. Accept an application to create one.</p>}
      </div>
    </section>
  )
}
