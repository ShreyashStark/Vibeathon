import { useEffect, useState } from 'react'
import { api } from '../api'
import StatusBanner from '../components/StatusBanner'

export default function DashboardPage() {
  const [summary, setSummary] = useState(null)
  const [today, setToday] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    async function load() {
      setLoading(true)
      setError('')
      try {
        const [dash, reservations] = await Promise.all([
          api.dashboard(),
          api.reservationsToday(),
        ])
        if (!cancelled) {
          setSummary(dash)
          setToday(reservations)
        }
      } catch (err) {
        if (!cancelled) setError(err.message)
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    load()
    return () => { cancelled = true }
  }, [])

  if (loading) return <div className="loading">Loading dashboard…</div>

  return (
    <>
      <div className="page-header">
        <div>
          <h2>Restaurant Dashboard</h2>
          <p>Live overview of tables, reservations, and waitlist</p>
        </div>
      </div>
      <StatusBanner message={error} variant="error" onClose={() => setError('')} />

      {summary ? (
        <div className="cards">
          <div className="card"><div className="label">Total tables</div><div className="value">{summary.totalTables}</div></div>
          <div className="card card--available"><div className="label">Available</div><div className="value">{summary.availableTables}</div></div>
          <div className="card card--reserved"><div className="label">Reserved</div><div className="value">{summary.reservedTables}</div></div>
          <div className="card card--occupied"><div className="label">Occupied</div><div className="value">{summary.occupiedTables}</div></div>
          <div className="card"><div className="label">Cleaning</div><div className="value">{summary.cleaningTables}</div></div>
          <div className="card card--waiting"><div className="label">Waiting</div><div className="value">{summary.waitingCustomers}</div></div>
          <div className="card"><div className="label">Today&apos;s reservations</div><div className="value">{summary.todaysReservations}</div></div>
        </div>
      ) : null}

      <section className="panel">
        <h3>Today&apos;s reservations</h3>
        {today.length === 0 ? (
          <p className="loading">No reservations scheduled for today.</p>
        ) : (
          <table className="data-table">
            <thead>
              <tr>
                <th>Time</th>
                <th>Guest</th>
                <th>Party</th>
                <th>Table</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {today.map((r) => (
                <tr key={r.id}>
                  <td>{r.startTime?.slice(0, 5)} – {r.endTime?.slice(0, 5)}</td>
                  <td>{r.customerName}</td>
                  <td>{r.guestCount}</td>
                  <td>{r.tableNumber ?? '—'}</td>
                  <td><span className={`status-pill ${r.status}`}>{r.status}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </>
  )
}