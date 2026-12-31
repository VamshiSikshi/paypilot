export function normalizeScopes(grantedScopes) {
  if (Array.isArray(grantedScopes)) {
    return grantedScopes
      .map((scope) => (typeof scope === 'string' ? scope.trim() : ''))
      .filter(Boolean)
  }

  if (typeof grantedScopes === 'string') {
    const value = grantedScopes.trim()
    if (value.startsWith('[')) {
      try {
        return normalizeScopes(JSON.parse(value))
      } catch {
        // Fall back to the space or comma separated format.
      }
    }
    return value.split(/[\s,]+/).filter(Boolean)
  }

  return []
}
