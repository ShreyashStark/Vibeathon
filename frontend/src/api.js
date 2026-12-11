const API_BASE = `http://${window.location.hostname}:8080`

export function saveSession(token, user) {
  if (token) sessionStorage.setItem('smartseat-token', token)
  if (user) sessionStorage.setItem('smartseat-user', JSON.stringify(user))
}

export function clearSession() {
  sessionStorage.removeItem('smartseat-token')
  sessionStorage.removeItem('smartseat-user')
}

export function storedUser() {
  try {
    const raw = sessionStorage.getItem('smartseat-user')
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

function authHeaders(hasBody) {
  const headers = {}
  if (hasBody) headers['Content-Type'] = 'application/json'
  const token = sessionStorage.getItem('smartseat-token')
  if (token) headers.Authorization = `Bearer ${token}`
  return headers
}

async function parseResponse(response) {
  const text = await response.text()
  let data = {}
  if (text) {
    try {
      data = JSON.parse(text)
    } catch {
      data = { message: text }
    }
  }
  if (!response.ok) {
    throw new Error(data.message || 'Request failed')
  }
  return data
}

async function request(method, path, body) {
  let response
  try {
    response = await fetch(`${API_BASE}${path}`, {
      method,
      headers: authHeaders(Boolean(body)),
      body: body ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new Error('Could not reach the server. Make sure the Java backend is running.')
  }
  return parseResponse(response)
}

export const getJson = (path) => request('GET', path)
export const postJson = (path, body) => request('POST', path, body)
export const putJson = (path, body) => request('PUT', path, body)
export const deleteJson = (path) => request('DELETE', path)

export const api = {
  dashboard: () => getJson('/api/dashboard'),
  tables: () => getJson('/api/tables'),
  table: (id) => getJson(`/api/tables/${id}`),
  reservations: (params = {}) => {
    const qs = new URLSearchParams()
    if (params.q) qs.set('q', params.q)
    if (params.date) qs.set('date', params.date)
    const query = qs.toString()
    return getJson(`/api/reservations${query ? `?${query}` : ''}`)
  },
  reservationsToday: () => getJson('/api/reservations/today'),
  createReservation: (body) => postJson('/api/reservations', body),
  updateReservation: (id, body) => putJson(`/api/reservations/${id}`, body),
  cancelReservation: (id) => deleteJson(`/api/reservations/${id}`),
  assignTable: (reservationId, tableId) =>
    postJson(`/api/seating/assign/${reservationId}`, { tableId }),
  seatReservation: (id) => putJson(`/api/seating/${id}/seat`),
  checkoutReservation: (id) => putJson(`/api/seating/${id}/checkout`),
  availability: ({ date, startTime, guestCount, durationMinutes }) => {
    const qs = new URLSearchParams({
      date,
      startTime,
      guestCount: String(guestCount),
      durationMinutes: String(durationMinutes || 120),
    })
    return getJson(`/api/availability?${qs}`)
  },
  me: () => getJson('/api/auth/me'),
  logout: () => request('POST', '/api/auth/logout'),
  myReservations: () => getJson('/api/reservations/mine'),
  createTable: (body) => postJson('/api/tables', body),
  updateTable: (id, body) => putJson(`/api/tables/${id}`, body),
  waitlist: () => getJson('/api/waitlist'),
  addWaitlist: (body) => postJson('/api/waitlist', body),
  assignWaitlist: (id) => putJson(`/api/waitlist/${id}/assign`),
  cancelWaitlist: (id) => deleteJson(`/api/waitlist/${id}`),
}