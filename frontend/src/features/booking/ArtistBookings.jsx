import { useEffect, useState } from 'react'
import { artistBookingStatus, blockAvailability, getArtistBookings, getAvailability, unblockAvailability } from './bookingApi.js'
import './booking.css'

export default function ArtistBookings({ accessToken }) {
  const [bookings, setBookings] = useState([])
  const [availability, setAvailability] = useState([])
  const [date, setDate] = useState('')
  const [error, setError] = useState('')

  async function load() {
    const [nextBookings, nextAvailability] = await Promise.all([
      getArtistBookings(accessToken),
      getAvailability(accessToken),
    ])
    setBookings(nextBookings)
    setAvailability(nextAvailability)
  }

  useEffect(() => { load().catch((requestError) => setError(requestError.message)) }, [])

  async function changeStatus(booking, status) {
    setError('')
    try {
      await artistBookingStatus(accessToken, booking.id, status)
      await load()
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  async function block() {
    setError('')
    try {
      await blockAvailability(accessToken, date)
      setDate('')
      await load()
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  async function unblock(blockedDate) {
    setError('')
    try {
      await unblockAvailability(accessToken, blockedDate)
      await load()
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  return (
    <section className="booking-section">
      <div className="workspace-section-heading">
        <div><p className="eyebrow">YOUR BOOKINGS</p><h2>Requests and availability</h2></div>
      </div>
      {error && <p className="workspace-error" role="alert">{error}</p>}
      <div className="booking-layout">
        <div>
          <h3>Bookings</h3>
          <div className="booking-list">
            {bookings.map((booking) => (
              <article key={booking.id} className="booking-card">
                <div><strong>{booking.location}</strong><span className="booking-status">{booking.status}</span></div>
                <p>{booking.eventDate}</p>
                {booking.proposedPricePaise != null && <p>₹{(booking.proposedPricePaise / 100).toLocaleString('en-IN')}</p>}
                <div className="gig-actions">
                  {booking.status === 'REQUESTED' && (
                    <>
                      <button type="button" className="primary-button" onClick={() => changeStatus(booking, 'ACCEPTED')}>Accept</button>
                      <button type="button" className="secondary-button" onClick={() => changeStatus(booking, 'DECLINED')}>Decline</button>
                    </>
                  )}
                  {['REQUESTED', 'ACCEPTED'].includes(booking.status) && (
                    <button type="button" className="secondary-button" onClick={() => changeStatus(booking, 'CANCELLED')}>Cancel</button>
                  )}
                  {booking.status === 'ACCEPTED' && (
                    <button type="button" className="primary-button" onClick={() => changeStatus(booking, 'COMPLETED')}>Confirm complete</button>
                  )}
                </div>
              </article>
            ))}
            {bookings.length === 0 && <p className="workspace-state">No bookings yet.</p>}
          </div>
        </div>
        <aside>
          <h3>Blocked dates</h3>
          <div className="availability-controls">
            <input type="date" value={date} onChange={(event) => setDate(event.target.value)} />
            <button type="button" className="primary-button" disabled={!date} onClick={block}>Block date</button>
          </div>
          <ul className="availability-list">
            {availability.map((block) => (
              <li key={block.id}><span>{block.blockedDate}</span><button type="button" className="text-button" onClick={() => unblock(block.blockedDate)}>Unblock</button></li>
            ))}
          </ul>
        </aside>
      </div>
    </section>
  )
}
