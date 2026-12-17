import { serve } from './social.mjs'

const equal = (attribute, values) => ({ method: 'equal', attribute, values })
const select = (...values) => ({ method: 'select', values })
const limit = count => ({ method: 'limit', values: [count] })

export function adapter(request, database) {
  const base = '/tablesdb/' + encodeURIComponent(database) + '/tables/'
  const social = base + 'outsy_social/rows'
  async function rows(table, queries) {
    const params = new URLSearchParams()
    queries.forEach(q => params.append('queries[]', JSON.stringify(q)))
    return (await request(base + table + '/rows?' + params)).rows
  }
  return {
    async directory(me) {
      // Deliberately bounded campus pilot. Fail closed for larger directories.
      const publicRows = await rows('public_profiles', [
        equal('profilePublic', [true]), select('$id','username','fullName'), limit(101)
      ])
      if (publicRows.length > 100 || !publicRows.some(row => row.$id === me)) throw Error()
      const policy = await rows('profiles', [
        equal('$id', publicRows.map(row => row.$id)),
        select('$id','profilePublic','blockedUsersJson'), limit(100)
      ])
      const blocks = new Map(policy.filter(row => row.profilePublic === true).map(row => [
        row.$id, new Set(JSON.parse(row.blockedUsersJson || '[]').map(entry => entry.userId))
      ]))
      if (!blocks.has(me)) throw Error()
      return publicRows.filter(row => blocks.has(row.$id) && !blocks.get(me).has(row.$id) &&
        !blocks.get(row.$id).has(me)).map(row => ({
          id: row.$id, name: row.fullName, username: row.username
        }))
    },
    async get(id) {
      try { return await request(social + '/' + id) }
      catch (err) { if (err.status === 404) return null; throw err }
    },
    async insert(rowId, data, duplicateOK = false) {
      try { await request(social, 'POST', { rowId, data, permissions: [] }) }
      catch (err) { if (!duplicateOK || err.status !== 409) throw err }
    },
    remove: id => request(social + '/' + id, 'DELETE'),
    async list(kind, field, values, recent) {
      const queries = [equal('kind', [kind]), equal(field, values)]
      if (recent) return rows('outsy_social', [
        ...queries, { method: 'orderDesc', attribute: '$createdAt' }, limit(recent)
      ])
      const result = []
      for (let page = 0; page < 50; page++) {
        const cursor = result.length ? [{ method: 'cursorAfter', values: [result.at(-1).$id] }] : []
        const batch = await rows('outsy_social', [...queries, limit(100), ...cursor])
        result.push(...batch)
        if (batch.length < 100) return result
      }
      throw Error('Pilot limit reached')
    }
  }
}

export default async function main({ req, res }) {
  try {
    const { APPWRITE_FUNCTION_API_ENDPOINT: url, APPWRITE_FUNCTION_PROJECT_ID: project,
      OUTSY_DATABASE_ID: database } = process.env
    const key = req.headers['x-appwrite-key']
    const jwt = req.headers['x-appwrite-user-jwt']
    if (!url?.startsWith('https://') || !project || !database || !key || !jwt) throw Error()
    const call = async (path, method = 'GET', body) => {
      const auth = path === '/account' ? { 'X-Appwrite-JWT': jwt } : { 'X-Appwrite-Key': key }
      const response = await fetch(url + path, {
        method, redirect: 'error', signal: AbortSignal.timeout(8000),
        headers: { ...auth, 'X-Appwrite-Project': project, 'Content-Type': 'application/json' },
        body: body && JSON.stringify(body)
      })
      if (!response.ok) throw Object.assign(Error(), { status: response.status })
      return response.status === 204 ? null : response.json()
    }
    const account = await call('/account')
    if (!account.status || account.$id !== req.headers['x-appwrite-user-id']) throw Error()
    const result = await serve(adapter(call, database), account.$id, req.bodyJson)
    return res.json(result, 200)
  } catch {
    // Never return internal responses, identifiers, chat text or request credentials.
    return res.json({ error: 'Unavailable' }, 403)
  }
}
