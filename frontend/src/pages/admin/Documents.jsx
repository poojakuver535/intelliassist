import { useCallback, useEffect, useRef, useState } from 'react'
import { BookOpen, FileText, RefreshCw, Trash2, UploadCloud } from 'lucide-react'
import toast from 'react-hot-toast'
import { PageContainer } from '../../components/AppLayout'
import { Button, Card, ConfirmDialog, cx, EmptyState, ErrorState, Input, PageHeader, PageLoader, StatusBadge } from '../../components/ui'
import { adminApi } from '../../api/services'
import { getErrorMessage } from '../../api/client'
import { formatBytes, formatDateTime } from '../../utils/format'

const MAX_SIZE = 20 * 1024 * 1024

export default function Documents() {
  const [documents, setDocuments] = useState(null)
  const [error, setError] = useState('')
  const [file, setFile] = useState(null)
  const [title, setTitle] = useState('')
  const [dragging, setDragging] = useState(false)
  const [uploading, setUploading] = useState(false)
  const [progress, setProgress] = useState(0)
  const [toDelete, setToDelete] = useState(null)
  const [deleting, setDeleting] = useState(false)
  const inputRef = useRef(null)

  const load = useCallback(async () => {
    setError('')
    try {
      setDocuments(await adminApi.documents())
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }, [])

  useEffect(() => { load() }, [load])

  const pickFile = (f) => {
    if (!f) return
    if (!f.name.toLowerCase().endsWith('.pdf')) {
      toast.error('Only PDF files are supported')
      return
    }
    if (f.size > MAX_SIZE) {
      toast.error('File is too large (maximum 20 MB)')
      return
    }
    setFile(f)
    setTitle(f.name.replace(/\.pdf$/i, ''))
  }

  const upload = async () => {
    if (!file) return
    setUploading(true)
    setProgress(0)
    try {
      const doc = await adminApi.uploadDocument(file, title.trim(), (e) => e.total && setProgress(Math.round((e.loaded / e.total) * 100)))
      toast.success(`"${doc.title}" indexed: ${doc.chunkCount} chunks from ${doc.pageCount} pages`)
      setFile(null)
      setTitle('')
      if (inputRef.current) inputRef.current.value = ''
    } catch (err) {
      toast.error(getErrorMessage(err, 'Upload failed'), { duration: 6000 })
    } finally {
      setUploading(false)
      load()
    }
  }

  const confirmDelete = async () => {
    setDeleting(true)
    try {
      await adminApi.deleteDocument(toDelete.id)
      setDocuments((list) => list.filter((d) => d.id !== toDelete.id))
      toast.success('Document removed from the knowledge base')
      setToDelete(null)
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setDeleting(false)
    }
  }

  const totalChunks = (documents || []).filter((d) => d.status === 'READY').reduce((sum, d) => sum + d.chunkCount, 0)

  return (
    <PageContainer>
      <PageHeader title="Knowledge base" description="Upload PDF documents. The AI assistant answers customer questions using their content."
        actions={<Button variant="secondary" icon={RefreshCw} onClick={load}>Refresh</Button>} />

      <Card className="mb-6 p-5">
        <div
          onDragOver={(e) => { e.preventDefault(); setDragging(true) }}
          onDragLeave={() => setDragging(false)}
          onDrop={(e) => { e.preventDefault(); setDragging(false); pickFile(e.dataTransfer.files?.[0]) }}
          onClick={() => !uploading && inputRef.current?.click()}
          className={cx('flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed px-6 py-10 text-center transition',
            dragging ? 'border-brand-400 bg-brand-50' : 'border-slate-200 hover:border-brand-300 hover:bg-slate-50')}
        >
          <UploadCloud className="h-10 w-10 text-brand-500" />
          <p className="mt-3 text-sm font-medium text-slate-900">{file ? file.name : 'Drag and drop a PDF here, or click to browse'}</p>
          <p className="mt-1 text-xs text-slate-500">{file ? formatBytes(file.size) : 'Text-based PDFs up to 20 MB'}</p>
          <input ref={inputRef} type="file" accept="application/pdf,.pdf" className="hidden" onChange={(e) => pickFile(e.target.files?.[0])} />
        </div>
        {file && (
          <div className="mt-4 flex flex-col gap-3 sm:flex-row sm:items-end">
            <div className="flex-1"><Input id="title" label="Document title" value={title} onChange={(e) => setTitle(e.target.value)} maxLength={200} /></div>
            <div className="flex gap-2">
              <Button variant="secondary" onClick={() => { setFile(null); if (inputRef.current) inputRef.current.value = '' }} disabled={uploading}>Cancel</Button>
              <Button icon={UploadCloud} onClick={upload} loading={uploading}>
                {uploading ? (progress < 100 ? `Uploading ${progress}%` : 'Indexing with Gemini...') : 'Upload and index'}
              </Button>
            </div>
          </div>
        )}
      </Card>

      {error && <ErrorState message={error} onRetry={load} />}
      {!error && !documents && <PageLoader />}
      {documents && (
        <Card>
          <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
            <h3 className="font-semibold text-slate-900">Documents</h3>
            <span className="text-sm text-slate-500">{documents.length} documents · {totalChunks} searchable chunks</span>
          </div>
          {documents.length === 0 ? (
            <EmptyState icon={BookOpen} title="The knowledge base is empty" description="Upload your FAQs, policies and product guides so the AI can answer from them." />
          ) : (
            <div className="overflow-x-auto">
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr><th className="px-5 py-3">Document</th><th className="px-5 py-3">Pages</th><th className="px-5 py-3">Chunks</th><th className="px-5 py-3">Status</th><th className="px-5 py-3">Uploaded</th><th className="px-5 py-3" /></tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {documents.map((d) => (
                    <tr key={d.id} className="hover:bg-slate-50">
                      <td className="px-5 py-3.5">
                        <div className="flex items-center gap-3">
                          <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-red-50"><FileText className="h-4 w-4 text-red-500" /></div>
                          <div className="min-w-0">
                            <p className="truncate font-medium text-slate-900">{d.title}</p>
                            <p className="truncate text-xs text-slate-500">{d.fileName} · {formatBytes(d.fileSize)}</p>
                            {d.status === 'FAILED' && d.errorMessage && <p className="mt-0.5 text-xs text-red-600">{d.errorMessage}</p>}
                          </div>
                        </div>
                      </td>
                      <td className="px-5 py-3.5 text-slate-600">{d.pageCount || '-'}</td>
                      <td className="px-5 py-3.5 text-slate-600">{d.chunkCount || '-'}</td>
                      <td className="px-5 py-3.5"><StatusBadge status={d.status} /></td>
                      <td className="whitespace-nowrap px-5 py-3.5 text-slate-500">{formatDateTime(d.createdAt)}<br /><span className="text-xs">{d.uploadedBy}</span></td>
                      <td className="px-5 py-3.5 text-right">
                        <button onClick={() => setToDelete(d)} className="rounded-md p-2 text-slate-400 hover:bg-red-50 hover:text-red-600" aria-label="Delete document"><Trash2 className="h-4 w-4" /></button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}
      <ConfirmDialog open={Boolean(toDelete)} title="Delete document?" confirmLabel="Delete" loading={deleting}
        message={`"${toDelete?.title}" and its ${toDelete?.chunkCount || 0} indexed chunks will be removed. The AI will no longer use it.`}
        onConfirm={confirmDelete} onCancel={() => setToDelete(null)} />
    </PageContainer>
  )
}
