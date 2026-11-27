export default function Brand({ className = 'wordmark' }) {
  return (
    <a className={className} href="/" aria-label="Gigged home">
      gigged<span>.</span>
    </a>
  )
}