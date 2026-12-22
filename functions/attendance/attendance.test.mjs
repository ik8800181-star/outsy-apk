import {change} from './main.mjs'
import assert from 'node:assert/strict'
import test from 'node:test'
test('concurrent last seat with optimistic conflict',async()=>{
 let count=1, members=[]
 async function run(actor){
   const before=count
   let pending
   const result=await change({
     get:async t=>t==='activities'?{hostId:'host',participantCount:before,maxParticipants:2,activityDate:'2030-01-01',activityTime:'4:00 PM'}:{},
     add:async(t,id,data)=>{pending=data.userId},patch:async()=>{}
   },actor,{action:'join',id:'match'},0)
   assert.equal(count,before)
   count=result; members.push(pending)
 }
 const outcomes=await Promise.allSettled([run('one'),run('two')])
 assert.equal(outcomes.filter(x=>x.status==='fulfilled').length,1)
 assert.equal(count,2)
 assert.equal(members.length,1)
})
const match={hostId:'host',participantCount:1,maxParticipants:2,activityDate:'2030-01-01',activityTime:'4:00 PM'}
for (const [label,event,actor,action,blocks] of [
 ['full',{participantCount:2},'guest','join'],
 ['cancelled',{isCancelled:true},'guest','join'],
 ['ended',{activityDate:'1970-01-01'},'guest','join'],
 ['approval required',{description:'[Host approval] game'},'guest','join'],
 ['host joining',{},'host','join'],
 ['guest cancelling',{},'guest','cancel'],
 ['guest removing',{},'guest','remove'],
 ['guest approving',{},'guest','approve'],
 ['blocked by host',{},'guest','join','host'],
 ['blocked by guest',{},'guest','join','guest']
]) test('reject '+label,async()=>{
 let writes=0
 const record=async()=>{writes++}
 const tx={get:async(t,id)=>t==='activities'?{...match,...event}:t==='join_requests'?{activityId:'game',status:'PENDING',requesterId:'guest'}:
 {blockedUsersJson:JSON.stringify(id===blocks?[{userId:id==='host'?'guest':'host'}]:[])},add:record,remove:record,patch:record}
 await assert.rejects(change(tx,actor,{action,id:'game',request:action==='approve'?'ticket':undefined,peer:'guest'},Date.UTC(2026,0,1)))
 assert.equal(writes,0)
})

test('oldest eligible waitlisted player receives a released place and private alert',async()=>{
 const promoted=[], alerts=[]
 const tx={
  get:async t=>t==='activities'?{...match,participantCount:2}:{blockedUsersJson:'[]'},
  list:async t=>t==='join_requests'?['b','a'].map(x=>({$id:x,$createdAt:x,requesterId:x,
    message:'[Waitlist]',status:'PENDING',creatorId:'host'})):[],
  remove:async()=>{}, add:async(t,i,row)=>promoted.push(row.userId), patch:async()=>{},
  notify:async data=>alerts.push(data.userId)
 }
 assert.equal(await change(tx,'guest',{id:'game',action:'leave'},0),2)
 assert.deepEqual(promoted,['a'])
 assert.deepEqual(alerts,['a'])
})
test('cancellation clears active count and informs every member',async()=>{
 const recipients=[]
 const tx={get:async()=>match,list:async()=>[{userId:'one'},{userId:'two'}],
  patch:async(t,i,data)=>assert.equal(data.participantCount,0),
  notify:async n=>recipients.push(n.userId)}
 assert.equal(await change(tx,'host',{id:'game',action:'cancel'}),0)
 assert.deepEqual(recipients,['one','two'])
})
