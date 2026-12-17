import { createHash, randomUUID } from 'node:crypto'

// Fixed server values. No user ID, points, timestamps or relationship states
// supplied by a phone are used as authority.
export const rewards = new Map(Object.entries({
  "pushups": 10,
  "walk": 15,
  "mobility": 10,
  "sports": 20,
  "walk-long": 30,
  "recall": 10,
  "study": 20,
  "code": 30,
  "word": 15,
  "sketch": 15,
  "photo": 20,
  "story": 25,
  "pause": 10,
  "journal": 15,
  "music": 20,
  "check-in": 10,
  "plan-match": 15,
  "group-study": 20,
  "tidy": 10,
  "tomorrow": 15,
  "files": 20
}))
const idFor = (...parts) => createHash('sha256').update(JSON.stringify(parts)).digest('hex').slice(0, 36)
function allow(ok) { if (!ok) throw new Error('Unavailable') }
export function scoreDay(now) {
  return new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Karachi' }).format(now)
}

// Pilot scope. Database access is isolated behind a minimal storage adapter.
export async function serve(db, me, input, now = new Date()) {
  const { action, peer = '', text = '' } = input
  allow(me && ['list','request','accept','remove','send','chat','sync'].includes(action))
  const people = await db.directory(me)
  const ids = new Set(people.map(p => p.id))
  allow(ids.has(me))
  let messages = []
  if (action === 'sync') {
    const day = scoreDay(now)
    allow(day === input.day && Array.isArray(input.tasks) && input.tasks.length <= rewards.size)
    allow(input.tasks.every(task => rewards.has(task)))
    for (const task of new Set(input.tasks)) {
      // A unique row per person/day/task makes concurrent retries idempotent.
      await db.insert(idFor('credit', me, day, task), {
        kind: 'credit', actor: me, target: day, value: String(rewards.get(task))
      }, true)
    }
  } else if (action !== 'list') {
    allow(ids.has(peer) && peer !== me)
    const pair = idFor('pair', ...[me, peer].sort())
    const link = await db.get(pair)
    if (action === 'request') {
      allow(!link)
      await db.insert(pair, { kind: 'pair', actor: me, target: peer, value: randomUUID() })
    } else {
      allow(link && link.kind === 'pair' && [link.actor, link.target].includes(me))
      // Re-adding the same person creates a new random conversation ID.
      const thread = link.value
      const approval = idFor('accept', thread)
      if (action === 'remove') {
        await db.remove(pair)
      } else if (action === 'accept') {
        allow(link.target === me && link.actor === peer)
        await db.insert(approval, { kind: 'accept', actor: me, target: peer, value: thread })
      } else {
        allow((await db.get(approval))?.value === thread)
        if (action === 'send') {
          allow(typeof text === 'string' && text.trim() && text.length <= 500)
          await db.insert(randomUUID(), { kind: 'message', actor: me, target: thread, value: text.trim() })
        }
        const rows = await db.list('message', 'target', [thread], 50)
        allow((await db.get(pair))?.value === thread)
        messages = rows.reverse().map(row => ({ author: row.actor, text: row.value }))
      }
    }
  }

  const [outgoing, incoming, approvalsFrom, approvalsTo, credits] = await Promise.all([
    db.list('pair', 'actor', [me]), db.list('pair', 'target', [me]),
    db.list('accept', 'actor', [me]), db.list('accept', 'target', [me]),
    db.list('credit', 'actor', [...ids])
  ])
  const accepted = new Set([...approvalsFrom, ...approvalsTo].map(row => row.value))
  const relation = new Map([[me, 'me']])
  for (const row of [...outgoing, ...incoming]) {
    const sent = row.actor === me
    relation.set(sent ? row.target : row.actor, accepted.has(row.value) ? 'friends' : sent ? 'sent' : 'incoming')
  }
  const totals = new Map()
  for (const row of credits) totals.set(row.actor, (totals.get(row.actor) || 0) + Number(row.value))
  return { me, messages, people: people.map(({ id, name, username }) => ({
    id, name, username, relation: relation.get(id) || 'none', points: totals.get(id) || 0
  })) }
}
