import { useEffect, useRef } from 'react'

export default function StatusBanner({ message, variant = 'info', status, onClose }) {
  const text = message || status?.message
  const kind = message ? variant : status?.type === 'error' ? 'error' : status?.type === 'success' ? 'success' : 'info'
  const ref = useRef(null)

  useEffect(() => {
    if (text && ref.current) {
      ref.current.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
    }
  }, [text])

  if (!text) return null

  return (
    <div ref={ref} className={`banner banner--${kind}`} role="status">
      <span>{text}</span>
      {onClose ? (
        <button type="button" className="banner__close" onClick={onClose} aria-label="Dismiss">
          ×
        </button>
      ) : null}
    </div>
  )
}