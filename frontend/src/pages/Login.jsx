import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { Lock, Mail } from 'lucide-react'
import toast from 'react-hot-toast'
import AuthShell from './AuthShell'
import { Button, Input } from '../components/ui'
import { homePathFor, useAuth } from '../context/AuthContext'
import { getErrorMessage, getFieldErrors } from '../api/client'

function validate({ email, password }) {
  const errors = {}
  if (!email.trim()) errors.email = 'Email is required'
  else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) errors.email = 'Enter a valid email address'
  if (!password) errors.password = 'Password is required'
  return errors
}

export default function Login() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [form, setForm] = useState({ email: '', password: '' })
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
      const user = await login(form.email.trim(), form.password)
      toast.success(`Welcome back, ${user.fullName.split(' ')[0]}!`)
      const from = location.state?.from
      const target = from && from.startsWith(user.role === 'ADMIN' ? '/admin' : '/app') ? from : homePathFor(user)
      navigate(target, { replace: true })
    } catch (err) {
      setErrors(getFieldErrors(err))
      setFormError(getErrorMessage(err, 'Login failed'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthShell
      title="Welcome back"
      subtitle="Log in to your IntelliAssist account."
      footer={<>New here? <Link to="/register" className="font-medium text-brand-600 hover:text-brand-700">Create an account</Link></>}
    >
      <form onSubmit={onSubmit} className="space-y-5" noValidate>
        {formError && <div className="rounded-lg border border-red-200 bg-red-50 px-3 py-2.5 text-sm text-red-700">{formError}</div>}
        <Input id="email" name="email" type="email" label="Email" icon={Mail} placeholder="you@company.com"
          value={form.email} onChange={onChange} error={errors.email} autoComplete="email" autoFocus />
        <Input id="password" name="password" type="password" label="Password" icon={Lock} placeholder="••••••••"
          value={form.password} onChange={onChange} error={errors.password} autoComplete="current-password" />
        <Button type="submit" className="w-full" loading={submitting}>Log in</Button>
      </form>
    </AuthShell>
  )
}
