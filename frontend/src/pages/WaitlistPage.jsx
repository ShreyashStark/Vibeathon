import { useCallback, useEffect, useState } from 'react'
import { api } from '../api'
import StatusBanner from '../components/StatusBanner'
import { validateWaitlist } from '../restaurantValidation'

export default function WaitlistPage() {
  const [entries, setEntries] = useState([])
  const [form, setForm] = useState({ customerName: '', phone: '', guestCount: 2 })
  const [loading, setLoading] = useState(true)
  const [banner, setBanner] = useState({ msg: '', variant: 'info' })
  const [fieldErrors, setFieldErrors] = useState({})

  const load = useCallback(async () => {
    setLoading(true)
    try {
      setEntries(await api.waitlist())
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  async function addEntry(e) {
    e.preventDefault()
    const errors = validateWaitlist(form)
    if (Object.keys(errors).length) {
      setFieldErrors(errors)
      return
    }
    setFieldErrors({})
    try {
      await api.addWaitlist(form)
      setForm({ customerName: '', phone: '', guestCount: 2 })
      setBanner({ msg: 'Guest added to waitlist (FIFO).', variant: 'success' })
      load()
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    }
  }

  async function removeEntry(id, name) {
    if (!window.confirm(`Remove ${name} from the waiting list?`)) return
    try {
      await api.cancelWaitlist(id)
      setBanner({ msg: `${name} removed from the waiting list.`, variant: 'success' })
      load()
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    }
  }

  async function assignFirst(id) {
    try {
      const res = await api.assignWaitlist(id)
      setBanner({
        msg: `Assigned ${res.customerName} to table ${res.tableNumber} and seated.`,
        variant: 'success',
      })
      load()
    } catch (err) {
      setBanner({ msg: err.message, variant: 'error' })
    }
  }

  return (
    <>
      <div className="page-header">
        <div>
          <h2>Waiting list</h2>
          <p>FIFO queue — assign the first suitable table when ready</p>
        </div>
      </div>
      <StatusBanner message={banner.msg} variant={banner.variant} onClose={() => setBanner({ msg: '', variant: 'info' })} />

      <section className="panel">
        <h3>Add walk-in</h3>
        <p className="req-note"><span className="asterisk">*</span> Required fields</p>
        <form onSubmit={addEntry}>
          <div className="form-grid">
            <label>Name <span className="asterisk">*</span>
              <input className={fieldErrors.customerName ? 'invalid' : ''} value={form.customerName} onChange={(e) => { setForm({ ...form, customerName: e.target.value }); setFieldErrors((p) => ({ ...p, customerName: '' })) }} required />
              {fieldErrors.customerName ? <span className="field-error">{fieldErrors.customerName}</span> : null}
            </label>
            <label>Phone <span className="asterisk">*</span>
              <input className={fieldErrors.phone ? 'invalid' : ''} value={form.phone} onChange={(e) => { setForm({ ...form, phone: e.target.value }); setFieldErrors((p) => ({ ...p, phone: '' })) }} required />
              {fieldErrors.phone ? <span className="field-error">{fieldErrors.phone}</span> : null}
            </label>
            <label>Guests <span className="asterisk">*</span>
              <input className={fieldErrors.guestCount ? 'invalid' : ''} type="number" min={1} max={20} value={form.guestCount} onChange={(e) => { setForm({ ...form, guestCount: Number(e.target.value) }); setFieldErrors((p) => ({ ...p, guestCount: '' })) }} required />
              {fieldErrors.guestCount ? <span className="field-error">{fieldErrors.guestCount}</span> : null}
            </label>
          </div>
          <div className="btn-row">
            <button type="submit" className="primary">Add to waitlist</button>
          </div>
        </form>
      </section>

      <section className="panel">
        <h3>Currently waiting</h3>
        {loading ? <div className="loading">Loading…</div> : entries.length === 0 ? (
          <p className="loading">No customers waiting.</p>
        ) : (
          <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Queue</th>
                <th>Guest</th>
                <th>Phone</th>
                <th>Party</th>
                <th>Arrival</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {entries.map((e, index) => (
                <tr key={e.id}>
                  <td>{index === 0 ? 'Next' : `#${index + 1}`}</td>
                  <td>{e.customerName}</td>
                  <td>{e.phone}</td>
                  <td>{e.guestCount}</td>
                  <td>{e.arrivalTime?.replace('T', ' ').slice(0, 16)}</td>
                  <td>
                    <div className="btn-row" style={{ margin: 0 }}>
                      <button
                        type="button"
                        className="primary"
                        disabled={index !== 0}
                        title={index === 0 ? 'Assign the next suitable table' : 'Serve the earliest guest first'}
                        onClick={() => assignFirst(e.id)}
                      >
                        Assign table
                      </button>
                      <button type="button" className="danger" onClick={() => removeEntry(e.id, e.customerName)}>
                        Remove
                      </button>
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