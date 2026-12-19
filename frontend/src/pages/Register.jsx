import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Lock, Mail, User } from 'lucide-react'
import toast from 'react-hot-toast'
import AuthShell from './AuthShell'
import { Button, Input } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import { getErrorMessage, getFieldErrors } from '../api/client'

// Same rules as the backend's @Valid annotations, so users get instant feedback.
function validate({ fullName, email, password, confirmPassword }) {
  const errors = {}
  if (fullName.trim().length < 2) errors.fullName = 'Full name must be at least 2 characters'
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) errors.email = 'Enter a valid email address'
  if (password.length < 8) errors.password = 'Password must be at least 8 characters'
  else if (!/[A-Za-z]/.test(password) || !/\d/.test(password)) errors.password = 'Password must contain letters and numbers'
  if (confirmPassword !== password) errors.confirmPassword = 'Passwords do not match'
  return errors
}

export default function Register() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ fullName: '', email: '', password: '', confirmPassword: '' })
  const [errors, setErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)
  const [formError, setFormError] = useState('')

  const onChange = (e) => {
    setForm((f) => ({ ...f, [e.target.name]: e.target.value }))
    setErrors((er) => ({ ...er, [e.target.name]: undefined }))
  }

  const onSubmit = async (e) => {
    e.preventDefault()
    setFormError('')
    const clientErrors = validate(form)
    setErrors(clientErrors)
    if (Object.keys(clientErrors).length) return

    setSubmitting(true)
    try {
      await register({ fullName: form.fullName.trim(), email: form.email.trim(), password: form.password })
      toast.success('Account created. Welcome to IntelliAssist!')
      navigate('/app/dashboard', { replace: true })
    } catch (err) {
      setErrors(getFieldErrors(err))
      setFormError(getErrorMessage(err, 'Registration failed'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthShell
      title="Create your account"
      subtitle="Get instant answers and track your support requests."
      footer={<>Already have an account? <Link to="/login" className="font-medium text-brand-600 hover:text-brand-700">Log in</Link></>}
    >
      <form onSubmit={onSubmit} className="space-y-4" noValidate>
        {formError && <div className="rounded-lg border border-red-200 bg-red-50 px-3 py-2.5 text-sm text-red-700">{formError}</div>}
        <Input id="fullName" name="fullName" label="Full name" icon={User} placeholder="Pooja Sharma"
          value={form.fullName} onChange={onChange} error={errors.fullName} autoComplete="name" autoFocus />
        <Input id="email" name="email" type="email" label="Email" icon={Mail} placeholder="you@company.com"
          value={form.email} onChange={onChange} error={errors.email} autoComplete="email" />
        <Input id="password" name="password" type="password" label="Password" icon={Lock}
          hint="At least 8 characters, with letters and numbers" value={form.password} onChange={onChange}
          error={errors.password} autoComplete="new-password" />
        <Input id="confirmPassword" name="confirmPassword" type="password" label="Confirm password" icon={Lock}
          value={form.confirmPassword} onChange={onChange} error={errors.confirmPassword} autoComplete="new-password" />
        <Button type="submit" className="w-full" loading={submitting}>Create account</Button>
      </form>
    </AuthShell>
  )
}
