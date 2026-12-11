import { useCallback, useEffect, useState } from 'react'
import { api } from '../api'
import StatusBanner from '../components/StatusBanner'
import { CLOSE, OPEN, floorStatus, todayInputValue, validateReservation } from '../restaurantValidation'

const emptyForm = () => ({
  customerName: '',
  phone: '',
  guestCount: 2,
  reservationDate: new Date().toISOString().slice(0, 10),
  startTime: '19:00',
  specialRequests: '',
  tableId: '',
  autoAssign: true,
})

export default function ReservationsPage({ tables }) {
  const [rows, setRows] = useState([])
  const [form, setForm] = useState(emptyForm())
  const [editingId, setEditingId] = useState(null)
  const [search, setSearch] = useState('')
  const [dateFilter, setDateFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [banner, setBanner] = useState({ msg: '', variant: 'info' })
  const [fieldErrors, setFieldErrors] = useState({})

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const data = await api.reservations({
        q: search || undefined,
        date: dateFilter || undefined,
      })
      setRows(data)
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    } finally {
      setLoading(false)
    }
  }, [search, dateFilter])

  useEffect(() => { load() }, [load])

  function onChange(e) {
    const { name, value, type, checked } = e.target
    setForm((f) => ({
      ...f,
      [name]: type === 'checkbox' ? checked : name === 'guestCount' ? Number(value) : value,
    }))
    setFieldErrors((prev) => ({ ...prev, [name]: '' }))
  }

  function startEdit(r) {
    setEditingId(r.id)
    setForm({
      customerName: r.customerName,
      phone: r.phone,
      guestCount: r.guestCount,
      reservationDate: r.reservationDate,
      startTime: r.startTime?.slice(0, 5) ?? '19:00',
      specialRequests: r.specialRequests ?? '',
      tableId: r.tableId ? String(r.tableId) : '',
      autoAssign: !r.tableId,
    })
  }

  function resetForm() {
    setEditingId(null)
    setForm(emptyForm())
  }

  async function submit(e) {
    e.preventDefault()
    setSaving(true)
    setBanner({ msg: '', variant: 'info' })
    const errors = validateReservation(form, tables)
    if (Object.keys(errors).length) {
      setFieldErrors(errors)
      setSaving(false)
      return
    }
    setFieldErrors({})
    const body = {
      customerName: form.customerName,
      phone: form.phone,
      guestCount: form.guestCount,
      reservationDate: form.reservationDate,
      startTime: form.startTime,
      specialRequests: form.specialRequests || null,
      autoAssign: form.autoAssign,
      tableId: form.tableId ? Number(form.tableId) : null,
    }
    try {
      const result = editingId
        ? await api.updateReservation(editingId, body)
        : await api.createReservation(body)
      let msg = editingId ? 'Reservation updated.' : 'Reservation created.'
      if (result.waitlistSuggested) {
        msg += ' No table was free — add the guest to the waitlist or try another time.'
      } else if (result.tableNumber) {
        msg += ` Table ${result.tableNumber} assigned.`
      }
      setBanner({ msg, variant: result.waitlistSuggested ? 'info' : 'success' })
      resetForm()
      load()
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    } finally {
      setSaving(false)
    }
  }

  async function cancel(id) {
    if (!window.confirm('Cancel this reservation?')) return
    try {
      await api.cancelReservation(id)
      setBanner({ msg: 'Reservation cancelled.', variant: 'success' })
      load()
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    }
  }

  async function seat(id) {
    try {
      await api.seatReservation(id)
      setBanner({ msg: 'Guests seated.', variant: 'success' })
      load()
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    }
  }

  async function checkout(id) {
    if (!window.confirm('Check out this party and mark the table for cleaning?')) return
    try {
      await api.checkoutReservation(id)
      setBanner({ msg: 'Checkout complete. Table marked for cleaning.', variant: 'success' })
      load()
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    }
  }

  return (
    <>
      <div className="page-header">
        <div>
          <h2>Reservations</h2>
          <p>Create, edit, assign tables, seat, and checkout</p>
        </div>
      </div>
      <StatusBanner message={banner.msg} variant={banner.variant} onClose={() => setBanner({ msg: '', variant: 'info' })} />

      <section className="panel">
        <h3>{editingId ? `Edit reservation #${editingId}` : 'New reservation'}</h3>
        <p className="req-note"><span className="asterisk">*</span> Required fields</p>
        <form onSubmit={submit}>
          <div className="form-grid">
            <label>Customer name <span className="asterisk">*</span>
              <input className={fieldErrors.customerName ? 'invalid' : ''} name="customerName" value={form.customerName} onChange={onChange} required />
              {fieldErrors.customerName ? <span className="field-error">{fieldErrors.customerName}</span> : null}
            </label>
            <label>Phone <span className="asterisk">*</span>
              <input className={fieldErrors.phone ? 'invalid' : ''} name="phone" value={form.phone} onChange={onChange} required />
              {fieldErrors.phone ? <span className="field-error">{fieldErrors.phone}</span> : null}
            </label>
            <label>Guests <span className="asterisk">*</span>
              <input className={fieldErrors.guestCount ? 'invalid' : ''} name="guestCount" type="number" min={1} max={20} value={form.guestCount} onChange={onChange} required />
              {fieldErrors.guestCount ? <span className="field-error">{fieldErrors.guestCount}</span> : null}
            </label>
            <label>Date <span className="asterisk">*</span>
              <input className={fieldErrors.reservationDate ? 'invalid' : ''} name="reservationDate" type="date" min={todayInputValue()} value={form.reservationDate} onChange={onChange} required />
              {fieldErrors.reservationDate ? <span className="field-error">{fieldErrors.reservationDate}</span> : null}
            </label>
            <label>Time ({OPEN}–{CLOSE}) <span className="asterisk">*</span>
              <input className={fieldErrors.startTime ? 'invalid' : ''} name="startTime" type="time" min={OPEN} max="21:59" value={form.startTime} onChange={onChange} required />
              {fieldErrors.startTime ? <span className="field-error">{fieldErrors.startTime}</span> : null}
            </label>
            <label className="optional">
              Table
              <select className={fieldErrors.tableId ? 'invalid' : ''} name="tableId" value={form.tableId} onChange={onChange}>
                <option value="">Auto-assign smallest table</option>
                {(tables || []).map((t) => (
                  <option key={t.id} value={t.id} disabled={t.status === 'OCCUPIED' || t.status === 'CLEANING' || t.status === 'INACTIVE'}>
                    Table {t.tableNumber} (seats {t.capacity}) — {floorStatus(t)}
                  </option>
                ))}
              </select>
              {fieldErrors.tableId ? <span className="field-error">{fieldErrors.tableId}</span> : null}
            </label>
            <label className="optional full">Special requests
              <textarea name="specialRequests" maxLength={500} value={form.specialRequests} onChange={onChange} />
              {fieldErrors.specialRequests ? <span className="field-error">{fieldErrors.specialRequests}</span> : null}
            </label>
            <label className="optional">
              Auto-assign if no table is selected
              <input name="autoAssign" type="checkbox" checked={form.autoAssign} onChange={onChange} />
            </label>
          </div>
          <div className="btn-row">
            <button type="submit" className="primary" disabled={saving}>{saving ? 'Saving…' : editingId ? 'Update' : 'Create'}</button>
            {editingId ? <button type="button" className="secondary" onClick={resetForm}>Cancel edit</button> : null}
          </div>
        </form>
      </section>

      <section className="panel">
        <h3>All reservations</h3>
        <div className="toolbar">
          <input placeholder="Search name or phone" value={search} onChange={(e) => setSearch(e.target.value)} />
          <input type="date" value={dateFilter} onChange={(e) => setDateFilter(e.target.value)} />
          <button type="button" className="secondary" onClick={load}>Refresh</button>
        </div>
        {loading ? <div className="loading">Loading…</div> : rows.length === 0 ? (
          <p className="empty">No reservations match this search.</p>
        ) : (
          <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Date</th>
                <th>Time</th>
                <th>Guest</th>
                <th>Party</th>
                <th>Table</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.id}>
                  <td>{r.reservationDate}</td>
                  <td>{r.startTime?.slice(0, 5)}</td>
                  <td>{r.customerName}</td>
                  <td>{r.guestCount}</td>
                  <td>{r.tableNumber ?? '—'}</td>
                  <td><span className={`status-pill ${r.status}`}>{r.status}</span></td>
                  <td>
                    <div className="btn-row" style={{ margin: 0 }}>
                      <button type="button" className="secondary" onClick={() => startEdit(r)}>Edit</button>
                      {r.status === 'CONFIRMED' || r.status === 'PENDING' ? (
                        <button type="button" className="primary" disabled={!r.tableId} title={r.tableId ? 'Seat guests' : 'Assign a table first'} onClick={() => seat(r.id)}>Seat</button>
                      ) : null}
                      {r.status === 'SEATED' ? (
                        <button type="button" className="secondary" onClick={() => checkout(r.id)}>Checkout</button>
                      ) : null}
                      {r.status !== 'CANCELLED' && r.status !== 'COMPLETED' ? (
                        <button type="button" className="danger" onClick={() => cancel(r.id)}>Cancel</button>
                      ) : null}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          </div>
        )}
      </section>
    </>
  )
}