import { useEffect, useState } from 'react'
import { generateArtistBio } from '../../../shared/api/profileApi.js'
import { getMyArtistProfile, saveMyArtistProfile } from '../artistApi.js'
import IndianCityDatalist from '../../../shared/components/IndianCityDatalist.jsx'

const emptyProfile = {
  username: '',
  displayName: '',
  category: '',
  city: '',
  bio: '',
  startingPriceRupees: '',
  genres: '',
  instruments: '',
  rolesSeeking: '',
  preferredStyles: '',
  sampleLinks: '',
  availableDates: [],
  openToCollaboration: false,
  collaborationCity: '',
  travelRadiusKm: '',
  collaborationNote: '',
}

function fromProfile(profile) {
  return {
    ...emptyProfile,
    ...profile,
    startingPriceRupees: profile.startingPricePaise == null ? '' : String(profile.startingPricePaise / 100),
    genres: profile.genres.join(', '),
    instruments: profile.instruments.join(', '),
    rolesSeeking: profile.rolesSeeking.join(', '),
    preferredStyles: profile.preferredStyles.join(', '),
    sampleLinks: profile.sampleLinks.join('\n'),
    availableDates: profile.availableDates,
    travelRadiusKm: profile.travelRadiusKm == null ? '' : String(profile.travelRadiusKm),
  }
}

function splitList(value) {
  return value.split(',').map((item) => item.trim()).filter(Boolean)
}

export default function ArtistProfileEditor({
  accessToken,
  pendingApplicationGigId = null,
  onProfileLoaded = () => {},
  onProfileSaved = () => {},
}) {
  const [form, setForm] = useState(emptyProfile)
  const [dateToAdd, setDateToAdd] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [generatingBio, setGeneratingBio] = useState(false)
  const [profileExists, setProfileExists] = useState(false)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    getMyArtistProfile(accessToken)
      .then((profile) => {
        if (!active) return
        setForm(fromProfile(profile))
        setProfileExists(true)
        onProfileLoaded(true)
      })
      .catch((requestError) => {
        if (!active) return
        if (requestError.status === 404) {
          setProfileExists(false)
          onProfileLoaded(false)
          return
        }
        setError(requestError.message)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [accessToken])

  function updateField(event) {
    const { name, value, checked, type } = event.target
    const updatedValue = type === 'checkbox' ? checked : name === 'username' ? value.toLowerCase() : value
    setForm((current) => ({ ...current, [name]: updatedValue }))
    setError('')
    setNotice('')
  }

  function addDate() {
    if (!dateToAdd || form.availableDates.includes(dateToAdd)) return
    setForm((current) => ({
      ...current,
      availableDates: [...current.availableDates, dateToAdd].sort(),
    }))
    setDateToAdd('')
  }

  function removeDate(date) {
    setForm((current) => ({
      ...current,
      availableDates: current.availableDates.filter((currentDate) => currentDate !== date),
    }))
  }

  function addListValue(field, value) {
    const values = splitList(form[field])
    if (values.some((item) => item.toLowerCase() === value.toLowerCase())) return
    setForm((current) => ({ ...current, [field]: [...values, value].join(', ') }))
  }

  async function draftBio() {
    setGeneratingBio(true)
    setError('')
    setNotice('')
    try {
      const result = await generateArtistBio(accessToken, {
        username: form.username,
        displayName: form.displayName,
        category: form.category,
        city: form.city,
        genres: splitList(form.genres),
        instruments: splitList(form.instruments),
      })
      setForm((current) => ({ ...current, bio: result.bio }))
      setNotice('Draft created. Review and edit it before saving your profile.')
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setGeneratingBio(false)
    }
  }

  async function submit(event) {
    event.preventDefault()
    const requiredFields = [
      ['displayName', 'Enter your artist or act name.'],
      ['username', 'Enter a username.'],
      ['category', 'Enter a primary category.'],
      ['city', 'Enter your city.'],
      ['bio', 'Write a short bio before saving.'],
    ]
    const firstMissing = requiredFields.find(([name]) => !String(form[name] ?? '').trim())
    if (firstMissing) {
      const [name, message] = firstMissing
      setError(message)
      event.currentTarget.elements[name]?.focus()
      return
    }

    const username = form.username.trim().replace(/^@/, '').toLowerCase()
    if (username.length < 3 || username.length > 30 || !/^[A-Za-z0-9][A-Za-z0-9._]{1,28}[A-Za-z0-9]$/.test(username)) {
      setError('Username must be 3–30 characters and start and end with a letter or number.')
      event.currentTarget.elements.username?.focus()
      return
    }

    if (form.travelRadiusKm !== '' && (!Number.isFinite(Number(form.travelRadiusKm)) || Number(form.travelRadiusKm) < 0 || Number(form.travelRadiusKm) > 1000)) {
      setError('Travel radius must be between 0 and 1000 km.')
      event.currentTarget.elements.travelRadiusKm?.focus()
      return
    }

    setSaving(true)
    setError('')
    setNotice('')
    const price = form.startingPriceRupees === '' ? null : Number(form.startingPriceRupees)
    if (price != null && (!Number.isFinite(price) || price < 0)) {
      setError('Enter a valid starting price.')
      setSaving(false)
      return
    }

    const payload = {
      username,
      displayName: form.displayName,
      category: form.category,
      city: form.city,
      bio: form.bio,
      startingPricePaise: price == null ? null : Math.round(price * 100),
      genres: splitList(form.genres),
      instruments: splitList(form.instruments),
      rolesSeeking: splitList(form.rolesSeeking),
      preferredStyles: splitList(form.preferredStyles),
      sampleLinks: form.sampleLinks.split('\n').map((link) => link.trim()).filter(Boolean),
      availableDates: form.availableDates,
      openToCollaboration: form.openToCollaboration,
      collaborationCity: form.collaborationCity,
      travelRadiusKm: form.travelRadiusKm === '' ? null : Number(form.travelRadiusKm),
      collaborationNote: form.collaborationNote,
    }

    try {
      const saved = await saveMyArtistProfile(accessToken, payload)
      setForm(fromProfile(saved))
      setProfileExists(true)
      setNotice('Profile saved and published.')
      onProfileSaved(saved)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSaving(false)
    }
  }

  if (loading) return <p className="workspace-state">Loading your artist profile...</p>

  return (
    <section className="artist-profile-section" aria-labelledby="profile-heading">
      <div className="workspace-heading-row">
        <div>
          <p className="eyebrow">ARTIST CATALOGUE</p>
          <h1 id="profile-heading">Your profile</h1>
        </div>
      </div>
      <p className="workspace-intro">Build a clear profile hosts and potential collaborators can find.</p>
      {pendingApplicationGigId && !profileExists && (
        <p className="workspace-success" role="status">Complete and save your artist profile to continue to the gig application you selected.</p>
      )}

      {error && <p className="workspace-error" role="alert">{error}</p>}
      {notice && <p className="workspace-success" role="status">{notice}</p>}

      <form className="artist-profile-form" onSubmit={submit} noValidate>
        <div className="artist-form-grid">
          <label className="artist-field">
            <span>Artist or act name</span>
            <input name="displayName" value={form.displayName} onChange={updateField} required maxLength={100} />
          </label>
          <label className="artist-field">
            <span>Username</span>
            <input
              name="username"
              value={form.username}
              onChange={updateField}
              required
              minLength={3}
              maxLength={30}
              pattern="[A-Za-z0-9][A-Za-z0-9._]{1,28}[A-Za-z0-9]"
              autoComplete="off"
              placeholder="your_username"
            />
            <small className="form-footnote">Your public handle, shown as @{form.username || 'username'} and searchable in the artist catalogue.</small>
          </label>
          <label className="artist-field">
            <span>Primary category</span>
            <input name="category" list="profile-category-suggestions" value={form.category} onChange={updateField} required maxLength={80} placeholder="Choose or enter a category" />
            <datalist id="profile-category-suggestions">
              <option value="Music" />
              <option value="Dance" />
              <option value="DJ" />
              <option value="Comedy" />
              <option value="Theatre" />
              <option value="Photography" />
              <option value="Videography" />
              <option value="Visual arts" />
              <option value="Content creation" />
              <option value="Event production" />
            </datalist>
          </label>
          <label className="artist-field">
            <span>City</span>
            <input name="city" list="profile-city-suggestions" value={form.city} onChange={updateField} required maxLength={100} placeholder="Start typing your city" />
            <IndianCityDatalist id="profile-city-suggestions" />
          </label>
          <label className="artist-field">
            <span>Starting price (INR, optional)</span>
            <input name="startingPriceRupees" type="number" min="0" step="0.01" value={form.startingPriceRupees} onChange={updateField} />
          </label>
          <label className="artist-field artist-field-wide">
            <span className="bio-field-heading">
              <span>Short bio</span>
              <button
                type="button"
                className="secondary-button bio-draft-button"
                onClick={draftBio}
                disabled={generatingBio || !form.displayName.trim() || !form.category.trim() || !form.city.trim()}
              >
                {generatingBio ? 'Drafting...' : '✨ Draft with Gemini'}
              </button>
            </span>
            <textarea name="bio" value={form.bio} onChange={updateField} required maxLength={1500} rows={4} />
            <small className="ai-privacy-note">Gemini receives your name, category, city, genres and performance roles to draft this bio. Review and edit it before saving.</small>
          </label>
          <label className="artist-field">
            <span>Genres or specialties</span>
            <input name="genres" list="profile-genre-suggestions" value={form.genres} onChange={updateField} placeholder="Choose suggestions or add your own" />
            <datalist id="profile-genre-suggestions">
              <option value="Acoustic" /><option value="Classical" /><option value="Western" /><option value="Indian classical" />
              <option value="Carnatic" /><option value="Hindustani" /><option value="Folk" /><option value="Bollywood" />
              <option value="Electronic" /><option value="Jazz" /><option value="Pop" /><option value="Rock" /><option value="Hip-hop" />
              <option value="Contemporary" /><option value="Bharatanatyam" /><option value="Kathak" /><option value="Kuchipudi" />
              <option value="Hip-hop dance" /><option value="Salsa" /><option value="Ballroom" /><option value="Street dance" />
              <option value="Wedding" /><option value="Portrait" /><option value="Commercial" /><option value="Editorial" />
              <option value="Music video" /><option value="Drone" /><option value="Cinematic" /><option value="Live event" />
            </datalist>
            <div className="suggestion-row" aria-label="Popular genres">
              {['Acoustic', 'Classical', 'Jazz', 'Hip-hop', 'Bharatanatyam', 'Wedding photography'].map((value) => <button type="button" key={value} onClick={() => addListValue('genres', value)}>+ {value}</button>)}
            </div>
          </label>
          <label className="artist-field">
            <span>Instruments or performance roles</span>
            <input name="instruments" list="profile-instrument-suggestions" value={form.instruments} onChange={updateField} placeholder="Choose suggestions or add your own" />
            <datalist id="profile-instrument-suggestions">
              <option value="Vocals" /><option value="Lead vocals" /><option value="Backing vocals" />
              <option value="Guitar" /><option value="Bass guitar" /><option value="Keyboard" /><option value="Piano" />
              <option value="Drums" /><option value="Percussion" /><option value="Tabla" /><option value="Dhol" />
              <option value="Violin" /><option value="Viola" /><option value="Cello" /><option value="Saxophone" />
              <option value="Trumpet" /><option value="Flute" /><option value="Sitar" /><option value="Sarod" />
              <option value="DJ" /><option value="Beatbox" /><option value="Photographer" /><option value="Videographer" />
              <option value="Drone operator" /><option value="Solo dancer" /><option value="Duo" /><option value="Dance group" />
              <option value="Choreographer" /><option value="Lighting" /><option value="Sound engineer" />
            </datalist>
            <div className="suggestion-row" aria-label="Popular instruments and roles">
              {['Vocals', 'Guitar', 'Keyboard', 'Percussion', 'Photographer', 'Videographer', 'Solo dancer', 'Dance group'].map((value) => <button type="button" key={value} onClick={() => addListValue('instruments', value)}>+ {value}</button>)}
            </div>
          </label>
          <label className="artist-field artist-field-wide">
            <span>Sample links</span>
            <textarea name="sampleLinks" value={form.sampleLinks} onChange={updateField} rows={2} placeholder="One HTTP or HTTPS link per line" />
          </label>
        </div>

        <section className="collaboration-settings" aria-labelledby="collaboration-settings-heading">
          <div className="workspace-section-heading">
            <div>
              <p className="eyebrow">COLLABORATION</p>
              <h2 id="collaboration-settings-heading">Who are you looking for?</h2>
            </div>
            <label className="toggle-control">
              <input name="openToCollaboration" type="checkbox" checked={form.openToCollaboration} onChange={updateField} />
              <span>Open to collaboration</span>
            </label>
          </div>
          <div className="artist-form-grid">
            <label className="artist-field">
              <span>Roles or instruments sought</span>
              <input name="rolesSeeking" list="profile-role-suggestions" value={form.rolesSeeking} onChange={updateField} placeholder="Choose suggestions or add your own" />
              <datalist id="profile-role-suggestions">
                <option value="Vocalist" /><option value="Guitarist" /><option value="Drummer" /><option value="Keyboardist" />
                <option value="Percussionist" /><option value="Tabla player" /><option value="Violinist" /><option value="DJ" />
                <option value="Solo dancer" /><option value="Dance duo" /><option value="Dance group" /><option value="Choreographer" />
                <option value="Photographer" /><option value="Wedding photographer" /><option value="Videographer" />
                <option value="Cinematographer" /><option value="Drone operator" /><option value="Editor" />
                <option value="Sound engineer" /><option value="Lighting designer" /><option value="Event manager" />
              </datalist>
              <div className="suggestion-row" aria-label="Popular roles sought">
                {['Vocalist', 'Guitarist', 'Photographer', 'Videographer', 'Choreographer', 'Dance group'].map((value) => <button type="button" key={value} onClick={() => addListValue('rolesSeeking', value)}>+ {value}</button>)}
              </div>
            </label>
            <label className="artist-field">
              <span>Preferred genres or styles</span>
              <input name="preferredStyles" value={form.preferredStyles} onChange={updateField} placeholder="Acoustic, jazz" />
            </label>
            <label className="artist-field">
              <span>Collaboration city</span>
              <input name="collaborationCity" list="profile-collaboration-city-suggestions" value={form.collaborationCity} onChange={updateField} maxLength={100} />
              <IndianCityDatalist id="profile-collaboration-city-suggestions" />
            </label>
            <label className="artist-field">
              <span>Travel radius (km)</span>
              <input name="travelRadiusKm" type="number" min="0" max="1000" value={form.travelRadiusKm} onChange={updateField} />
            </label>
            <label className="artist-field artist-field-wide">
              <span>Collaboration note</span>
              <textarea name="collaborationNote" value={form.collaborationNote} onChange={updateField} maxLength={500} rows={2} />
            </label>
          </div>
        </section>

        <section className="availability-editor" aria-labelledby="availability-heading">
          <div className="workspace-section-heading">
            <div>
              <p className="eyebrow">AVAILABILITY</p>
              <h2 id="availability-heading">Dates you can collaborate</h2>
            </div>
          </div>
          <div className="date-entry-row">
            <input aria-label="Available date" type="date" min={new Date().toISOString().slice(0, 10)} value={dateToAdd} onChange={(event) => setDateToAdd(event.target.value)} />
            <button type="button" className="secondary-button" onClick={addDate} disabled={!dateToAdd}>Add date</button>
          </div>
          {form.availableDates.length > 0 && (
            <ul className="date-chip-list">
              {form.availableDates.map((date) => (
                <li key={date}>
                  <span>{date}</span>
                  <button type="button" aria-label={`Remove ${date}`} onClick={() => removeDate(date)}>×</button>
                </li>
              ))}
            </ul>
          )}
        </section>

        <div className="profile-form-actions">
          <p className="form-footnote">Your profile is public after saving. The collaboration toggle only controls collaborator search.</p>
          <button className="submit-button profile-save-button" type="submit" disabled={saving}>
            <span>{saving ? 'Saving...' : 'Save profile'}</span>
            <span className="button-arrow" aria-hidden="true">↗</span>
          </button>
        </div>
      </form>
    </section>
  )
}