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