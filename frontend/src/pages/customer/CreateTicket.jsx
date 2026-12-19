import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { Info, Send } from 'lucide-react'
import toast from 'react-hot-toast'
import { PageContainer } from '../../components/AppLayout'
import { Button, Card, Input, PageHeader, Select, Textarea } from '../../components/ui'
import { ticketApi } from '../../api/services'
import { getErrorMessage, getFieldErrors } from '../../api/client'
import { categoryOptions, priorityOptions } from './ticketOptions'

function validate(form) {
  const errors = {}
  if (form.subject.trim().length < 5) errors.subject = 'Subject must be at least 5 characters'
  if (form.subject.length > 150) errors.subject = 'Subject must be at most 150 characters'
  if (form.description.trim().length < 10) errors.description = 'Please describe the issue (at least 10 characters)'
  return errors
}

export default function CreateTicket() {
  const navigate = useNavigate()
  const location = useLocation()
  // When escalating from the chat, the question is passed in navigation state to prefill the form.
  const [form, setForm] = useState({
    subject: location.state?.subject || '',
    description: location.state?.description || '',
    category: 'GENERAL',
    priority: 'MEDIUM',
  })
  const [errors, setErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)

  const set = (field) => (e) => {
    setForm((f) => ({ ...f, [field]: e.target.value }))
    setErrors((er) => ({ ...er, [field]: undefined }))
  }

  const onSubmit = async (e) => {
    e.preventDefault()
    const clientErrors = validate(form)
    setErrors(clientErrors)
    if (Object.keys(clientErrors).length) return
    setSubmitting(true)
    try {
      const ticket = await ticketApi.create({ ...form, subject: form.subject.trim(), description: form.description.trim() })
      toast.success(`Ticket #${ticket.id} created`)
      navigate('/app/tickets')
    } catch (err) {
      setErrors(getFieldErrors(err))
      toast.error(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <PageContainer className="max-w-3xl">
      <PageHeader title="Create a support ticket" description="Our team will review your request and update the status." />
      <Card className="p-6">
        <form onSubmit={onSubmit} className="space-y-5" noValidate>
          <Input id="subject" label="Subject" placeholder="e.g. I was charged twice for my order" value={form.subject}
            onChange={set('subject')} error={errors.subject} maxLength={150} />
          <div className="grid gap-5 sm:grid-cols-2">
            <Select id="category" label="Category" options={categoryOptions} value={form.category} onChange={set('category')} error={errors.category} />
            <Select id="priority" label="Priority" options={priorityOptions} value={form.priority} onChange={set('priority')} error={errors.priority} />
          </div>
          <Textarea id="description" label="Description" rows={7} value={form.description} onChange={set('description')} error={errors.description}
            placeholder="Describe the problem, what you expected and any steps you already tried." maxLength={5000}
            hint={`${form.description.length}/5000 characters`} />
          <div className="flex items-start gap-2 rounded-lg bg-brand-50 p-3 text-sm text-brand-800">
            <Info className="mt-0.5 h-4 w-4 shrink-0" />
            Tip: many questions are answered instantly by the AI assistant.
          </div>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="secondary" onClick={() => navigate(-1)}>Cancel</Button>
            <Button type="submit" icon={Send} loading={submitting}>Submit ticket</Button>
          </div>
        </form>
      </Card>
    </PageContainer>
  )
}
