import { useCallback, useEffect, useState } from 'react'
import { api } from '../api'
import StatusBanner from '../components/StatusBanner'
import { CLOSE, OPEN, todayInputValue, validateReservation } from '../restaurantValidation'

export default function CustomerBookingPage({ user, onBooked }) {
  const [form, setForm] = useState({
    customerName: user?.fullName || '',
    phone: user?.phone || '',
    guestCount: 2,
    reservationDate: todayInputValue(),
    startTime: '18:30',
    durationMinutes: 120,
    specialRequests: '',
  })
  const [options, setOptions] = useState(null)
  const [openId, setOpenId] = useState('')
  const [chosenId, setChosenId] = useState('')
  const [confirmation, setConfirmation] = useState(null)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})

  function onChange(event) {
    const { name, value } = event.target
    setForm((current) => ({
      ...current,
      [name]: name === 'guestCount' || name === 'durationMinutes' ? Number(value) : value,
    }))
    setFieldErrors((current) => ({ ...current, [name]: '' }))
    setConfirmation(null)
  }

  const loadTables = useCallback(async (nextForm) => {
    const data = await api.availability({
      date: nextForm.reservationDate,
      startTime: nextForm.startTime,
      guestCount: nextForm.guestCount,
      durationMinutes: nextForm.durationMinutes,
    })
    const list = data.options || []
    const first = list.find((table) => table.slotStatus === 'AVAILABLE') || list[0]
    setOptions(list)
    setOpenId(first ? String(first.id) : '')
    setChosenId(first && first.slotStatus === 'AVAILABLE' ? String(first.id) : '')
    if (!list.length) {
      setOpenId('')
      setChosenId('')
    }
    return list
  }, [])

  useEffect(() => {
    const errors = validateReservation(form, [])
    if (errors.reservationDate || errors.startTime || errors.guestCount) {
      return undefined
    }
    let ignore = false
    loadTables(form).catch((err) => {
      if (!ignore) setError(err.message)
    })
    return () => {
      ignore = true
    }
  }, [form.reservationDate, form.startTime, form.guestCount, form.durationMinutes, loadTables])

  function openTable(table) {
    setOpenId(String(table.id))
    if (table.slotStatus === 'AVAILABLE') {
      setChosenId(String(table.id))
      setError('')
      return
    }
    setChosenId('')
    setError('That table is not available for this time. Select another table.')
  }

  async function findTables(event) {
    event.preventDefault()
    setError('')
    setConfirmation(null)
    const errors = validateReservation(form, [])
    if (Object.keys(errors).length) {
      setFieldErrors(errors)
      return
    }
    setFieldErrors({})
    setSaving(true)
    try {
      await loadTables(form)
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  async function confirmBooking() {
    setError('')
    const errors = validateReservation(form, [])
    if (Object.keys(errors).length) {
      setFieldErrors(errors)
      return
    }
    if (!chosenId) {
      setError('Select an available table before confirming.')
      return
    }
    setSaving(true)
    try {
      const result = await api.createReservation({
        ...form,
        tableId: Number(chosenId),
        autoAssign: false,
        durationMinutes: form.durationMinutes,
        specialRequests: form.specialRequests || null,
      })
      setConfirmation(result)
      if (onBooked) onBooked()
      await loadTables(form)
    } catch (err) {
      setError(`${err.message} Please select another table.`)
      try {
        await loadTables(form)
      } catch {
        /* the error above is the one to show */
      }
    } finally {
      setSaving(false)
    }
  }

  return (
    <>
      <div className="page-header">
        <div>
          <h2>Book a table</h2>
          <p>Choose a date and time, then open a table that fits your party.</p>
        </div>
      </div>
      <StatusBanner message={error} variant="error" onClose={() => setError('')} />

      <div className="layout-2">
        <section className="panel">
          <h3>Reservation details</h3>
          <p className="req-note"><span className="asterisk">*</span> Required fields</p>
          <form onSubmit={findTables}>
            <div className="form-grid">
              <label>Name <span className="asterisk">*</span>
                <input className={fieldErrors.customerName ? 'invalid' : ''} name="customerName" value={form.customerName} onChange={onChange} required />
                {fieldErrors.customerName ? <span className="field-error">{fieldErrors.customerName}</span> : null}
              </label>
              <label>Phone <span className="asterisk">*</span>
                <input className={fieldErrors.phone ? 'invalid' : ''} name="phone" inputMode="numeric" value={form.phone} onChange={onChange} required />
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
              <label>Duration <span className="asterisk">*</span>
                <select name="durationMinutes" value={form.durationMinutes} onChange={onChange}>
                  <option value={60}>60 minutes</option>
                  <option value={90}>90 minutes</option>
                  <option value={120}>120 minutes</option>
                </select>
              </label>
              <label className="optional full">Special requests
                <textarea name="specialRequests" maxLength={500} value={form.specialRequests} onChange={onChange} />
              </label>
            </div>
            <div className="btn-row">
              <button type="submit" className="secondary" disabled={saving}>{saving ? 'Checking…' : 'Check available tables'}</button>
              <button type="button" className="primary" disabled={saving} onClick={confirmBooking}>
                {saving ? 'Saving…' : 'Confirm booking'}
              </button>
            </div>
          </form>

          {options ? (
            <div className="book-accordion" aria-label="Tables for this time">
              {options.length === 0 ? (
                <p className="empty">No table has enough seats for this party.</p>
              ) : options.map((table) => {
                const tone = table.slotStatus || 'AVAILABLE'
                const open = openId === String(table.id)
                return (
                  <article key={table.id} className={`book-table status-${tone} ${open ? 'open' : ''}`}>
                    <button type="button" className="book-table-head" aria-expanded={open} onClick={() => openTable(table)}>
                      <span>Table {table.tableNumber}</span>
                      <span>{table.capacity} seats</span>
                      <span className={`status-pill ${tone}`}>{tone}</span>
                    </button>
                    {open ? (
                      <div className="book-table-body">
                        <p>Table number: {table.tableNumber}</p>
                        <p>Seating capacity: {table.capacity}</p>
                        <p>Status for {form.reservationDate} at {form.startTime}: {tone}</p>
                        {tone === 'AVAILABLE'
                          ? <p>This table is free for your party. Confirm booking to reserve it.</p>
                          : <p>This table cannot be booked for the selected time.</p>}
                      </div>
                    ) : null}
                  </article>
                )
              })}
            </div>
          ) : (
            <p className="empty">Tables appear here after the date and time are checked.</p>
          )}
        </section>

        <aside className="panel">
          <h3>Confirmation</h3>
          {!confirmation ? (
            <p className="loading">Select an available table, then confirm the booking.</p>
          ) : confirmation.waitlistSuggested ? (
            <div>
              <p>No table was saved for that time.</p>
              <p>Reference {confirmation.reservationCode || `#${confirmation.id}`}</p>
            </div>
          ) : (
            <div>
              <p>Booking confirmed for <strong>{confirmation.customerName}</strong>.</p>
              <p>{confirmation.reservationDate} at {confirmation.startTime?.slice(0, 5)} · party of {confirmation.guestCount}</p>
              <p>Table <strong>{confirmation.tableNumber}</strong></p>
              <p>Status: <span className={`status-pill ${confirmation.status}`}>{confirmation.status}</span></p>
              <p>Reservation reference: <strong>{confirmation.reservationCode}</strong></p>
            </div>
          )}
        </aside>
      </div>
    </>
  )
}
