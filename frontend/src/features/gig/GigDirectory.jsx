import { useEffect, useState } from 'react'
import Brand from '../../shared/components/Brand.jsx'
import { applyToGig, searchGigs } from './gigApi.js'
import { submitReport } from '../trust/trustApi.js'
import IndianCityDatalist from '../../shared/components/IndianCityDatalist.jsx'
import WorkspaceHeader from '../../shared/components/WorkspaceHeader.jsx'
import './gig.css'

export default function GigDirectory({ session = null, onBack, onSignIn, onSignOut, showHeader = true }) {
  const [gigs, setGigs] = useState([])
  const [filters, setFilters] = useState({ category: '', city: '', eventDateFrom: '', eventDateTo: '' })
  const [page, setPage] = useState(0)
  const [pageInfo, setPageInfo] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busyGigId, setBusyGigId] = useState(null)

  async function load(nextFilters = filters, nextPage = page) {
    setError('')
    try {
      const result = await searchGigs(nextFilters, nextPage, 12)
      setGigs(result.content)
      setPageInfo(result)
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  useEffect(() => { load({}, 0) }, [])

  function update(event) {
    setFilters((current) => ({ ...current, [event.target.name]: event.target.value }))
  }

  function quickSearch(values) {
    const nextFilters = { ...filters, ...values }
    setFilters(nextFilters)
    setPage(0)
    load(nextFilters, 0)
  }

  async function apply(gig) {
    if (!session) {
      onSignIn()
      return
    }
    setBusyGigId(gig.id)
    setError('')
    setNotice('')
    try {
      await applyToGig(session.accessToken, gig.id, {})
      setNotice(`Application sent to ${gig.title}.`)
    } catch (requestError) {
      setError(requestError.message)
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
        : <header className="workspace-topbar"><Brand /><div className="workspace-account"><button type="button" className="text-button" onClick={onSignIn}>Sign in</button></div></header>)}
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
              <dl>
                <div><dt>Date</dt><dd>{gig.eventDate}</dd></div>
                <div><dt>Type</dt><dd>{gig.eventType}</dd></div>
                {(gig.budgetMinPaise != null || gig.budgetMaxPaise != null) && (
                  <div><dt>Budget</dt><dd>{gig.budgetMinPaise != null ? `₹${(gig.budgetMinPaise / 100).toLocaleString('en-IN')}` : 'From'}{gig.budgetMaxPaise != null ? ` - ₹${(gig.budgetMaxPaise / 100).toLocaleString('en-IN')}` : ''}</dd></div>
                )}
              </dl>
              {session?.user.role === 'ARTIST' ? (
                <button type="button" className="primary-button" disabled={busyGigId === gig.id} onClick={() => apply(gig)}>
                  {busyGigId === gig.id ? 'Applying...' : 'Apply'}
                </button>
              ) : (
                <button type="button" className="secondary-button" onClick={onSignIn}>Sign in as an artist</button>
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
    </main>
  )
}
