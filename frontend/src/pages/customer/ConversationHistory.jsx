import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { MessageSquare, Plus, Search, Trash2 } from 'lucide-react'
import toast from 'react-hot-toast'
import { PageContainer } from '../../components/AppLayout'
import { Button, Card, ConfirmDialog, EmptyState, ErrorState, Input, PageHeader, PageLoader } from '../../components/ui'
import { chatApi } from '../../api/services'
import { getErrorMessage } from '../../api/client'
import { formatDateTime, timeAgo } from '../../utils/format'

export default function ConversationHistory() {
  const [conversations, setConversations] = useState(null)
  const [error, setError] = useState('')
  const [query, setQuery] = useState('')
  const [toDelete, setToDelete] = useState(null)
  const [deleting, setDeleting] = useState(false)

  const load = useCallback(async () => {
    setError('')
    try {
      setConversations(await chatApi.conversations())
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }, [])

  useEffect(() => { load() }, [load])

  const filtered = useMemo(
    () => (conversations || []).filter((c) => c.title.toLowerCase().includes(query.toLowerCase())),
    [conversations, query],
  )

  const confirmDelete = async () => {
    setDeleting(true)
    try {
      await chatApi.remove(toDelete.id)
      setConversations((list) => list.filter((c) => c.id !== toDelete.id))
      toast.success('Conversation deleted')
      setToDelete(null)
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setDeleting(false)
    }
  }

  return (
    <PageContainer>
      <PageHeader
        title="Conversation history"
        description="All your previous chats with the AI assistant."
        actions={<Link to="/app/chat"><Button icon={Plus}>New conversation</Button></Link>}
      />
      {error && <ErrorState message={error} onRetry={load} />}
      {!error && !conversations && <PageLoader />}
      {conversations && (
        <Card>
          <div className="border-b border-slate-100 p-4">
            <div className="max-w-sm"><Input icon={Search} placeholder="Search conversations" value={query} onChange={(e) => setQuery(e.target.value)} /></div>
          </div>
          {filtered.length === 0 ? (
            <EmptyState icon={MessageSquare} title={query ? 'No matching conversations' : 'No conversations yet'}
              description={query ? 'Try a different search.' : 'Start chatting with the AI assistant.'} />
          ) : (
            <ul className="divide-y divide-slate-100">
              {filtered.map((c) => (
                <li key={c.id} className="group flex items-center gap-4 px-4 py-3.5 hover:bg-slate-50">
                  <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-brand-50"><MessageSquare className="h-4 w-4 text-brand-600" /></div>
                  <Link to={`/app/chat/${c.id}`} className="min-w-0 flex-1">
                    <p className="truncate text-sm font-medium text-slate-900">{c.title}</p>
                    <p className="text-xs text-slate-500">Started {formatDateTime(c.createdAt)} · last activity {timeAgo(c.updatedAt)}</p>
                  </Link>
                  <button onClick={() => setToDelete(c)} className="rounded-md p-2 text-slate-400 hover:bg-red-50 hover:text-red-600" aria-label="Delete conversation">
                    <Trash2 className="h-4 w-4" />
                  </button>
                </li>
              ))}
            </ul>
          )}
        </Card>
      )}
      <ConfirmDialog open={Boolean(toDelete)} title="Delete conversation?" confirmLabel="Delete" loading={deleting}
        message={`"${toDelete?.title}" and all its messages will be permanently deleted.`}
        onConfirm={confirmDelete} onCancel={() => setToDelete(null)} />
    </PageContainer>
  )
}
