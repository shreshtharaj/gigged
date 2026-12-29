import { useState } from 'react'
import Brand from '../../../shared/components/Brand.jsx'

const emptyForm = { name: '', email: '', phoneNumber: '', password: '' }

export default function AuthForm({
  busy,
  notice: externalNotice,
  initialMode = 'register',
  initialRole = 'ARTIST',
  onAuthenticate,
  onRequestOtp,
  onCompleteOtp,
}) {
  const [mode, setMode] = useState(initialMode)
  const [role, setRole] = useState(initialRole)
  const [loginMethod, setLoginMethod] = useState('password')
  const [channel, setChannel] = useState('EMAIL')
  const [showPassword, setShowPassword] = useState(false)
  const [form, setForm] = useState(emptyForm)
  const [fieldErrors, setFieldErrors] = useState({})
  const [notice, setNotice] = useState('')
  const [status, setStatus] = useState('')
  const [challenge, setChallenge] = useState(null)
  const [code, setCode] = useState('')
  const [pendingCredentials, setPendingCredentials] = useState(null)
  const isRegister = mode === 'register'
  const isOtpLogin = !isRegister && loginMethod === 'otp'

  function updateField(event) {
    const { name, value } = event.target
    setForm((current) => ({ ...current, [name]: value }))
    setFieldErrors((current) => ({ ...current, [name]: '' }))
    setNotice('')
    setStatus('')
  }

  function switchMode(nextMode) {
    setMode(nextMode)
    setLoginMethod('password')
    setChannel('EMAIL')
    setFieldErrors({})
    setNotice('')
    setStatus('')
    setChallenge(null)
    setPendingCredentials(null)
    setCode('')
    setForm(emptyForm)
  }

  function setAuthMethod(method) {
    setLoginMethod(method)
    setFieldErrors({})
    setNotice('')
    setStatus('')
    setChallenge(null)
    setCode('')
  }

  async function submit(event) {
    event.preventDefault()
    setFieldErrors({})
    setNotice('')
    setStatus('')

    if (challenge) {
      if (!/^[0-9]{6}$/.test(code)) {
        setNotice('Enter the 6-digit verification code.')
        return
      }
      const result = await onCompleteOtp(challenge.verificationId, code, isRegister)
      if (!result.ok) {
        setFieldErrors(result.fieldErrors)
        setNotice(result.message)
      }
      return
    }

    if (!event.currentTarget.checkValidity()) {
      event.currentTarget.reportValidity()
      return
    }

    if (isRegister || isOtpLogin) {
      const credentials = {
        ...form,
        mode,
        role,
        channel,
      }
      const result = await onRequestOtp(credentials)
      if (!result.ok) {
        setFieldErrors(result.fieldErrors)
        setNotice(result.message)
        return
      }
      setChallenge(result.challenge)
      setPendingCredentials(credentials)
      setCode('')
      setStatus(`We sent a verification code to ${result.challenge.destination}.`)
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

  async function resendCode() {
    if (!pendingCredentials || busy) return
    setNotice('')
    setStatus('')
    const result = await onRequestOtp(pendingCredentials)
    if (!result.ok) {
      setNotice(result.message)
      return
    }
    setChallenge(result.challenge)
    setCode('')
    setStatus(`A new verification code was sent to ${result.challenge.destination}.`)
  }

  const visibleNotice = notice || externalNotice
  const verifyingBySms = channel === 'SMS'

  return (
    <>
      <div className="form-wrap">
        <div className="mobile-brand"><Brand /></div>
        {!challenge && (
          <div className="mode-switch" role="tablist" aria-label="Account action">
            <button type="button" role="tab" aria-selected={isRegister} className={isRegister ? 'active' : ''} onClick={() => switchMode('register')}>Create account</button>
            <button type="button" role="tab" aria-selected={!isRegister} className={!isRegister ? 'active' : ''} onClick={() => switchMode('login')}>Sign in</button>
          </div>
        )}

        <p className="eyebrow form-eyebrow">{challenge ? 'VERIFY YOUR ACCOUNT' : isRegister ? 'YOUR NEXT CHAPTER' : 'WELCOME BACK'}</p>
        <h2 id="form-title">{challenge ? 'Enter your code.' : isRegister ? 'Join the scene.' : 'Pick up where you left off.'}</h2>
        <p className="form-intro">
          {challenge
            ? `Enter the 6-digit code sent to ${challenge.destination}. It expires in 5 minutes.`
            : isRegister
              ? 'Create your free account and verify your email or phone.'
              : 'Sign in with your password or a one-time verification code.'}
        </p>

        {!challenge && isRegister && (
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

        {!challenge && !isRegister && (
          <div className="auth-method-switch" role="group" aria-label="Sign-in method">
            <button type="button" className={loginMethod === 'password' ? 'selected' : ''} onClick={() => setAuthMethod('password')} aria-pressed={loginMethod === 'password'}>Password</button>
            <button type="button" className={loginMethod === 'otp' ? 'selected' : ''} onClick={() => setAuthMethod('otp')} aria-pressed={loginMethod === 'otp'}>One-time code</button>
          </div>
        )}

        {!challenge && (isRegister || isOtpLogin) && (
          <div className="auth-method-switch" role="group" aria-label="Verification delivery method">
            <button type="button" className={channel === 'EMAIL' ? 'selected' : ''} onClick={() => setChannel('EMAIL')} aria-pressed={channel === 'EMAIL'}>Email</button>
            <button type="button" className={channel === 'SMS' ? 'selected' : ''} onClick={() => setChannel('SMS')} aria-pressed={channel === 'SMS'}>Text message</button>
          </div>
        )}

        <form onSubmit={submit} noValidate>
          {!challenge && isRegister && (
            <label className="field">
              <span>Your name</span>
              <input name="name" autoComplete="name" value={form.name} onChange={updateField} required maxLength={100} placeholder="e.g. Aanya Sharma" aria-invalid={Boolean(fieldErrors.name)} />
              {fieldErrors.name && <small className="field-error">{fieldErrors.name}</small>}
            </label>
          )}
          {!challenge && (isRegister || (!isOtpLogin || channel === 'EMAIL')) && (
            <label className="field">
              <span>Email address</span>
              <input name="email" type="email" autoComplete="email" value={form.email} onChange={updateField} required maxLength={254} placeholder="you@example.com" aria-invalid={Boolean(fieldErrors.email)} />
              {fieldErrors.email && <small className="field-error">{fieldErrors.email}</small>}
            </label>
          )}
          {!challenge && (isRegister || (isOtpLogin && verifyingBySms)) && (
            <label className="field">
              <span>{isRegister ? 'Phone number (optional)' : 'Phone number'}</span>
              <input
                name="phoneNumber"
                type="tel"
                autoComplete="tel"
                value={form.phoneNumber}
                onChange={updateField}
                required={!isRegister || channel === 'SMS'}
                maxLength={16}
                pattern="^\+[1-9][0-9]{7,14}$"
                placeholder="+14155552671"
                aria-invalid={Boolean(fieldErrors.phoneNumber)}
              />
              <small className="auth-help">Include the country code, for example +14155552671.</small>
              {fieldErrors.phoneNumber && <small className="field-error">{fieldErrors.phoneNumber}</small>}
            </label>
          )}
          {!challenge && (isRegister || loginMethod === 'password') && (
            <label className="field">
              <span>Password</span>
              <span className="password-entry">
                <input name="password" type={showPassword ? 'text' : 'password'} autoComplete={isRegister ? 'new-password' : 'current-password'} value={form.password} onChange={updateField} required minLength={8} maxLength={72} placeholder={isRegister ? 'At least 8 characters' : 'Enter your password'} aria-invalid={Boolean(fieldErrors.password)} />
                <button type="button" className="password-toggle" onClick={() => setShowPassword((visible) => !visible)}>{showPassword ? 'Hide' : 'Show'}</button>
              </span>
              {fieldErrors.password && <small className="field-error">{fieldErrors.password}</small>}
            </label>
          )}
          {challenge && (
            <>
              <label className="field">
                <span>6-digit verification code</span>
                <input
                  name="code"
                  type="text"
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  value={code}
                  onChange={(event) => setCode(event.target.value.replace(/\D/g, '').slice(0, 6))}
                  required
                  minLength={6}
                  maxLength={6}
                  pattern="[0-9]{6}"
                  autoFocus
                  aria-label="6-digit verification code"
                />
              </label>
              <button type="button" className="auth-resend-button" onClick={resendCode} disabled={busy}>Resend code</button>
              <button type="button" className="auth-resend-button" onClick={() => { setChallenge(null); setCode(''); setStatus(''); setNotice('') }}>Use a different {challenge.channel === 'SMS' ? 'phone' : 'email'}</button>
            </>
          )}
          {visibleNotice && <p className="form-notice" role="alert">{visibleNotice}</p>}
          {status && <p className="auth-status" role="status">{status}</p>}
          <button className="submit-button" type="submit" disabled={busy}>
            <span>{busy ? 'One moment...' : challenge ? 'Verify and continue' : isRegister || isOtpLogin ? 'Send verification code' : 'Sign in'}</span>
            <span className="button-arrow" aria-hidden="true">↗</span>
          </button>
        </form>

        <p className="terms-note">By continuing, you agree to use Gigged respectfully. Account terms will be available before public launch.</p>
      </div>
      <div className="form-footer"><span>© 2026 Gigged</span><span>Artists and hosts, together.</span></div>
    </>
  )
}
