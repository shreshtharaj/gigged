import { useEffect, useRef, useState } from 'react'
import { getMyArtistProfile, searchArtists, startArtistConversation } from '../artistApi.js'
import { getArtistReviews, submitReport } from '../../trust/trustApi.js'
import IndianCityDatalist from '../../../shared/components/IndianCityDatalist.jsx'

const emptyFilters = {
  username: '',
  category: '',
  city: '',
  genre: '',
  instrument: '',
  style: '',
  roleSeeking: '',
  minPriceRupees: '',
  maxPriceRupees: '',
  availableDate: '',
}

const artistPhotos = [
  'https://images.unsplash.com/photo-1516280440614-37939bbacd81?auto=format&fit=crop&w=960&q=85',
  'https://images.unsplash.com/photo-1506157786151-b8491531f063?auto=format&fit=crop&w=960&q=85',
  'https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?auto=format&fit=crop&w=960&q=85',
  'https://images.unsplash.com/photo-1524368535928-5b5e00ddc76b?auto=format&fit=crop&w=960&q=85',
]

const purposes = [
  ['BAND_FORMATION', 'Form a band or group'],
  ['ONE_OFF_EVENT', 'Work on a one-off event'],
  ['SHORT_NOTICE_FILL_IN', 'Find a short-notice fill-in'],
]

function priceToPaise(value) {
  if (!value) return ''
  const parsed = Number(value)
  return Number.isFinite(parsed) && parsed >= 0 ? String(Math.round(parsed * 100)) : ''
}

function ArtistCard({ profile, canMessage, onMessage, onReport, onViewProfile }) {
  const photoIndex = profile.id.charCodeAt(0) % artistPhotos.length

  return (
    <article className="artist-card">
      <div className="artist-card-cover">
        <img src={artistPhotos[photoIndex]} alt="" loading="lazy" />
        <span className="artist-card-cover-tag">{profile.category}</span>
        {profile.openToCollaboration && <span className="artist-card-open">Open to collab</span>}
      </div>
      <div className="artist-card-head">
        <div className="artist-avatar" aria-hidden="true">
          {profile.profileImageUrl
            ? <img src={profile.profileImageUrl} alt="" loading="lazy" />
            : profile.displayName.slice(0, 1).toUpperCase()}
        </div>
        <div className="artist-card-title">
          <div className="artist-card-name">
            <h2>{profile.displayName}</h2>
            <span className="artist-type-badge">{profile.openToCollaboration ? 'Collaborator' : 'Artist'}</span>
          </div>
          <p className="artist-card-username">@{profile.username}</p>
          <p>{profile.category} <span aria-hidden="true">·</span> {profile.city}</p>
        </div>
      </div>
      <p className="artist-card-bio">{profile.bio}</p>
      <div className="artist-card-data">
        {profile.instruments.length > 0 && <span>{profile.instruments.join(' · ')}</span>}
        {profile.genres.length > 0 && <span>{profile.genres.join(' · ')}</span>}
        {profile.startingPricePaise != null && <span>From ₹{(profile.startingPricePaise / 100).toLocaleString('en-IN')}</span>}
      </div>
      {profile.sampleLinks.length > 0 && (
        <div className="artist-portfolio-links" aria-label={`${profile.displayName} portfolio links`}>
          <strong>Portfolio</strong>
          {profile.sampleLinks.slice(0, 3).map((link, index) => (
            <a key={`${link}-${index}`} href={link} target="_blank" rel="noopener noreferrer">
              Sample {index + 1}<span className="visually-hidden"> (opens in a new tab)</span>
            </a>
          ))}
          {profile.sampleLinks.length > 3 && <span>+{profile.sampleLinks.length - 3} more</span>}
        </div>
      )}
      {profile.openToCollaboration && (
        <div className="collaboration-summary">
          {profile.rolesSeeking.length > 0 && <p><b>Looking for</b> {profile.rolesSeeking.join(', ')}</p>}
          {profile.preferredStyles.length > 0 && <p><b>Style</b> {profile.preferredStyles.join(', ')}</p>}
          {profile.collaborationCity && <p><b>Based near</b> {profile.collaborationCity}{profile.travelRadiusKm ? ` · ${profile.travelRadiusKm} km range` : ''}</p>}
          {profile.collaborationNote && <p className="collaboration-note">{profile.collaborationNote}</p>}
          {profile.availableDates.length > 0 && <p><b>Available</b> {profile.availableDates.slice(0, 3).join(', ')}</p>}
        </div>
      )}
      <div className="artist-card-footer">
        <span>{profile.openToCollaboration ? 'Open to collaboration' : 'Available for bookings'}</span>
        <button type="button" className="text-button" onClick={() => onViewProfile(profile)}>Profile &amp; reviews</button>
        {canMessage && <button type="button" className="secondary-button" onClick={() => onMessage(profile)}>Message</button>}
        {onReport && <button type="button" className="text-button report-button" onClick={() => onReport(profile)}>Report</button>}
      </div>
    </article>
  )
}

export function ArtistProfileDetailsDialog({ profile, onClose }) {
  const [summary, setSummary] = useState(null)
  const [loadingReviews, setLoadingReviews] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    getArtistReviews(profile.id)
      .then((result) => { if (active) setSummary(result) })
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoadingReviews(false) })
    return () => { active = false }
  }, [profile.id])

  return (
    <div className="dialog-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
      <section className="collaboration-dialog artist-profile-details-dialog" role="dialog" aria-modal="true" aria-labelledby="artist-details-title">
        <div className="workspace-heading-row">
          <div>
            <p className="eyebrow">ARTIST PROFILE</p>
            <h2 id="artist-details-title">{profile.displayName}</h2>
            <p className="artist-card-username">@{profile.username}</p>
          </div>
          <button type="button" className="icon-close" aria-label="Close profile" onClick={onClose}>×</button>
        </div>
        <div className="artist-details-identity">
          <span className="artist-avatar" aria-hidden="true">
            {profile.profileImageUrl
              ? <img src={profile.profileImageUrl} alt="" />
              : profile.displayName.slice(0, 1).toUpperCase()}
          </span>
          <p className="artist-details-meta">{profile.category} · {profile.city}{profile.startingPricePaise != null ? ` · From ₹${(profile.startingPricePaise / 100).toLocaleString('en-IN')}` : ''}</p>
        </div>
        <p className="artist-details-bio">{profile.bio}</p>
        {profile.sampleLinks.length > 0 && (
          <section className="artist-details-portfolio" aria-labelledby="artist-portfolio-heading">
            <h3 id="artist-portfolio-heading">Work samples</h3>
            {profile.sampleLinks.map((link, index) => (
              <a key={`${link}-${index}`} href={link} target="_blank" rel="noopener noreferrer">
                Open sample {index + 1}<span className="visually-hidden"> (opens in a new tab)</span>
              </a>
            ))}
          </section>
        )}
        <section className="artist-details-reviews" aria-labelledby="artist-reviews-heading">
          <h3 id="artist-reviews-heading">Booking reviews</h3>
          {loadingReviews ? <p className="workspace-state">Loading reviews...</p> : error ? (
            <p className="workspace-error" role="alert">{error}</p>
          ) : summary.reviewCount === 0 ? (
            <p className="workspace-state">No public reviews yet.</p>
          ) : (
            <>
              <p className="artist-review-summary"><strong>{summary.averageRating.toFixed(1)} / 5</strong> · {summary.reviewCount} {summary.reviewCount === 1 ? 'review' : 'reviews'}</p>
              <div className="artist-review-list">
                {summary.reviews.map((review) => (
                  <article key={review.id}>
                    <div><strong>{review.rating} / 5</strong><time dateTime={review.createdAt}>{new Date(review.createdAt).toLocaleDateString()}</time></div>
                    {review.comment && <p>{review.comment}</p>}
                  </article>
                ))}
              </div>
            </>
          )}
        </section>
      </section>
    </div>
  )
}

function CollaboratorDialog({ profile, onClose, accessToken, onCreated }) {
  const [purpose, setPurpose] = useState('BAND_FORMATION')
  const [firstMessage, setFirstMessage] = useState('')
  const [roleSought, setRoleSought] = useState('')
  const [preferredStyle, setPreferredStyle] = useState('')
  const [proposedDate, setProposedDate] = useState('')
  const [city, setCity] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const conversation = await startArtistConversation(accessToken, {
        recipientProfileId: profile.id,
        purpose,
        firstMessage,
        roleSought,
        preferredStyle,
        proposedDate: proposedDate || null,
        city,
      })
      onCreated(conversation)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="dialog-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
      <section className="collaboration-dialog" role="dialog" aria-modal="true" aria-labelledby="collaboration-dialog-title">
        <div className="workspace-heading-row">
          <div>
            <p className="eyebrow">START A CONVERSATION</p>
            <h2 id="collaboration-dialog-title">Message {profile.displayName}</h2>
          </div>
          <button type="button" className="icon-close" aria-label="Close dialog" onClick={onClose}>×</button>
        </div>
        <form onSubmit={submit}>
          <label className="artist-field">
            <span>What are you looking to do?</span>
            <select value={purpose} onChange={(event) => setPurpose(event.target.value)}>
              {purposes.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </select>
          </label>
          <label className="artist-field">
            <span>Your message</span>
            <textarea required maxLength={2000} rows={4} value={firstMessage} onChange={(event) => setFirstMessage(event.target.value)} placeholder="Introduce yourself and what you're looking for" />
          </label>
          <details className="optional-context">
            <summary>Add event or collaboration details</summary>
            <div className="artist-form-grid">
              <label className="artist-field"><span>Role sought</span><input value={roleSought} onChange={(event) => setRoleSought(event.target.value)} maxLength={80} /></label>
              <label className="artist-field"><span>Style</span><input value={preferredStyle} onChange={(event) => setPreferredStyle(event.target.value)} maxLength={80} /></label>
              <label className="artist-field"><span>Proposed date</span><input type="date" value={proposedDate} onChange={(event) => setProposedDate(event.target.value)} /></label>
              <label className="artist-field"><span>City</span><input list="collaboration-city-suggestions" value={city} onChange={(event) => setCity(event.target.value)} maxLength={100} /><IndianCityDatalist id="collaboration-city-suggestions" /></label>
            </div>
          </details>
          {error && <p className="workspace-error" role="alert">{error}</p>}
          <div className="dialog-actions">
            <button type="button" className="secondary-button" onClick={onClose}>Cancel</button>
            <button type="submit" className="primary-button" disabled={busy || firstMessage.trim().length === 0}>{busy ? 'Sending...' : 'Send message'}</button>
          </div>
        </form>
      </section>
    </div>
  )
}

export default function ArtistDirectory({
  session = null,
  initialFilters = {},
  onOpenConversation = () => {},
  onSignIn = () => {},
}) {
  const [filters, setFilters] = useState(() => ({ ...emptyFilters, ...initialFilters }))
  const [activeFilters, setActiveFilters] = useState(() => ({
    username: initialFilters.username || '',
    category: initialFilters.category || '',
    city: initialFilters.city || '',
  }))
  const [ownProfileId, setOwnProfileId] = useState(null)
  const [profiles, setProfiles] = useState([])
  const [page, setPage] = useState(0)
  const [pageInfo, setPageInfo] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [selectedProfile, setSelectedProfile] = useState(null)
  const [profileDetails, setProfileDetails] = useState(null)
  const filterMenuRef = useRef(null)

  useEffect(() => {
    let active = true
    if (session?.user.role === 'ARTIST') {
      getMyArtistProfile(session.accessToken)
        .then((profile) => { if (active) setOwnProfileId(profile.id) })
        .catch(() => { if (active) setOwnProfileId(null) })
    }
    return () => { active = false }
  }, [session])

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    searchArtists(activeFilters, page, 12)
      .then((result) => {
        if (!active) return
        setProfiles(result.content)
        setPageInfo(result)
      })
      .catch((requestError) => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [activeFilters, page])

  function updateFilter(event) {
    const { name, value } = event.target
    setFilters((current) => ({ ...current, [name]: value }))
  }

  function search(event) {
    event.preventDefault()
    applySearch(filters)
    if (filterMenuRef.current) filterMenuRef.current.open = false
  }

  function applySearch(nextValues) {
    const nextFilters = {
      username: nextValues.username.trim().replace(/^@/, ''),
      category: nextValues.category,
      city: nextValues.city,
      genre: nextValues.genre,
      instrument: nextValues.instrument,
      style: nextValues.style,
      roleSeeking: nextValues.roleSeeking,
      availableDate: nextValues.availableDate,
      minPricePaise: priceToPaise(nextValues.minPriceRupees),
      maxPricePaise: priceToPaise(nextValues.maxPriceRupees),
    }
    setPage(0)
    setActiveFilters(nextFilters)
  }

  function quickSearch(values) {
    const nextFilters = { ...filters, ...values }
    setFilters(nextFilters)
    applySearch(nextFilters)
    if (filterMenuRef.current) filterMenuRef.current.open = false
  }

  function createdConversation(conversation) {
    setSelectedProfile(null)
    onOpenConversation(conversation.id)
  }

  async function reportProfile(profile) {
    if (!session) {
      onSignIn()
      return
    }
    const reason = window.prompt('Why are you reporting this artist profile?')
    if (!reason) return
    try {
      await submitReport(session.accessToken, 'ARTIST_PROFILE', profile.id, reason)
      setError('')
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  const canMessage = session?.user.role === 'ARTIST'

  return (
    <section className="artist-directory" aria-labelledby="artist-directory-title">
      <div className="workspace-heading-row">
        <div>
          <p className="eyebrow">THE ARTIST CATALOGUE</p>
          <h1 id="artist-directory-title">Find your next connection.</h1>
        </div>
        {session?.user.role === 'ARTIST' && <span className="role-tag">ARTIST VIEW</span>}
      </div>
      <p className="workspace-intro">Search every artist profile by username, or use filters to narrow your results.</p>

      <form className="directory-search-form" onSubmit={search}>
        <label className="visually-hidden" htmlFor="artist-username-search">Search by username</label>
        <input
          id="artist-username-search"
          className="directory-search-input"
          name="username"
          type="search"
          value={filters.username}
          onChange={updateFilter}
          placeholder="Search by username"
        />
        <button type="submit" className="primary-button">Search</button>
        <details ref={filterMenuRef} className="directory-filter-menu">
          <summary aria-label="Open artist filters" title="Filters">
            <span aria-hidden="true">⋯</span>
            <span className="visually-hidden">Filters</span>
          </summary>
          <div className="directory-filters">
            <div className="directory-filter-options">
              <div className="directory-quick-picks" aria-label="Popular searches">
                <span>Popular:</span>
                <button type="button" onClick={() => quickSearch({ category: 'Music' })}>Live music</button>
                <button type="button" onClick={() => quickSearch({ category: 'Dance' })}>Dance</button>
                <button type="button" onClick={() => quickSearch({ city: 'Bengaluru' })}>Bengaluru</button>
                <button type="button" onClick={() => quickSearch({ city: 'Mysuru' })}>Mysuru</button>
              </div>
            </div>
            <label className="artist-field"><span>Category</span><input list="artist-category-suggestions" name="category" value={filters.category} onChange={updateFilter} placeholder="Any category" /></label>
            <label className="artist-field"><span>City</span><input list="artist-city-suggestions" name="city" value={filters.city} onChange={updateFilter} placeholder="Any city" /><IndianCityDatalist id="artist-city-suggestions" /></label>
            <label className="artist-field"><span>Genre or style</span><input list="artist-genre-suggestions" name="genre" value={filters.genre} onChange={updateFilter} placeholder="Any style" /></label>
            <datalist id="artist-category-suggestions"><option value="Music" /><option value="Dance" /><option value="DJ" /><option value="Comedy" /></datalist>
            <datalist id="artist-genre-suggestions"><option value="Acoustic" /><option value="Classical" /><option value="Electronic" /><option value="Jazz" /><option value="Pop" /></datalist>
            <label className="artist-field"><span>Instrument</span><input list="artist-instrument-suggestions" name="instrument" value={filters.instrument} onChange={updateFilter} placeholder="Any instrument" /></label>
            <datalist id="artist-instrument-suggestions"><option value="Guitar" /><option value="Keyboard" /><option value="Percussion" /><option value="Vocals" /></datalist>
            <label className="artist-field"><span>Role sought</span><input name="roleSeeking" value={filters.roleSeeking} onChange={updateFilter} placeholder="Any role" /></label>
            <label className="artist-field"><span>Available on</span><input name="availableDate" type="date" value={filters.availableDate} onChange={updateFilter} /></label>
            <label className="artist-field"><span>Minimum price (INR)</span><input name="minPriceRupees" type="number" min="0" value={filters.minPriceRupees} onChange={updateFilter} /></label>
            <label className="artist-field"><span>Maximum price (INR)</span><input name="maxPriceRupees" type="number" min="0" value={filters.maxPriceRupees} onChange={updateFilter} /></label>
            <button type="submit" className="primary-button filter-submit">Apply filters</button>
          </div>
        </details>
      </form>

      {error && <p className="workspace-error" role="alert">{error}</p>}
      {loading ? <p className="workspace-state">Finding artists...</p> : (
        profiles.length === 0 ? <p className="directory-empty">No profiles match these filters yet.</p> : (
          <div className="artist-card-grid">
            {profiles.map((profile) => (
              <ArtistCard
                key={profile.id}
                profile={profile}
                canMessage={canMessage && profile.openToCollaboration && profile.id !== ownProfileId}
                onMessage={setSelectedProfile}
                onReport={session ? reportProfile : null}
                onViewProfile={setProfileDetails}
              />
            ))}
          </div>
        )
      )}

      {pageInfo && pageInfo.totalPages > 1 && (
        <div className="pagination-controls">
          <button type="button" className="secondary-button" onClick={() => setPage((current) => Math.max(0, current - 1))} disabled={pageInfo.first}>Previous</button>
          <span>Page {pageInfo.page + 1} of {pageInfo.totalPages}</span>
          <button type="button" className="secondary-button" onClick={() => setPage((current) => current + 1)} disabled={pageInfo.last}>Next</button>
        </div>
      )}

      {selectedProfile && session?.user.role === 'ARTIST' && (
        <CollaboratorDialog
          profile={selectedProfile}
          accessToken={session.accessToken}
          onClose={() => setSelectedProfile(null)}
          onCreated={createdConversation}
        />
      )}
      {profileDetails && (
        <ArtistProfileDetailsDialog profile={profileDetails} onClose={() => setProfileDetails(null)} />
      )}
      {!session && profiles.some((profile) => profile.openToCollaboration) && (
        <p className="directory-signin-note"><button type="button" className="inline-link" onClick={onSignIn}>Sign in as an artist</button> to message collaborators.</p>
      )}
    </section>
  )
}