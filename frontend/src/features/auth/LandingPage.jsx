import { useState } from 'react'
import Brand from '../../shared/components/Brand.jsx'
import IndianCityDatalist from '../../shared/components/IndianCityDatalist.jsx'

const categories = [
  {
    label: 'Live music',
    category: 'Music',
    image: 'https://images.unsplash.com/photo-1501386761578-eac5c94b800a?auto=format&fit=crop&w=720&q=85',
    className: 'category-music',
  },
  {
    label: 'Dance',
    category: 'Dance',
    image: 'https://images.unsplash.com/photo-1504609813442-a8924e83f76e?auto=format&fit=crop&w=720&q=85',
    className: 'category-dance',
  },
  {
    label: 'DJs & sound',
    category: 'DJ',
    image: 'https://images.unsplash.com/photo-1470225620780-dba8ba36b745?auto=format&fit=crop&w=720&q=85',
    className: 'category-dj',
  },
]

export default function LandingPage({ onBrowseArtists, onBrowseGigs, onSignIn, onGetStarted }) {
  const [category, setCategory] = useState('')
  const [city, setCity] = useState('')

  function browse(event) {
    event.preventDefault()
    onBrowseArtists({ category, city })
  }

  return (
    <main className="landing-page">
      <header className="landing-nav">
        <Brand />
        <nav aria-label="Main navigation">
          <button type="button" onClick={() => onBrowseArtists({})}>Discover artists</button>
          <button type="button" onClick={onBrowseGigs}>Open gigs</button>
          <a href="#how-it-works">How it works</a>
        </nav>
        <div className="landing-nav-actions">
          <button type="button" className="landing-login" onClick={onSignIn}>Log in</button>
          <button type="button" className="landing-signup" onClick={() => onGetStarted('ARTIST')}>Join Gigged <span aria-hidden="true">↗</span></button>
        </div>
      </header>

      <section className="landing-hero">
        <div className="landing-hero-copy">
          <p className="landing-kicker"><span /> THE STAGE IS YOURS</p>
          <h1>Find your people.<br />Make it <em>live.</em></h1>
          <p className="landing-lede">A better way to discover performers, land your next gig, and bring unforgettable events to life.</p>
          <div className="landing-hero-actions">
            <button type="button" className="landing-primary" onClick={() => onBrowseArtists({})}>Explore artists <span aria-hidden="true">↗</span></button>
            <button type="button" className="landing-secondary" onClick={onBrowseGigs}>Browse open gigs</button>
          </div>
          <form className="landing-search" onSubmit={browse}>
            <label>
              <span>I'm looking for</span>
              <select value={category} onChange={(event) => setCategory(event.target.value)}>
                <option value="">Any kind of talent</option>
                <option value="Music">Live music</option>
                <option value="Dance">Dance</option>
                <option value="DJ">DJs</option>
                <option value="Comedy">Comedy</option>
              </select>
            </label>
            <label>
              <span>In or around</span>
              <input
                list="landing-city-suggestions"
                value={city}
                onChange={(event) => setCity(event.target.value)}
                placeholder="Any city"
                autoComplete="address-level2"
                maxLength={100}
              />
              <IndianCityDatalist id="landing-city-suggestions" />
            </label>
            <button type="submit" aria-label="Search artists">Search <span aria-hidden="true">→</span></button>
          </form>
        </div>

        <div className="landing-visual" aria-label="A live performer on stage">
          <div className="landing-visual-image">
            <img src="https://images.unsplash.com/photo-1506157786151-b8491531f063?auto=format&fit=crop&w=1500&q=90" alt="A crowd enjoying a live performance" />
          </div>
          <div className="visual-orbit orbit-a" aria-hidden="true" />
          <div className="visual-orbit orbit-b" aria-hidden="true" />
          <div className="floating-note note-top" aria-hidden="true">♫</div>
          <div className="floating-note note-bottom" aria-hidden="true">✦</div>
          <div className="landing-float-card landing-float-top">
            <span className="float-icon" aria-hidden="true">✳</span>
            <span><strong>Good things happen live.</strong><small>Find the right fit for your next event.</small></span>
          </div>
          <div className="landing-float-card landing-float-bottom">
            <span className="avatar-stack" aria-hidden="true"><i>A</i><i>R</i><i>M</i></span>
            <span><strong>One great connection</strong><small>Can change the whole night.</small></span>
          </div>
        </div>
      </section>

      <section className="landing-categories" aria-labelledby="category-title">
        <div className="landing-section-heading">
          <div>
            <p className="landing-kicker">A LITTLE BIT OF EVERYTHING</p>
            <h2 id="category-title">The right sound for your kind of night.</h2>
          </div>
          <button type="button" className="landing-link" onClick={() => onBrowseArtists({})}>Explore all artists <span aria-hidden="true">↗</span></button>
        </div>
        <div className="category-grid">
          {categories.map((item) => (
            <button
              type="button"
              className={`category-card ${item.className}`}
              key={item.category}
              onClick={() => onBrowseArtists({ category: item.category })}
            >
              <img src={item.image} alt="" loading="lazy" />
              <span className="category-card-shade" />
              <span className="category-card-copy"><small>DISCOVER</small><strong>{item.label}</strong></span>
              <span className="category-card-arrow" aria-hidden="true">↗</span>
            </button>
          ))}
        </div>
      </section>

      <section className="landing-how" id="how-it-works">
        <div>
          <p className="landing-kicker">LESS BACK-AND-FORTH. MORE MAGIC.</p>
          <h2>From “what if?”<br />to <em>that was amazing.</em></h2>
        </div>
        <div className="how-steps">
          <article><span>01</span><strong>Find your fit</strong><p>Browse local talent or discover your next collaborator.</p></article>
          <article><span>02</span><strong>Start a conversation</strong><p>Talk through the details directly, all in one place.</p></article>
          <article><span>03</span><strong>Make it happen</strong><p>Turn a great idea into a night worth remembering.</p></article>
        </div>
      </section>

      <section className="landing-cta">
        <div><p className="landing-kicker">YOUR NEXT CHAPTER STARTS HERE</p><h2>There’s a stage for everyone.</h2></div>
        <div className="landing-cta-actions">
          <button type="button" className="landing-primary" onClick={() => onGetStarted('ARTIST')}>I’m an artist <span aria-hidden="true">↗</span></button>
          <button type="button" className="landing-secondary" onClick={() => onGetStarted('HOST')}>I’m hosting an event</button>
        </div>
      </section>
      <footer className="landing-footer"><Brand /><span>Made for the moments that move us.</span><button type="button" onClick={onSignIn}>Member log in</button></footer>
    </main>
  )
}
