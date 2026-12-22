import { useState, useEffect, useCallback } from 'react'
import Sidebar from '../../components/Sidebar'
import NotificationBell from '../../components/NotificationBell'
import { T, S } from '../../components/styles'
import { Badge, Toast, Modal, EmptyState, Spinner } from '../../components/shared'
import api from '../../services/api'

const NAV = [
  { key: 'home',         label: 'Home',          icon: 'home' },
  { key: 'browse',       label: 'Browse Books',   icon: 'browse' },
  { key: 'myBorrows',    label: 'My Borrows',     icon: 'myBorrows' },
  { key: 'reservations', label: 'Reservations',   icon: 'reservations' },
  { key: 'fines',        label: 'My Fines',       icon: 'fines' },
  { key: 'reviews',      label: 'My Reviews',     icon: 'reviews' },
  { key: 'profile',      label: 'My Profile',     icon: 'profile' },
]

// Icon component
const Icon = ({ name, size = 14, color = 'currentColor' }) => {
  const icons = {
    'book-open':  <><path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/></>,
    'dollar':     <><line x1="12" y1="1" x2="12" y2="23"/><path d="M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"/></>,
    'clock':      <><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></>,
    'search':     <><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></>,
    'filter':     <><polygon points="22 3 2 3 10 12.46 10 19 14 21 14 12.46 22 3"/></>,
    'return':     <><polyline points="1 4 1 10 7 10"/><path d="M3.51 15a9 9 0 1 0 .49-3.32"/></>,
    'check':      <><polyline points="20 6 9 17 4 12"/></>,
    'star':       <><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></>,
    'edit':       <><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></>,
    'trash':      <><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></>,
    'user':       <><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></>,
    'save':       <><path d="M19 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11l5 5v11a2 2 0 0 1-2 2z"/><polyline points="17 21 17 13 7 13 7 21"/><polyline points="7 3 7 8 15 8"/></>,
    'alert':      <><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></>,
    'plus':       <><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></>,
    'credit-card':<><rect x="1" y="4" width="22" height="16" rx="2" ry="2"/><line x1="1" y1="10" x2="23" y2="10"/></>,
    'browse':     <><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></>,
    'trending':   <><polyline points="23 6 13.5 15.5 8.5 10.5 1 18"/><polyline points="17 6 23 6 23 12"/></>,
  }
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke={color} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
      {icons[name] || null}
    </svg>
  )
}

export default function UserDashboard() {
  const username = localStorage.getItem('username')
  const [active, setActive] = useState('home')
  const [loading, setLoading] = useState(false)
  const [toast, setToast] = useState('')
  const [modal, setModal] = useState(null)
  const [form, setForm] = useState({})
  const [notifications, setNotifications] = useState([])

  const [myBorrows, setMyBorrows] = useState([])
  const [allBorrows, setAllBorrows] = useState([])
  const [reservations, setReservations] = useState([])
  const [myFine, setMyFine] = useState(0)
  const [myReviews, setMyReviews] = useState([])
  const [profile, setProfile] = useState(null)
  const [books, setBooks] = useState([])
  const [genres, setGenres] = useState([])
  const [payments, setPayments] = useState([])

  const [searchKeyword, setSearchKeyword] = useState('')
  const [searchAuthor, setSearchAuthor] = useState('')
  const [selectedGenre, setSelectedGenre] = useState('')

  const showToast = (msg) => { setToast(msg); setTimeout(() => setToast(''), 3500) }

  const buildNotifications = (borrows) => {
    const notes = []
    borrows.forEach(b => {
      if (!b.returned) {
        const due = new Date(b.dueDate)
        const today = new Date()
        const diff = Math.floor((today - due) / (1000 * 60 * 60 * 24))
        if (diff > 0) {
          notes.push({ title: `"${b.book?.title}" is overdue`, body: `${diff} day(s) late. Fine is accruing.` })
        }
      }
      if (b.fineAmount > 0 && !b.finePaid) {
        notes.push({ title: `Pending fine: ₹${b.fineAmount}`, body: `For book: "${b.book?.title}"` })
      }
    })
    return notes
  }

  const load = useCallback(async (section) => {
    setLoading(true)
    try {
      if (section === 'home') {
        const [mb, fine, res] = await Promise.all([
          api.get(`/borrow/user/${username}`),
          api.get(`/borrow/fine/${username}`),
          api.get(`/reservations/user/${username}`),
        ])
        setMyBorrows(mb.data)
        setMyFine(fine.data)
        setReservations(res.data)
        setNotifications(buildNotifications(mb.data))
      } else if (section === 'browse') {
        const [b, g] = await Promise.all([api.get('/books'), api.get('/genres')])
        setBooks(b.data); setGenres(g.data)
      } else if (section === 'myBorrows') {
        const r = await api.get(`/borrow/user/${username}`)
        setMyBorrows(r.data)
      } else if (section === 'reservations') {
        const r = await api.get(`/reservations/user/${username}`)
        setReservations(r.data)
      } else if (section === 'fines') {
        const [f, p] = await Promise.all([
          api.get(`/borrow/fine/${username}`),
          api.get(`/payments/user/${username}`),
        ])
        setMyFine(f.data); setPayments(p.data)
        const mb = await api.get(`/borrow/user/${username}`)
        setAllBorrows(mb.data)
      } else if (section === 'reviews') {
        const r = await api.get(`/reviews/user/${username}`)
        setMyReviews(r.data)
      } else if (section === 'profile') {
        const r = await api.get(`/users/profile/${username}`)
        setProfile(r.data)
        setForm({ name: r.data.name, phone: r.data.phone })
      }
    } catch (e) {
      showToast('Error: ' + (e.response?.data || e.message))
    }
    setLoading(false)
  }, [username])

  useEffect(() => {
    const timeout = setTimeout(() => load(active), 0)
    return () => clearTimeout(timeout)
  }, [active, load])

  const handleBorrow = async (bookId) => {
    try {
      await api.post('/borrow', { bookId, userName: username })
      showToast('Book borrowed successfully'); load('browse')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }

  const handleReturn = async (borrowId) => {
    try {
      await api.post(`/borrow/return/${borrowId}`)
      showToast('Book returned successfully'); load('myBorrows')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }

  const handleReserve = async (bookId) => {
    try {
      await api.post(`/reservations/reserve?username=${username}&bookId=${bookId}`)
      showToast('Reservation placed successfully')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }

  const handleCancelReservation = async (resId) => {
    try {
      await api.post(`/reservations/cancel/${resId}?username=${username}`)
      showToast('Reservation cancelled'); load('reservations')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }

  const handlePayFine = async (borrowId, method) => {
    try {
      await api.post(`/payments/pay-fine/${borrowId}?paymentMethod=${method}`)
      showToast('Cash payment recorded'); setModal(null); load('fines')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }

  const handleSubmitReview = async () => {
    try {
      const { bookId, rating, comment } = form
      await api.post(`/reviews/add?username=${username}&bookId=${bookId}&rating=${rating}&comment=${encodeURIComponent(comment || '')}`)
      showToast('Review submitted successfully'); setModal(null); setForm({}); load('reviews')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }

  const handleDeleteReview = async (reviewId) => {
    if (!window.confirm('Delete this review?')) return
    try {
      await api.delete(`/reviews/${reviewId}?username=${username}`)
      showToast('Review deleted'); load('reviews')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }

  const handleUpdateProfile = async () => {
    try {
      await api.put(`/users/profile/${username}`, form)
      showToast('Profile updated successfully'); load('profile')
    } catch (e) { showToast(e.response?.data || 'Error') }
  }

  const handleSearch = async () => {
    setLoading(true)
    try {
      let r
      if (searchKeyword) r = await api.get(`/books/search?keyword=${searchKeyword}`)
      else if (searchAuthor) r = await api.get(`/books/search/author?author=${searchAuthor}`)
      else if (selectedGenre) r = await api.get(`/books/genre/${selectedGenre}`)
      else r = await api.get('/books')
      setBooks(r.data)
    } catch { showToast('Search failed') }
    setLoading(false)
  }

  const overdueBooks = myBorrows.filter(b => !b.returned && new Date(b.dueDate) < new Date())
  const pendingFinesBorrows = allBorrows.filter(b => b.fineAmount > 0 && !b.finePaid)
  const activeNav = NAV.find(n => n.key === active)

  return (
    <div style={{ display: 'flex', fontFamily: "'Segoe UI', system-ui, sans-serif", background: T.bg, minHeight: '100vh' }}>
      <Sidebar navItems={NAV} active={active} setActive={setActive} username={username} role="USER" />

      <div className="dashboard-main" style={{ marginLeft: '220px', flex: 1, padding: '28px 32px', minHeight: '100vh' }}>
        {/* Top bar */}
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '26px' }}>
          <div>
            <h1 style={{ margin: 0, fontSize: '20px', fontWeight: '700', color: T.text, letterSpacing: '-0.01em' }}>
              {activeNav?.label}
            </h1>
            <p style={{ margin: '3px 0 0', fontSize: '12px', color: T.textMuted }}>
              Library Management System &mdash; Member Portal
            </p>
          </div>
          <NotificationBell notifications={notifications} />
        </div>

        {loading && <Spinner />}

        {/* ─── HOME ─── */}
        {!loading && active === 'home' && (
          <div>
            {/* Stats */}
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3,1fr)', gap: '14px', marginBottom: '20px' }}>
              {[
                { label: 'Active Borrows', value: myBorrows.filter(b => !b.returned).length, icon: 'book-open', color: T.primary,  bg: T.primaryLight },
                { label: 'Pending Fine',   value: `₹${myFine}`,    icon: 'dollar',    color: myFine > 0 ? T.danger : T.success,  bg: myFine > 0 ? T.dangerBg : T.successBg },
                { label: 'Reservations',   value: reservations.filter(r => r.status === 'PENDING').length, icon: 'clock', color: T.warning, bg: T.warningBg },
              ].map(s => (
                <div key={s.label} style={{
                  ...S.card, marginBottom: 0,
                  padding: '18px 20px',
                  borderTop: `3px solid ${s.color}`,
                  display: 'flex', alignItems: 'flex-start', gap: '14px',
                }}>
                  <div style={{
                    width: '36px', height: '36px', borderRadius: '9px',
                    background: s.bg, display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0,
                  }}>
                    <Icon name={s.icon} size={15} color={s.color} />
                  </div>
                  <div>
                    <div style={{ fontSize: '22px', fontWeight: '700', color: T.text, letterSpacing: '-0.02em' }}>{s.value}</div>
                    <div style={{ fontSize: '11px', color: T.textMuted, fontWeight: '600', marginTop: '2px', textTransform: 'uppercase', letterSpacing: '0.04em' }}>{s.label}</div>
                  </div>
                </div>
              ))}
            </div>

            {/* Welcome banner */}
            <div style={{
              ...S.card, marginBottom: '18px',
              background: 'linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%)',
              color: '#fff', padding: '20px 24px', border: 'none',
            }}>
              <div style={{ fontSize: '16px', fontWeight: '700', marginBottom: '5px' }}>
                Welcome back, {username}
              </div>
              <div style={{ opacity: 0.8, fontSize: '13px' }}>
                {myBorrows.filter(b => !b.returned).length === 0
                  ? 'You have no active borrows. Browse the catalog to get started.'
                  : `You have ${myBorrows.filter(b => !b.returned).length} active borrow(s).${overdueBooks.length > 0 ? ` ${overdueBooks.length} item(s) overdue.` : ' All items on time.'}`}
              </div>
            </div>

            {/* Currently Borrowing */}
            {myBorrows.filter(b => !b.returned).length > 0 && (
              <div style={S.card}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '14px' }}>
                  <Icon name="book-open" size={13} color={T.primary} />
                  <h3 style={{ margin: 0, fontSize: '13px', fontWeight: '700', color: T.text }}>Currently Borrowing</h3>
                </div>
                {myBorrows.filter(b => !b.returned).map(b => {
                  const isOverdue = new Date(b.dueDate) < new Date()
                  return (
                    <div key={b.id} style={{
                      display: 'flex', alignItems: 'center', justifyContent: 'space-between',
                      padding: '10px 14px', borderRadius: '8px', marginBottom: '6px',
                      background: isOverdue ? '#fef2f2' : '#f7f6fb',
                      border: `1px solid ${isOverdue ? '#fecaca' : T.border}`,
                    }}>
                      <div>
                        <div style={{ fontWeight: '600', fontSize: '13px', color: T.text }}>{b.book?.title}</div>
                        <div style={{ fontSize: '11px', color: isOverdue ? T.danger : T.textMuted, marginTop: '2px', fontWeight: isOverdue ? '600' : '400' }}>
                          Due: {b.dueDate}{isOverdue ? ' — Overdue' : ''}
                        </div>
                      </div>
                      <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
                        {b.fineAmount > 0 && !b.finePaid && <Badge text={`₹${b.fineAmount} fine`} type="danger" />}
                        <button style={{ ...S.btnPrimary, display: 'flex', alignItems: 'center', gap: '5px' }} onClick={() => handleReturn(b.id)}>
                          <Icon name="return" size={11} color="#fff" /> Return
                        </button>
                      </div>
                    </div>
                  )
                })}
              </div>
            )}
          </div>
        )}

        {/* ─── BROWSE BOOKS ─── */}
        {!loading && active === 'browse' && (
          <div>
            {/* Search bar */}
            <div style={{ ...S.card, marginBottom: '16px', padding: '16px 20px' }}>
              <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div style={{ flex: 2, minWidth: '160px' }}>
                  <label style={S.label}>Title</label>
                  <input placeholder="Search by title..." value={searchKeyword}
                    onChange={e => { setSearchKeyword(e.target.value); setSearchAuthor(''); setSelectedGenre('') }}
                    style={{ ...S.input, marginBottom: 0 }}
                    onKeyDown={e => e.key === 'Enter' && handleSearch()}
                  />
                </div>
                <div style={{ flex: 2, minWidth: '160px' }}>
                  <label style={S.label}>Author</label>
                  <input placeholder="Search by author..." value={searchAuthor}
                    onChange={e => { setSearchAuthor(e.target.value); setSearchKeyword(''); setSelectedGenre('') }}
                    style={{ ...S.input, marginBottom: 0 }}
                    onKeyDown={e => e.key === 'Enter' && handleSearch()}
                  />
                </div>
                <div style={{ flex: 1, minWidth: '130px' }}>
                  <label style={S.label}>Genre</label>
                  <select value={selectedGenre}
                    onChange={e => { setSelectedGenre(e.target.value); setSearchKeyword(''); setSearchAuthor('') }}
                    style={{ ...S.input, marginBottom: 0, cursor: 'pointer' }}
                  >
                    <option value="">All Genres</option>
                    {genres.map(g => <option key={g.id} value={g.id}>{g.name}</option>)}
                  </select>
                </div>
                <button style={{ ...S.btnPrimary, display: 'flex', alignItems: 'center', gap: '6px' }} onClick={handleSearch}>
                  <Icon name="search" size={12} color="#fff" /> Search
                </button>
                <button style={S.btnSecondary} onClick={async () => {
                  setSearchKeyword(''); setSearchAuthor(''); setSelectedGenre('')
                  const r = await api.get('/books'); setBooks(r.data)
                }}>Clear</button>
              </div>
            </div>

            {/* Book cards — compact */}
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(230px, 1fr))', gap: '12px' }}>
              {books.map(b => (
                <div key={b.id} style={{
                  background: '#fff',
                  borderRadius: '10px',
                  border: '1px solid #e8e4f9',
                  overflow: 'hidden',
                  boxShadow: '0 1px 4px rgba(91,79,207,0.06)',
                  display: 'flex',
                  flexDirection: 'column',
                }}>
                  {/* Color bar */}
                  <div style={{ height: '4px', background: 'linear-gradient(90deg, #5b4fcf, #7c3aed)' }} />
                  <div style={{ padding: '14px 16px', flex: 1, display: 'flex', flexDirection: 'column' }}>
                    <div style={{ fontSize: '13px', fontWeight: '700', color: T.text, lineHeight: '1.35', marginBottom: '3px' }}>{b.title}</div>
                    <div style={{ fontSize: '11px', color: T.textMuted, marginBottom: '10px' }}>by {b.author}</div>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
                      <Badge text={b.genre?.name || 'Uncategorized'} type="purple" />
                      <Badge text={b.availableCopies > 0 ? `${b.availableCopies} left` : 'Unavailable'} type={b.availableCopies > 0 ? 'success' : 'danger'} />
                    </div>
                    <div style={{ marginTop: 'auto' }}>
                      {b.availableCopies > 0 ? (
                        <button style={{ ...S.btnPrimary, width: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '6px' }}
                          onClick={() => handleBorrow(b.id)}>
                          <Icon name="book-open" size={12} color="#fff" /> Borrow
                        </button>
                      ) : (
                        <button style={{ ...S.btnSecondary, width: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '6px' }}
                          onClick={() => handleReserve(b.id)}>
                          <Icon name="clock" size={12} color={T.primary} /> Reserve
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              ))}
              {books.length === 0 && <div style={{ gridColumn: '1/-1' }}><EmptyState msg="No books found" /></div>}
            </div>
          </div>
        )}

        {/* ─── MY BORROWS ─── */}
        {!loading && active === 'myBorrows' && (
          <div style={S.card}>
            <table style={{ width: '100%', borderCollapse: 'collapse' }}>
              <thead><tr>
                {['Book','Borrow Date','Due Date','Status','Fine','Action'].map(h => <th key={h} style={S.th}>{h}</th>)}
              </tr></thead>
              <tbody>
                {myBorrows.map(b => {
                  const isOverdue = !b.returned && new Date(b.dueDate) < new Date()
                  return (
                    <tr key={b.id}>
                      <td style={{ ...S.td, fontWeight: '600' }}>{b.book?.title}</td>
                      <td style={{ ...S.td, fontSize: '12px' }}>{b.borrowDate}</td>
                      <td style={{ ...S.td, color: isOverdue ? T.danger : T.text, fontWeight: isOverdue ? '600' : '400', fontSize: '12px' }}>
                        {b.dueDate}
                      </td>
                      <td style={S.td}>
                        <Badge text={b.returned ? 'Returned' : isOverdue ? 'Overdue' : 'Active'} type={b.returned ? 'success' : isOverdue ? 'danger' : 'info'} />
                      </td>
                      <td style={S.td}>
                        {b.fineAmount > 0
                          ? <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                              <span style={{ fontWeight: '700', color: T.danger, fontSize: '12px' }}>₹{b.fineAmount}</span>
                              <Badge text={b.finePaid ? 'Paid' : 'Pending'} type={b.finePaid ? 'success' : 'danger'} />
                            </div>
                          : <span style={{ color: T.textLight, fontSize: '12px' }}>—</span>
                        }
                      </td>
                      <td style={S.td}>
                        {!b.returned && (
                          <button style={{ ...S.btnSecondary, display: 'flex', alignItems: 'center', gap: '5px' }} onClick={() => handleReturn(b.id)}>
                            <Icon name="return" size={11} color={T.primary} /> Return
                          </button>
                        )}
                      </td>
                    </tr>
                  )
                })}
                {myBorrows.length === 0 && <tr><td colSpan={6}><EmptyState msg="No borrows yet" /></td></tr>}
              </tbody>
            </table>
          </div>
        )}

        {/* ─── RESERVATIONS ─── */}
        {!loading && active === 'reservations' && (
          <div>
            <div style={{ marginBottom: '14px', display: 'flex', justifyContent: 'flex-end' }}>
              <button style={{ ...S.btnSecondary, display: 'flex', alignItems: 'center', gap: '6px' }}
                onClick={() => setActive('browse')}>
                <Icon name="browse" size={12} color={T.primary} /> Browse Books to Reserve
              </button>
            </div>
            <div style={S.card}>
              <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                <thead><tr>
                  {['Book','Queue Position','Reserved Date','Status','Action'].map(h => <th key={h} style={S.th}>{h}</th>)}
                </tr></thead>
                <tbody>
                  {reservations.map(r => (
                    <tr key={r.id}>
                      <td style={{ ...S.td, fontWeight: '600' }}>{r.book?.title}</td>
                      <td style={S.td}><Badge text={`#${r.queuePosition}`} type="info" /></td>
                      <td style={{ ...S.td, fontSize: '12px' }}>{r.reservedDate}</td>
                      <td style={S.td}>
                        <Badge text={r.status} type={r.status === 'FULFILLED' ? 'success' : r.status === 'CANCELLED' ? 'danger' : 'warning'} />
                      </td>
                      <td style={S.td}>
                        {r.status === 'PENDING' && (
                          <button style={S.btnDanger} onClick={() => handleCancelReservation(r.id)}>Cancel</button>
                        )}
                      </td>
                    </tr>
                  ))}
                  {reservations.length === 0 && <tr><td colSpan={5}><EmptyState msg="No reservations" /></td></tr>}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* ─── MY FINES ─── */}
        {!loading && active === 'fines' && (
          <div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '14px', marginBottom: '18px' }}>
              <div style={{ ...S.card, marginBottom: 0, borderTop: `3px solid ${myFine > 0 ? T.danger : T.success}` }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                  <div style={{ width: '36px', height: '36px', borderRadius: '9px', background: myFine > 0 ? T.dangerBg : T.successBg, display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                    <Icon name="dollar" size={15} color={myFine > 0 ? T.danger : T.success} />
                  </div>
                  <div>
                    <div style={{ fontSize: '22px', fontWeight: '700', color: myFine > 0 ? T.danger : T.success, letterSpacing: '-0.02em' }}>₹{myFine}</div>
                    <div style={{ fontSize: '11px', color: T.textMuted, fontWeight: '600', textTransform: 'uppercase', letterSpacing: '0.04em' }}>Total Pending Fine</div>
                  </div>
                </div>
              </div>
              <div style={{ ...S.card, marginBottom: 0, borderTop: `3px solid ${T.success}` }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                  <div style={{ width: '36px', height: '36px', borderRadius: '9px', background: T.successBg, display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                    <Icon name="check" size={15} color={T.success} />
                  </div>
                  <div>
                    <div style={{ fontSize: '22px', fontWeight: '700', color: T.success, letterSpacing: '-0.02em' }}>{payments.length}</div>
                    <div style={{ fontSize: '11px', color: T.textMuted, fontWeight: '600', textTransform: 'uppercase', letterSpacing: '0.04em' }}>Payments Made</div>
                  </div>
                </div>
              </div>
            </div>

            {pendingFinesBorrows.length > 0 && (
              <div style={{ ...S.card, marginBottom: '16px' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '12px' }}>
                  <Icon name="alert" size={13} color={T.danger} />
                  <h3 style={{ margin: 0, fontSize: '13px', fontWeight: '700', color: T.danger }}>Pending Fines</h3>
                </div>
                {pendingFinesBorrows.map(b => (
                  <div key={b.id} style={{
                    display: 'flex', alignItems: 'center', justifyContent: 'space-between',
                    padding: '10px 14px', borderRadius: '8px', marginBottom: '6px',
                    background: '#fef2f2', border: '1px solid #fecaca',
                  }}>
                    <div>
                      <div style={{ fontWeight: '600', fontSize: '13px', color: T.text }}>{b.book?.title}</div>
                      <div style={{ fontSize: '11px', color: T.textMuted, marginTop: '2px' }}>Due: {b.dueDate}</div>
                    </div>
                    <div style={{ display: 'flex', gap: '10px', alignItems: 'center' }}>
                      <span style={{ fontWeight: '700', color: T.danger, fontSize: '14px' }}>₹{b.fineAmount}</span>
                      <button style={{ ...S.btnPrimary, display: 'flex', alignItems: 'center', gap: '5px' }}
                        onClick={() => setModal({ type: 'payFine', borrowId: b.id, amount: b.fineAmount })}>
                        <Icon name="credit-card" size={11} color="#fff" /> Pay Now
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}

            <div style={S.card}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '14px' }}>
                <Icon name="credit-card" size={13} color={T.primary} />
                <h3 style={{ margin: 0, fontSize: '13px', fontWeight: '700', color: T.text }}>Payment History</h3>
              </div>
              <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                <thead><tr>
                  {['Amount','Method','Status','Date'].map(h => <th key={h} style={S.th}>{h}</th>)}
                </tr></thead>
                <tbody>
                  {payments.map(p => (
                    <tr key={p.id}>
                      <td style={{ ...S.td, fontWeight: '700', color: T.success }}>₹{p.amount}</td>
                      <td style={S.td}><Badge text={p.paymentMethod} type="info" /></td>
                      <td style={S.td}><Badge text={p.paymentStatus} type={['SUCCESS', 'RECORDED'].includes(p.paymentStatus) ? 'success' : 'danger'} /></td>
                      <td style={{ ...S.td, fontSize: '12px', color: T.textMuted }}>{p.paymentDate}</td>
                    </tr>
                  ))}
                  {payments.length === 0 && <tr><td colSpan={4}><EmptyState msg="No payment history" /></td></tr>}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* ─── MY REVIEWS ─── */}
        {!loading && active === 'reviews' && (
          <div>
            <div style={{ marginBottom: '14px', display: 'flex', justifyContent: 'flex-end' }}>
              <button style={{ ...S.btnPrimary, display: 'flex', alignItems: 'center', gap: '6px' }}
                onClick={() => { setForm({ rating: 5, comment: '' }); setModal({ type: 'addReview' }) }}>
                <Icon name="edit" size={12} color="#fff" /> Write a Review
              </button>
            </div>
            <div style={S.card}>
              <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                <thead><tr>
                  {['Book','Rating','Comment','Date','Action'].map(h => <th key={h} style={S.th}>{h}</th>)}
                </tr></thead>
                <tbody>
                  {myReviews.map(r => (
                    <tr key={r.id}>
                      <td style={{ ...S.td, fontWeight: '600' }}>{r.book?.title}</td>
                      <td style={S.td}>
                        <div style={{ display: 'flex', gap: '2px' }}>
                          {[1,2,3,4,5].map(s => (
                            <div key={s} style={{ width: '10px', height: '10px', borderRadius: '2px', background: s <= r.rating ? T.warning : '#f1f5f9' }} />
                          ))}
                          <span style={{ fontSize: '11px', color: T.textMuted, marginLeft: '5px' }}>{r.rating}/5</span>
                        </div>
                      </td>
                      <td style={{ ...S.td, maxWidth: '200px', color: T.textMuted, fontSize: '12px' }}>{r.comment || '—'}</td>
                      <td style={{ ...S.td, fontSize: '12px' }}>{r.reviewDate}</td>
                      <td style={S.td}>
                        <button style={S.btnDanger} onClick={() => handleDeleteReview(r.id)}>
                          <Icon name="trash" size={12} color={T.danger} />
                        </button>
                      </td>
                    </tr>
                  ))}
                  {myReviews.length === 0 && <tr><td colSpan={5}><EmptyState msg="No reviews yet. Borrow and return a book to leave a review." /></td></tr>}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* ─── PROFILE ─── */}
        {!loading && active === 'profile' && profile && (
          <div style={{ maxWidth: '540px' }}>
            <div style={S.card}>
              {/* Avatar row */}
              <div style={{ display: 'flex', alignItems: 'center', gap: '16px', marginBottom: '20px', paddingBottom: '18px', borderBottom: `1px solid ${T.border}` }}>
                <div style={{
                  width: '52px', height: '52px', borderRadius: '50%',
                  background: 'linear-gradient(135deg, #4f46e5, #9333ea)',
                  display: 'flex', alignItems: 'center', justifyContent: 'center',
                  color: '#fff', fontSize: '20px', fontWeight: '700',
                }}>
                  {profile.name?.[0]?.toUpperCase()}
                </div>
                <div>
                  <div style={{ fontWeight: '700', fontSize: '15px', color: T.text }}>{profile.name}</div>
                  <div style={{ fontSize: '12px', color: T.textMuted, marginBottom: '4px' }}>{profile.email}</div>
                  <Badge text={profile.role} type="purple" />
                </div>
              </div>

              {/* Info grid */}
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '10px', marginBottom: '20px' }}>
                {[
                  { label: 'Username', value: profile.username },
                  { label: 'Phone', value: profile.phone || '—' },
                  { label: 'Joined', value: profile.joinedDate },
                  { label: 'Status', value: profile.active ? 'Active' : 'Inactive' },
                ].map(f => (
                  <div key={f.label} style={{ padding: '10px 14px', background: '#f7f6fb', borderRadius: '8px', border: `1px solid ${T.border}` }}>
                    <div style={{ fontSize: '10px', color: T.textMuted, fontWeight: '600', marginBottom: '3px', textTransform: 'uppercase', letterSpacing: '0.04em' }}>{f.label}</div>
                    <div style={{ fontSize: '13px', fontWeight: '600', color: T.text }}>{f.value}</div>
                  </div>
                ))}
              </div>

              {/* Edit form */}
              <div style={{ borderTop: `1px solid ${T.border}`, paddingTop: '18px' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '8px', marginBottom: '14px' }}>
                  <Icon name="edit" size={13} color={T.primary} />
                  <h4 style={{ margin: 0, fontSize: '13px', fontWeight: '700', color: T.text }}>Update Profile</h4>
                </div>
                <label style={S.label}>Full Name</label>
                <input style={{ ...S.input, marginBottom: '12px' }} value={form.name || ''} onChange={e => setForm(p => ({ ...p, name: e.target.value }))} />
                <label style={S.label}>Phone</label>
                <input style={{ ...S.input, marginBottom: '12px' }} value={form.phone || ''} onChange={e => setForm(p => ({ ...p, phone: e.target.value }))} />
                <label style={S.label}>New Password <span style={{ color: T.textLight, fontWeight: '400' }}>(optional)</span></label>
                <input type="password" style={{ ...S.input, marginBottom: '16px' }} placeholder="Leave blank to keep current" value={form.password || ''} onChange={e => setForm(p => ({ ...p, password: e.target.value }))} />
                <button style={{ ...S.btnPrimary, display: 'flex', alignItems: 'center', gap: '6px' }} onClick={handleUpdateProfile}>
                  <Icon name="save" size={12} color="#fff" /> Save Changes
                </button>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* ─── MODALS ─── */}
      {modal?.type === 'payFine' && (
        <Modal title="Record Fine Payment" onClose={() => setModal(null)} onSubmit={() => handlePayFine(modal.borrowId, 'CASH')} submitLabel="Record Cash Payment">
          <div style={{ textAlign: 'center', marginBottom: '20px' }}>
            <div style={{ width: '48px', height: '48px', borderRadius: '12px', background: T.dangerBg, border: `1px solid #fecaca`, display: 'flex', alignItems: 'center', justifyContent: 'center', margin: '0 auto 12px' }}>
              <Icon name="credit-card" size={20} color={T.danger} />
            </div>
            <div style={{ fontSize: '24px', fontWeight: '700', color: T.danger, letterSpacing: '-0.02em' }}>₹{modal.amount}</div>
            <div style={{ fontSize: '12px', color: T.textMuted, marginTop: '4px' }}>Cash is recorded locally. Online payments are not processed by this app.</div>
          </div>
          <div style={{ display: 'flex', gap: '10px' }}>
            <div style={{ width: '100%', padding: '12px', borderRadius: '9px', border: `2px solid ${T.primary}`, background: T.primaryLight, fontWeight: '600', color: T.primary, fontSize: '13px', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '7px' }}>
              <Icon name="dollar" size={13} color={T.primary} /> Cash
            </div>
          </div>
        </Modal>
      )}

      {modal?.type === 'addReview' && (
        <Modal title="Write a Review" onClose={() => setModal(null)} onSubmit={handleSubmitReview} submitLabel="Submit Review">
          <div style={{ marginBottom: '14px' }}>
            <label style={S.label}>Book ID</label>
            <input type="number" style={{ ...S.input, marginBottom: 0 }} placeholder="Enter Book ID" value={form.bookId || ''} onChange={e => setForm(p => ({ ...p, bookId: e.target.value }))} />
            <p style={{ fontSize: '11px', color: T.textMuted, margin: '4px 0 0' }}>Find the book ID in the Browse Books section</p>
          </div>
          <label style={S.label}>Rating</label>
          <div style={{ display: 'flex', gap: '6px', marginBottom: '14px', alignItems: 'center' }}>
            {[1,2,3,4,5].map(n => (
              <button key={n} onClick={() => setForm(p => ({ ...p, rating: n }))}
                style={{
                  width: '36px', height: '36px', borderRadius: '8px', cursor: 'pointer',
                  border: `2px solid ${form.rating >= n ? T.warning : T.border}`,
                  background: form.rating >= n ? '#fffbeb' : '#fff',
                  fontSize: '14px', fontWeight: '700', color: form.rating >= n ? T.warning : T.textLight,
                  display: 'flex', alignItems: 'center', justifyContent: 'center',
                }}>
                <Icon name="star" size={13} color={form.rating >= n ? T.warning : T.textLight} />
              </button>
            ))}
            <span style={{ fontSize: '12px', color: T.textMuted, marginLeft: '4px' }}>{form.rating}/5</span>
          </div>
          <label style={S.label}>Comment <span style={{ color: T.textLight, fontWeight: '400' }}>(optional)</span></label>
          <textarea style={{ ...S.input, height: '80px', resize: 'vertical', marginBottom: 0 }}
            placeholder="Share your thoughts about this book..."
            value={form.comment || ''}
            onChange={e => setForm(p => ({ ...p, comment: e.target.value }))}
          />
        </Modal>
      )}

      <Toast msg={toast} />
    </div>
  )
}
