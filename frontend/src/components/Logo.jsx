import { Sparkles } from 'lucide-react'
import { cx } from './ui'

export default function Logo({ light = false, className }) {
  return (
    <div className={cx('flex items-center gap-2', className)}>
      <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-brand-500 to-violet-600 shadow-sm">
        <Sparkles className="h-4 w-4 text-white" />
      </div>
      <span className={cx('text-lg font-bold tracking-tight', light ? 'text-white' : 'text-slate-900')}>
        Intelli<span className={light ? 'text-brand-300' : 'text-brand-600'}>Assist</span>
      </span>
    </div>
  )
}
