import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { MessageCircleReply, PlusCircle, Ticket } from 'lucide-react'
import toast from 'react-hot-toast'
import { PageContainer } from '../../components/AppLayout'
import { Button, Card, cx, EmptyState, ErrorState, Modal, PageHeader, PageLoader, PriorityBadge, StatusBadge } from '../../components/ui'
import { ticketApi } from '../../api/services'
import { getErrorMessage } from '../../api/client'
import { formatDateTime, timeAgo, titleCase } from '../../utils/format'

const filters = ['ALL', 'OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED']

export default function MyTickets() {
  const [tickets, setTickets] = useState(null)
  const [error, setError] = useState('')
  const [filter, setFilter] = useState('ALL')
  const [selected, setSelected] = useState(null)
  const [closing, setClosing] = useState(false)

  const load = useCallback(async () => {
    setError('')
    try {
      setTickets(await ticketApi.mine())
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }, [])

  useEffect(() => { load() }, [load])

  const visible = useMemo(() => (tickets || []).filter((t) => filter === 'ALL' || t.status === filter), [tickets, filter])
  const count = (s) => (tickets || []).filter((t) => s === 'ALL' || t.status === s).length

  const closeTicket = async () => {
    setClosing(true)
    try {
      const updated = await ticketApi.close(selected.id)
      setTickets((list) => list.map((t) => (t.id === updated.id ? updated : t)))
      setSelected(updated)
      toast.success('Ticket closed')
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setClosing(false)
    }
  }

  return (
    <PageContainer>
      <PageHeader title="My tickets" description="Track the status of your support requests."
        actions={<Link to="/app/tickets/new"><Button icon={PlusCircle}>New ticket</Button></Link>} />

      {error && <ErrorState message={error} onRetry={load} />}
      {!error && !tickets && <PageLoader />}
      {tickets && (
        <Card>
          <div className="flex gap-1 overflow-x-auto border-b border-slate-100 p-2">
            {filters.map((f) => (
              <button key={f} onClick={() => setFilter(f)}
                className={cx('whitespace-nowrap rounded-lg px-3 py-1.5 text-sm font-medium', filter === f ? 'bg-brand-50 text-brand-700' : 'text-slate-500 hover:bg-slate-50')}>
                {f === 'ALL' ? 'All' : titleCase(f)} <span className="ml-1 text-xs text-slate-400">{count(f)}</span>
              </button>
            ))}
          </div>
          {visible.length === 0 ? (
            <EmptyState icon={Ticket} title="No tickets here" description="Tickets you create will appear in this list."
              action={<Link to="/app/tickets/new"><Button variant="secondary" icon={PlusCircle}>Create a ticket</Button></Link>} />
          ) : (
            <div className="overflow-x-auto">
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Ticket</th><th className="px-4 py-3">Category</th><th className="px-4 py-3">Priority</th>
                    <th className="px-4 py-3">Status</th><th className="px-4 py-3">Updated</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {visible.map((t) => (
                    <tr key={t.id} onClick={() => setSelected(t)} className="cursor-pointer hover:bg-slate-50">
                      <td className="px-4 py-3.5">
                        <p className="font-medium text-slate-900">#{t.id} · {t.subject}</p>
                        {t.adminResponse && <p className="mt-0.5 flex items-center gap-1 text-xs text-emerald-600"><MessageCircleReply className="h-3.5 w-3.5" />Support replied</p>}
                      </td>
                      <td className="px-4 py-3.5 text-slate-600">{titleCase(t.category)}</td>
                      <td className="px-4 py-3.5"><PriorityBadge priority={t.priority} /></td>
                      <td className="px-4 py-3.5"><StatusBadge status={t.status} /></td>
                      <td className="whitespace-nowrap px-4 py-3.5 text-slate-500">{timeAgo(t.updatedAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}

      <Modal open={Boolean(selected)} onClose={() => setSelected(null)} title={selected ? `Ticket #${selected.id}` : ''} size="lg"
        footer={selected && selected.status !== 'CLOSED' && (
          <Button variant="secondary" onClick={closeTicket} loading={closing}>
            {selected.status === 'RESOLVED' ? 'Confirm and close ticket' : 'Withdraw ticket'}
          </Button>
        )}>
        {selected && (
          <div className="space-y-5">
            <div>
              <h3 className="text-base font-semibold text-slate-900">{selected.subject}</h3>
              <div className="mt-2 flex flex-wrap gap-1.5"><StatusBadge status={selected.status} /><PriorityBadge priority={selected.priority} /></div>
            </div>
            <dl className="grid grid-cols-2 gap-3 text-sm">
              <div><dt className="text-slate-500">Category</dt><dd className="font-medium text-slate-900">{titleCase(selected.category)}</dd></div>
              <div><dt className="text-slate-500">Created</dt><dd className="font-medium text-slate-900">{formatDateTime(selected.createdAt)}</dd></div>
            </dl>
            <div>
              <p className="text-sm font-medium text-slate-700">Description</p>
              <p className="mt-1 whitespace-pre-wrap rounded-lg bg-slate-50 p-3 text-sm text-slate-700">{selected.description}</p>
            </div>
            <div>
              <p className="text-sm font-medium text-slate-700">Response from support</p>
              {selected.adminResponse
                ? <p className="mt-1 whitespace-pre-wrap rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-900">{selected.adminResponse}</p>
                : <p className="mt-1 text-sm text-slate-500">No response yet. We will update this ticket soon.</p>}
            </div>
          </div>
        )}
      </Modal>
    </PageContainer>
  )
}
