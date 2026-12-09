import { useEffect, useState } from 'react'
import { getMyArtistProfile, searchArtists } from './artistApi.js'
import { ArtistProfileDetailsDialog } from './components/ArtistDirectory.jsx'
import './explore.css'

function normalized(value) {
  return value?.trim().toLocaleLowerCase() || ''
}

function relevance(profile, preference) {
  let score = 0
  if (preference.city && normalized(profile.city) === normalized(preference.city)) score += 4
  if (preference.category && normalized(profile.category) === normalized(preference.category)) score += 3
  const genres = new Set((profile.genres || []).map(normalized))
  score += (preference.genres || []).filter((genre) => genres.has(normalized(genre))).length * 2
  const styles = new Set((profile.preferredStyles || []).map(normalized))
  score += (preference.styles || []).filter((style) => styles.has(normalized(style))).length * 2
  if (profile.openToCollaboration) score += 1
  return score
}

function recommendationFilters(preference) {
  const filters = []
  if (preference.city && preference.category) {
    filters.push({ city: preference.city, category: preference.category })
  }
  if (preference.city) filters.push({ city: preference.city })
  if (preference.category) filters.push({ category: preference.category })
  if (preference.genres?.[0]) filters.push({ genre: preference.genres[0] })
  if (preference.styles?.[0]) filters.push({ style: preference.styles[0] })
  filters.push({})
  return [...new Map(filters.map((filter) => [JSON.stringify(filter), filter])).values()]
}

export default function ExploreWorkspace({ session, preferenceCity = '', preferenceCategory = '' }) {
  const [profiles, setProfiles] = useState([])
  const [selectedProfile, setSelectedProfile] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [hasPreference, setHasPreference] = useState(false)

  useEffect(() => {
    let active = true

    async function loadRecommendations() {
      setLoading(true)
      setError('')
      try {
        let preference = {
          city: preferenceCity,
          category: preferenceCategory,
          genres: [],
          styles: [],
        }
        let ownProfileId = null
        if (session.user.role === 'ARTIST') {
          try {
            const ownProfile = await getMyArtistProfile(session.accessToken)
            ownProfileId = ownProfile.id
            preference = {
              city: ownProfile.city,
              category: ownProfile.category,
              genres: ownProfile.genres || [],
              styles: ownProfile.preferredStyles || [],
            }
          } catch (requestError) {
            if (requestError.status !== 404) throw requestError
          }
        }

        const pages = await Promise.all(
          recommendationFilters(preference).map((filters) => searchArtists(filters, 0, 50)),
        )
        if (active) {
          setHasPreference(Boolean(preference.city || preference.category || preference.genres.length || preference.styles.length))
        }
        const uniqueProfiles = new Map()
        pages.forEach((result) => result.content.forEach((profile) => {
          if (profile.id !== ownProfileId) uniqueProfiles.set(profile.id, profile)
        }))
        const rankedProfiles = [...uniqueProfiles.values()].sort((first, second) => {
          const scoreDifference = relevance(second, preference) - relevance(first, preference)
          if (scoreDifference !== 0) return scoreDifference
          const activityDifference = new Date(second.updatedAt) - new Date(first.updatedAt)
          return activityDifference || first.displayName.localeCompare(second.displayName)
        })
        if (active) setProfiles(rankedProfiles.slice(0, 12))
      } catch (requestError) {
        if (active) setError(requestError.message)
      } finally {
        if (active) setLoading(false)
      }
    }

    loadRecommendations()
    return () => { active = false }
  }, [preferenceCategory, preferenceCity, session.accessToken, session.user.role])

  return (
    <section className="explore-workspace" aria-labelledby="explore-heading">
      <header className="workspace-heading-row">
        <div>
          <p className="eyebrow">YOUR NEXT CONNECTION</p>
          <h1 id="explore-heading">Explore artists</h1>
        </div>
        <span className="role-tag">ARTIST DISCOVERY</span>
      </header>
      <p className="workspace-intro">
        {hasPreference
          ? 'Suggestions are ranked by shared location, category, and style. Browse profiles to find your next connection.'
          : 'Discover public artist profiles from the Gigged community. Publish a profile or gig to get more tailored suggestions.'}
      </p>

      {error && <p className="workspace-error" role="alert">{error}</p>}
      {loading ? <p className="workspace-state">Finding artists for you...</p> : profiles.length === 0 ? (
        <div className="explore-empty">
          <strong>No public artist profiles to suggest yet</strong>
          <p>As artists join and publish profiles, their work will appear here.</p>
        </div>
      ) : (
        <div className="explore-artist-grid">
          {profiles.map((profile) => (
            <article key={profile.id} className="explore-artist-card">
              <div className="explore-artist-topline">
                <span className="explore-artist-avatar" aria-hidden="true">
                  {profile.profileImageUrl
                    ? <img src={profile.profileImageUrl} alt="" loading="lazy" />
                    : profile.displayName.slice(0, 1).toUpperCase()}
                </span>
                <span className="explore-artist-category">{profile.category}</span>
              </div>
              <h2>{profile.displayName}</h2>
              <p className="explore-artist-location">{profile.city}{profile.openToCollaboration ? ' · Open to collaboration' : ''}</p>
              <p className="explore-artist-bio">{profile.bio}</p>
              {profile.genres.length > 0 && (
                <div className="explore-artist-tags" aria-label="Artist styles">
                  {profile.genres.slice(0, 3).map((genre) => <span key={genre}>{genre}</span>)}
                </div>
              )}
              <button type="button" className="secondary-button" onClick={() => setSelectedProfile(profile)}>
                View profile &amp; reviews
              </button>
            </article>
          ))}
        </div>
      )}
      {selectedProfile && (
        <ArtistProfileDetailsDialog profile={selectedProfile} onClose={() => setSelectedProfile(null)} />
      )}
    </section>
  )
}
