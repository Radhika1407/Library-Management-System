import { useState, useEffect, useCallback, useRef } from 'react'
import Sidebar from '../../components/Sidebar'
import NotificationBell from '../../components/NotificationBell'
import { T, S } from '../../components/styles'
import { Badge, Toast, Modal, EmptyState, Spinner } from '../../components/shared'
import api from '../../services/api'
import AdminCirculationSections from './AdminCirculationSections'

const NAV = [
  { key: 'dashboard', label: 'Dashboard',   icon: 'grid' },
  { key: 'books',     label: 'Books',        icon: 'book' },
  { key: 'genres',    label: 'Genres',       icon: 'tag' },
  { key: 'users',     label: 'Users',        icon: 'users' },
  { key: 'issue',     label: 'Issue Book',   icon: 'book-open' },
  { key: 'returns',   label: 'Return Books',  icon: 'refresh' },
  { key: 'reservations', label: 'Reservations', icon: 'clock' },
  { key: 'borrows',   label: 'Borrows',      icon: 'refresh' },
  { key: 'overdue',   label: 'Overdue',      icon: 'alert' },
  { key: 'payments',  label: 'Payments',     icon: 'credit-card' },
  { key: 'reviews',   label: 'Reviews',      icon: 'star' },
  { key: 'reports',   label: 'Reports',      icon: 'bar-chart' },
]

// Minimal SVG icon set
const Icon = ({ name, size = 14, color = 'currentColor' }) => {
  const icons = {
    'grid':        <><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/></>,
    'book':        <><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></>,
    'tag':         <><path d="M20.59 13.41l-7.17 7.17a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82z"/><line x1="7" y1="7" x2="7.01" y2="7"/></>,
    'users':       <><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></>,
    'refresh':     <><polyline points="23 4 23 10 17 10"/><polyline points="1 20 1 14 7 14"/><path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"/></>,
    'alert':       <><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></>,
    'credit-card': <><rect x="1" y="4" width="22" height="16" rx="2" ry="2"/><line x1="1" y1="10" x2="23" y2="10"/></>,
    'star':        <><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></>,
    'bar-chart':   <><line x1="18" y1="20" x2="18" y2="10"/><line x1="12" y1="20" x2="12" y2="4"/><line x1="6" y1="20" x2="6" y2="14"/></>,
    'check':       <><polyline points="20 6 9 17 4 12"/></>,
    'edit':        <><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></>,
    'trash':       <><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></>,
    'search':      <><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></>,
    'filter':      <><polygon points="22 3 2 3 10 12.46 10 19 14 21 14 12.46 22 3"/></>,
    'plus':        <><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></>,
    'book-open':   <><path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/></>,
    'dollar':      <><line x1="12" y1="1" x2="12" y2="23"/><path d="M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"/></>,
    'clock':       <><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></>,
    'trending':    <><polyline points="23 6 13.5 15.5 8.5 10.5 1 18"/><polyline points="17 6 23 6 23 12"/></>,
  }
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke={color} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      {icons[name] || null}
    </svg>
  )
}

export default function AdminDashboard() {
  const username = localStorage.getItem('username')
  const [active, setActive] = useState('dashboard')
  const [loading, setLoading] = useState(false)
  const [toast, setToast] = useState('')
  const [modal, setModal] = useState(null)
  const [form, setForm] = useState({})

  const [stats, setStats] = useState(null)
  const [books, setBooks] = useState([])
  const [genres, setGenres] = useState([])
  const [users, setUsers] = useState([])
  const [borrows, setBorrows] = useState([])
  const [activeBorrowings, setActiveBorrowings] = useState([])
  const [reservationRows, setReservationRows] = useState([])
  const [issueStudent, setIssueStudent] = useState('')
  const [issueBook, setIssueBook] = useState('')
  const [reservationBook, setReservationBook] = useState('')
  const [actionBusy, setActionBusy] = useState(false)
  const [overdue, setOverdue] = useState([])
  const [payments, setPayments] = useState([])
  const [pendingFines, setPendingFines] = useState([])
  const [topReaders, setTopReaders] = useState([])
  const [topBooks, setTopBooks] = useState([])
  const [topRatedBooks, setTopRatedBooks] = useState([])
  const [borrowUsername, setBorrowUsername] = useState('')
  const [overdueFilter, setOverdueFilter] = useState({ username: '', book: '', sortBy: '' })
  const [paymentUser, setPaymentUser] = useState('')
  const filtersRef = useRef({ borrowUsername, overdueFilter, paymentUser })

  useEffect(() => {
    filtersRef.current = { borrowUsername, overdueFilter, paymentUser }
  }, [borrowUsername, overdueFilter, paymentUser])

  const showToast = (msg) => { setToast(msg); setTimeout(() => setToast(''), 3000) }
  const errorMessage = (error) => {
    const response = error.response?.data
    return typeof response === 'string' ? response : response?.message || error.message || 'Please try again.'
  }

  const load = useCallback(async (section) => {
    setLoading(true)
    try {
      if (section === 'dashboard') {
        const [s, tr, tb] = await Promise.all([
          api.get('/admin/dashboard'),
          api.get('/admin/top-readers'),
          api.get('/admin/top-books'),
        ])
        setStats(s.data); setTopReaders(tr.data); setTopBooks(tb.data)
      } else if (section === 'books') {
        const [b, g] = await Promise.all([api.get('/admin/books'), api.get('/genres')])
        setBooks(b.data); setGenres(g.data)
      } else if (section === 'genres') {
        const r = await api.get('/genres'); setGenres(r.data)
      } else if (section === 'users') {
        const r = await api.get('/users/admin/all'); setUsers(r.data)
      } else if (section === 'borrows') {
        const [activeRows, allUsers] = await Promise.all([
          api.get('/admin/borrow/active'),
          api.get('/users/admin/all'),
        ])
        setActiveBorrowings(activeRows.data); setUsers(allUsers.data)
        if (filtersRef.current.borrowUsername.trim()) {
          const r = await api.get('/admin/borrow/history', { params: { username: filtersRef.current.borrowUsername.trim() } })
          setBorrows(r.data)
        } else setBorrows([])
      } else if (section === 'issue') {
        const [u, b] = await Promise.all([api.get('/users/admin/all'), api.get('/admin/books')])
        setUsers(u.data); setBooks(b.data)
      } else if (section === 'returns') {
        const [r, u] = await Promise.all([api.get('/admin/borrow/active'), api.get('/users/admin/all')])
        setActiveBorrowings(r.data); setUsers(u.data)
      } else if (section === 'reservations') {
        const [b, u] = await Promise.all([api.get('/admin/books'), api.get('/users/admin/all')])
        setBooks(b.data); setUsers(u.data)
        const queues = await Promise.all(b.data.filter(book => book.active).map(async book => {
          const response = await api.get(`/reservations/queue/${book.id}`)
          return response.data
        }))
        setReservationRows(queues.flat())
      } else if (section === 'overdue') {
        const p = new URLSearchParams()
        if (filtersRef.current.overdueFilter.username) p.append('username', filtersRef.current.overdueFilter.username)
        if (filtersRef.current.overdueFilter.book) p.append('book', filtersRef.current.overdueFilter.book)
        if (filtersRef.current.overdueFilter.sortBy) p.append('sortBy', filtersRef.current.overdueFilter.sortBy)
        const r = await api.get(`/admin/overdue?${p}`); setOverdue(r.data)
      } else if (section === 'payments') {
        const usernameFilter = filtersRef.current.paymentUser.trim()
        const [r, pending] = await Promise.all([
          api.get('/payments/admin/all', { params: usernameFilter ? { username: usernameFilter } : {} }),
          api.get('/payments/admin/pending-fines'),
        ])
        setPayments(r.data)
        setPendingFines(usernameFilter
          ? pending.data.filter(borrow => borrow.username.toLowerCase().includes(usernameFilter.toLowerCase()))
          : pending.data)
      } else if (section === 'reviews') {
        const r = await api.get('/reviews/top-rated'); setTopRatedBooks(r.data)
      } else if (section === 'reports') {
        const [tr2, tb2, od] = await Promise.all([
          api.get('/admin/top-readers'),
          api.get('/admin/top-books'),
          api.get('/admin/overdue'),
        ])
        setTopReaders(tr2.data); setTopBooks(tb2.data); setOverdue(od.data)
      }
    } catch (e) {
      showToast('Error: ' + (e.response?.data || e.message))
    }
    setLoading(false)
  }, [])

  useEffect(() => {
    const timeout = setTimeout(() => load(active), 0)
    return () => clearTimeout(timeout)
  }, [active, load])

  const refreshBorrowingViews = async () => {
    await load('issue')
    await load('returns')
    await load('borrows')
    await load('reservations')
    await load('dashboard')
  }

  const handleIssueBook = async () => {
    const student = users.find(user => user.username === issueStudent && user.active && user.role === 'USER')
    const book = books.find(item => String(item.id) === issueBook && item.active && item.availableCopies > 0)
    if (!student || !book || actionBusy) return
    if (!window.confirm(`Issue â€œ${book.title}â€ to ${student.name} (@${student.username})?`)) return
    setActionBusy(true)
    try {
      const response = await api.post('/borrow', { bookId: book.id, userName: student.username })
      showToast(`Issued to ${student.username}. Due ${response.data.dueDate}.`)
      setIssueBook('')
      await refreshBorrowingViews()
    } catch (error) {
      showToast('Could not issue book: ' + errorMessage(error))
    } finally {
      setActionBusy(false)
    }
  }

  const handleAdminReturn = async (borrowing) => {
    const student = users.find(user => user.username === borrowing.username)
    if (actionBusy || borrowing.returned) return
    if (!window.confirm(`Confirm physical return of â€œ${borrowing.bookTitle}â€ from ${student?.name || borrowing.username}?`)) return
    setActionBusy(true)
    try {
      const response = await api.post(`/borrow/return/${borrowing.id}`)
      const fineText = response.data.fineAmount > 0 ? ` Fine: ₹${response.data.fineAmount}.` : ''
      showToast(`Return recorded.${fineText}`)
      await refreshBorrowingViews()
    } catch (error) {
      showToast('Could not record return: ' + errorMessage(error))
    } finally {
      setActionBusy(false)
    }
  }

  const handleIssueReservation = async (reservation) => {
    if (actionBusy) return
    const queue = reservationRows.filter(row => row.book?.id === reservation.book?.id && row.status === 'PENDING')
      .sort((a, b) => a.queuePosition - b.queuePosition || a.id - b.id)
    if (queue[0]?.id !== reservation.id) {
      showToast('Only the first pending reservation can be issued.')
      return
    }
    const student = users.find(user => user.username === reservation.username)
    if (!window.confirm(`Issue â€œ${reservation.book?.title}â€ to ${student?.name || reservation.username}?`)) return
    setActionBusy(true)
    try {
      const response = await api.post(`/reservations/issue/${reservation.id}`)
      showToast(`Reservation issued to ${response.data.username}. Due ${response.data.dueDate}.`)
      await refreshBorrowingViews()
    } catch (error) {
      showToast('Could not issue reservation: ' + errorMessage(error))
    } finally {
      setActionBusy(false)
    }
  }

  const handleAdminCancelReservation = async (reservation) => {
    if (actionBusy || reservation.status !== 'PENDING') return
    if (!window.confirm(`Cancel the pending reservation for ${reservation.username} on â€œ${reservation.book?.title}â€?`)) return
    setActionBusy(true)
    try {
      await api.post(`/reservations/admin/cancel/${reservation.id}`)
      showToast('Reservation cancelled.')
      await load('reservations')
    } catch (error) {
      showToast('Could not cancel reservation: ' + errorMessage(error))
    } finally {
      setActionBusy(false)
    }
  }

  const handleAddBook = async () => {
    try {
      await api.post('/admin/book', { ...form, genreId: Number(form.genreId), totalCopies: Number(form.totalCopies), availableCopies: Number(form.totalCopies) })
      showToast('Book added successfully'); setModal(null); setForm({}); load('books')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }
  const handleEditBook = async () => {
    try {
      await api.put(`/admin/book/${modal.data.id}`, { ...form, genreId: Number(form.genreId), totalCopies: Number(form.totalCopies), availableCopies: Number(form.availableCopies) })
      showToast('Book updated successfully'); setModal(null); setForm({}); load('books')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }
  const handleDeleteBook = async (id) => {
    if (!window.confirm('Soft-delete this book?')) return
    try { await api.delete(`/admin/book/${id}`); showToast('Book deleted'); load('books') }
    catch (e) { showToast(e.response?.data || 'Error') }
  }
  const handleSaveGenre = async () => {
    try {
      const request = { name: form.name, parentId: form.parentId ? Number(form.parentId) : null }
      if (form.id) {
        await api.put(`/genres/${form.id}`, request)
        showToast('Genre updated successfully')
      } else {
        await api.post('/genres', request)
        showToast('Genre added successfully')
      }
      setModal(null); setForm({}); load('genres')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }
  const handleDeactivateUser = async (uname) => {
    if (!window.confirm(`Deactivate "${uname}"?`)) return
    try { await api.delete(`/users/admin/deactivate/${uname}`); showToast('User deactivated'); load('users') }
    catch (e) { showToast(e.response?.data || 'Error') }
  }
  const handlePayFine = async (borrowId, paymentMethod) => {
    if (actionBusy) return
    setActionBusy(true)
    try {
      await api.post(`/admin/pay-fine/${borrowId}`, null, { params: { paymentMethod } })
      showToast(`${paymentMethod} payment recorded`)
      setModal(null)
      await load('payments')
    } catch (error) { showToast(errorMessage(error)) }
    finally { setActionBusy(false) }
  }

  const activeNav = NAV.find(n => n.key === active)

  return (
    <div style={{ display: 'flex', fontFamily: "'Segoe UI', system-ui, sans-serif", background: T.bg, minHeight: '100vh' }}>
      <Sidebar navItems={NAV} active={active} setActive={setActive} username={username} role="ADMIN" />

      <div className="dashboard-main" style={{ marginLeft: '220px', flex: 1, padding: '28px 32px', minHeight: '100vh' }}>
        {/* Top bar */}
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '26px' }}>
          <div>
            <h1 style={{ margin: 0, fontSize: '20px', fontWeight: '700', color: T.text, letterSpacing: '-0.01em' }}>
              {activeNav?.label}
            </h1>
            <p style={{ margin: '3px 0 0', fontSize: '12px', color: T.textMuted }}>
              Library Management System &mdash; Administration
            </p>
          </div>
          <NotificationBell notifications={[]} />
        </div>

        {loading && <Spinner />}

        {!loading && ['issue', 'returns', 'reservations'].includes(active) && (
          <AdminCirculationSections
            active={active}
            users={users}
            books={books}
            activeBorrowings={activeBorrowings}
            reservations={reservationRows}
            issueStudent={issueStudent}
            setIssueStudent={setIssueStudent}
            issueBook={issueBook}
            setIssueBook={setIssueBook}
            reservationBook={reservationBook}
            setReservationBook={setReservationBook}
            actionBusy={actionBusy}
            onIssueBook={handleIssueBook}
            onReturn={handleAdminReturn}
            onIssueReservation={handleIssueReservation}
            onCancelReservation={handleAdminCancelReservation}
          />
        )}

        {/* â”€â”€â”€ DASHBOARD â”€â”€â”€ */}
        {!loading && active === 'dashboard' && stats && (
          <div>
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4,1fr)', gap: '14px', marginBottom: '22px' }}>
              {[
                { label: 'Total Books',    value: stats.totalBooks,         icon: 'book-open', color: T.primary,   bg: T.primaryLight },
                { label: 'Active Borrows', value: stats.activeBorrows,      icon: 'refresh',   color: T.success,   bg: T.successBg },
                { label: 'Overdue Items',  value: stats.overdueCount,       icon: 'alert',     color: T.warning,   bg: T.warningBg },
                { label: 'Revenue',        value: `₹${stats.totalRevenue}`, icon: 'dollar',    color: T.secondary, bg: '#f5f3ff' },
              ].map(s => (
                <div key={s.label} style={{
                  ...S.card,
                  marginBottom: 0,
                  padding: '18px 20px',
                  borderTop: `3px solid ${s.color}`,
                  display: 'flex',
                  alignItems: 'flex-start',
                  gap: '14px',
                }}>
                  <div style={{
                    width: '38px', height: '38px', borderRadius: '10px',
                    background: s.bg, display: 'flex', alignItems: 'center', justifyContent: 'center',
                    flexShrink: 0,
                  }}>
                    <Icon name={s.icon} size={16} color={s.color} />
                  </div>
                  <div>
                    <div style={{ fontSize: '22px', fontWeight: '700', color: T.text, letterSpacing: '-0.02em' }}>{s.value}</div>
                    <div style={{ fontSize: '11px', color: T.textMuted, fontWeight: '600', marginTop: '2px', textTransform: 'uppercase', letterSpacing: '0.04em' }}>{s.label}</div>
                  </div>
                </div>
              ))}
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '18px' }}>
              <div style={S.card}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '16px' }}>
                  <Icon name="trending" size={14} color={T.primary} />
                  <h3 style={{ margin: 0, fontSize: '13px', fontWeight: '700', color: T.text }}>Top Readers</h3>
                </div>
                <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '12px' }}>
                  <thead><tr>
                    {['Rank','Username','Books Read','Level'].map(h => <th key={h} style={S.th}>{h}</th>)}
                  </tr></thead>
                  <tbody>
                    {topReaders.slice(0, 5).map(r => (
                      <tr key={r.rank}>
                        <td style={S.td}><span style={{ fontWeight: '700', color: T.primary, fontSize: '12px' }}>#{r.rank}</span></td>
                        <td style={{ ...S.td, fontWeight: '600' }}>{r.username}</td>
                        <td style={S.td}>{r.totalBooks}</td>
                        <td style={S.td}><Badge text={r.badge} type={r.badge === 'Elite Reader' ? 'purple' : r.badge === 'Active Reader' ? 'success' : 'default'} /></td>
                      </tr>
                    ))}
                    {topReaders.length === 0 && <tr><td colSpan={4}><EmptyState msg="No reader data available" /></td></tr>}
                  </tbody>
                </table>
              </div>

              <div style={S.card}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '16px' }}>
                  <Icon name="book" size={14} color={T.secondary} />
                  <h3 style={{ margin: 0, fontSize: '13px', fontWeight: '700', color: T.text }}>Most Borrowed This Year</h3>
                </div>
                <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '12px' }}>
                  <thead><tr>
                    {['Rank','Title','Borrows'].map(h => <th key={h} style={S.th}>{h}</th>)}
                  </tr></thead>
                  <tbody>
                    {topBooks.slice(0, 5).map(b => (
                      <tr key={b.rank}>
                        <td style={S.td}><span style={{ fontWeight: '700', color: T.secondary, fontSize: '12px' }}>#{b.rank}</span></td>
                        <td style={{ ...S.td, fontWeight: '600', maxWidth: '160px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{b.title}</td>
                        <td style={S.td}>{b.totalBorrows}</td>
                      </tr>
                    ))}
                    {topBooks.length === 0 && <tr><td colSpan={3}><EmptyState msg="No borrow data available" /></td></tr>}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}

        {/* â”€â”€â”€ BOOKS â”€â”€â”€ */}
        {!loading && active === 'books' && (
          <div>
            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px', marginBottom: '14px' }}>
              <button style={{ ...S.btnPrimary, display: 'flex', alignItems: 'center', gap: '6px' }}
                onClick={() => { setForm({}); setModal({ type: 'addBook' }) }}>
                <Icon name="plus" size={13} color="#fff" /> Add Book
              </button>
            </div>
            <div style={S.card}>
              <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                <thead><tr>
                  {['ID','Title','Author','ISBN','Genre','Total','Available','Status','Actions'].map(h => <th key={h} style={S.th}>{h}</th>)}
                </tr></thead>
                <tbody>
                  {books.map(b => (
                    <tr key={b.id} style={{ transition: 'background 0.1s' }}>
                      <td style={{ ...S.td, color: T.textMuted, fontSize: '12px' }}>{b.id}</td>
                      <td style={{ ...S.td, fontWeight: '600', color: T.text }}>{b.title}</td>
                      <td style={S.td}>{b.author}</td>
                      <td style={{ ...S.td, color: T.textMuted, fontFamily: 'monospace', fontSize: '11px' }}>{b.isbn}</td>
                      <td style={S.td}>{b.genre?.name || 'â€”'}</td>
                      <td style={S.td}>{b.totalCopies}</td>
                      <td style={S.td}>
                        <Badge text={b.availableCopies} type={b.availableCopies > 0 ? 'success' : 'danger'} />
                      </td>
                      <td style={S.td}><Badge text={b.active ? 'Active' : 'Deleted'} type={b.active ? 'success' : 'danger'} /></td>
                      <td style={S.td}>
                        <div style={{ display: 'flex', gap: '6px' }}>
                          <button style={{ ...S.btnSecondary, display: 'flex', alignItems: 'center', gap: '5px' }} onClick={() => {
                            setForm({ title: b.title, author: b.author, isbn: b.isbn, totalCopies: b.totalCopies, availableCopies: b.availableCopies, genreId: b.genre?.id })
                            setModal({ type: 'editBook', data: b })
                          }}>
                            <Icon name="edit" size={11} color={T.primary} /> Edit
                          </button>
                          <button style={S.btnDanger} onClick={() => handleDeleteBook(b.id)}>
                            <Icon name="trash" size={12} color={T.danger} />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                  {books.length === 0 && <tr><td colSpan={9}><EmptyState msg="No books found" /></td></tr>}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* â”€â”€â”€ GENRES â”€â”€â”€ */}
        {!loading && active === 'genres' && (
          <div>
            <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: '14px' }}>
              <button style={{ ...S.btnPrimary, display: 'flex', alignItems: 'center', gap: '6px' }}
                onClick={() => { setForm({}); setModal({ type: 'addGenre' }) }}>
                <Icon name="plus" size={13} color="#fff" /> Add Genre
              </button>
            </div>
            <div style={S.card}>
              <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                <thead><tr>{['ID','Name','Parent Genre','Actions'].map(h => <th key={h} style={S.th}>{h}</th>)}</tr></thead>
                <tbody>
                  {genres.map(g => (
                    <tr key={g.id}>
                      <td style={{ ...S.td, color: T.textMuted, fontSize: '12px' }}>{g.id}</td>
                      <td style={{ ...S.td, fontWeight: '600' }}>{g.name}</td>
                      <td style={S.td}>{g.parentName || <span style={{ color: T.textLight, fontSize: '12px' }}>Root</span>}</td>
                      <td style={S.td}>
                        <button style={S.btnSecondary} onClick={() => {
                          setForm({ id: g.id, name: g.name, parentId: g.parentId ? String(g.parentId) : '' })
                          setModal({ type: 'editGenre' })
                        }}>Edit</button>
                      </td>
                    </tr>
                  ))}
                  {genres.length === 0 && <tr><td colSpan={4}><EmptyState msg="No genres configured" /></td></tr>}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* â”€â”€â”€ USERS â”€â”€â”€ */}
        {!loading && active === 'users' && (
          <div style={S.card}>
            <table style={{ width: '100%', borderCollapse: 'collapse' }}>
              <thead><tr>
                {['ID','Full Name','Username','Email','Phone','Role','Joined','Status','Action'].map(h => <th key={h} style={S.th}>{h}</th>)}
              </tr></thead>
              <tbody>
                {users.map(u => (
                  <tr key={u.id}>
                    <td style={{ ...S.td, color: T.textMuted, fontSize: '12px' }}>{u.id}</td>
                    <td style={{ ...S.td, fontWeight: '600' }}>{u.name}</td>
                    <td style={{ ...S.td, fontFamily: 'monospace', fontSize: '12px', color: T.textMuted }}>{u.username}</td>
                    <td style={S.td}>{u.email}</td>
                    <td style={S.td}>{u.phone || 'â€”'}</td>
                    <td style={S.td}><Badge text={u.role} type={u.role === 'ADMIN' ? 'purple' : 'info'} /></td>
                    <td style={{ ...S.td, color: T.textMuted, fontSize: '12px' }}>{u.joinedDate}</td>
                    <td style={S.td}><Badge text={u.active ? 'Active' : 'Inactive'} type={u.active ? 'success' : 'danger'} /></td>
                    <td style={S.td}>
                      {u.active && u.role !== 'ADMIN' && (
                        <button style={S.btnDanger} onClick={() => handleDeactivateUser(u.username)}>Deactivate</button>
                      )}
                    </td>
                  </tr>
                ))}
                {users.length === 0 && <tr><td colSpan={9}><EmptyState msg="No users found" /></td></tr>}
              </tbody>
            </table>
          </div>
        )}

        {/* â”€â”€â”€ BORROWS â”€â”€â”€ */}
        {!loading && active === 'borrows' && (
          <div>
            <div style={{ ...S.card, marginBottom: '14px' }}>
              <label style={{ ...S.label, marginBottom: '8px' }}>Search Borrow History by Username</label>
              <div style={{ display: 'flex', gap: '10px', alignItems: 'center' }}>
                <div style={{ position: 'relative', flex: 1 }}>
                  <div style={{ position: 'absolute', left: '10px', top: '50%', transform: 'translateY(-50%)', pointerEvents: 'none' }}>
                    <Icon name="search" size={13} color={T.textLight} />
                  </div>
                  <input
                    placeholder="Enter username..."
                    value={borrowUsername}
                    onChange={e => setBorrowUsername(e.target.value)}
                    style={{ ...S.input, marginBottom: 0, paddingLeft: '32px' }}
                    onKeyDown={e => e.key === 'Enter' && load('borrows')}
                  />
                </div>
                <button style={S.btnPrimary} onClick={() => load('borrows')}>Search</button>
              </div>
            </div>
            {borrows.length > 0 && (
              <div style={S.card}>
                <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                  <thead><tr>
                    {['Book Title','Student','Issue Date','Due Date','Return Date','Status','Fine','Fine Status','Action'].map(h => <th key={h} style={S.th}>{h}</th>)}
                  </tr></thead>
                  <tbody>
                    {borrows.map(b => (
                      <tr key={b.id}>
                        <td style={{ ...S.td, fontWeight: '600' }}>{b.bookTitle}</td>
                        <td style={S.td}>{users.find(user => user.username === b.username)?.name || b.username}<div style={{ fontSize: '11px', color: T.textMuted }}>@{b.username}</div></td>
                        <td style={{ ...S.td, fontSize: '12px' }}>{b.borrowDate}</td>
                        <td style={{ ...S.td, fontSize: '12px' }}>{b.dueDate}</td>
                        <td style={{ ...S.td, fontSize: '12px' }}>{b.returnDate || 'â€”'}</td>
                        <td style={S.td}><Badge text={b.returned ? 'Returned' : 'Active'} type={b.returned ? 'success' : 'warning'} /></td>
                        <td style={{ ...S.td, fontWeight: '700', color: b.fineAmount > 0 ? T.danger : T.success }}>₹{b.fineAmount}</td>
                        <td style={S.td}><Badge text={b.fineStatus} type={b.fineStatus === 'PAID' ? 'success' : b.fineStatus === 'PENDING' ? 'danger' : 'default'} /></td>
                        <td style={S.td}>{!b.returned && <button style={S.btnPrimary} disabled={actionBusy} onClick={() => handleAdminReturn(b)}>Return</button>}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
            {borrows.length === 0 && borrowUsername && <EmptyState msg="No borrow history found for this user" />}
            {!borrowUsername && (
              <div style={{ textAlign: 'center', padding: '60px 20px', color: T.textMuted, fontSize: '13px' }}>
                <div style={{ width: '40px', height: '40px', borderRadius: '10px', background: T.primaryLight, display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 12px' }}>
                  <Icon name="search" size={18} color={T.primary} />
                </div>
                Enter a username above to view their borrow history
              </div>
            )}
          </div>
        )}

        {/* â”€â”€â”€ OVERDUE â”€â”€â”€ */}
        {!loading && active === 'overdue' && (
          <div>
            <div style={{ ...S.card, marginBottom: '14px' }}>
              <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ flex: 1, minWidth: '150px' }}>
                  <label style={S.label}>Username</label>
                  <input placeholder="Filter by username..." value={overdueFilter.username}
                    onChange={e => setOverdueFilter(f => ({ ...f, username: e.target.value }))}
                    style={{ ...S.input, marginBottom: 0 }}
                  />
                </div>
                <div style={{ flex: 1, minWidth: '150px' }}>
                  <label style={S.label}>Book Title</label>
                  <input placeholder="Filter by book title..." value={overdueFilter.book}
                    onChange={e => setOverdueFilter(f => ({ ...f, book: e.target.value }))}
                    style={{ ...S.input, marginBottom: 0 }}
                  />
                </div>
                <div style={{ minWidth: '160px' }}>
                  <label style={S.label}>Sort By</label>
                  <select value={overdueFilter.sortBy}
                    onChange={e => setOverdueFilter(f => ({ ...f, sortBy: e.target.value }))}
                    style={{ ...S.input, marginBottom: 0, cursor: 'pointer' }}
                  >
                    <option value="">Default Order</option>
                    <option value="fine">Fine Amount (High to Low)</option>
                    <option value="days">Days Overdue</option>
                  </select>
                </div>
                <button style={{ ...S.btnPrimary, display: 'flex', alignItems: 'center', gap: '6px' }}
                  onClick={() => load('overdue')}>
                  <Icon name="filter" size={12} color="#fff" /> Apply Filter
                </button>
              </div>
            </div>
            <div style={S.card}>
              <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                <thead><tr>
                  {['Username','Book Title','Due Date','Days Overdue','Estimated Fine (₹)','Payment'].map(h => <th key={h} style={S.th}>{h}</th>)}
                </tr></thead>
                <tbody>
                  {overdue.map((o, i) => (
                    <tr key={i}>
                      <td style={{ ...S.td, fontWeight: '600' }}>{o.username}</td>
                      <td style={S.td}>{o.bookTitle}</td>
                      <td style={{ ...S.td, fontSize: '12px' }}>{o.dueDate}</td>
                      <td style={S.td}><Badge text={`${o.daysLate} days`} type="danger" /></td>
                      <td style={{ ...S.td, fontWeight: '700', color: T.danger }}>₹{o.fine}</td>
                      <td style={S.td}><span style={{ color: T.textMuted }}>Record after return</span></td>
                    </tr>
                  ))}
                  {overdue.length === 0 && <tr><td colSpan={6}><EmptyState msg="No overdue items found" /></td></tr>}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* â”€â”€â”€ PAYMENTS â”€â”€â”€ */}
        {!loading && active === 'payments' && (
          <div>
            <div style={{ ...S.card, marginBottom: '14px' }}>
              <label style={{ ...S.label, marginBottom: '8px' }}>Filter Payments</label>
              <div style={{ display: 'flex', gap: '10px' }}>
                <input placeholder="Filter by username (leave empty for all payments)..." value={paymentUser}
                  onChange={e => setPaymentUser(e.target.value)}
                  style={{ ...S.input, marginBottom: 0, flex: 1 }}
                />
                <button style={S.btnPrimary} onClick={() => load('payments')}>Search</button>
              </div>
            </div>
            <div style={{ ...S.card, marginBottom: '14px' }}>
              <h3 style={{ margin: '0 0 12px', fontSize: '13px', color: T.text }}>Returned books with unpaid fines</h3>
              <div style={{ overflowX: 'auto' }}>
                <table style={{ width: '100%', borderCollapse: 'collapse', minWidth: '650px' }}>
                  <thead><tr>{['Student','Book','Return Date','Fine Due','Action'].map(h => <th key={h} style={S.th}>{h}</th>)}</tr></thead>
                  <tbody>
                    {pendingFines.map(borrow => (
                      <tr key={borrow.id}>
                        <td style={S.td}>{borrow.username}</td>
                        <td style={S.td}>{borrow.book?.title}</td>
                        <td style={S.td}>{borrow.returnDate}</td>
                        <td style={{ ...S.td, fontWeight: '700', color: T.danger }}>₹{borrow.fineAmount}</td>
                        <td style={S.td}>
                          <button style={S.btnPrimary} disabled={actionBusy} onClick={() => {
                            setForm({ paymentMethod: 'CASH' })
                            setModal({ type: 'recordFinePayment', borrowId: borrow.id, amount: borrow.fineAmount, username: borrow.username, bookTitle: borrow.book?.title })
                          }}>Record Payment</button>
                        </td>
                      </tr>
                    ))}
                    {pendingFines.length === 0 && <tr><td colSpan={5}><EmptyState msg="No returned books have unpaid fines" /></td></tr>}
                  </tbody>
                </table>
              </div>
            </div>
            <div style={S.card}>
              <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                <thead><tr>
                  {['ID','Username','Amount (₹)','Method','Status','Date','Recorded By'].map(h => <th key={h} style={S.th}>{h}</th>)}
                </tr></thead>
                <tbody>
                  {payments.map(p => (
                    <tr key={p.id}>
                      <td style={{ ...S.td, color: T.textMuted, fontSize: '12px' }}>{p.id}</td>
                      <td style={{ ...S.td, fontWeight: '600' }}>{p.username}</td>
                      <td style={{ ...S.td, fontWeight: '700', color: T.success }}>₹{p.amount}</td>
                      <td style={S.td}><Badge text={p.paymentMethod} type="info" /></td>
                      <td style={S.td}><Badge text={p.paymentStatus} type={['SUCCESS', 'RECORDED'].includes(p.paymentStatus) ? 'success' : 'danger'} /></td>
                      <td style={{ ...S.td, fontSize: '12px', color: T.textMuted }}>{p.paymentDate}</td>
                      <td style={{ ...S.td, fontSize: '12px' }}>{p.recordedBy || '—'}</td>
                    </tr>
                  ))}
                  {payments.length === 0 && <tr><td colSpan={7}><EmptyState msg="No payment records found" /></td></tr>}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* â”€â”€â”€ REVIEWS â”€â”€â”€ */}
        {!loading && active === 'reviews' && (
          <div>
            <div style={S.card}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '16px' }}>
                <Icon name="star" size={14} color={T.warning} />
                <h3 style={{ margin: 0, fontSize: '13px', fontWeight: '700', color: T.text }}>Top Rated Books</h3>
              </div>
              <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                <thead><tr>
                  {['Rank','Book Title','Average Rating'].map(h => <th key={h} style={S.th}>{h}</th>)}
                </tr></thead>
                <tbody>
                  {topRatedBooks.map((b, i) => (
                    <tr key={i}>
                      <td style={S.td}><span style={{ fontWeight: '700', color: T.secondary, fontSize: '12px' }}>#{b.rank}</span></td>
                      <td style={{ ...S.td, fontWeight: '600' }}>{b.title}</td>
                      <td style={S.td}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                          <div style={{ display: 'flex', gap: '2px' }}>
                            {[1,2,3,4,5].map(star => (
                              <div key={star} style={{ width: '10px', height: '10px', borderRadius: '2px', background: star <= Math.round(b.averageRating) ? T.warning : '#f1f5f9' }} />
                            ))}
                          </div>
                          <span style={{ fontWeight: '700', color: T.warning, fontSize: '13px' }}>{Number(b.averageRating).toFixed(1)}</span>
                        </div>
                      </td>
                    </tr>
                  ))}
                  {topRatedBooks.length === 0 && <tr><td colSpan={3}><EmptyState msg="No reviews submitted yet" /></td></tr>}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* â”€â”€â”€ REPORTS â”€â”€â”€ */}
        {!loading && active === 'reports' && (
          <div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '18px' }}>
              <div style={S.card}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '16px' }}>
                  <Icon name="trending" size={14} color={T.primary} />
                  <h3 style={{ margin: 0, fontSize: '13px', fontWeight: '700', color: T.text }}>Top Readers</h3>
                </div>
                {topReaders.map(r => (
                  <div key={r.rank} style={{
                    display: 'flex', alignItems: 'center', justifyContent: 'space-between',
                    padding: '9px 12px', borderRadius: '8px', marginBottom: '6px',
                    background: r.rank <= 3 ? T.primaryLight : '#f8fafc',
                    border: `1px solid ${r.rank <= 3 ? T.border : T.borderLight}`,
                  }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                      <span style={{ fontWeight: '700', color: T.primary, fontSize: '13px', minWidth: '24px' }}>#{r.rank}</span>
                      <span style={{ fontWeight: '600', fontSize: '13px' }}>{r.username}</span>
                    </div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                      <span style={{ fontSize: '12px', color: T.textMuted }}>{r.totalBooks} books</span>
                      <Badge text={r.badge} type={r.badge === 'Elite Reader' ? 'purple' : r.badge === 'Active Reader' ? 'success' : 'default'} />
                    </div>
                  </div>
                ))}
                {topReaders.length === 0 && <EmptyState msg="No reader data available" />}
              </div>

              <div style={S.card}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '16px' }}>
                  <Icon name="book" size={14} color={T.secondary} />
                  <h3 style={{ margin: 0, fontSize: '13px', fontWeight: '700', color: T.text }}>Most Borrowed Books</h3>
                </div>
                {topBooks.map(b => (
                  <div key={b.rank} style={{
                    display: 'flex', alignItems: 'center', justifyContent: 'space-between',
                    padding: '9px 12px', borderRadius: '8px', marginBottom: '6px',
                    background: b.rank <= 3 ? '#f5f3ff' : '#f8fafc',
                    border: `1px solid ${b.rank <= 3 ? T.border : T.borderLight}`,
                  }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                      <span style={{ fontWeight: '700', color: T.secondary, fontSize: '13px', minWidth: '24px' }}>#{b.rank}</span>
                      <span style={{ fontWeight: '600', fontSize: '13px', maxWidth: '200px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{b.title}</span>
                    </div>
                    <Badge text={`${b.totalBorrows} borrows`} type="info" />
                  </div>
                ))}
                {topBooks.length === 0 && <EmptyState msg="No borrow data available" />}
              </div>

              <div style={{ ...S.card, gridColumn: '1 / -1' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '16px' }}>
                  <Icon name="alert" size={14} color={T.danger} />
                  <h3 style={{ margin: 0, fontSize: '13px', fontWeight: '700', color: T.text }}>Overdue Summary</h3>
                </div>
                <div style={{ display: 'flex', gap: '14px', flexWrap: 'wrap' }}>
                  {[
                    { label: 'Total Overdue Items',  value: overdue.length,                                                                  color: T.danger,   icon: 'book' },
                    { label: 'Total Fines Pending',  value: `₹${overdue.reduce((s, o) => s + o.fine, 0)}`,                                  color: T.warning,  icon: 'dollar' },
                    { label: 'Average Days Overdue', value: overdue.length ? (overdue.reduce((s, o) => s + o.daysLate, 0) / overdue.length).toFixed(1) + ' days' : 'â€”', color: T.primary, icon: 'clock' },
                  ].map(s => (
                    <div key={s.label} style={{
                      flex: 1, minWidth: '160px', padding: '16px 18px', borderRadius: '10px',
                      background: '#f8fafc', border: `1px solid ${T.borderLight}`,
                      borderLeft: `3px solid ${s.color}`,
                    }}>
                      <div style={{ marginBottom: '8px' }}>
                        <Icon name={s.icon} size={14} color={s.color} />
                      </div>
                      <div style={{ fontSize: '20px', fontWeight: '700', color: s.color, letterSpacing: '-0.02em' }}>{s.value}</div>
                      <div style={{ fontSize: '11px', color: T.textMuted, fontWeight: '600', marginTop: '3px', textTransform: 'uppercase', letterSpacing: '0.04em' }}>{s.label}</div>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* â”€â”€â”€ MODALS â”€â”€â”€ */}
      {modal?.type === 'recordFinePayment' && (
        <Modal title="Verify and Record Fine Payment" onClose={() => setModal(null)}
          onSubmit={() => handlePayFine(modal.borrowId, form.paymentMethod || 'CASH')} submitLabel="Record Payment">
          <div style={{ marginBottom: '14px', color: T.text, fontSize: '13px' }}>
            <div><strong>Student:</strong> {modal.username}</div>
            <div style={{ marginTop: '5px' }}><strong>Book:</strong> {modal.bookTitle}</div>
            <div style={{ marginTop: '8px', fontSize: '20px', fontWeight: '700', color: T.danger }}>Fine due: ₹{modal.amount}</div>
          </div>
          <label style={S.label}>Payment method</label>
          <select style={{ ...S.input, marginBottom: '10px' }} value={form.paymentMethod || 'CASH'}
            onChange={event => setForm(previous => ({ ...previous, paymentMethod: event.target.value }))}>
            <option value="CASH">Cash received</option>
            <option value="ONLINE">External online payment verified</option>
          </select>
          <p style={{ margin: 0, color: T.textMuted, fontSize: '12px', lineHeight: 1.5 }}>
            For ONLINE, record this only after checking the external payment. This application does not process or verify gateway payments.
          </p>
        </Modal>
      )}

      {modal?.type === 'addBook' && (
        <Modal title="Add New Book" onClose={() => setModal(null)} onSubmit={handleAddBook} submitLabel="Add Book">
          {['title','author','isbn'].map(f => (
            <div key={f}>
              <label style={S.label}>{f.charAt(0).toUpperCase() + f.slice(1)}</label>
              <input style={{ ...S.input, marginBottom: '12px' }} placeholder={`Enter ${f}`} value={form[f] || ''} onChange={e => setForm(p => ({ ...p, [f]: e.target.value }))} />
            </div>
          ))}
          <label style={S.label}>Total Copies</label>
          <input style={{ ...S.input, marginBottom: '12px' }} type="number" placeholder="e.g. 5" value={form.totalCopies || ''} onChange={e => setForm(p => ({ ...p, totalCopies: e.target.value }))} />
          <label style={S.label}>Genre</label>
          <select style={{ ...S.input, marginBottom: '12px', cursor: 'pointer' }} value={form.genreId || ''} onChange={e => setForm(p => ({ ...p, genreId: e.target.value }))}>
            <option value="">Select a genre...</option>
            {genres.map(g => <option key={g.id} value={g.id}>{g.name}</option>)}
          </select>
        </Modal>
      )}

      {modal?.type === 'editBook' && (
        <Modal title="Edit Book" onClose={() => setModal(null)} onSubmit={handleEditBook} submitLabel="Update Book">
          {['title','author','isbn'].map(f => (
            <div key={f}>
              <label style={S.label}>{f.charAt(0).toUpperCase() + f.slice(1)}</label>
              <input style={{ ...S.input, marginBottom: '12px' }} placeholder={`Enter ${f}`} value={form[f] || ''} onChange={e => setForm(p => ({ ...p, [f]: e.target.value }))} />
            </div>
          ))}
          <div style={{ display: 'flex', gap: '10px' }}>
            <div style={{ flex: 1 }}>
              <label style={S.label}>Total Copies</label>
              <input style={{ ...S.input, marginBottom: '12px' }} type="number" value={form.totalCopies || ''} onChange={e => setForm(p => ({ ...p, totalCopies: e.target.value }))} />
            </div>
            <div style={{ flex: 1 }}>
              <label style={S.label}>Available Copies</label>
              <input style={{ ...S.input, marginBottom: '12px' }} type="number" value={form.availableCopies || ''} onChange={e => setForm(p => ({ ...p, availableCopies: e.target.value }))} />
            </div>
          </div>
          <label style={S.label}>Genre</label>
          <select style={{ ...S.input, marginBottom: '12px', cursor: 'pointer' }} value={form.genreId || ''} onChange={e => setForm(p => ({ ...p, genreId: e.target.value }))}>
            <option value="">Select a genre...</option>
            {genres.map(g => <option key={g.id} value={g.id}>{g.name}</option>)}
          </select>
        </Modal>
      )}

      {(modal?.type === 'addGenre' || modal?.type === 'editGenre') && (
        <Modal title={modal.type === 'editGenre' ? 'Edit Genre' : 'Add Genre'} onClose={() => setModal(null)} onSubmit={handleSaveGenre} submitLabel={modal.type === 'editGenre' ? 'Save Changes' : 'Add Genre'}>
          <label style={S.label}>Genre Name</label>
          <input style={{ ...S.input, marginBottom: '12px' }} placeholder="e.g. Science Fiction" value={form.name || ''} onChange={e => setForm(p => ({ ...p, name: e.target.value }))} />
          <label style={S.label}>Parent Genre <span style={{ color: T.textLight, fontWeight: '400' }}>(optional)</span></label>
          <select style={{ ...S.input, marginBottom: '12px', cursor: 'pointer' }} value={form.parentId || ''} onChange={e => setForm(p => ({ ...p, parentId: e.target.value }))}>
            <option value="">Root â€” No parent genre</option>
            {genres.filter(g => g.id !== form.id).map(g => <option key={g.id} value={g.id}>{g.name}</option>)}
          </select>
        </Modal>
      )}

      <Toast msg={toast} />
    </div>
  )
}
