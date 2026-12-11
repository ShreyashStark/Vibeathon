import { useState } from 'react'
import { postJson } from '../api'
import PasswordField from '../components/PasswordField'
import StatusBanner from '../components/StatusBanner'
import TextField from '../components/TextField'
import { validateEmail } from '../validation'

export default function LoginPage({ onGoToRegister, onSuccess }) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [accountType, setAccountType] = useState('CUSTOMER')
  const [errors, setErrors] = useState({})
  const [status, setStatus] = useState(null)
  const [loading, setLoading] = useState(false)

  function validate() {
    const next = {}
    const emailError = validateEmail(email)
    if (emailError) {
      next.email = emailError
    }
    if (!password) {
      next.password = 'Please enter a password.'
    } else if (password.length > 72) {
      next.password = 'Password must be at most 72 characters'
    }
    return next
  }

  async function handleSubmit(event) {
    event.preventDefault()
    if (loading) {
      return
    }

    const nextErrors = validate()
    setErrors(nextErrors)
    if (Object.keys(nextErrors).length > 0) {
      setStatus({ type: 'error', message: 'Please fix the highlighted fields.' })
      return
    }

    setLoading(true)
    setStatus(null)
    try {
      const data = await postJson('/api/auth/login', {
        email: email.trim(),
        password,
        accountType,
      })
      if (!data.user) {
        throw new Error('Login did not return a user.')
      }
      onSuccess(data.user, data.message || 'Login successful', data.token)
    } catch (error) {
      setStatus({ type: 'error', message: error.message })
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card">
        <h1>Log in</h1>
        <p className="subtitle">Use the email and password from your account.</p>
        <StatusBanner status={status} />
        <p className="hint"><span className="asterisk">*</span> Required fields</p>
        <form onSubmit={handleSubmit} noValidate aria-busy={loading}>
          <TextField
            id="loginEmail"
            label="Email address"
            type="email"
            inputMode="email"
            value={email}
            required
            onChange={(event) => {
              setEmail(event.target.value)
              setErrors((current) => ({ ...current, email: '' }))
              setStatus(null)
            }}
            autoComplete="email"
            error={errors.email}
          />
          <label className="hint">
            Account type <span className="asterisk">*</span>
            <select value={accountType} onChange={(event) => setAccountType(event.target.value)}>
              <option value="CUSTOMER">Customer</option>
              <option value="STAFF">Restaurant staff</option>
            </select>
          </label>
          <PasswordField
            id="loginPassword"
            label="Password"
            value={password}
            required
            onChange={(event) => {
              setPassword(event.target.value)
              setErrors((current) => ({ ...current, password: '' }))
              setStatus(null)
            }}
            autoComplete="current-password"
            error={errors.password}
          />
          <button className="primary" type="submit" disabled={loading}>
            {loading ? <span className="spinner" aria-hidden="true" /> : null}
            {loading ? 'Signing in...' : 'Log in'}
          </button>
        </form>
        <p className="switch-row">
          New here?{' '}
          <button type="button" className="linkish" onClick={onGoToRegister}>
            Create an account
          </button>
        </p>
      </section>
    </main>
  )
}
