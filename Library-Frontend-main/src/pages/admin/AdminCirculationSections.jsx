import { Badge, EmptyState } from '../../components/shared'
import { T, S } from '../../components/styles'

export default function AdminCirculationSections({
  active, users, books, activeBorrowings, reservations,
  issueStudent, setIssueStudent, issueBook, setIssueBook,
  reservationBook, setReservationBook, actionBusy,
  onIssueBook, onReturn, onIssueReservation, onCancelReservation,
}) {
  if (active === 'issue') {
    const student = users.find(user => user.username === issueStudent)
    const book = books.find(item => String(item.id) === issueBook)
    const availableBooks = books.filter(item => item.active && item.availableCopies > 0)
    const activeStudents = users.filter(user => user.active && user.role === 'USER')
    return (
      <div style={{ ...S.card, maxWidth: '760px' }}>
        <h3 style={{ margin: '0 0 16px', color: T.text, fontSize: '15px' }}>Issue a book to a student</h3>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '14px' }}>
          <div>
            <label style={S.label}>Student</label>
            <select value={issueStudent} onChange={event => setIssueStudent(event.target.value)} style={S.input}>
              <option value="">Select an active student</option>
              {activeStudents.map(user => <option key={user.id} value={user.username}>{user.name} (@{user.username})</option>)}
            </select>
          </div>
          <div>
            <label style={S.label}>Available book</label>
            <select value={issueBook} onChange={event => setIssueBook(event.target.value)} style={S.input}>
              <option value="">Select an available book</option>
              {availableBooks.map(item => <option key={item.id} value={item.id}>{item.title} — {item.author} ({item.availableCopies} available)</option>)}
            </select>
          </div>
        </div>
        {(student || book) && <div style={{ margin: '14px 0', padding: '12px 14px', borderRadius: '8px', background: '#f7f6fb', color: T.text, fontSize: '12px' }}>
          <strong>Issue summary</strong>
          <div style={{ marginTop: '6px' }}>Student: {student ? `${student.name} (@${student.username})` : 'Select student'}</div>
          <div style={{ marginTop: '4px' }}>Book: {book ? `${book.title} by ${book.author} · ${book.availableCopies} copies available` : 'Select book'}</div>
          <div style={{ marginTop: '4px', color: T.textMuted }}>Standard loan period: 14 days. The backend applies account limits and fine checks.</div>
        </div>}
        {!student && !book && <p style={{ color: T.textMuted, fontSize: '12px' }}>Choose a student and book to review the issue details.</p>}
        <button style={{ ...S.btnPrimary, opacity: actionBusy || !student || !book ? 0.6 : 1 }}
          disabled={actionBusy || !student || !book} onClick={onIssueBook}>
          {actionBusy ? 'Processing…' : 'Issue Book'}
        </button>
      </div>
    )
  }

  if (active === 'returns') {
    return (
      <div style={S.card}>
        <h3 style={{ margin: '0 0 14px', color: T.text, fontSize: '15px' }}>Active borrowings</h3>
        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse', minWidth: '720px' }}>
            <thead><tr>{['Student', 'Book', 'Issue Date', 'Due Date', 'Fine', 'Action'].map(label => <th key={label} style={S.th}>{label}</th>)}</tr></thead>
            <tbody>
              {activeBorrowings.map(borrowing => {
                const student = users.find(user => user.username === borrowing.username)
                const overdue = borrowing.dueDate && new Date(`${borrowing.dueDate}T00:00:00`) < new Date(new Date().toDateString())
                return <tr key={borrowing.id}>
                  <td style={S.td}><strong>{student?.name || borrowing.username}</strong><div style={{ color: T.textMuted, fontSize: '11px' }}>@{borrowing.username}</div></td>
                  <td style={S.td}>{borrowing.bookTitle}</td>
                  <td style={S.td}>{borrowing.borrowDate}</td>
                  <td style={{ ...S.td, color: overdue ? T.danger : T.text }}>{borrowing.dueDate}{overdue ? ' · Overdue' : ''}</td>
                  <td style={S.td}>{borrowing.fineAmount > 0 ? `₹${borrowing.fineAmount} (${borrowing.fineStatus})` : '—'}</td>
                  <td style={S.td}><button style={S.btnPrimary} disabled={actionBusy} onClick={() => onReturn(borrowing)}>Record Return</button></td>
                </tr>
              })}
              {activeBorrowings.length === 0 && <tr><td colSpan={6}><EmptyState msg="No active borrowings" /></td></tr>}
            </tbody>
          </table>
        </div>
      </div>
    )
  }

  if (active === 'reservations') {
    const booksWithReservations = [...new Map(reservations.map(row => [row.book?.id, row.book])).values()].filter(Boolean)
    const queue = reservations.filter(row => String(row.book?.id) === reservationBook)
      .sort((a, b) => a.queuePosition - b.queuePosition || a.id - b.id)
    return (
      <div style={S.card}>
        <h3 style={{ margin: '0 0 14px', color: T.text, fontSize: '15px' }}>Pending reservation queues</h3>
        <div style={{ maxWidth: '480px', marginBottom: '14px' }}>
          <label style={S.label}>Book</label>
          <select value={reservationBook} onChange={event => setReservationBook(event.target.value)} style={S.input}>
            <option value="">Select a book with pending reservations</option>
            {booksWithReservations.map(item => <option key={item.id} value={item.id}>{item.title} ({item.availableCopies} available)</option>)}
          </select>
        </div>
        {!reservationBook ? <EmptyState msg={reservations.length ? 'Choose a book to inspect its FIFO queue' : 'No pending reservations'} /> : (
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', minWidth: '720px' }}>
              <thead><tr>{['Position', 'Student', 'Book', 'Reserved', 'Status', 'Actions'].map(label => <th key={label} style={S.th}>{label}</th>)}</tr></thead>
              <tbody>
                {queue.map((reservation, index) => {
                  const student = users.find(user => user.username === reservation.username)
                  const book = books.find(item => item.id === reservation.book?.id)
                  const firstPending = index === 0 && reservation.status === 'PENDING'
                  return <tr key={reservation.id}>
                    <td style={S.td}><Badge text={`#${reservation.queuePosition}`} type="info" /></td>
                    <td style={S.td}><strong>{student?.name || reservation.username}</strong><div style={{ color: T.textMuted, fontSize: '11px' }}>@{reservation.username}</div></td>
                    <td style={S.td}>{reservation.book?.title}</td>
                    <td style={S.td}>{reservation.reservedDate}</td>
                    <td style={S.td}><Badge text={reservation.status} type="warning" /></td>
                    <td style={S.td}><div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                      <button style={S.btnPrimary} disabled={actionBusy || !firstPending || !(book?.availableCopies > 0)}
                        title={!firstPending ? 'Only the first pending reservation can be issued' : book?.availableCopies <= 0 ? 'No copy is currently available' : ''}
                        onClick={() => onIssueReservation(reservation)}>
                        {firstPending && !(book?.availableCopies > 0) ? 'Awaiting Copy' : firstPending ? 'Issue' : 'Waiting'}
                      </button>
                      <button style={S.btnDanger} disabled={actionBusy} onClick={() => onCancelReservation(reservation)}>Cancel</button>
                    </div></td>
                  </tr>
                })}
                {queue.length === 0 && <tr><td colSpan={6}><EmptyState msg="No pending reservations for this book" /></td></tr>}
              </tbody>
            </table>
          </div>
        )}
      </div>
    )
  }

  return null
}
