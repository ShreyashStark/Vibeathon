import { useState } from 'react'
import { postJson } from '../api'
import PasswordField from '../components/PasswordField'
import StatusBanner from '../components/StatusBanner'
import TextField from '../components/TextField'
import { validateEmail, validateFullName, validatePassword, validatePhoneDigits } from '../validation'

const emptyForm = {
  fullName: '',
  email: '',
  phone: '',
  password: '',
  confirmPassword: '',
}

export default function RegisterPage({ onGoToLogin, onSuccess }) {
  const [form, setForm] = useState(emptyForm)
  const [errors, setErrors] = useState({})
  const [status, setStatus] = useState(null)
  const [loading, setLoading] = useState(false)

  function updateField(name, value) {
    setForm((current) => ({ ...current, [name]: value }))
    setErrors((current) => ({ ...current, [name]: '' }))
    setStatus(null)
  }

  function validate() {
    const next = {}
    const nameError = validateFullName(form.fullName)
    if (nameError) {
      next.fullName = nameError
    }

    const emailError = validateEmail(form.email)
    if (emailError) {
      next.email = emailError
    }

    const phoneMessage = validatePhoneDigits(form.phone)
    if (phoneMessage) {
      next.phone = phoneMessage
    }

    const passwordError = validatePassword(form.password)
    if (passwordError) {
      next.password = passwordError
    }

    if (!form.confirmPassword) {
      next.confirmPassword = 'Confirm password is required'
    } else if (form.password !== form.confirmPassword) {
      next.confirmPassword = 'Password and confirm password do not match.'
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
      const data = await postJson('/api/auth/register', {
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        phone: form.phone.trim(),
        password: form.password,
        confirmPassword: form.confirmPassword,
      })
      if (onSuccess && data.token && data.user) {
        onSuccess(data.user, data.token)
        return
      }
      setForm(emptyForm)
      setStatus({
        type: 'success',
        message: data.message || 'Registration successful. You can log in now.',
      })
    } catch (error) {
      setStatus({ type: 'error', message: error.message })
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card">
        <h1>Create account</h1>
        <p className="subtitle">Create a guest account. Staff accounts are issued by an administrator.</p>
        <StatusBanner status={status} />
        <p className="hint"><span className="asterisk">*</span> Required fields</p>
        <form onSubmit={handleSubmit} noValidate aria-busy={loading}>
          <TextField
            id="fullName"
            label="Full name"
            value={form.fullName}
            required
            onChange={(event) => updateField('fullName', event.target.value)}
            autoComplete="name"
            error={errors.fullName}
          />
          <TextField
            id="email"
            label="Email address"
            type="email"
            inputMode="email"
            value={form.email}
            required
            onChange={(event) => updateField('email', event.target.value)}
            autoComplete="email"
            error={errors.email}
          />
          <TextField
            id="phone"
            label="Phone number"
            value={form.phone}
            required
            onChange={(event) => updateField('phone', event.target.value)}
            autoComplete="tel"
            error={errors.phone}
          />
          <PasswordField
            id="password"
            label="Password"
            value={form.password}
            required
            onChange={(event) => updateField('password', event.target.value)}
            autoComplete="new-password"
            error={errors.password}
          />
          <p className="hint">Use at least 8 characters.</p>
          <PasswordField
            id="confirmPassword"
            label="Confirm password"
            value={form.confirmPassword}
            required
            onChange={(event) => updateField('confirmPassword', event.target.value)}
            autoComplete="new-password"
            error={errors.confirmPassword}
          />
          <button className="primary" type="submit" disabled={loading}>
            {loading ? <span className="spinner" aria-hidden="true" /> : null}
            {loading ? 'Creating account...' : 'Register'}
          </button>
        </form>
        <p className="switch-row">
          Already have an account?{' '}
          <button type="button" className="linkish" onClick={onGoToLogin}>
            Log in
          </button>
        </p>
      </section>
    </main>
  )
}
