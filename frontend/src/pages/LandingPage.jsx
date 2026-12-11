export default function LandingPage({ onLogin, onRegister, onExplore }) {
  return (
    <div className="landing">
      <header className="landing-nav">
        <div className="brand">
          <h1>SmartSeat</h1>
          <p>Reserve the right table, first time.</p>
        </div>
        <div className="btn-row">
          <button type="button" className="secondary" onClick={onLogin}>Log in</button>
          <button type="button" className="primary" onClick={onRegister}>Register</button>
        </div>
      </header>

      <section className="hero">
        <div>
          <p className="eyebrow">Restaurant reservations & seating</p>
          <h2>Hold the table that actually fits your party.</h2>
          <p>
            SmartSeat helps guests book a table and helps the floor team see what is free,
            reserved, occupied, or being cleaned — without double bookings.
          </p>
          <div className="btn-row">
            <button type="button" className="primary" onClick={onRegister}>Book a table</button>
            <button type="button" className="secondary" onClick={onExplore}>View tables</button>
          </div>
        </div>
        <div className="hero-art hero-photos">
          <img
            src="https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=1400&q=80"
            alt="Restaurant dining room with tables set for guests"
          />
          <img
            src="https://images.unsplash.com/photo-1566073771259-6a8506099945?auto=format&fit=crop&w=1400&q=80"
            alt="Hotel with a pool and guest rooms"
          />
        </div>
      </section>

      <section className="feature-grid">
        <article>
          <span className="feature-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24"><path d="M8 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM16 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6z" /><path d="M3 19c.6-2.6 2.7-4 5-4s4.4 1.4 5 4M13 15.2c1.6-.8 3.4-1.2 5-1.2 2.3 0 4.4 1.4 5 4" /></svg>
          </span>
          <h3>Fit the Party</h3>
          <p>Find the right table based on the number of guests.</p>
        </article>
        <article>
          <span className="feature-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24"><rect x="4" y="5" width="16" height="15" rx="2" /><path d="M8 3v4M16 3v4M4 10h16" /><path d="M9 15l2 2 4-4" /></svg>
          </span>
          <h3>No Double Booking</h3>
          <p>Prevent overlapping reservations and duplicate table bookings.</p>
        </article>
        <article>
          <span className="feature-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24"><rect x="3" y="4" width="7" height="6" rx="1" /><rect x="14" y="4" width="7" height="6" rx="1" /><rect x="3" y="14" width="7" height="6" rx="1" /><rect x="14" y="14" width="7" height="6" rx="1" /></svg>
          </span>
          <h3>Floor Plan the Staff Can Trust</h3>
          <p>Get a clear view of table availability and seating arrangements.</p>
        </article>
      </section>

      <section className="panel">
        <h3>How a reservation works</h3>
        <ol className="steps">
          <li>Create an account and choose a date, time, and party size.</li>
          <li>We check capacity and conflicts, then recommend a table.</li>
          <li>You confirm. The booking is saved and the table is held.</li>
          <li>Staff seat you on arrival and release the table after checkout.</li>
        </ol>
      </section>

      <footer className="landing-foot">
        <div>
          <strong>SmartSeat</strong>
          <p>Open 11:00–22:00</p>
        </div>
        <div>
          <p>Email: host@smartseat.local</p>
        </div>
        <p className="copyright">© 2026 Restaurant Reservation System. All Rights Reserved.</p>
      </footer>
    </div>
  )
}
