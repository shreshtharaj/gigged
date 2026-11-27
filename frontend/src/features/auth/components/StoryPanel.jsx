import Brand from '../../../shared/components/Brand.jsx'

export default function StoryPanel() {
  return (
    <aside className="story-panel">
      <header className="topbar">
        <Brand />
        <span className="pilot-label"><i /> EARLY ACCESS</span>
      </header>
      <div className="story-content">
        <p className="eyebrow">GOOD EVENTS START HERE</p>
        <h1>Make room<br />for <em>great</em> talent.</h1>
        <p className="story-copy">A more human way to find performers, discover opportunities, and bring an event to life.</p>
        <div className="orbit-note" aria-label="Gigged connects hosts and artists">
          <span className="orbit-line" />
          <span className="orbit-dot dot-one" />
          <span className="orbit-dot dot-two" />
          <span className="orbit-label label-one">THE HOST</span>
          <span className="orbit-label label-two">THE ARTIST</span>
          <span className="orbit-center" aria-hidden="true">G</span>
        </div>
      </div>
      <footer className="story-footer"><span>01</span> A stage for every kind of talent</footer>
    </aside>
  )
}