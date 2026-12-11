export const OPEN = '11:00'
export const CLOSE = '22:00'

const PHONE_DIGITS = 10

export function phoneError(phone) {
  const digits = (phone || '').replace(/\D/g, '')
  if (!digits) return 'Please enter a phone number.'
  if (digits.length !== PHONE_DIGITS) return 'Phone number must contain 10 digits.'
  return ''
}

export function floorStatus(table) {
  if (!table) return ''
  if (table.bookingHold && table.status === 'AVAILABLE') return 'RESERVED'
  return table.status
}

function todayIso() {
  const now = new Date()
  const local = new Date(now.getTime() - now.getTimezoneOffset() * 60000)
  return local.toISOString().slice(0, 10)
}

function nowHm() {
  const now = new Date()
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

export function validateReservation(form, tables = []) {
  const errors = {}
  const name = (form.customerName || '').trim()
  if (!name) errors.customerName = 'Please enter the customer name.'
  else if (name.length > 100) errors.customerName = 'Name must be 100 characters or fewer'

  const phoneMessage = phoneError(form.phone)
  if (phoneMessage) errors.phone = phoneMessage

  const guests = Number(form.guestCount)
  if (!Number.isInteger(guests) || guests < 1 || guests > 20) {
    errors.guestCount = 'Guest count must be a whole number from 1 to 20.'
  }

  if (!form.reservationDate) errors.reservationDate = 'Please select a valid reservation date.'
  else if (form.reservationDate < todayIso()) errors.reservationDate = 'Reservation date cannot be in the past.'

  if (!form.startTime) errors.startTime = 'Time is required'
  else if (form.startTime < OPEN || form.startTime >= CLOSE) {
    errors.startTime = 'Choose a time between 11:00 and 22:00'
  } else if (form.reservationDate === todayIso() && form.startTime < nowHm()) {
    errors.startTime = 'Time cannot be in the past'
  }

  if ((form.specialRequests || '').length > 500) {
    errors.specialRequests = 'Special requests must be 500 characters or fewer'
  }

  if (form.tableId) {
    const table = tables.find((t) => String(t.id) === String(form.tableId))
    if (!table) errors.tableId = 'Select a valid table'
    else if (guests > table.capacity) errors.guestCount = 'Guest count exceeds the table capacity.'
    else if (table.status === 'OCCUPIED' || table.status === 'CLEANING') {
      errors.tableId = 'That table is not available to book'
    }
  }

  return errors
}

export function validateWaitlist(form) {
  const errors = {}
  if (!(form.customerName || '').trim()) errors.customerName = 'Please enter the customer name.'
  const phoneMessage = phoneError(form.phone)
  if (phoneMessage) errors.phone = phoneMessage
  const guests = Number(form.guestCount)
  if (!Number.isInteger(guests) || guests < 1 || guests > 20) {
    errors.guestCount = 'Guest count must be a whole number from 1 to 20.'
  }
  return errors
}

export function todayInputValue() {
  return todayIso()
}
