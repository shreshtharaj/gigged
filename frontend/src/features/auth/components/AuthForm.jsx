import { useState } from 'react'
import Brand from '../../../shared/components/Brand.jsx'

const emptyForm = { name: '', email: '', password: '', confirmPassword: '' }

export default function AuthForm({ busy, notice: externalNotice, initialMode = 'register', onAuthenticate }) {
  const [mode, setMode] = useState(initialMode)
  const [role, setRole] = useState('ARTIST')
  const [form, setForm] = useState(emptyForm)
  const [fieldErrors, setFieldErrors] = useState({})
  const [notice, setNotice] = useState('')
  const isRegister = mode === 'register'

  function updateField(event) {
    const { name, value } = event.target
    setForm((current) => ({ ...current, [name]: value }))
    setFieldErrors((current) => ({ ...current, [name]: '' }))
    setNotice('')
  }

  function switchMode(nextMode) {
    setMode(nextMode)
    setFieldErrors({})
    setNotice('')
    setForm(emptyForm)
  }

  async function submit(event) {
    event.preventDefault()
    setFieldErrors({})
    setNotice('')

    if (!event.currentTarget.checkValidity()) {
      event.currentTarget.reportValidity()
      return
    }
    if (isRegister && form.password !== form.confirmPassword) {
      setFieldErrors({ confirmPassword: 'Passwords do not match.' })
      return
    }

    const result = await onAuthenticate({ ...form, mode, role })
    if (!result.ok) {
      setFieldErrors(result.fieldErrors)
      setNotice(result.message)
      return
    }
    setForm(emptyForm)
  }

  const visibleNotice = notice || externalNotice

  return (
    <>
      <div className="form-wrap">
        <div className="mobile-brand"><Brand /></div>
        <div className="mode-switch" role="tablist" aria-label="Account action">
          <button type="button" role="tab" aria-selected={isRegister} className={isRegister ? 'active' : ''} onClick={() => switchMode('register')}>Create account</button>
          <button type="button" role="tab" aria-selected={!isRegister} className={!isRegister ? 'active' : ''} onClick={() => switchMode('login')}>Sign in</button>
        </div>

        <p className="eyebrow form-eyebrow">{isRegister ? 'YOUR NEXT CHAPTER' : 'WELCOME BACK'}</p>
        <h2 id="form-title">{isRegister ? 'Join the scene.' : 'Pick up where you left off.'}</h2>
        <p className="form-intro">{isRegister ? 'Create your free account and get started.' : 'Sign in to your Gigged account.'}</p>

        {isRegister && (
          <div className="role-field">
            <span className="field-label" id="role-label">I am here as a</span>
            <div className="role-switch" role="group" aria-labelledby="role-label">
              <button type="button" className={role === 'ARTIST' ? 'selected' : ''} onClick={() => setRole('ARTIST')} aria-pressed={role === 'ARTIST'}>
                <span className="role-icon" aria-hidden="true">A</span> Artist
              </button>
              <button type="button" className={role === 'HOST' ? 'selected' : ''} onClick={() => setRole('HOST')} aria-pressed={role === 'HOST'}>
                <span className="role-icon host-icon" aria-hidden="true">H</span> Host
              </button>
            </div>
          </div>
        )}

        <form onSubmit={submit} noValidate>
          {isRegister && (
            <label className="field">
              <span>Your name</span>
              <input name="name" autoComplete="name" value={form.name} onChange={updateField} required maxLength={100} placeholder="e.g. Aanya Sharma" aria-invalid={Boolean(fieldErrors.name)} />
              {fieldErrors.name && <small className="field-error">{fieldErrors.name}</small>}
            </label>
          )}
          <label className="field">
            <span>Email address</span>
            <input name="email" type="email" autoComplete="email" value={form.email} onChange={updateField} required maxLength={254} placeholder="you@example.com" aria-invalid={Boolean(fieldErrors.email)} />
            {fieldErrors.email && <small className="field-error">{fieldErrors.email}</small>}
          </label>
          <label className="field">
            <span>Password</span>
            <input name="password" type="password" autoComplete={isRegister ? 'new-password' : 'current-password'} value={form.password} onChange={updateField} required minLength={8} maxLength={72} placeholder={isRegister ? 'At least 8 characters' : 'Enter your password'} aria-invalid={Boolean(fieldErrors.password)} />
            {fieldErrors.password && <small className="field-error">{fieldErrors.password}</small>}
          </label>
          {isRegister && (
            <label className="field">
              <span>Confirm password</span>
              <input name="confirmPassword" type="password" autoComplete="new-password" value={form.confirmPassword} onChange={updateField} required minLength={8} maxLength={72} placeholder="Enter it once more" aria-invalid={Boolean(fieldErrors.confirmPassword)} />
              {fieldErrors.confirmPassword && <small className="field-error">{fieldErrors.confirmPassword}</small>}
            </label>
          )}
          {visibleNotice && <p className="form-notice" role="alert">{visibleNotice}</p>}
          <button className="submit-button" type="submit" disabled={busy}>
            <span>{busy ? 'One moment...' : isRegister ? 'Create my account' : 'Sign in'}</span>
            <span className="button-arrow" aria-hidden="true">↗</span>
          </button>
        </form>

        <p className="terms-note">By continuing, you agree to use Gigged respectfully. Account terms will be available before public launch.</p>
      </div>
      <div className="form-footer"><span>© 2026 Gigged</span><span>Artists and hosts, together.</span></div>
    </>
  )
}