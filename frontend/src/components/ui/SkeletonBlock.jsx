export default function SkeletonBlock({ className = '', label = 'Loading content' }) {
  return <div role="status" aria-label={label} className={`pp-skeleton ${className}`} />
}
