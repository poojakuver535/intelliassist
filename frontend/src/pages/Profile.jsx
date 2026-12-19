import { useEffect, useState } from 'react'
import { Building2, KeyRound, Mail, Phone, ShieldCheck, User } from 'lucide-react'
import toast from 'react-hot-toast'
import { PageContainer } from '../components/AppLayout'
import { Badge, Button, Card, ErrorState, Input, PageHeader, PageLoader } from '../components/ui'
import { useAuth } from '../context/AuthContext'
import { userApi } from '../api/services'
import { getErrorMessage, getFieldErrors } from '../api/client'
import { formatDate, initials } from '../utils/format'

export default function Profile() {
  const { updateUser } = useAuth()
  const [profile, setProfile] = useState(null)
  const [loadError, setLoadError] = useState('')
  const [form, setForm] = useState({ fullName: '', phone: '', company: '' })
  const [errors, setErrors] = useState({})
  const [saving, setSaving] = useState(false)
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '', confirm: '' })
  const [pwErrors, setPwErrors] = useState({})
  const [pwSaving, setPwSaving] = useState(false)

  const load = async () => {
    setLoadError('')
    try {
      const data = await userApi.me()
      setProfile(data)
      setForm({ fullName: data.fullName, phone: data.phone || '', company: data.company || '' })
    } catch (err) {
      setLoadError(getErrorMessage(err))
    }
  }

  useEffect(() => { load() }, [])

  const saveProfile = async (e) => {
    e.preventDefault()
    if (form.fullName.trim().length < 2) {
      setErrors({ fullName: 'Full name must be at least 2 characters' })
      return
    }
    setSaving(true)
    setErrors({})
    try {
      const updated = await userApi.update(form)
      setProfile(updated)
      updateUser(updated)
      toast.success('Profile updated')
    } catch (err) {
      setErrors(getFieldErrors(err))
      toast.error(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const changePassword = async (e) => {
    e.preventDefault()
    const errs = {}
    if (!pw.currentPassword) errs.currentPassword = 'Current password is required'
    if (pw.newPassword.length < 8) errs.newPassword = 'At least 8 characters'
    else if (!/[A-Za-z]/.test(pw.newPassword) || !/\d/.test(pw.newPassword)) errs.newPassword = 'Use letters and numbers'
    if (pw.confirm !== pw.newPassword) errs.confirm = 'Passwords do not match'
    setPwErrors(errs)
    if (Object.keys(errs).length) return
    setPwSaving(true)
    try {
      await userApi.changePassword({ currentPassword: pw.currentPassword, newPassword: pw.newPassword })
      setPw({ currentPassword: '', newPassword: '', confirm: '' })
      toast.success('Password changed')
    } catch (err) {
      setPwErrors(getFieldErrors(err))
      toast.error(getErrorMessage(err))
    } finally {
      setPwSaving(false)
    }
  }

  if (loadError) return <PageContainer><ErrorState message={loadError} onRetry={load} /></PageContainer>
  if (!profile) return <PageLoader />

  return (
    <PageContainer className="max-w-4xl">
      <PageHeader title="Profile" description="Manage your personal information and password." />
      <Card className="mb-6 flex flex-col items-start gap-4 p-6 sm:flex-row sm:items-center">
        <div className="flex h-16 w-16 items-center justify-center rounded-full bg-gradient-to-br from-brand-500 to-violet-600 text-xl font-bold text-white">
          {initials(profile.fullName)}
        </div>
        <div className="flex-1">
          <div className="flex items-center gap-2">
            <h2 className="text-lg font-semibold text-slate-900">{profile.fullName}</h2>
            <Badge tone={profile.role === 'ADMIN' ? 'violet' : 'blue'}>{profile.role === 'ADMIN' ? 'Administrator' : 'Customer'}</Badge>
          </div>
          <p className="mt-0.5 flex items-center gap-1.5 text-sm text-slate-500"><Mail className="h-4 w-4" />{profile.email}</p>
          <p className="mt-0.5 text-xs text-slate-400">Member since {formatDate(profile.createdAt)}</p>
        </div>
      </Card>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card className="p-6">
          <h3 className="flex items-center gap-2 font-semibold text-slate-900"><User className="h-4 w-4 text-brand-600" />Personal details</h3>
          <form onSubmit={saveProfile} className="mt-5 space-y-4" noValidate>
            <Input id="fullName" label="Full name" value={form.fullName} error={errors.fullName}
              onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            <Input id="email" label="Email" value={profile.email} disabled hint="Email cannot be changed" />
            <Input id="phone" label="Phone" icon={Phone} value={form.phone} error={errors.phone} placeholder="+91 98765 43210"
              onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            <Input id="company" label="Company" icon={Building2} value={form.company} error={errors.company}
              onChange={(e) => setForm({ ...form, company: e.target.value })} />
            <Button type="submit" loading={saving}>Save changes</Button>
          </form>
        </Card>

        <Card className="p-6">
          <h3 className="flex items-center gap-2 font-semibold text-slate-900"><KeyRound className="h-4 w-4 text-brand-600" />Change password</h3>
          <form onSubmit={changePassword} className="mt-5 space-y-4" noValidate>
            <Input id="currentPassword" type="password" label="Current password" value={pw.currentPassword}
              error={pwErrors.currentPassword} onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} autoComplete="current-password" />
            <Input id="newPassword" type="password" label="New password" value={pw.newPassword}
              error={pwErrors.newPassword} onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} autoComplete="new-password" />
            <Input id="confirm" type="password" label="Confirm new password" value={pw.confirm}
              error={pwErrors.confirm} onChange={(e) => setPw({ ...pw, confirm: e.target.value })} autoComplete="new-password" />
            <Button type="submit" variant="secondary" icon={ShieldCheck} loading={pwSaving}>Update password</Button>
          </form>
        </Card>
      </div>
    </PageContainer>
  )
}
