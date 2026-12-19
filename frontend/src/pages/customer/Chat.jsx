import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import ReactMarkdown from 'react-markdown'
import { Bot, ChevronDown, FileText, LifeBuoy, MessageSquare, Plus, SendHorizontal, Sparkles } from 'lucide-react'
import toast from 'react-hot-toast'
import { Button, cx, Spinner } from '../../components/ui'
import { useAuth } from '../../context/AuthContext'
import { chatApi } from '../../api/services'
import { getErrorMessage } from '../../api/client'
import { initials, timeAgo } from '../../utils/format'

const suggestions = [
  'What is your refund policy?',
  'How do I reset my password?',
  'How long does delivery take?',
  'How can I contact support?',
]

function SourceList({ sources }) {
  const [open, setOpen] = useState(false)
  if (!sources?.length) return null
  return (
    <div className="mt-3 border-t border-slate-200 pt-2.5">
      <button onClick={() => setOpen((o) => !o)} className="flex items-center gap-1.5 text-xs font-medium text-slate-500 hover:text-slate-700">
        <FileText className="h-3.5 w-3.5 text-brand-600" />
        {sources.length} source{sources.length > 1 ? 's' : ''}
        <ChevronDown className={cx('h-3.5 w-3.5 transition-transform', open && 'rotate-180')} />
      </button>
      <div className="mt-2 flex flex-wrap gap-1.5">
        {sources.map((s, i) => (
          <span key={`${s.documentId}-${s.pageNumber}-${i}`} className="inline-flex items-center gap-1 rounded-md border border-slate-200 bg-white px-2 py-1 text-xs text-slate-600">
            <span className="font-semibold text-brand-600">[{i + 1}]</span> {s.documentTitle} · p.{s.pageNumber}
          </span>
        ))}
      </div>
      {open && (
        <div className="mt-2 space-y-2">
          {sources.map((s, i) => (
            <div key={i} className="rounded-lg bg-white p-2.5 text-xs text-slate-600 ring-1 ring-slate-200">
              <div className="mb-1 flex justify-between font-medium text-slate-700">
                <span>{s.documentTitle}, page {s.pageNumber}</span>
                <span className="text-slate-400">relevance {(s.score * 100).toFixed(0)}%</span>
              </div>
              “{s.snippet}”
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

function MessageBubble({ message, userName, onEscalate }) {
  const isUser = message.role === 'USER'
  return (
    <div className={cx('flex animate-fade-in gap-3', isUser && 'flex-row-reverse')}>
      <div className={cx('flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-xs font-semibold',
        isUser ? 'bg-slate-200 text-slate-700' : 'bg-gradient-to-br from-brand-500 to-violet-600 text-white')}>
        {isUser ? initials(userName) : <Bot className="h-4 w-4" />}
      </div>
      <div className={cx('max-w-[85%] sm:max-w-[75%]', isUser && 'text-right')}>
        <div className={cx('inline-block rounded-2xl px-4 py-3 text-left text-sm',
          isUser ? 'rounded-tr-md bg-brand-600 text-white' : 'rounded-tl-md bg-slate-100 text-slate-700',
          message.failed && 'bg-red-50 text-red-700 ring-1 ring-red-200')}>
          {isUser ? <p className="whitespace-pre-wrap">{message.content}</p>
            : <div className="chat-markdown"><ReactMarkdown>{message.content}</ReactMarkdown></div>}
          {!isUser && <SourceList sources={message.sources} />}
        </div>
        <div className={cx('mt-1 flex items-center gap-3 text-[11px] text-slate-400', isUser && 'justify-end')}>
          <span>{message.createdAt ? timeAgo(message.createdAt) : ''}</span>
          {!isUser && !message.failed && (
            <button onClick={onEscalate} className="flex items-center gap-1 hover:text-brand-600">
              <LifeBuoy className="h-3 w-3" /> Not helpful? Create a ticket
            </button>
          )}
        </div>
      </div>
    </div>
  )
}

/**
 * AI chat page. Left: the customer's conversations. Right: the active conversation.
 * Sending a message: optimistic UI (show the question immediately), POST /api/chat,
 * then replace it with the saved messages returned by the backend.
 */
export default function Chat() {
  const { conversationId } = useParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const [conversations, setConversations] = useState([])
  const [messages, setMessages] = useState([])
  const [loadingMessages, setLoadingMessages] = useState(false)
  const [input, setInput] = useState('')
  const [sending, setSending] = useState(false)
  const bottomRef = useRef(null)
  const textareaRef = useRef(null)
  const skipNextLoad = useRef(false)

  const loadConversations = useCallback(async () => {
    try {
      setConversations(await chatApi.conversations())
    } catch (err) {
      toast.error(getErrorMessage(err))
    }
  }, [])

  useEffect(() => { loadConversations() }, [loadConversations])

  useEffect(() => {
    if (skipNextLoad.current) { // we just created this conversation and already have its messages
      skipNextLoad.current = false
      return
    }
    if (!conversationId) {
      setMessages([])
      return
    }
    let cancelled = false
    setLoadingMessages(true)
    chatApi.messages(conversationId)
      .then((data) => !cancelled && setMessages(data))
      .catch((err) => {
        if (cancelled) return
        toast.error(getErrorMessage(err))
        navigate('/app/chat', { replace: true })
      })
      .finally(() => !cancelled && setLoadingMessages(false))
    return () => { cancelled = true }
  }, [conversationId, navigate])

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, sending])

  const send = async (text) => {
    const question = (text ?? input).trim()
    if (!question || sending) return
    if (question.length > 2000) {
      toast.error('Message is too long (max 2000 characters)')
      return
    }
    setInput('')
    const tempId = `temp-${Date.now()}`
    setMessages((m) => [...m, { id: tempId, role: 'USER', content: question, createdAt: new Date().toISOString() }])
    setSending(true)
    try {
      const res = await chatApi.ask(question, conversationId ? Number(conversationId) : null)
      setMessages((m) => [...m.filter((x) => x.id !== tempId), res.userMessage, res.assistantMessage])
      if (!conversationId) {
        skipNextLoad.current = true
        navigate(`/app/chat/${res.conversationId}`, { replace: true })
      }
      loadConversations()
    } catch (err) {
      setMessages((m) => [...m, {
        id: `err-${Date.now()}`, role: 'ASSISTANT', failed: true,
        content: `⚠️ ${getErrorMessage(err, 'The assistant could not answer right now.')}`,
      }])
    } finally {
      setSending(false)
      textareaRef.current?.focus()
    }
  }

  const onKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      send()
    }
  }

  const escalate = () => {
    const lastQuestion = [...messages].reverse().find((m) => m.role === 'USER')?.content || ''
    navigate('/app/tickets/new', { state: { subject: lastQuestion.slice(0, 140), description: `I asked the AI assistant: "${lastQuestion}" but still need help.` } })
  }

  return (
    <div className="flex h-full">
      <aside className="hidden w-72 shrink-0 flex-col border-r border-slate-200 bg-white md:flex">
        <div className="p-3">
          <Button className="w-full" icon={Plus} onClick={() => navigate('/app/chat')}>New conversation</Button>
        </div>
        <div className="px-4 pb-2 text-[11px] font-semibold uppercase tracking-wider text-slate-400">Recent</div>
        <nav className="flex-1 space-y-0.5 overflow-y-auto px-2 pb-4">
          {conversations.length === 0 && <p className="px-3 py-2 text-sm text-slate-400">No conversations yet</p>}
          {conversations.map((c) => (
            <Link key={c.id} to={`/app/chat/${c.id}`}
              className={cx('block rounded-lg px-3 py-2 text-sm', String(c.id) === conversationId ? 'bg-brand-50 font-medium text-brand-700' : 'text-slate-600 hover:bg-slate-50')}>
              <p className="truncate">{c.title}</p>
              <p className="mt-0.5 text-[11px] text-slate-400">{timeAgo(c.updatedAt)}</p>
            </Link>
          ))}
        </nav>
      </aside>

      <section className="flex min-w-0 flex-1 flex-col bg-white">
        <div className="flex-1 overflow-y-auto">
          <div className="mx-auto max-w-3xl space-y-6 px-4 py-6 sm:px-6">
            {loadingMessages && <div className="flex justify-center py-10"><Spinner /></div>}

            {!loadingMessages && messages.length === 0 && (
              <div className="flex flex-col items-center py-12 text-center">
                <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-brand-500 to-violet-600 shadow-lg shadow-brand-600/20">
                  <Sparkles className="h-7 w-7 text-white" />
                </div>
                <h2 className="mt-5 text-xl font-semibold text-slate-900">How can I help you today?</h2>
                <p className="mt-2 max-w-md text-sm text-slate-500">I answer using our official knowledge base and show you the sources I used.</p>
                <div className="mt-8 grid w-full max-w-xl gap-2 sm:grid-cols-2">
                  {suggestions.map((s) => (
                    <button key={s} onClick={() => send(s)}
                      className="flex items-center gap-2 rounded-xl border border-slate-200 px-4 py-3 text-left text-sm text-slate-600 transition hover:border-brand-300 hover:bg-brand-50/50">
                      <MessageSquare className="h-4 w-4 shrink-0 text-brand-600" />{s}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {messages.map((m) => (
              <MessageBubble key={m.id} message={m} userName={user?.fullName} onEscalate={escalate} />
            ))}

            {sending && (
              <div className="flex gap-3">
                <div className="flex h-8 w-8 items-center justify-center rounded-full bg-gradient-to-br from-brand-500 to-violet-600 text-white"><Bot className="h-4 w-4" /></div>
                <div className="flex items-center gap-1 rounded-2xl rounded-tl-md bg-slate-100 px-4 py-3.5">
                  <span className="typing-dot h-2 w-2 rounded-full bg-slate-400" />
                  <span className="typing-dot h-2 w-2 rounded-full bg-slate-400" />
                  <span className="typing-dot h-2 w-2 rounded-full bg-slate-400" />
                  <span className="ml-2 text-xs text-slate-500">Searching the knowledge base...</span>
                </div>
              </div>
            )}
            <div ref={bottomRef} />
          </div>
        </div>

        <div className="border-t border-slate-200 bg-white p-3 sm:p-4">
          <div className="mx-auto flex max-w-3xl items-end gap-2 rounded-2xl border border-slate-200 bg-white p-2 shadow-sm focus-within:border-brand-400 focus-within:ring-2 focus-within:ring-brand-100">
            <textarea
              ref={textareaRef}
              rows={1}
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={onKeyDown}
              placeholder="Ask a question..."
              className="max-h-40 min-h-[40px] flex-1 resize-none border-0 bg-transparent px-2 py-2 text-sm focus:outline-none"
              maxLength={2000}
              disabled={sending}
            />
            <Button onClick={() => send()} disabled={!input.trim() || sending} className="h-10 w-10 shrink-0 !px-0" aria-label="Send">
              <SendHorizontal className="h-4 w-4" />
            </Button>
          </div>
          <p className="mx-auto mt-2 max-w-3xl text-center text-[11px] text-slate-400">Enter to send · Shift+Enter for a new line · AI answers can be imperfect, so check the cited sources.</p>
        </div>
      </section>
    </div>
  )
}
