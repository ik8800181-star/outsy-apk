import {createHash} from 'node:crypto'
const requireOk = value => { if (!value) throw Error('Rejected') }
export async function change(tx, actor, {action,id,request,peer}, now=Date.now()) {
  const event=await tx.get('activities',id)
  const host=event.hostId
  requireOk(actor && host && !event.isCancelled && event.status!=='cancelled')
  const ticket=request ? await tx.get('join_requests',request) : null
  if(ticket) requireOk(ticket.activityId===id && ticket.status==='PENDING')
  if(action==='decline'){
    requireOk(ticket && actor===host)
    await tx.patch('join_requests',request,{status:'REJECTED'})
    return event.participantCount
  }
  if(action==='remove') requireOk(actor===host)
  const user=action==='approve'?ticket?.requesterId:action==='remove'?peer:actor
  let count=event.participantCount
  requireOk(Number.isInteger(count) && count>=1)
  const patch={}
  if(action==='cancel'){
    requireOk(actor===host)
    Object.assign(patch,{isCancelled:true,status:'cancelled'})
  } else {
    requireOk(user && user!==host)
    requireOk(typeof user==='string' && /^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,35}$/.test(user))
    const key=createHash('sha256').update(JSON.stringify([id,user])).digest('hex').slice(0,36)
    if(action==='leave'||action==='remove'){
      requireOk(count>1)
      await tx.remove('outsy_activity_attendees',key)
      count--
    } else {
      requireOk(action==='approve'?actor===host:action==='join' && !event.description?.startsWith('[Host approval] '))
      const [person,owner]=await Promise.all([tx.get('profiles',user),tx.get('profiles',host)])
      const blocked=(p,u)=>JSON.parse(p.blockedUsersJson||'[]').some(b=>b.userId===u)
      requireOk(!blocked(person,host)&&!blocked(owner,user))
      const m=event.activityTime.match(/^(\d{1,2}):(\d\d)(?: (AM|PM))?$/)
      requireOk(m)
      const hour=m[3]?Number(m[1])%12+(m[3]==='PM'?12:0):Number(m[1])
      const start=Date.parse(event.activityDate+'T'+String(hour).padStart(2,'0')+':'+m[2]+':00+05:00')
      requireOk(start>now && count<event.maxParticipants)
      await tx.add('outsy_activity_attendees',key,{activityId:id,userId:user,userName:person.fullName,username:person.username,role:'member',createdAt:new Date(now).toISOString()})
      if(action==='approve') await tx.patch('join_requests',request,{status:'ACCEPTED'})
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