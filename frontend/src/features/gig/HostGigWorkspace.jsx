import { useEffect, useState } from 'react'
import { closeGig, createGig, getGigApplications, getMyGigs, decideGigApplication, updateGig } from './gigApi.js'
import HostBookings from '../booking/HostBookings.jsx'
import InquiryInbox from '../inquiry/InquiryInbox.jsx'
import IndianCityDatalist from '../../shared/components/IndianCityDatalist.jsx'
import WorkspaceHeader from '../../shared/components/WorkspaceHeader.jsx'
import './gig.css'

const emptyGig = {
  title: '',
  eventType: '',
  category: 'Music',
  eventDate: '',
  city: '',
  description: '',
  performanceDurationMinutes: '',
  venueDetails: '',
  equipmentNotes: '',
  paymentTerms: '',
  responseDeadline: '',
  budgetMinPaise: '',
  budgetMaxPaise: '',
}

const gigTemplates = [
  { label: 'Wedding', eventType: 'Wedding', category: 'Music', description: 'Live entertainment for a wedding celebration.' },
  { label: 'Birthday', eventType: 'Birthday party', category: 'Music', description: 'A memorable live set for a birthday celebration.' },
  { label: 'Corporate', eventType: 'Corporate event', category: 'Music', description: 'Live entertainment for a team or company event.' },
  { label: 'Festival', eventType: 'Festival', category: 'Dance', description: 'A high-energy performance for a festival audience.' },
]

export default function HostGigWorkspace({ session, onSignOut }) {
  const [gigs, setGigs] = useState([])
  const [gig, setGig] = useState(emptyGig)
  const [editingId, setEditingId] = useState(null)
  const [selectedGigId, setSelectedGigId] = useState(null)
  const [applications, setApplications] = useState([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  async function loadGigs() {
    try {
      setGigs(await getMyGigs(session.accessToken))
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  useEffect(() => { loadGigs() }, [])

  async function loadApplications(gigId) {
    setSelectedGigId(gigId)
    try {
      setApplications(await getGigApplications(session.accessToken, gigId))
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  function updateField(event) {
    const { name, value } = event.target
    setGig((current) => ({ ...current, [name]: value }))
  }

  function editGig(item) {
    setEditingId(item.id)
    setGig({
      title: item.title,
      eventType: item.eventType,
      category: item.category,
      eventDate: item.eventDate,
      city: item.city,
      description: item.description,
      performanceDurationMinutes: item.performanceDurationMinutes ?? '',
      venueDetails: item.venueDetails ?? '',
      equipmentNotes: item.equipmentNotes ?? '',
      paymentTerms: item.paymentTerms ?? '',
      responseDeadline: item.responseDeadline ?? '',
      budgetMinPaise: item.budgetMinPaise ?? '',
      budgetMaxPaise: item.budgetMaxPaise ?? '',
    })
  }

  function applyTemplate(template) {
    setGig((current) => ({
      ...current,
      eventType: template.eventType,
      category: template.category,
      description: current.description || template.description,
    }))
  }

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    setSuccess('')
    const payload = {
      ...gig,
      performanceDurationMinutes: gig.performanceDurationMinutes === '' ? null : Number(gig.performanceDurationMinutes),
      venueDetails: gig.venueDetails.trim() || null,
      equipmentNotes: gig.equipmentNotes.trim() || null,
      paymentTerms: gig.paymentTerms.trim() || null,
      responseDeadline: gig.responseDeadline || null,
      budgetMinPaise: gig.budgetMinPaise === '' ? null : Number(gig.budgetMinPaise),
      budgetMaxPaise: gig.budgetMaxPaise === '' ? null : Number(gig.budgetMaxPaise),
    }
    try {
      if (editingId) await updateGig(session.accessToken, editingId, payload)
      else await createGig(session.accessToken, payload)
      setGig(emptyGig)
      setEditingId(null)
      setSuccess(editingId ? 'Gig updated.' : 'Gig published.')
      await loadGigs()
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  async function close(item) {
    setBusy(true)
    setError('')
    try {
      await closeGig(session.accessToken, item.id)
      await loadGigs()
      setSuccess('Gig closed.')
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  async function decide(application, decision) {
    setBusy(true)
    setError('')
    try {
      await decideGigApplication(session.accessToken, selectedGigId, application.id, decision)
      await loadApplications(selectedGigId)
      await loadGigs()
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="gig-shell">
      <WorkspaceHeader session={session} onSignOut={onSignOut} />
      <nav className="host-section-nav" aria-label="Host workspace sections">
        <a href="#create-gig">Post a gig</a>
        <a href="#my-gigs">My gigs</a>
        <a href="#host-bookings">Bookings</a>
        <a href="#host-inquiries">Inbox</a>
      </nav>
      <div className="gig-layout">
        <section id="create-gig">
          <p className="eyebrow">HOST WORKSPACE</p>
          <h1>{editingId ? 'Edit gig' : 'Publish a gig'}</h1>
          <form className="gig-form" onSubmit={submit}>
            {!editingId && (
              <div className="gig-template-picker">
                <span>Start with a popular event</span>
                <div>{gigTemplates.map((template) => <button key={template.label} type="button" className="choice-chip" onClick={() => applyTemplate(template)}>{template.label}</button>)}</div>
              </div>
            )}
            <label className="artist-field"><span>Title</span><input name="title" value={gig.title} onChange={updateField} required maxLength={150} placeholder="e.g. Acoustic set for our wedding" /></label>
            <div className="artist-form-grid">
              <label className="artist-field"><span>Event type</span><input list="gig-event-suggestions" name="eventType" value={gig.eventType} onChange={updateField} required maxLength={100} placeholder="Choose or enter an event type" /></label>
              <label className="artist-field"><span>Category</span><input list="gig-category-suggestions" name="category" value={gig.category} onChange={updateField} required maxLength={80} /></label>
              <datalist id="gig-event-suggestions"><option value="Wedding" /><option value="Birthday party" /><option value="Corporate event" /><option value="Festival" /><option value="Private party" /></datalist>
              <datalist id="gig-category-suggestions"><option value="Music" /><option value="Dance" /><option value="DJ" /><option value="Comedy" /></datalist>
              <label className="artist-field"><span>Event date</span><input name="eventDate" type="date" value={gig.eventDate} onChange={updateField} required /></label>
              <label className="artist-field"><span>City</span><input list="gig-city-suggestions" name="city" value={gig.city} onChange={updateField} required maxLength={100} placeholder="Start typing a city" /><IndianCityDatalist id="gig-city-suggestions" /></label>
              <label className="artist-field"><span>Minimum budget (INR)</span><input name="budgetMinPaise" type="number" min="0" value={gig.budgetMinPaise === '' ? '' : Number(gig.budgetMinPaise) / 100} onChange={(event) => setGig((current) => ({ ...current, budgetMinPaise: event.target.value === '' ? '' : String(Math.round(Number(event.target.value) * 100)) }))} /></label>
              <label className="artist-field"><span>Maximum budget (INR)</span><input name="budgetMaxPaise" type="number" min="0" value={gig.budgetMaxPaise === '' ? '' : Number(gig.budgetMaxPaise) / 100} onChange={(event) => setGig((current) => ({ ...current, budgetMaxPaise: event.target.value === '' ? '' : String(Math.round(Number(event.target.value) * 100)) }))} /></label>
              <label className="artist-field"><span>Performance duration (minutes, optional)</span><input name="performanceDurationMinutes" type="number" min="1" max="1440" step="1" value={gig.performanceDurationMinutes} onChange={updateField} /></label>
              <label className="artist-field"><span>Venue or event format (optional)</span><input name="venueDetails" value={gig.venueDetails} onChange={updateField} maxLength={300} placeholder="Indoor hall, outdoor stage, online..." /></label>
              <label className="artist-field"><span>Host response deadline (optional)</span><input name="responseDeadline" type="date" min={new Date().toISOString().slice(0, 10)} max={gig.eventDate || undefined} value={gig.responseDeadline} onChange={updateField} /></label>
            </div>
            <label className="artist-field"><span>Description</span><textarea name="description" value={gig.description} onChange={updateField} required maxLength={3000} rows={5} placeholder="Tell artists what the event is like, what you're looking for, and any useful details." /></label>
            <div className="artist-form-grid">
              <label className="artist-field">
                <span>Equipment and technical requirements (optional)</span>
                <textarea name="equipmentNotes" value={gig.equipmentNotes} onChange={updateField} maxLength={1500} rows={3} placeholder="What is provided, and what should the artist bring?" />
              </label>
              <label className="artist-field">
                <span>Payment terms (optional)</span>
                <textarea name="paymentTerms" value={gig.paymentTerms} onChange={updateField} maxLength={1500} rows={3} placeholder="Deposit, payment timing, or other agreed terms." />
              </label>
            </div>
            {error && <p className="workspace-error" role="alert">{error}</p>}
            {success && <p className="workspace-success" role="status">{success}</p>}
            <div className="gig-form-actions">
              {editingId && <button type="button" className="secondary-button" onClick={() => { setEditingId(null); setGig(emptyGig) }}>Cancel edit</button>}
              <button type="submit" className="primary-button" disabled={busy}>{busy ? 'Saving...' : editingId ? 'Save gig' : 'Publish gig'}</button>
            </div>
          </form>
        </section>
        <aside>
          <section id="my-gigs">
            <h2>Your gigs</h2>
            {gigs.length === 0 && <p className="workspace-state">No gigs published yet.</p>}
            <div className="gig-list">
              {gigs.map((item) => (
                <article key={item.id} className="gig-list-item">
                  <div>
                    <h3>{item.title}</h3>
                    <p>{item.city} · {item.eventDate} · {item.status}</p>
                  </div>
                  <div className="gig-actions">
                    {item.status === 'OPEN' && <button type="button" className="secondary-button" onClick={() => editGig(item)}>Edit</button>}
                    {item.status === 'OPEN' && <button type="button" className="secondary-button" onClick={() => close(item)}>Close</button>}
                    <button type="button" className="text-button" onClick={() => loadApplications(item.id)}>Applicants</button>
                  </div>
                </article>
              ))}
            </div>
          {selectedGigId && (
            <div className="applicant-list" id="host-applicants">
              <h2>Applicants</h2>
              {applications.length === 0 && <p className="workspace-state">No applications yet.</p>}
              {applications.map((application) => (
                <article key={application.id} className="applicant-card">
                  <div><strong>{application.artistDisplayName}</strong><span>{application.status}</span></div>
                  {application.quotedPricePaise != null && <p>Quote: ₹{(application.quotedPricePaise / 100).toLocaleString('en-IN')}</p>}
                  {application.note && <p>{application.note}</p>}
                  {application.status === 'PENDING' && (
                    <div className="gig-actions">
                      <button type="button" className="primary-button" onClick={() => decide(application, 'ACCEPTED')}>Accept</button>
                      <button type="button" className="secondary-button" onClick={() => decide(application, 'DECLINED')}>Decline</button>
                    </div>
                  )}
                </article>
              ))}
            </div>
          )}
          </section>
          <div id="host-bookings"><HostBookings accessToken={session.accessToken} /></div>
          <div id="host-inquiries"><InquiryInbox accessToken={session.accessToken} role="HOST" currentUserId={session.user.id} /></div>
        </aside>
      </div>
    </main>
  )
}
