/* Copyright 2026 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
const safe=value=>String(value??'').trim()

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function payload(data){
  const input=structuredClone(JSON.parse(JSON.stringify(data)))
  input.orders=input.orders.map(x=>({...x,number:safe(x.number),family:safe(x.family),predecessor:safe(x.predecessor),
    machines:Array.isArray(x.machines)?x.machines:safe(x.machines).split(/[，,]/u).map(safe)}))
  input.resources=input.resources.map(x=>({...x,code:safe(x.code),initialFamily:safe(x.initialFamily)}))
  return input
}

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function shortTime(time){
  return time?.slice(0,16).replace('T',' ')||'—'
}

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function frozenRows(result,scenario,through){
  const selected=new Set(scenario.pins.map(x=>x.number))
  if(through)for(const row of result.assignments)if(row.setupAt.slice(0,16)<=through)selected.add(row.number)
  const index=new Map(scenario.orders.map(o=>[o.number,o]))
  for(const row of [...result.assignments].reverse()){
    const name=row.number
    if(!selected.has(name))continue
    const previous=index.get(name)?.predecessor
    if(previous)selected.add(previous)
  }
  return result.assignments.filter(r=>selected.has(r.number)).map(r=>({number:r.number,machine:r.machine,start:r.start.slice(0,16)}))
}

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function compare(now,before) {
  if(!now||!before)return []
  const map=plan=>new Map([...plan.assignments,...plan.skipped].map(r=>[r.number,r]))
  const a=map(before), b=map(now)
  const rows=[]
  for(const number of new Set([...a.keys(),...b.keys()])){
    const x=a.get(number),y=b.get(number)
    const change=!x?'新增':!y?'移除':!x.machine&&y.machine?'恢复排入':x.machine&&!y.machine?'转为未排':
      !x.machine?(x.reason!==y.reason||x.missingMinutes!==y.missingMinutes?'缺口调整':''):
      x.machine!==y.machine?'更换机台':x.end!==y.end?(x.end>y.end?'提前完工':'推迟完工'):
      x.setupAt!==y.setupAt||x.start!==y.start?'开始调整':x.frozen!==y.frozen?'冻结调整':
      x.delay!==y.delay||x.due!==y.due?'交期调整':x.family!==y.family?'产品族调整':''
    if(change)rows.push({number,x,y,change})
  }
  return rows
}

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function planCsv(result,meta){
  const rows=[['版本','计划名','工单','机台','产品族','换型开始','开工','完工','换型分钟','加工分钟','交期','延误分钟','冻结','未排原因','最少缺口分钟']]
  for(const a of [...result.assignments,...result.skipped])rows.push([
    meta?.id||'试排',meta?.label||'',a.number,a.machine,a.family,shortTime(a.setupAt),shortTime(a.start),
    shortTime(a.end),a.setupMinutes,a.minutes,shortTime(a.due),a.delay,a.machine?(a.frozen?'是':'否'):'',a.reason,a.missingMinutes])
  return '\uFEFF'+rows.map(values=>values.map(value=>{
    const raw=String(value??'')
    return '"'+(/^[=@+\-]/u.test(raw.trimStart())?"'":'')+raw.replaceAll('"','""')+'"'
  }).join(',')).join('\r\n')+'\r\n'
}
