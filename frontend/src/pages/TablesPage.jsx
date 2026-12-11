import { useCallback, useEffect, useState } from 'react'
import { api, putJson } from '../api'
import { floorStatus } from '../restaurantValidation'
import StatusBanner from '../components/StatusBanner'

export default function TablesPage() {
  const [tables, setTables] = useState([])
  const [selected, setSelected] = useState(null)
  const [loading, setLoading] = useState(true)
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [capacityFilter, setCapacityFilter] = useState(0)
  const [draft, setDraft] = useState({ tableNumber: '', capacity: 2, status: 'AVAILABLE', gridRow: 0, gridCol: 0 })
  const [banner, setBanner] = useState({ msg: '', variant: 'info' })

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const data = await api.tables()
      setTables(data)
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  const visible = tables.filter((t) => (
    (statusFilter === 'ALL' || floorStatus(t) === statusFilter)
    && (capacityFilter === 0 || t.capacity >= capacityFilter)
  ))

  async function addTable(e) {
    e.preventDefault()
    const tableNumber = Number(draft.tableNumber)
    const capacity = Number(draft.capacity)
    if (!Number.isInteger(tableNumber) || tableNumber < 1) {
      setBanner({ msg: 'Table number must be a positive whole number.', variant: 'error' })
      return
    }
    if (!Number.isInteger(capacity) || capacity < 1 || capacity > 20) {
      setBanner({ msg: 'Capacity must be between 1 and 20.', variant: 'error' })
      return
    }
    try {
      await api.createTable({ ...draft, tableNumber, capacity, status: 'AVAILABLE' })
      setBanner({ msg: `Table ${tableNumber} added.`, variant: 'success' })
      setDraft({ tableNumber: '', capacity: 2, status: 'AVAILABLE', gridRow: 0, gridCol: 0 })
      load()
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    }
  }

  const active = tables.find((t) => t.id === selected)

  async function markAvailable() {
    if (!active) return
    try {
      await putJson(`/api/tables/${active.id}`, {
        tableNumber: active.tableNumber,
        capacity: active.capacity,
        status: 'AVAILABLE',
        gridRow: active.gridRow,
        gridCol: active.gridCol,
      })
      setBanner({ msg: `Table ${active.tableNumber} is available again.`, variant: 'success' })
      load()
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    }
  }

  return (
    <>
      <div className="page-header">
        <div>
          <h2>Table management</h2>
          <p>Visual floor plan — select a table for details</p>
        </div>
      </div>
      <StatusBanner message={banner.msg} variant={banner.variant} onClose={() => setBanner({ msg: '', variant: 'info' })} />

      <section className="panel">
        <h3>Add a table</h3>
        <p className="req-note"><span className="asterisk">*</span> Required fields</p>
        <form onSubmit={addTable}>
          <div className="form-grid">
            <label>Table number <span className="asterisk">*</span><input value={draft.tableNumber} onChange={(e) => setDraft({ ...draft, tableNumber: e.target.value })} required /></label>
            <label>Seats <span className="asterisk">*</span><input type="number" min={1} max={20} value={draft.capacity} onChange={(e) => setDraft({ ...draft, capacity: Number(e.target.value) })} required /></label>
          </div>
          <div className="btn-row"><button type="submit" className="primary">Add table</button></div>
        </form>
      </section>

      {loading ? <div className="loading">Loading floor plan…</div> : (
        <div className="layout-2">
          <section className="panel">
            <h3>Floor plan</h3>
            <div className="legend" aria-label="Table status colors">
              <span><i className="dot available" /> Available</span>
              <span><i className="dot reserved" /> Reserved</span>
              <span><i className="dot occupied" /> Occupied</span>
              <span><i className="dot cleaning" /> Cleaning</span>
            </div>
            <div className="toolbar">
              <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} aria-label="Filter by status">
                <option value="ALL">All statuses</option>
                <option value="AVAILABLE">Available</option>
                <option value="RESERVED">Reserved</option>
                <option value="OCCUPIED">Occupied</option>
                <option value="CLEANING">Cleaning</option>
                <option value="INACTIVE">Inactive</option>
              </select>
              <select value={capacityFilter} onChange={(e) => setCapacityFilter(Number(e.target.value))} aria-label="Filter by capacity">
                <option value={0}>Any size</option>
                <option value={2}>2+ seats</option>
                <option value={4}>4+ seats</option>
                <option value={6}>6+ seats</option>
              </select>
            </div>
            {visible.length === 0 ? (
              <p className="empty">No tables match this filter.</p>
            ) : (
            <div className="floor-grid">
              {visible.map((t) => (
                <button
                  type="button"
                  key={t.id}
                  className={`table-card status-${floorStatus(t)} ${selected === t.id ? 'selected' : ''}`}
                  onClick={() => setSelected(t.id)}
                >
                  <div className="num">Table {t.tableNumber}</div>
                  <div className="meta">Seats {t.capacity}</div>
                  <span className={`status-pill ${floorStatus(t)}`}>{floorStatus(t)}</span>
                  {t.activeReservationCustomer ? (
                    <div className="meta">{t.activeReservationCustomer}</div>
                  ) : null}
                </button>
              ))}
            </div>
            )}
          </section>

          <aside className="panel">
            <h3>Table details</h3>
            {!active ? (
              <p className="loading">Select a table from the floor plan.</p>
            ) : (
              <>
                <p><strong>ID:</strong> {active.id}</p>
                <p><strong>Number:</strong> {active.tableNumber}</p>
                <p><strong>Capacity:</strong> {active.capacity}</p>
                <p><strong>Status:</strong> <span className={`status-pill ${floorStatus(active)}`}>{floorStatus(active)}</span></p>
                {active.activeReservationId ? (
                  <p><strong>Reservation:</strong> #{active.activeReservationId} — {active.activeReservationCustomer}</p>
                ) : (
                  <p>No active reservation linked for today.</p>
                )}
                {active.status === 'CLEANING' ? (
                  <div className="btn-row">
                    <button type="button" className="primary" onClick={markAvailable}>Mark available</button>
                  </div>
                ) : null}
              </>
            )}
          </aside>
        </div>
      )}
    </>
  )
}