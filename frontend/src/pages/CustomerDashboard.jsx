import CustomerBookingPage from './CustomerBookingPage'

export default function CustomerDashboard({ user }) {
  return (
    <>
      <div className="page-header">
        <div>
          <h2>Welcome, {user.fullName}</h2>
          <p>Check which tables fit your party, then confirm a booking.</p>
        </div>
      </div>
      <CustomerBookingPage user={user} />
    </>
  )
}
