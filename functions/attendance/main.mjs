import {createHash, randomUUID} from 'node:crypto'
const requireOk = value => { if (!value) throw Error('Rejected') }
function startsAt(event) {
  const m=event.activityTime?.match(/^(\d{1,2}):(\d\d)(?: (AM|PM))?$/)
  if(!m || +m[2]>59 || (m[3] ? (+m[1]<1 || +m[1]>12) : +m[1]>23)) return NaN
  const hour=m[3]?Number(m[1])%12+(m[3]==='PM'?12:0):Number(m[1])
  return Date.parse(event.activityDate+'T'+String(hour).padStart(2,'0')+':'+m[2]+':00+05:00')
}
const memberKey=(id,user)=>createHash('sha256').update(JSON.stringify([id,user])).digest('hex').slice(0,36)
const blocked=(p,u)=>JSON.parse(p.blockedUsersJson||'[]').some(b=>b.userId===u)
const needsApproval=event=>event.requiresApproval===true || event.description?.startsWith('[Host approval] ')
export async function change(tx, actor, {action,id,request,peer}, now=Date.now()) {
  const event=await tx.get('activities',id)
  const host=event.hostId
  requireOk(actor && host && !event.isCancelled && event.status!=='cancelled')
  const alert=async(userId,type,title)=>{
    if (!tx.notify) return
    await tx.notify({userId,type,title,activityId:id,relatedId:id,body:event.title,message:event.title,
      isRead:false,createdAt:new Date(now).toISOString()})
  }
  const ticket=request ? await tx.get('join_requests',request) : null
  if(ticket) requireOk(ticket.activityId===id && ticket.status==='PENDING')
  if(action==='decline'){
    requireOk(ticket && actor===host)
    await tx.patch('join_requests',request,{status:'REJECTED'})
    await alert(ticket.requesterId,'JOIN_REQUEST_REJECTED','Request declined')
    return event.participantCount
  }
  if(action==='remove') requireOk(actor===host)
  const user=action==='approve'?ticket?.requesterId:action==='remove'?peer:actor
  let count=event.participantCount
  requireOk(Number.isInteger(count) && count>=1)
  const patch={}
  if(action==='cancel'){
    requireOk(actor===host)
    count=0
    Object.assign(patch,{isCancelled:true,status:'cancelled'})
    for(const member of await tx.list('outsy_activity_attendees',id))
      await alert(member.userId,'ACTIVITY_CANCELLED','Activity cancelled')
  } else {
    requireOk(user && user!==host)
    requireOk(typeof user==='string' && /^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,35}$/.test(user))
    const key=memberKey(id,user)
    if(action==='leave'||action==='remove'){
      requireOk(count>1)
      await tx.remove('outsy_activity_attendees',key)
      count--
      // A host-approval listing always requires an explicit decision.
      if(!needsApproval(event) && startsAt(event)>now && count<event.maxParticipants){
        const pending=(await tx.list('join_requests',id))
          .filter(r=>r.status==='PENDING' && r.message==='[Waitlist]' && r.creatorId===host)
          .sort((a,b)=>a.$createdAt.localeCompare(b.$createdAt)||a.$id.localeCompare(b.$id))
        if(pending.length){
          const roster=new Set((await tx.list('outsy_activity_attendees',id)).map(m=>m.userId))
          const owner=await tx.get('profiles',host)
          for(const entry of pending){
            const next=entry.requesterId
            if(!next || next===host || next===user || roster.has(next)) continue
            const person=await tx.get('profiles',next)
            if(blocked(person,host)||blocked(owner,next)) continue
            await tx.add('outsy_activity_attendees',memberKey(id,next),{activityId:id,userId:next,
              userName:person.fullName,username:person.username,role:'member',createdAt:new Date(now).toISOString()})
            await tx.patch('join_requests',entry.$id,{status:'ACCEPTED'})
            await alert(next,'JOIN_REQUEST_ACCEPTED','A place opened up. You are in!')
            count++
            break
          }
        }
      }
    } else {
      requireOk(action==='approve'?actor===host:action==='join' && !needsApproval(event))
      const [person,owner]=await Promise.all([tx.get('profiles',user),tx.get('profiles',host)])
      requireOk(!blocked(person,host)&&!blocked(owner,user))
      const start=startsAt(event)
      requireOk(start>now && count<event.maxParticipants)
      await tx.add('outsy_activity_attendees',key,{activityId:id,userId:user,userName:person.fullName,username:person.username,role:'member',createdAt:new Date(now).toISOString()})
      if(action==='approve') await tx.patch('join_requests',request,{status:'ACCEPTED'})
      if(action==='approve') await alert(user,'JOIN_REQUEST_ACCEPTED','Request accepted')
      else await alert(host,'NEW_PARTICIPANT','New participant')
      count++
    }
  }
  await tx.patch('activities',id,{...patch,participantCount:count,updatedAt:new Date(now).toISOString()})
  return count
}
export default async function main({req,res}){
  const env=process.env, project=env.APPWRITE_FUNCTION_PROJECT_ID, url=env.APPWRITE_FUNCTION_API_ENDPOINT
  let transactionId
  async function call(path,method='GET',data){
    const headers={'Content-Type':'application/json','X-Appwrite-Project':project}
    if(path==='/account') headers['X-Appwrite-JWT']=req.headers['x-appwrite-user-jwt']
    else headers['X-Appwrite-Key']=req.headers['x-appwrite-key']
    const response=await fetch(url+path,{headers,method,body:data&&JSON.stringify(data),redirect:'error'})
    requireOk(response.ok)
    return response.status===204?null:response.json()
  }
  try {
    requireOk(url?.startsWith('https://')&&req.headers['x-appwrite-user-jwt']&&env.OUTSY_DATABASE_ID)
    const account=await call('/account')
    requireOk(req.headers['x-appwrite-user-id'] && account.$id)
    requireOk(account.status && account.$id===req.headers['x-appwrite-user-id'])
    const root='/tablesdb/transactions'
    transactionId=(await call(root,'POST',{ttl:60})).$id
    const path=(table,id)=>{
      requireOk(typeof id==='string' && /^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,35}$/.test(id))
      return '/tablesdb/'+env.OUTSY_DATABASE_ID+'/tables/'+table+'/rows/'+id
    }
    const tx={
      async list(table,activityId){
        const rows=[]
        for(;;){
          const params=new URLSearchParams({transactionId})
          const filters=[{method:'equal',attribute:'activityId',values:[activityId]},
            {method:'orderAsc',attribute:'$id'},{method:'limit',values:[100]}]
          if(rows.length) filters.push({method:'cursorAfter',values:[rows.at(-1).$id]})
          for(const query of filters) params.append('queries[]',JSON.stringify(query))
          const page=await call(path(table,'x').slice(0,-2)+'?'+params)
          rows.push(...page.rows)
          if(page.rows.length<100) return rows
        }
      },
      notify(data){
        requireOk(/^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,35}$/.test(data.userId))
        const role='user:'+data.userId
        return call(path('notifications','x').slice(0,-2),'POST',{rowId:randomUUID(),data,transactionId,
          permissions:[`read("${role}")`,`update("${role}")`,`delete("${role}")`]})
      },
      get:(t,i)=>call(path(t,i)+'?transactionId='+transactionId),
      patch:(t,i,data)=>call(path(t,i),'PATCH',{data,transactionId}),
      add:(t,i,data)=>call(path(t,i).slice(0,-i.length-1),'POST',{rowId:i,data,permissions:['read("users")'],transactionId}),
      remove:(t,i)=>call(path(t,i)+'?transactionId='+transactionId,'DELETE')
    }
    const count=await change(tx,account.$id,req.bodyJson)
    await call(root+'/'+transactionId,'PATCH',{commit:true})
    return res.json({count})
  }catch{
    if(transactionId) await call('/tablesdb/transactions/'+transactionId,'PATCH',{rollback:true}).catch(()=>{})
    return res.json({error:'Refresh and retry'},409)
  }
}