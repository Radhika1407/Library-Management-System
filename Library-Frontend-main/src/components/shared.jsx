import { S } from './styles'

export function Badge({ text, type = 'default' }) {
  const colors = {
    success:  { bg: '#ecfdf5', color: '#065f46', border: '#a7f3d0' },
    warning:  { bg: '#fffbeb', color: '#92400e', border: '#fcd34d' },
    danger:   { bg: '#fef2f2', color: '#991b1b', border: '#fecaca' },
    info:     { bg: '#eff6ff', color: '#1e40af', border: '#bfdbfe' },
    default:  { bg: '#f8fafc', color: '#475569', border: '#e2e8f0' },
    purple:   { bg: '#f5f3ff', color: '#5b21b6', border: '#ddd6fe' },
  }
  const c = colors[type] || colors.default
  return (
    <span style={{
      padding: '2px 9px',
      borderRadius: '6px',
      fontSize: '11px',
      fontWeight: '600',
      background: c.bg,
      color: c.color,
      border: `1px solid ${c.border}`,
      display: 'inline-block',
      letterSpacing: '0.02em',
    }}>{text}</span>
  )
}

export function Toast({ msg }) {
  if (!msg) return null
  return (
    <div style={{
      position: 'fixed',
      bottom: '28px',
      right: '28px',
      background: '#1e1b4b',
      color: '#fff',
      padding: '13px 20px',
      borderRadius: '10px',
      fontSize: '13px',
      fontWeight: '600',
      boxShadow: '0 8px 24px rgba(30,27,75,0.2)',
      zIndex: 9999,
      display: 'flex',
      alignItems: 'center',
      gap: '10px',
      animation: 'fadeInUp 0.25s ease',
      borderLeft: '3px solid #7c3aed',
    }}>
      {msg}
    </div>
  )
}

export function Modal({ title, onClose, onSubmit, children, submitLabel = 'Save' }) {
  return (
    <div style={{
      position: 'fixed',
      inset: 0,
      background: 'rgba(15,12,50,0.5)',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'center',
      zIndex: 1000,
      backdropFilter: 'blur(3px)',
    }}>
      <div style={{
        background: '#fff',
        borderRadius: '14px',
        padding: '28px 32px',
        width: '100%',
        maxWidth: '480px',
        boxShadow: '0 24px 64px rgba(91,79,207,0.18)',
        border: '1px solid #e8e4f9',
      }}>
        <div style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          marginBottom: '22px',
          paddingBottom: '16px',
          borderBottom: '1px solid #f1f5f9',
        }}>
          <h3 style={{ margin: 0, fontSize: '16px', fontWeight: '700', color: '#1e1b4b' }}>{title}</h3>
          <button onClick={onClose} style={{
            background: '#f7f6fb',
            border: '1px solid #e8e4f9',
            width: '28px',
            height: '28px',
            borderRadius: '6px',
            fontSize: '16px',
            cursor: 'pointer',
            color: '#64748b',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            lineHeight: 1,
          }}>Ã—</button>
        </div>
        {children}
        <div style={{ display: 'flex', gap: '10px', marginTop: '22px', justifyContent: 'flex-end' }}>
          <button onClick={onClose} style={S.btnSecondary}>Cancel</button>
          <button onClick={onSubmit} style={S.btnPrimary}>{submitLabel}</button>
        </div>
      </div>
    </div>
  )
}

export function EmptyState({ msg = 'No data found' }) {
  return (
    <div style={{ textAlign: 'center', padding: '48px 20px', color: '#94a3b8' }}>
      <div style={{
        width: '48px',
        height: '48px',
        borderRadius: '12px',
        background: '#f7f6fb',
        border: '1px solid #e8e4f9',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        margin: '0 auto 14px',
        fontSize: '20px',
        color: '#c4b5fd',
      }}>
        &#9633;
      </div>
      <div style={{ fontSize: '13px', fontWeight: '500', color: '#94a3b8' }}>{msg}</div>
    </div>
  )
}

export function Spinner() {
  return (
    <div style={{ textAlign: 'center', padding: '60px 20px', color: '#5b4fcf', fontSize: '13px', fontWeight: '500' }}>
      <div style={{
        width: '36px',
        height: '36px',
        border: '3px solid #e8e4f9',
        borderTopColor: '#5b4fcf',
        borderRadius: '50%',
        animation: 'spin 0.7s linear infinite',
        margin: '0 auto 14px',
      }} />
      <style>{`@keyframes spin { to { transform: rotate(360deg); } } @keyframes fadeInUp { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: translateY(0); } }`}</style>
      Loading...
    </div>
  )
}
