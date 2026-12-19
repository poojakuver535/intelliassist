import { Link } from 'react-router-dom'
import {
  ArrowRight, BookOpen, Bot, CheckCircle2, FileSearch, LifeBuoy, Lock, MessageSquare, ShieldCheck, Zap,
} from 'lucide-react'
import Logo from '../components/Logo'
import { Button } from '../components/ui'
import { homePathFor, useAuth } from '../context/AuthContext'

const features = [
  { icon: Bot, title: 'AI assistant, grounded in facts', text: 'Answers come from your own documents using Retrieval-Augmented Generation, not from guesswork.' },
  { icon: FileSearch, title: 'Source references', text: 'Every answer shows which document and page it used, so customers and agents can verify it.' },
  { icon: LifeBuoy, title: 'Seamless ticket escalation', text: 'When the AI cannot help, customers raise a ticket and track it until it is resolved.' },
  { icon: BookOpen, title: 'Knowledge base management', text: 'Admins upload PDFs. They are split, embedded and searchable within seconds.' },
  { icon: ShieldCheck, title: 'Secure by design', text: 'JWT authentication, BCrypt password hashing and role-based access for customers and admins.' },
  { icon: Zap, title: 'Real-time dashboards', text: 'Track tickets, customers and knowledge base health at a glance.' },
]

const steps = [
  { n: '1', title: 'Upload', text: 'Admin uploads product guides and policies as PDFs.' },
  { n: '2', title: 'Index', text: 'Text is chunked and converted into vector embeddings with Gemini.' },
  { n: '3', title: 'Retrieve', text: 'Each question finds the most relevant passages by semantic similarity.' },
  { n: '4', title: 'Answer', text: 'Gemini writes a grounded answer and cites its sources.' },
]

export default function Landing() {
  const { isAuthenticated, user } = useAuth()

  return (
    <div className="min-h-full bg-white">
      <header className="sticky top-0 z-20 border-b border-slate-100 bg-white/80 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
          <Logo />
          <nav className="flex items-center gap-2">
            {isAuthenticated ? (
              <Link to={homePathFor(user)}><Button icon={ArrowRight}>Go to dashboard</Button></Link>
            ) : (
              <>
                <Link to="/login"><Button variant="ghost">Log in</Button></Link>
                <Link to="/register"><Button>Get started</Button></Link>
              </>
            )}
          </nav>
        </div>
      </header>

      <section className="relative overflow-hidden">
        <div className="absolute inset-0 -z-10 bg-gradient-to-b from-brand-50 via-white to-white" />
        <div className="absolute -top-40 left-1/2 -z-10 h-[500px] w-[900px] -translate-x-1/2 rounded-full bg-brand-200/40 blur-3xl" />
        <div className="mx-auto grid max-w-7xl items-center gap-12 px-4 py-20 sm:px-6 lg:grid-cols-2 lg:py-28">
          <div>
            <span className="inline-flex items-center gap-2 rounded-full border border-brand-200 bg-white px-3 py-1 text-xs font-medium text-brand-700">
              <Zap className="h-3.5 w-3.5" /> Gemini-powered RAG support platform
            </span>
            <h1 className="mt-6 text-4xl font-extrabold tracking-tight text-slate-900 sm:text-5xl">
              Customer support that answers <span className="text-brand-600">instantly</span> and <span className="text-brand-600">accurately</span>.
            </h1>
            <p className="mt-6 max-w-xl text-lg text-slate-600">
              IntelliAssist reads your help documents and answers customer questions with cited sources.
              When a question needs a human, it flows straight into a tracked support ticket.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/register"><Button size="lg" icon={ArrowRight}>Start for free</Button></Link>
              <Link to="/login"><Button size="lg" variant="secondary">I have an account</Button></Link>
            </div>
            <div className="mt-8 flex flex-wrap gap-x-6 gap-y-2 text-sm text-slate-500">
              {['Grounded answers', 'Source citations', 'Ticket tracking'].map((t) => (
                <span key={t} className="flex items-center gap-1.5"><CheckCircle2 className="h-4 w-4 text-emerald-500" />{t}</span>
              ))}
            </div>
          </div>

          <div className="relative">
            <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xl shadow-brand-900/10">
              <div className="flex items-center gap-2 border-b border-slate-100 pb-3">
                <MessageSquare className="h-4 w-4 text-brand-600" />
                <span className="text-sm font-semibold text-slate-900">AI Assistant</span>
                <span className="ml-auto flex items-center gap-1 text-xs text-emerald-600"><span className="h-2 w-2 rounded-full bg-emerald-500" />Online</span>
              </div>
              <div className="space-y-4 pt-4 text-sm">
                <div className="ml-auto w-fit max-w-[80%] rounded-2xl rounded-br-md bg-brand-600 px-4 py-2.5 text-white">
                  How many days do I have to return an item?
                </div>
                <div className="max-w-[90%] rounded-2xl rounded-bl-md bg-slate-100 px-4 py-3 text-slate-700">
                  You can return most items within <strong>30 days</strong> of delivery for a full refund, as long as they are unused and in original packaging [1].
                  <div className="mt-3 flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs text-slate-500">
                    <FileSearch className="h-3.5 w-3.5 text-brand-600" /> Return Policy · page 2
                  </div>
                </div>
              </div>
            </div>
            <div className="absolute -bottom-6 -left-6 hidden items-center gap-3 rounded-xl border border-slate-200 bg-white px-4 py-3 shadow-lg sm:flex">
              <Lock className="h-5 w-5 text-brand-600" />
              <div className="text-xs"><p className="font-semibold text-slate-900">JWT secured</p><p className="text-slate-500">Role-based access</p></div>
            </div>
          </div>
        </div>
      </section>

      <section className="border-t border-slate-100 bg-slate-50 py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6">
          <div className="mx-auto max-w-2xl text-center">
            <h2 className="text-3xl font-bold tracking-tight text-slate-900">Everything a modern support team needs</h2>
            <p className="mt-3 text-slate-600">One platform for AI self-service, ticketing and knowledge management.</p>
          </div>
          <div className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {features.map(({ icon: Icon, title, text }) => (
              <div key={title} className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
                <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-brand-50"><Icon className="h-5 w-5 text-brand-600" /></div>
                <h3 className="mt-4 font-semibold text-slate-900">{title}</h3>
                <p className="mt-2 text-sm text-slate-600">{text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6">
          <h2 className="text-center text-3xl font-bold tracking-tight text-slate-900">How the AI finds the right answer</h2>
          <div className="mt-12 grid gap-6 md:grid-cols-4">
            {steps.map((s) => (
              <div key={s.n} className="relative rounded-xl border border-slate-200 p-6">
                <span className="flex h-8 w-8 items-center justify-center rounded-full bg-brand-600 text-sm font-bold text-white">{s.n}</span>
                <h3 className="mt-4 font-semibold text-slate-900">{s.title}</h3>
                <p className="mt-2 text-sm text-slate-600">{s.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="bg-slate-900 py-16">
        <div className="mx-auto flex max-w-4xl flex-col items-center px-4 text-center">
          <h2 className="text-3xl font-bold text-white">Ready to give your customers instant answers?</h2>
          <Link to="/register" className="mt-8"><Button size="lg" icon={ArrowRight}>Create your account</Button></Link>
        </div>
      </section>

      <footer className="border-t border-slate-100 py-8 text-center text-sm text-slate-500">
        © {new Date().getFullYear()} IntelliAssist. Built with Spring Boot, React, MySQL and Google Gemini.
      </footer>
    </div>
  )
}
