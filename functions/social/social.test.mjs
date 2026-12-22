import test from 'node:test'
import assert from 'node:assert/strict'
import main, { adapter } from './main.mjs'
import { serve, scoreDay } from './social.mjs'
const now = new Date('2026-12-16T19:01:00Z')
function setup() {
  const rows = new Map()
  const db = {
    directory: async () => ['a','b','c'].map(id => ({id, username:id, name:id, email:'private'})),
    get: async id => rows.get(id),
    insert: async (id, data, ignore) => {
      if (!rows.has(id)) rows.set(id, data)
      else if (!ignore) throw Error()
    },
    remove: async id => rows.delete(id),
    list: async (kind, field, values, n) => [...rows.values()].reverse()
      .filter(row => row.kind === kind && values.includes(row[field])).slice(0, n ?? rows.size)
  }
  return (me, action, peer, extra = {}) => serve(db, me, {action, peer, ...extra}, now)
}

test('Only the signed-in owner gets credit, even under overlapping retries', async () => {
  const run = setup()
  assert.equal(scoreDay(now), '2026-12-17')
  const input = {me:'b', points:9999, day:scoreDay(now), tasks:['pushups','pushups','walk']}
  await Promise.all(Array.from({length:5}, () => run('a','sync','',input)))
  const result = await run('c','list')
  assert.deepEqual(result.people.map(p => p.points), [25,0,0])
  assert.equal(result.people[0].relation, 'none')
  assert.doesNotMatch(JSON.stringify(result), /private|pushups|walk/)
  await assert.rejects(run('a','sync','',{...input, day:'2026-12-16'}))
  await assert.rejects(run('a','sync','',{...input, tasks:['invalid']}))
})

test('Chat requires consent, stays between the pair and resets after removal', async () => {
  const run = setup()
  await assert.rejects(run('a','request','a'))
  await run('a','request','b')
  await assert.rejects(run('a','accept','b'))
  await assert.rejects(run('a','send','b',{text:'hello'}))
  assert.equal((await run('b','list')).people[0].relation,'incoming')
  await run('b','accept','a')
  await assert.rejects(run('a','send','b',{text:' '.repeat(5)}))
  await assert.rejects(run('a','send','b',{text:'x'.repeat(501)}))
  await run('a','send','b',{text:'Game?', author:'c'})
  await run('b','send','a',{text:'Yes'})
  assert.deepEqual((await run('a','chat','b')).messages,[{author:'a',text:'Game?'},{author:'b',text:'Yes'}])
  await assert.rejects(run('c','chat','a'))
  await run('a','remove','b')
  await assert.rejects(run('b','chat','a'))
  await run('b','request','a')
  await run('a','accept','b')
  assert.deepEqual((await run('a','chat','b')).messages, [])
})

test('Directory excludes private users and blocks in both directions', async () => {
  const users = ['a','b','c','d','e'].map($id => ({$id, profilePublic:$id !== 'd',
    blockedUsersJson: $id === 'a' ? '[{"userId":"b"}]' : $id === 'c' ? '[{"userId":"a"}]' : '[]'}))
  const directory = await adapter(async () => ({rows:users}), 'db').directory('a')
  assert.deepEqual(directory.map(p => p.id), ['a','e'])
})

test('Unauthenticated requests fail before reading data', async () => {
  const status = await main({req:{headers:{},bodyJson:{me:'a'}},res:{json:(_,code)=>code}})
  assert.equal(status,403)
})
