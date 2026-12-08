import { useEffect, useState } from 'react'
import Brand from '../../shared/components/Brand.jsx'
import { closeGig, createGig, getGigApplications, getMyGigs, decideGigApplication, updateGig } from './gigApi.js'
import HostBookings from '../booking/HostBookings.jsx'
import InquiryInbox from '../inquiry/InquiryInbox.jsx'
import './gig.css'

const emptyGig = {
  title: '',
  eventType: '',
  category: 'Music',
  eventDate: '',
  city: '',
  description: '',
  budgetMinPaise: '',
  budgetMaxPaise: '',
}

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
      budgetMinPaise: item.budgetMinPaise ?? '',
      budgetMaxPaise: item.budgetMaxPaise ?? '',
    })
  }

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    setSuccess('')
    const payload = {
      ...gig,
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
      <header className="workspace-topbar">
        <Brand />
        <div className="workspace-account">
          <span>{session.user.name}</span>
          <span className="role-tag">HOST</span>
          <button type="button" className="text-button" onClick={onSignOut}>Sign out</button>
        </div>
      </header>
      <div className="gig-layout">
        <section>
          <p className="eyebrow">HOST WORKSPACE</p>
          <h1>{editingId ? 'Edit gig' : 'Publish a gig'}</h1>
          <form className="gig-form" onSubmit={submit}>
            <label className="artist-field"><span>Title</span><input name="title" value={gig.title} onChange={updateField} required maxLength={150} /></label>
            <div className="artist-form-grid">
              <label className="artist-field"><span>Event type</span><input name="eventType" value={gig.eventType} onChange={updateField} required maxLength={100} /></label>
              <label className="artist-field"><span>Category</span><input name="category" value={gig.category} onChange={updateField} required maxLength={80} /></label>
              <label className="artist-field"><span>Event date</span><input name="eventDate" type="date" value={gig.eventDate} onChange={updateField} required /></label>
              <label className="artist-field"><span>City</span><input name="city" value={gig.city} onChange={updateField} required maxLength={100} /></label>
              <label className="artist-field"><span>Minimum budget (INR)</span><input name="budgetMinPaise" type="number" min="0" value={gig.budgetMinPaise === '' ? '' : Number(gig.budgetMinPaise) / 100} onChange={(event) => setGig((current) => ({ ...current, budgetMinPaise: event.target.value === '' ? '' : String(Math.round(Number(event.target.value) * 100)) }))} /></label>
              <label className="artist-field"><span>Maximum budget (INR)</span><input name="budgetMaxPaise" type="number" min="0" value={gig.budgetMaxPaise === '' ? '' : Number(gig.budgetMaxPaise) / 100} onChange={(event) => setGig((current) => ({ ...current, budgetMaxPaise: event.target.value === '' ? '' : String(Math.round(Number(event.target.value) * 100)) }))} /></label>
            </div>
            <label className="artist-field"><span>Description</span><textarea name="description" value={gig.description} onChange={updateField} required maxLength={3000} rows={5} /></label>
            {error && <p className="workspace-error" role="alert">{error}</p>}
            {success && <p className="workspace-success" role="status">{success}</p>}
            <div className="gig-form-actions">
              {editingId && <button type="button" className="secondary-button" onClick={() => { setEditingId(null); setGig(emptyGig) }}>Cancel edit</button>}
              <button type="submit" className="primary-button" disabled={busy}>{busy ? 'Saving...' : editingId ? 'Save gig' : 'Publish gig'}</button>
            </div>
          </form>
        </section>
        <aside>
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
            <div className="applicant-list">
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
          <HostBookings accessToken={session.accessToken} />
          <InquiryInbox accessToken={session.accessToken} role="HOST" />
        </aside>
      </div>
    </main>
  )
}
