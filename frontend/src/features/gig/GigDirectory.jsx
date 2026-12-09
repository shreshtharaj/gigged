import { useEffect, useState } from 'react'
import Brand from '../../shared/components/Brand.jsx'
import { applyToGig, getArtistApplications, getGig, searchGigs } from './gigApi.js'
import { submitReport } from '../trust/trustApi.js'
import IndianCityDatalist from '../../shared/components/IndianCityDatalist.jsx'
import WorkspaceHeader from '../../shared/components/WorkspaceHeader.jsx'
import './gig.css'

function rupeesToPaise(value) {
  if (value === '' || value == null) return ''
  const amount = Number(value)
  return Number.isFinite(amount) && amount >= 0 ? String(Math.round(amount * 100)) : ''
}

function ApplicationDialog({ gig, busy, error, onClose, onSubmit }) {
  const [quotedRupees, setQuotedRupees] = useState('')
  const [note, setNote] = useState('')

  function submit(event) {
    event.preventDefault()
    onSubmit({
      quotedPricePaise: rupeesToPaise(quotedRupees) === '' ? null : Number(rupeesToPaise(quotedRupees)),
      note: note.trim() || null,
    })
  }

  return (
    <div className="dialog-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
      <section className="application-dialog" role="dialog" aria-modal="true" aria-labelledby="application-dialog-title">
        <div className="workspace-heading-row">
          <div>
            <p className="eyebrow">YOUR APPLICATION</p>
            <h2 id="application-dialog-title">Apply to {gig.title}</h2>
          </div>
          <button type="button" className="icon-close" aria-label="Close dialog" onClick={onClose}>×</button>
        </div>
        <p className="application-dialog-context">{gig.eventType} · {gig.city} · {gig.eventDate}</p>
        <form onSubmit={submit}>
          <label className="artist-field">
            <span>Your quote (INR, optional)</span>
            <input type="number" min="0" step="0.01" value={quotedRupees} onChange={(event) => setQuotedRupees(event.target.value)} />
          </label>
          <label className="artist-field">
            <span>Message to the host (optional)</span>
            <textarea maxLength={1500} rows={4} value={note} onChange={(event) => setNote(event.target.value)} placeholder="Introduce your act and explain why you're a good fit." />
          </label>
          {error && <p className="workspace-error" role="alert">{error}</p>}
          <div className="dialog-actions">
            <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
            <button type="submit" className="primary-button" disabled={busy}>{busy ? 'Sending...' : 'Send application'}</button>
          </div>
        </form>
      </section>
    </div>
  )
}

export default function GigDirectory({
  session = null,
  initialApplyGigId = null,
  onBack,
  onSignIn = () => {},
  onSignOut,
  onApplicationIntentHandled = () => {},
  showHeader = true,
}) {
  const [gigs, setGigs] = useState([])
  const [filters, setFilters] = useState({
    category: '',
    city: '',
    eventDateFrom: '',
    eventDateTo: '',
    budgetMinRupees: '',
    budgetMaxRupees: '',
  })
  const [page, setPage] = useState(0)
  const [pageInfo, setPageInfo] = useState(null)
  const [applications, setApplications] = useState([])
  const [applicationsLoaded, setApplicationsLoaded] = useState(false)
  const [selectedGig, setSelectedGig] = useState(null)
  const [error, setError] = useState('')
  const [dialogError, setDialogError] = useState('')
  const [notice, setNotice] = useState('')
  const [busyGigId, setBusyGigId] = useState(null)

  async function load(nextFilters = filters, nextPage = page) {
    setError('')
    try {
      const { budgetMinRupees, budgetMaxRupees, ...searchFilters } = nextFilters
      searchFilters.budgetMinPaise = rupeesToPaise(budgetMinRupees)
      searchFilters.budgetMaxPaise = rupeesToPaise(budgetMaxRupees)
      const result = await searchGigs(searchFilters, nextPage, 12)
      setGigs(result.content)
      setPageInfo(result)
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  useEffect(() => { load({}, 0) }, [])

  useEffect(() => {
    if (session?.user.role !== 'ARTIST') {
      setApplications([])
      setApplicationsLoaded(true)
      return undefined
    }
    let active = true
    setApplicationsLoaded(false)
    getArtistApplications(session.accessToken)
      .then((result) => { if (active) setApplications(result) })
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setApplicationsLoaded(true) })
    return () => { active = false }
  }, [session?.accessToken, session?.user.role])

  useEffect(() => {
    if (!initialApplyGigId || session?.user.role !== 'ARTIST' || !applicationsLoaded) return undefined
    const activeApplication = applications.find((item) =>
      item.gig.id === initialApplyGigId && item.status === 'PENDING')
    if (activeApplication) {
      setNotice(`You have already applied to ${activeApplication.gig.title}. Track it in My applications.`)
      onApplicationIntentHandled()
      return undefined
    }
    let active = true
    getGig(initialApplyGigId)
      .then((gig) => { if (active) setSelectedGig(gig) })
      .catch((requestError) => { if (active) setError(requestError.message) })
    return () => { active = false }
  }, [applications, applicationsLoaded, initialApplyGigId, onApplicationIntentHandled, session?.user.role])

  function update(event) {
    setFilters((current) => ({ ...current, [event.target.name]: event.target.value }))
  }

  function quickSearch(values) {
    const nextFilters = { ...filters, ...values }
    setFilters(nextFilters)
    setPage(0)
    load(nextFilters, 0)
  }

  async function apply(gig, application) {
    if (!session) {
      onSignIn(gig.id)
      return
    }
    if (session.user.role !== 'ARTIST') return
    setBusyGigId(gig.id)
    setDialogError('')
    setNotice('')
    try {
      const created = await applyToGig(session.accessToken, gig.id, application)
      setApplications((current) => [created, ...current])
      setSelectedGig(null)
      setNotice(`Application sent to ${gig.title}.`)
      onApplicationIntentHandled()
    } catch (requestError) {
      if (requestError.code === 'PROFILE_NOT_FOUND') {
        setSelectedGig(null)
        onSignIn(gig.id)
      } else {
        setDialogError(requestError.message)
      }
    } finally {
      setBusyGigId(null)
    }
  }

  async function reportGig(gig) {
    if (!session) {
      onSignIn()
      return
    }
    const reason = window.prompt('Why are you reporting this gig?')
    if (!reason) return
    try {
      await submitReport(session.accessToken, 'GIG', gig.id, reason)
      setNotice('Report submitted for admin review.')
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  return (
    <main className="gig-shell gig-public-shell">
      {showHeader && (session
        ? <WorkspaceHeader session={session} onSignOut={onSignOut} onBack={onBack} />
        : <header className="workspace-topbar"><Brand /><div className="workspace-account"><button type="button" className="text-button" onClick={() => onSignIn()}>Sign in</button></div></header>)}
      <div className="gig-public-content">
        <p className="eyebrow">OPEN GIGS</p>
        <h1>Find an event to perform.</h1>
        <p className="workspace-intro">Real opportunities, clear details, and a direct line to the host.</p>
        <div className="gig-quick-picks" aria-label="Popular gig searches">
          <span>Explore:</span>
          <button type="button" onClick={() => quickSearch({ category: 'Music' })}>Live music</button>
          <button type="button" onClick={() => quickSearch({ category: 'Dance' })}>Dance</button>
          <button type="button" onClick={() => quickSearch({ city: 'Bengaluru' })}>Bengaluru</button>
          <button type="button" onClick={() => quickSearch({ city: 'Mysuru' })}>Mysuru</button>
        </div>
        <form className="gig-filter-row" onSubmit={(event) => { event.preventDefault(); setPage(0); load(filters, 0) }}>
          <label><span>Category</span><input list="gig-directory-categories" name="category" value={filters.category} onChange={update} placeholder="Any category" /></label>
          <label><span>City</span><input list="gig-directory-cities" name="city" value={filters.city} onChange={update} placeholder="Any city" /><IndianCityDatalist id="gig-directory-cities" /></label>
          <datalist id="gig-directory-categories"><option value="Music" /><option value="Dance" /><option value="DJ" /><option value="Comedy" /></datalist>
          <label><span>From</span><input name="eventDateFrom" type="date" value={filters.eventDateFrom} onChange={update} /></label>
          <label><span>To</span><input name="eventDateTo" type="date" value={filters.eventDateTo} onChange={update} /></label>
          <label><span>Minimum budget (INR)</span><input name="budgetMinRupees" type="number" min="0" step="1" value={filters.budgetMinRupees} onChange={update} /></label>
          <label><span>Maximum budget (INR)</span><input name="budgetMaxRupees" type="number" min="0" step="1" value={filters.budgetMaxRupees} onChange={update} /></label>
          <button type="submit" className="primary-button">Search</button>
        </form>
        {error && <p className="workspace-error" role="alert">{error}</p>}
        {notice && <p className="workspace-success" role="status">{notice}</p>}
        {gigs.length === 0 && !error && <p className="workspace-state">No open gigs match these filters.</p>}
        <div className="gig-card-grid">
          {gigs.map((gig) => (
            <article key={gig.id} className="gig-card">
              <div className="gig-card-cover"><span>{gig.category}</span><small>{gig.city}</small></div>
              <p className="gig-card-meta">{gig.category} <span aria-hidden="true">·</span> {gig.city}</p>
              <h2>{gig.title}</h2>
              <p className="gig-card-description">{gig.description}</p>
              <details className="gig-card-details">
                <summary>Read full event description</summary>
                <p>{gig.description}</p>
              </details>
              <dl>
                <div><dt>Date</dt><dd>{gig.eventDate}</dd></div>
                <div><dt>Type</dt><dd>{gig.eventType}</dd></div>
                {gig.performanceDurationMinutes != null && <div><dt>Duration</dt><dd>{gig.performanceDurationMinutes} min</dd></div>}
                {gig.responseDeadline && <div><dt>Host responds by</dt><dd>{gig.responseDeadline}</dd></div>}
                {(gig.budgetMinPaise != null || gig.budgetMaxPaise != null) && (
                  <div><dt>Budget</dt><dd>{gig.budgetMinPaise != null ? `₹${(gig.budgetMinPaise / 100).toLocaleString('en-IN')}` : 'From'}{gig.budgetMaxPaise != null ? ` - ₹${(gig.budgetMaxPaise / 100).toLocaleString('en-IN')}` : ''}</dd></div>
                )}
              </dl>
              {(gig.venueDetails || gig.equipmentNotes || gig.paymentTerms) && (
                <details className="gig-card-details">
                  <summary>Venue, equipment &amp; payment terms</summary>
                  {gig.venueDetails && <p><strong>Venue / format:</strong> {gig.venueDetails}</p>}
                  {gig.equipmentNotes && <p><strong>Equipment:</strong> {gig.equipmentNotes}</p>}
                  {gig.paymentTerms && <p><strong>Payment:</strong> {gig.paymentTerms}</p>}
                </details>
              )}
              {session?.user.role === 'ARTIST' ? (() => {
                const activeApplication = applications.find((item) => item.gig.id === gig.id && item.status === 'PENDING')
                return !applicationsLoaded
                  ? <button type="button" className="secondary-button" disabled>Checking application...</button>
                  : activeApplication
                  ? <button type="button" className="secondary-button" disabled>Application pending</button>
                  : <button type="button" className="primary-button" onClick={() => { setSelectedGig(gig); setDialogError('') }}>Apply</button>
              })() : session ? (
                <button type="button" className="secondary-button" disabled>Artist account required</button>
              ) : (
                <button type="button" className="secondary-button" onClick={() => onSignIn(gig.id)}>Sign in as an artist</button>
              )}
              {session && <button type="button" className="text-button report-button" onClick={() => reportGig(gig)}>Report gig</button>}
            </article>
          ))}
        </div>
        {pageInfo && pageInfo.totalPages > 1 && (
          <div className="pagination-controls">
            <button type="button" className="secondary-button" disabled={pageInfo.first} onClick={() => { const next = page - 1; setPage(next); load(filters, next) }}>Previous</button>
            <span>Page {pageInfo.page + 1} of {pageInfo.totalPages}</span>
            <button type="button" className="secondary-button" disabled={pageInfo.last} onClick={() => { const next = page + 1; setPage(next); load(filters, next) }}>Next</button>
          </div>
        )}
      </div>
      {selectedGig && session?.user.role === 'ARTIST' && (
        <ApplicationDialog
          gig={selectedGig}
          busy={busyGigId === selectedGig.id}
          error={dialogError}
          onClose={() => setSelectedGig(null)}
          onSubmit={(application) => apply(selectedGig, application)}
        />
      )}
    </main>
  )
}
