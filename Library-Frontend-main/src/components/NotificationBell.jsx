import { useState } from 'react'

const BellIcon = () => (
  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
    <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/>
    <path d="M13.73 21a2 2 0 0 1-3.46 0"/>
  </svg>
)

const AlertIcon = () => (
  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
    <circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/>
  </svg>
)

const CheckIcon = () => (
  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#a7f3d0" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
    <polyline points="20 6 9 17 4 12"/>
  </svg>
)

export default function NotificationBell({ notifications = [] }) {
  const [open, setOpen] = useState(false)
  const count = notifications.length

  return (
    <div style={{ position: 'relative' }}>
      <button
        onClick={() => setOpen(o => !o)}
        style={{
          background: count > 0 ? '#f5f3ff' : '#f8fafc',
          border: count > 0 ? '1.5px solid #ddd6fe' : '1.5px solid #e2e8f0',
          borderRadius: '9px',
          padding: '8px 12px',
          cursor: 'pointer',
          display: 'flex',
          alignItems: 'center',
          gap: '7px',
          color: count > 0 ? '#5b4fcf' : '#64748b',
          transition: 'all 0.15s',
          position: 'relative',
        }}
      >
        <BellIcon />
        {count > 0 && (
          <span style={{
            background: '#dc2626',
            color: '#fff',
            fontSize: '10px',
            fontWeight: '700',
            borderRadius: '10px',
            padding: '1px 6px',
            minWidth: '16px',
            textAlign: 'center',
            lineHeight: '16px',
          }}>
            {count}
          </span>
        )}
      </button>

      {open && (
        <>
          <div onClick={() => setOpen(false)} style={{ position: 'fixed', inset: 0, zIndex: 998 }} />
          <div style={{
            position: 'absolute',
            top: 'calc(100% + 8px)',
            right: 0,
            width: '310px',
            background: '#fff',
            borderRadius: '12px',
            boxShadow: '0 8px 32px rgba(91,79,207,0.14), 0 2px 8px rgba(0,0,0,0.06)',
            border: '1px solid #e8e4f9',
            zIndex: 999,
            overflow: 'hidden',
          }}>
            {/* Header */}
            <div style={{
              padding: '13px 16px',
              borderBottom: '1px solid #f1f5f9',
              background: '#f7f6fb',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
            }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '7px' }}>
                <BellIcon />
                <span style={{ fontSize: '13px', fontWeight: '700', color: '#1e1b4b' }}>Notifications</span>
              </div>
              {count > 0 && (
                <span style={{
                  fontSize: '11px', color: '#64748b',
                  background: '#e8e4f9', padding: '2px 7px', borderRadius: '10px', fontWeight: '600',
                }}>
                  {count} alert{count !== 1 ? 's' : ''}
                </span>
              )}
            </div>

            {count === 0 ? (
              <div style={{ padding: '32px 20px', textAlign: 'center' }}>
                <div style={{
                  width: '40px', height: '40px', borderRadius: '50%',
                  background: '#ecfdf5', border: '1px solid #a7f3d0',
                  display: 'flex', alignItems: 'center', justifyContent: 'center',
                  margin: '0 auto 10px',
                }}>
                  <CheckIcon />
                </div>
                <div style={{ fontSize: '13px', fontWeight: '600', color: '#374151' }}>All caught up</div>
                <div style={{ fontSize: '12px', color: '#94a3b8', marginTop: '3px' }}>No new notifications</div>
              </div>
            ) : (
              <div style={{ maxHeight: '320px', overflowY: 'auto' }}>
                {notifications.map((n, i) => (
                  <div key={i} style={{
                    padding: '12px 16px',
                    borderBottom: '1px solid #f8fafc',
                    display: 'flex',
                    alignItems: 'flex-start',
                    gap: '10px',
                    background: '#fff',
                  }}>
                    <div style={{
                      width: '28px', height: '28px', borderRadius: '7px',
                      background: '#fef2f2', border: '1px solid #fecaca',
                      display: 'flex', alignItems: 'center', justifyContent: 'center',
                      flexShrink: 0, marginTop: '1px',
                    }}>
                      <AlertIcon />
                    </div>
                    <div>
                      <div style={{ fontSize: '12px', fontWeight: '700', color: '#1e1b4b', lineHeight: '1.4' }}>{n.title}</div>
                      <div style={{ fontSize: '11px', color: '#64748b', marginTop: '2px', lineHeight: '1.5' }}>{n.body}</div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </>
      )}
    </div>
  )
}