import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import api from '../services/api'

function Register() {
  const navigate = useNavigate()
  const [formData, setFormData] = useState({
    name: '', email: '', username: '',
    password: '', phone: ''
  })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [success, setSuccess] = useState('')
  const [loading, setLoading] = useState(false)
  const [popup, setPopup] = useState('')

  const validate = () => {
    const newErrors = {}
    if (!formData.name.trim())
      newErrors.name = 'Full name is required'
    if (!formData.email.trim())
      newErrors.email = 'Email is required'
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(formData.email))
      newErrors.email = 'Enter a valid email'
    if (!formData.username.trim())
      newErrors.username = 'Username is required'
    else if (formData.username.length < 3)
      newErrors.username = 'Min 3 characters'
    else if (!/^[a-zA-Z0-9_]+$/.test(formData.username))
      newErrors.username = 'Only letters, numbers, underscore'
    if (!formData.password)
      newErrors.password = 'Password is required'
    else if (formData.password.length < 6)
      newErrors.password = 'Minimum 6 characters required'
    else if (!/[A-Z]/.test(formData.password))
      newErrors.password = 'Must contain at least one capital letter'
    else if (!/[!@#$%^&*(),.?":{}|<>]/.test(formData.password))
      newErrors.password = 'Must contain at least one special character'
    if (formData.phone && !/^[0-9]{10}$/.test(formData.phone))
      newErrors.phone = 'Enter valid 10 digit number'
    return newErrors
  }

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value })
    if (errors[e.target.name]) {
      setErrors({ ...errors, [e.target.name]: '' })
    }
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    const validationErrors = validate()
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors)
      if (validationErrors.password) {
        setPopup(validationErrors.password)
        setTimeout(() => setPopup(''), 3000)
      }
      return
    }
    setLoading(true)
    setServerError('')
    try {
      await api.post('/auth/register', formData)
      setSuccess('Account created! Redirecting to login...')
      setTimeout(() => navigate('/login'), 2000)
    } catch (err) {
      setServerError(err.response?.data || 'Registration failed')
    } finally {
      setLoading(false)
    }
  }

  const inputStyle = (field) => ({
    width: '100%',
    padding: '10px 14px',
    borderRadius: '8px',
    border: `1.5px solid ${errors[field] ? '#fca5a5' : '#e5e7eb'}`,
    fontSize: '13px',
    outline: 'none',
    boxSizing: 'border-box',
    background: '#fff',
    color: '#1f2937',
    transition: 'all 0.2s'
  })

  const labelStyle = {
    display: 'block',
    fontSize: '12px',
    fontWeight: '600',
    color: '#374151',
    marginBottom: '4px'
  }

  const errorStyle = {
    color: '#dc2626',
    fontSize: '11px',
    marginTop: '3px',
    margin: '3px 0 0 0'
  }

  return (
    <div style={{
      minHeight: '100vh',
      display: 'flex',
      fontFamily: "'Segoe UI', sans-serif",
    }}>

      {/* LEFT SIDE */}
      <div style={{
        flex: 1,
        background: 'linear-gradient(160deg, #4f46e5 0%, #7c3aed 50%, #9333ea 100%)',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '60px',
        color: 'white'
      }}>

        <h1 style={{
          fontSize: '56px',
          fontWeight: '800',
          margin: '0 0 24px 0',
          textAlign: 'center',
          letterSpacing: '-1px',
          lineHeight: '1.15'
        }}>
          Library<br />Management<br /> System
        </h1>

        {/* Quote */}
        <div style={{
          borderLeft: '3px solid rgba(255,255,255,0.4)',
          paddingLeft: '24px',
          maxWidth: '320px'
        }}>
          <p style={{
            fontSize: '16px',
            opacity: '0.85',
            fontStyle: 'italic',
            lineHeight: '1.8',
            margin: '0 0 12px 0'
          }}>
            "A library is not a luxury but one of the necessities of life."
          </p>
          <p style={{
            fontSize: '14px',
            opacity: '0.55',
            margin: 0
          }}>
            — Henry Ward Beecher
          </p>
        </div>

      </div>

      {/* RIGHT SIDE */}
      <div style={{
        flex: 1,
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '40px',
        background: '#fafafa'
      }}>

        <div style={{ width: '100%', maxWidth: '440px' }}>

          {/* Header */}
          <div style={{ marginBottom: '24px' }}>
            <h2 style={{
              fontSize: '28px',
              fontWeight: '700',
              color: '#1e1b4b',
              margin: '0 0 6px 0'
            }}>
              Create Account
            </h2>
            <p style={{ color: '#6b7280', margin: 0, fontSize: '14px' }}>
              Fill in details to get started
            </p>
          </div>

          {/* Card */}
          <div style={{
            background: '#ffffff',
            borderRadius: '16px',
            padding: '28px 32px',
            width: '100%',
            boxShadow: '0 4px 24px rgba(99, 102, 241, 0.12), 0 1px 4px rgba(0,0,0,0.06)',
            border: '1px solid #ede9fe',
            boxSizing: 'border-box'
          }}>

            {serverError && (
              <div style={{
                background: '#fef2f2',
                border: '1px solid #fecaca',
                color: '#dc2626',
                padding: '9px 12px',
                borderRadius: '8px',
                marginBottom: '14px',
                fontSize: '12px'
              }}>
                {serverError}
              </div>
            )}

            {success && (
              <div style={{
                background: '#f0fdf4',
                border: '1px solid #bbf7d0',
                color: '#16a34a',
                padding: '9px 12px',
                borderRadius: '8px',
                marginBottom: '14px',
                fontSize: '12px'
              }}>
                ✅ {success}
              </div>
            )}

            <form onSubmit={handleSubmit}>

              {/* Row 1 - Name + Phone */}
              <div style={{ display: 'flex', gap: '12px', marginBottom: '12px' }}>
                <div style={{ flex: 1 }}>
                  <label style={labelStyle}>Full Name</label>
                  <input
                    type="text"
                    name="name"
                    value={formData.name}
                    onChange={handleChange}
                    placeholder="Enter your name"
                    style={inputStyle('name')}
                    onFocus={e => e.target.style.borderColor = '#6366f1'}
                    onBlur={e => e.target.style.borderColor = errors.name ? '#fca5a5' : '#e5e7eb'}
                  />
                  {errors.name && <p style={errorStyle}>{errors.name}</p>}
                </div>

                <div style={{ flex: 1 }}>
                  <label style={labelStyle}>Phone</label>
                  <input
                    type="text"
                    name="phone"
                    value={formData.phone}
                    onChange={handleChange}
                    placeholder="Enter phone"
                    style={inputStyle('phone')}
                    onFocus={e => e.target.style.borderColor = '#6366f1'}
                    onBlur={e => e.target.style.borderColor = errors.phone ? '#fca5a5' : '#e5e7eb'}
                  />
                  {errors.phone && <p style={errorStyle}>{errors.phone}</p>}
                </div>
              </div>

              {/* Email */}
              <div style={{ marginBottom: '12px' }}>
                <label style={labelStyle}>Email</label>
                <input
                  type="email"
                  name="email"
                  value={formData.email}
                  onChange={handleChange}
                  placeholder="Enter your email"
                  style={inputStyle('email')}
                  onFocus={e => e.target.style.borderColor = '#6366f1'}
                  onBlur={e => e.target.style.borderColor = errors.email ? '#fca5a5' : '#e5e7eb'}
                />
                {errors.email && <p style={errorStyle}>{errors.email}</p>}
              </div>

              {/* Row 2 - Username */}
              <div style={{ display: 'flex', gap: '12px', marginBottom: '12px' }}>
                <div style={{ flex: 1 }}>
                  <label style={labelStyle}>Username</label>
                  <input
                    type="text"
                    name="username"
                    value={formData.username}
                    onChange={handleChange}
                    placeholder="Enter username"
                    style={inputStyle('username')}
                    onFocus={e => e.target.style.borderColor = '#6366f1'}
                    onBlur={e => e.target.style.borderColor = errors.username ? '#fca5a5' : '#e5e7eb'}
                  />
                  {errors.username && <p style={errorStyle}>{errors.username}</p>}
                </div>

              </div>

              {/* Password */}
              <div style={{ marginBottom: '20px' }}>
                <label style={labelStyle}>Password</label>
                <input
                  type="password"
                  name="password"
                  value={formData.password}
                  onChange={handleChange}
                  placeholder="Enter password"
                  style={inputStyle('password')}
                  onFocus={e => e.target.style.borderColor = '#6366f1'}
                  onBlur={e => e.target.style.borderColor = errors.password ? '#fca5a5' : '#e5e7eb'}
                />
                {errors.password && <p style={errorStyle}>{errors.password}</p>}
                <p style={{
                  fontSize: '11px',
                  color: '#9ca3af',
                  margin: '4px 0 0 0'
                }}>
                  Min 6 chars, 1 capital letter, 1 special character
                </p>
              </div>

              {/* Button */}
              <button
                type="submit"
                disabled={loading}
                style={{
                  width: '100%',
                  padding: '11px',
                  background: loading
                    ? '#a5b4fc'
                    : 'linear-gradient(135deg, #4f46e5, #7c3aed)',
                  color: 'white',
                  border: 'none',
                  borderRadius: '8px',
                  fontSize: '14px',
                  fontWeight: '600',
                  cursor: loading ? 'not-allowed' : 'pointer',
                  boxShadow: '0 4px 12px rgba(79, 70, 229, 0.3)',
                }}
              >
                {loading ? 'Creating account...' : 'Register'}
              </button>

            </form>

            <p style={{
              textAlign: 'center',
              color: '#9ca3af',
              fontSize: '12px',
              marginTop: '16px',
              marginBottom: 0
            }}>
              Already have an account?{' '}
              <a href="/login" style={{
                color: '#6366f1',
                fontWeight: '600',
                textDecoration: 'none'
              }}>
                Sign in
              </a>
            </p>

          </div>
        </div>
      </div>

      {/* Popup */}
      {popup && (
        <div style={{
          position: 'fixed',
          bottom: '30px',
          right: '30px',
          background: '#1e1b4b',
          color: 'white',
          padding: '14px 20px',
          borderRadius: '12px',
          fontSize: '13px',
          fontWeight: '500',
          boxShadow: '0 8px 24px rgba(0,0,0,0.2)',
          zIndex: 1000,
          display: 'flex',
          alignItems: 'center',
          gap: '10px'
        }}>
          <span>⚠️</span>
          {popup}
        </div>
      )}

    </div>
  )
}

export default Register
