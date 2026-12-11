import { useEffect, useState } from 'react'
import { fetchHello } from '../api'

export default function WelcomePage({ user, message, onLogout }) {
  const [hello, setHello] = useState('Connecting to Java backend...')
  const [helloError, setHelloError] = useState('')

  useEffect(() => {
    let cancelled = false
    fetchHello()
      .then((text) => {
        if (!cancelled) {
          setHello(text)
        }
      })
      .catch(() => {
        if (!cancelled) {
          setHelloError('Could not connect to Java backend.')
        }
      })
    return () => {
      cancelled = true
    }
  }, [])

  return (
    <main className="auth-page">
      <section className="auth-card">
        <p className="banner success" role="status">
          {message || 'Login successful'}
        </p>
        <h1>Hello, {user.fullName}</h1>
        <p className="subtitle">Signed in as {user.email}</p>
        {helloError ? (
          <p className="banner error" role="alert">
            {helloError}
          </p>
        ) : (
          <p className="hello-line">{hello}</p>
        )}
        <button className="secondary" type="button" onClick={onLogout}>
          Log out
        </button>
      </section>
    </main>
  )
}
