import { useEffect, useState } from 'react'
import Brand from '../../shared/components/Brand.jsx'
import { getReports, resolveReport } from './trustApi.js'
import './trust.css'

export default function AdminWorkspace({ session, onSignOut }) {
  const [reports, setReports] = useState([])
  const [filter, setFilter] = useState('OPEN')
  const [error, setError] = useState('')

  async function load(status = filter) {
    setError('')
    try {
      setReports(await getReports(session.accessToken, status))
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  useEffect(() => { load(filter) }, [])

  async function resolve(report, status, hideContent) {
    try {
      await resolveReport(session.accessToken, report.id, status, hideContent)
      await load(filter)
    } catch (requestError) {
      setError(requestError.message)
    }
  }

  return (
    <main className="trust-admin-shell">
      <header className="workspace-topbar">
        <Brand />
        <div className="workspace-account">
          <span>{session.user.name}</span>
          <span className="role-tag">ADMIN</span>
          <button type="button" className="text-button" onClick={onSignOut}>Sign out</button>
        </div>
      </header>
      <div className="trust-admin-content">
        <p className="eyebrow">PLATFORM MODERATION</p>
        <h1>Content reports</h1>
        <div className="trust-filter">
          {['OPEN', 'RESOLVED', 'DISMISSED', ''].map((value) => (
            <button key={value || 'ALL'} type="button" className={filter === value ? 'selected' : ''} onClick={() => { setFilter(value); load(value) }}>
              {value || 'ALL'}
            </button>
          ))}
        </div>
        {error && <p className="workspace-error" role="alert">{error}</p>}
        <div className="report-list">
          {reports.map((report) => (
            <article key={report.id} className="report-card">
              <div>
                <strong>{report.targetType}</strong>
                <span className="booking-status">{report.status}</span>
              </div>
              <p><b>Target:</b> {report.targetId}</p>
              <p>{report.reason}</p>
              {report.status === 'OPEN' && (
                <div className="gig-actions">
                  <button type="button" className="primary-button" onClick={() => resolve(report, 'RESOLVED', true)}>Hide content</button>
                  <button type="button" className="secondary-button" onClick={() => resolve(report, 'DISMISSED', false)}>Dismiss</button>
                </div>
              )}
            </article>
          ))}
          {reports.length === 0 && <p className="workspace-state">No reports match this filter.</p>}
        </div>
      </div>
    </main>
  )
}
