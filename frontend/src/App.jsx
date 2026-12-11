import { useEffect, useState } from 'react'
import LandingPage from './pages/LandingPage'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import DashboardPage from './pages/DashboardPage'
import TablesPage from './pages/TablesPage'
import ReservationsPage from './pages/ReservationsPage'
import CustomerBookingPage from './pages/CustomerBookingPage'
import WaitlistPage from './pages/WaitlistPage'
import CustomerDashboard from './pages/CustomerDashboard'
import { api, clearSession, saveSession } from './api'
import { floorStatus } from './restaurantValidation'
import './restaurant.css'
import './auth.css'

const STAFF_NAV = [
  { id: 'dashboard', label: 'Dashboard' },
  { id: 'tables', label: 'Tables' },
  { id: 'reservations', label: 'Reservations' },
  { id: 'book', label: 'Book for guest' },
  { id: 'waitlist', label: 'Waitlist' },
]

function App() {
  const [screen, setScreen] = useState('landing')
  const [user, setUser] = useState(null)
  const [view, setView] = useState('dashboard')
  const [tables, setTables] = useState([])
  const [previewTables, setPreviewTables] = useState([])

  useEffect(() => {
    const token = sessionStorage.getItem('smartseat-token')
    if (!token) return
    api.me()
      .then((account) => {
        saveSession(token, account)
        setUser(account)
        setScreen('app')
      })
      .catch(() => clearSession())
  }, [])

  useEffect(() => {
    if (screen !== 'app' || user?.role === 'CUSTOMER') return
    api.tables().then(setTables).catch(() => setTables([]))
  }, [screen, view, user])

  function enter(account, token) {
    saveSession(token, account)
    setUser(account)
    setScreen('app')
  }

  async function logout() {
    try { await api.logout() } catch { /* session may already be gone */ }
    clearSession()
    setUser(null)
    setScreen('landing')
  }

  if (screen === 'login') {
    return (
      <LoginPage
        onGoToRegister={() => setScreen('register')}
        onSuccess={(account, _message, token) => enter(account, token)}
      />
    )
  }

  if (screen === 'register') {
    return (
      <RegisterPage
        onGoToLogin={() => setScreen('login')}
        onSuccess={(account, token) => enter(account, token)}
      />
    )
  }

  if (screen === 'explore') {
    return (
      <main className="main public-preview">
        <div className="page-header">
          <div>
            <h2>Tables tonight</h2>
            <p>Live floor data. Sign in to reserve one.</p>
          </div>
          <button type="button" className="secondary" onClick={() => setScreen('landing')}>Back</button>
        </div>
        <PublicFloor tables={previewTables} />
      </main>
    )
  }

  if (screen === 'landing') {
    return (
      <LandingPage
        onLogin={() => setScreen('login')}
        onRegister={() => setScreen('register')}
        onExplore={() => {
          api.tables().then(setPreviewTables).catch(() => setPreviewTables([]))
          setScreen('explore')
        }}
      />
    )
  }

  const staff = user && user.role !== 'CUSTOMER'

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <h1>SmartSeat</h1>
          <p>{staff ? 'Staff floor' : 'Your reservations'}</p>
        </div>
        {staff ? (
          <nav className="nav" aria-label="Staff">
            {STAFF_NAV.map((item) => (
              <button key={item.id} type="button" className={view === item.id ? 'active' : ''} onClick={() => setView(item.id)}>
                {item.label}
              </button>
            ))}
          </nav>
        ) : null}
        <div className="sidebar-foot">
          <p>{user?.fullName}</p>
          <p className="role-tag">{user?.role}</p>
          <button type="button" className="secondary" onClick={logout}>Log out</button>
        </div>
      </aside>
      <main className="main">
        {staff && view === 'dashboard' && <DashboardPage />}
        {staff && view === 'tables' && <TablesPage />}
        {staff && view === 'reservations' && <ReservationsPage tables={tables} />}
        {staff && view === 'book' && <CustomerBookingPage />}
        {staff && view === 'waitlist' && <WaitlistPage />}
        {!staff && user && <CustomerDashboard user={user} />}
      </main>
    </div>
  )
}

export default App

function PublicFloor({ tables }) {
  if (!tables.length) return <p className="empty">No tables are published yet.</p>
  return (
    <div className="floor-grid">
      {tables.map((t) => (
        <div key={t.id} className={`table-card status-${floorStatus(t)}`}>
          <div className="num">Table {t.tableNumber}</div>
          <div className="meta">Seats {t.capacity}</div>
          <span className={`status-pill ${floorStatus(t)}`}>{floorStatus(t)}</span>
        </div>
      ))}
    </div>
  )
}
