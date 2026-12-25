<!-- Copyright 2026 上海如静知华信息科技有限公司 · https://www.zhuatech.cn -->
<script setup>
import {computed,onMounted,reactive,ref,watch} from 'vue'
import {request,api} from '../api'
import {payload,shortTime,frozenRows,compare,planCsv} from './scenario.mjs'
import './dispatch.css'

const url='/api/domain/plans'
const draft=reactive({resources:[],orders:[],breaks:[],pins:[],policy:'PRIORITY'})
const outputs=ref(null),history=ref([]),count=ref(0),baseline=ref(null),baseId=ref(null)
const page=ref(1),tab=ref('input'),error=ref(''),saved=ref(''),working=ref(false),isAdmin=ref(false)
const label=ref(''),reason=ref(''),ack=ref(false),lockUntil=ref(''),versions=ref(false),demand=ref([]),selection=ref([])
const compareRows=computed(()=>compare(outputs.value,baseline.value?.result))
const day=new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Shanghai'}).format(new Date())
const filters=ref(''),machine=ref(''),marked=ref(false)
const subset=computed(()=>(outputs.value?.assignments||[]).filter(r=>(!machine.value||machine.value===r.machine)&&
  (!marked.value||r.delay>0)&&[r.number,r.family].some(v=>v.toLowerCase().includes(filters.value.trim().toLowerCase()))))
const menu=[['input','排程条件'],['schedule','工单顺序'],['load','设备负荷'],['diff','对照与下达'],['versions','版本记录']]
const dirty=ref(false)
let serial=0
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function newLine(){
  draft.resources.push({code:'',start:day+'T08:00',end:day+'T17:00',changeover:0,initialFamily:''})
}
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function newOrder(record){
  draft.orders.push({number:record?.recordNo||'',family:'',minutes:null,priority:record?.riskLevel==='高'?90:50,
    ready:draft.resources[0]?.start||day+'T08:00',due:record?.dueDate?record.dueDate+'T17:00':draft.resources[0]?.end||day+'T17:00',
    machines:draft.resources.map(m=>m.code).filter(Boolean).join(','),predecessor:''})
}
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function addBreak(){
  const center=draft.resources[0]
  draft.breaks.push({machine:center.code,start:center.start,end:'',note:''})
}
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function pin(item){
  const i=draft.pins.findIndex(x=>x.number===item.number)
  if(i>=0)draft.pins.splice(i,1)
  else draft.pins=frozenRows(outputs.value,{...draft,pins:[...draft.pins,{number:item.number}]},null)
}
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function resetOutput(){
  filters.value=machine.value=''
  marked.value=ack.value=false
}
watch(draft,()=>{
  outputs.value=null
  dirty.value=true
  resetOutput()
  saved.value=error.value=''
},{flush:'sync'})
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function run(action){
  if(working.value)return
  working.value=true
  error.value=saved.value=''
  try{await action()}
  catch(e){error.value=e.message}
  finally{working.value=false}
}
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function versionsPage(number=1){
  const sheet=await request(url+'?page='+number)
  count.value=sheet.count
  history.value=sheet.versions
  isAdmin.value=sheet.publisher
  page.value=number
  versions.value=true
  if(baseId.value===null)baseId.value=sheet.versions[0]?.id||0
}

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function importDemand(){
  const orders=await api.records('DEMAND')
  demand.value=orders.filter(x=>!draft.orders.some(s=>s.number===x.recordNo)&&!['作废','已取消','已驳回'].includes(x.status))
  selection.value=[]
  source.value.showModal()
}
const source=ref()
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function copyDemand(){
  for(const v of demand.value.filter(x=>selection.value.includes(x.recordNo)))newOrder(v)
  source.value.close()
}
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function preview(){
  const hash=JSON.stringify(draft)
  const next=await request(url+'/preview',{method:'POST',body:JSON.stringify(payload(draft))})
  if(JSON.stringify(draft)!==hash)throw Error('排程条件已变更，请重新试排')
  outputs.value=next
  resetOutput()
  tab.value='schedule'
}
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function restore(id){
  if(dirty.value&&!window.confirm('打开版本会替换当前试排条件，确认继续？'))return
  const version=await request(url+'/'+id)
  Object.assign(draft,version.plan.scenario)
  baseline.value=version.plan
  baseId.value=version.meta.id
  outputs.value=version.plan.result
  label.value=version.meta.label
  dirty.value=false;reason.value=''
  tab.value='schedule'
}
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function issue(){
  if(!outputs.value||!isAdmin.value||outputs.value.skipped.length||!dirty.value&&baseline.value)return
  const body={scenario:payload(draft),label:label.value,reason:reason.value,baseId:baseId.value,acknowledgeLate:ack.value}
  const record=await request(url,{method:'POST',body:JSON.stringify(body)})
  baseId.value=record.meta.id
  baseline.value=record.plan
  outputs.value=record.plan.result
  dirty.value=false
  saved.value='已下达 V'+record.meta.id
  reason.value='';ack.value=false
  tab.value='versions'
  await versionsPage(1)
}
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function exportAll(){
  const a=document.createElement('a')
  a.href=URL.createObjectURL(new Blob([planCsv(outputs.value,dirty.value?null:baseline.value?{label:label.value,id:baseId.value}:null)],{type:'text/csv;charset=utf-8'}))
  a.download='schedule-'+day+'.csv'
  a.click()
  setTimeout(()=>URL.revokeObjectURL(a.href),900)
}
onMounted(()=>{
  newLine()
  dirty.value=false
  run(()=>versionsPage())
})
</script>
<template>
  <article class="ps-desk" :aria-busy="working">
    <div class="ps-title">
      <h1>排程工作区</h1>
      <span>上海时间　·　{{baseId?'基于 V'+baseId:'初始方案'}}{{dirty?'　未下达':''}}</span>
      <button v-if="outputs" @click="exportAll()">导出全部 CSV</button>
      <button class="ps-main" :disabled="working" type="submit" form="ps-entries">{{working?'处理中…':'执行试排'}}</button>
    </div>
    <nav class="ps-tabs">
      <button v-for="[k,v] in menu" :key="k" :disabled="working||(!outputs&&!['input','versions'].includes(k))"
        :aria-pressed="tab===k" @click="tab=k">{{v}}</button>
    </nav>
    <p v-if="error" role="alert">{{error}}</p><p v-if="saved" role="status">{{saved}}</p>
    <form id="ps-entries" v-show="tab==='input'" @submit.prevent="run(preview)">
      <fieldset :disabled="working">
        <div class="ps-bar"><h3>设备与班次</h3>
          <label>排序策略 <select v-model="draft.policy"><option value="PRIORITY">优先级优先</option><option value="DUE">交期优先</option></select></label>
          <button type="button" @click="newLine" :disabled="draft.resources.length>=48">添加设备</button>
        </div>
        <div class="ps-scroll"><table>
          <thead><tr><th>机台编码</th><th>开班</th><th>收班</th><th>换型分钟</th><th>当前产品族</th><th>操作</th></tr></thead>
          <tbody><tr v-for="(m,i) in draft.resources" :key="i">
            <td><input v-model.trim="m.code" required maxlength="32" placeholder="机台编码" :aria-label="'机台编码 '+(i+1)"></td>
            <td><input type="datetime-local" step="60" required v-model="m.start" :aria-label="'开班 '+(i+1)"></td>
            <td><input type="datetime-local" step="60" required v-model="m.end" :aria-label="'收班 '+(i+1)"></td>
            <td><input type="number" :aria-label="'换型分钟 '+(i+1)" min="0" max="1440" required v-model.number="m.changeover"></td>
            <td><input v-model.trim="m.initialFamily" maxlength="32" :aria-label="'当前产品族 '+(i+1)" placeholder="选填"></td>
            <td><button type="button" class="ps-link" @click="draft.resources.splice(i,1)" :disabled="draft.resources.length===1">删除</button></td>
          </tr></tbody>
        </table></div>
        <div class="ps-bar"><h3>停机与保养</h3><button type="button" @click="addBreak" :disabled="draft.breaks.length>=256">添加停机</button></div>
        <div class="ps-scroll" v-if="draft.breaks.length"><table>
          <thead><tr><th>机台</th><th>停机开始</th><th>恢复时间</th><th>说明</th><th>操作</th></tr></thead>
          <tbody><tr v-for="(b,i) in draft.breaks" :key="i">
            <td><select v-model="b.machine" required aria-label="停机设备"><option v-for="m in draft.resources" :key="m.code" :value="m.code">{{m.code}}</option></select></td>
            <td><input required v-model="b.start" step="60" type="datetime-local" aria-label="停机开始"></td>
            <td><input required v-model="b.end" step="60" type="datetime-local" aria-label="恢复时间"></td>
            <td><input required maxlength="80" v-model.trim="b.note" aria-label="停机说明"></td>
            <td><button type="button" class="ps-link" @click="draft.breaks.splice(i,1)">移除</button></td>
          </tr></tbody>
        </table></div>
        <div class="ps-bar">
          <h3>工单　{{draft.orders.length}} / 250</h3>
          <button type="button" @click="run(importDemand)">从需求池选取</button>
          <button class="ps-main" type="button" :disabled="draft.orders.length>=250" @click="newOrder()">新增工单</button>
        </div>
        <div class="ps-scroll" v-if="draft.orders.length"><table>
          <thead><tr><th>工单号</th><th>产品族</th><th>加工分钟</th><th>优先级</th><th>齐套时间</th><th>交付时间</th><th>候选设备</th><th>前置工单</th><th>操作</th></tr></thead>
          <tbody><tr v-for="(r,i) in draft.orders" :key="i">
            <td><input required v-model.trim="r.number" maxlength="40" :aria-label="'工单号 '+(i+1)"></td>
            <td><input required v-model.trim="r.family" maxlength="32" :aria-label="'产品族 '+(i+1)"></td>
            <td><input type="number" required min="1" max="10080" v-model.number="r.minutes" :aria-label="'工时 '+(i+1)"></td>
            <td><input type="number" min="1" max="100" required v-model.number="r.priority" :aria-label="'优先级 '+(i+1)"></td>
            <td><input type="datetime-local" required step="60" v-model="r.ready" aria-label="齐套时间"></td>
            <td><input type="datetime-local" required step="60" v-model="r.due" aria-label="交付时间"></td>
            <td><input v-model.trim="r.machines" required placeholder="逗号分隔" maxlength="530" aria-label="候选设备"></td>
            <td><input v-model.trim="r.predecessor" placeholder="可留空" aria-label="前序工单" maxlength="40"></td>
            <td><button type="button" class="ps-link" @click="draft.orders.splice(i,1);draft.pins=draft.pins.filter(x=>x.number!==r.number)">移除</button></td>
          </tr></tbody>
        </table></div>
        <p v-else class="ps-empty">请添加工单或从需求池选取。</p>
        <div class="ps-bar" v-if="draft.pins.length"><h3>冻结工单</h3><button type="button" @click="draft.pins=[]">解除全部冻结</button></div>
        <div class="ps-freeze" v-for="(lock,i) in draft.pins" :key="lock.number">
          {{lock.machine}}　{{lock.number}}　开工 {{shortTime(lock.start)}}
          <button class="ps-link" type="button" @click="draft.pins.splice(i,1)">解除</button>
        </div>
      </fieldset>
    </form>
    <template v-if="outputs">
      <div class="ps-count" v-if="tab!=='versions'">
        <span>已排工单 <b>{{outputs.assignments.length}}</b></span>
        <span>未排入 <b :class="{warn:outputs.skipped.length}">{{outputs.skipped.length}}</b></span>
        <span>延期工单 <b :class="{warn:outputs.lateOrders}">{{outputs.lateOrders}}</b></span>
        <span>累计延期 <b>{{outputs.delayMinutes}}</b> 分钟</span>
        <span>换型用时 <b>{{outputs.setupMinutes}}</b> 分钟</span>
      </div>
      <section v-if="outputs.skipped.length&&tab!=='versions'" class="ps-missing">
        <h3>未排工单</h3><div class="ps-scroll"><table>
          <thead><tr><th>工单</th><th>原因</th><th>最少缺口（分钟）</th></tr></thead>
          <tbody><tr v-for="s in outputs.skipped" :key="s.number"><td>{{s.number}}</td><td>{{s.reason}}</td><td>{{s.missingMinutes||'—'}}</td></tr></tbody>
        </table></div>
      </section>
      <section v-if="tab==='schedule'">
        <div class="ps-bar">
          <input type="search" aria-label="查询工单" placeholder="工单号或产品族" v-model.trim="filters" maxlength="40">
          <select v-model="machine" aria-label="查看设备"><option value="">全部机台</option><option v-for="r in outputs.loads" :key="r.machine">{{r.machine}}</option></select>
          <label><input v-model="marked" type="checkbox"> 只看延期</label>
          <span>共 {{subset.length}} 张</span>
        </div>
        <div class="ps-scroll"><table>
          <thead><tr><th>机台</th><th>工单号</th><th>产品族</th><th>换型开始</th><th>开工</th><th>完工</th><th>加工分钟</th><th>交期</th><th>延期分钟</th><th>状态</th></tr></thead>
          <tbody><tr v-for="r in subset" :key="r.number">
            <td>{{r.machine}}</td><td>{{r.number}}</td><td>{{r.family}}</td>
            <td>{{r.setupMinutes?shortTime(r.setupAt):'—'}}</td><td>{{shortTime(r.start)}}</td><td>{{shortTime(r.end)}}</td>
            <td>{{r.minutes}}</td><td>{{shortTime(r.due)}}</td><td :class="{warn:r.delay}">{{r.delay}}</td>
            <td><button :disabled="working" class="ps-link" @click="pin(r);tab='input'">{{r.frozen?'解冻':'冻结'}}</button></td>
          </tr><tr v-if="!subset.length"><td colspan="10">没有符合筛选条件的工单</td></tr></tbody>
        </table></div>
        <div class="ps-bar">
          <label>冻结至 <input type="datetime-local" v-model="lockUntil" step="60"></label>
          <button type="button" :disabled="!lockUntil||working" @click="draft.pins=frozenRows(outputs,draft,lockUntil);tab='input'">锁定此前的工单与前序</button>
          <button @click="tab='diff'" class="ps-main">核对下达</button>
        </div>
      </section>
      <section v-if="tab==='load'">
        <div class="ps-bar"><h3>机台负荷</h3><span>时长单位：分钟</span></div>
        <div class="ps-scroll"><table>
          <thead><tr><th>机台</th><th>扣停机后可用</th><th>停机</th><th>加工</th><th>换型</th><th>闲置</th><th>最长空档</th><th>负荷率</th></tr></thead>
          <tbody><tr v-for="r in outputs.loads" :key="r.machine">
            <td><button class="ps-link" @click="machine=r.machine;filters='';marked=false;tab='schedule'">{{r.machine}}</button></td>
            <td>{{r.open}}</td><td>{{r.maintenance}}</td><td>{{r.process}}</td><td>{{r.setup}}</td><td>{{r.free}}</td>
            <td>{{r.longestGap}}</td><td>{{r.open?r.utilization+'%':'无班次'}}</td>
          </tr></tbody>
        </table></div>
      </section>
      <section v-if="tab==='diff'">
        <div class="ps-bar"><h3>版本对比</h3><span v-if="baseline">相对 V{{baseId}} 改动 {{compareRows.length}} 张</span></div>
        <p v-if="!baseline">选择版本记录中的计划作为对照后，修改条件再试排。</p>
        <div class="ps-scroll" v-if="baseline"><table>
          <thead><tr><th>工单</th><th>变化</th><th>原机台</th><th>原完工</th><th>新机台</th><th>新完工</th><th>原延期</th><th>新延期</th></tr></thead>
          <tbody><tr v-for="v in compareRows" :key="v.number">
            <td>{{v.number}}</td><td>{{v.change}}</td><td>{{v.x?.machine||'—'}}</td><td>{{shortTime(v.x?.end)}}</td>
            <td>{{v.y?.machine||'—'}}</td><td>{{shortTime(v.y?.end)}}</td><td>{{v.x?.delay??'—'}}</td><td>{{v.y?.delay??'—'}}</td>
          </tr><tr v-if="!compareRows.length"><td colspan="8">未发现排程变化</td></tr></tbody>
        </table></div>
        <p v-if="!versions">请先读取版本记录，再下达计划。</p>
        <p v-else-if="!isAdmin">当前账号可试排，计划下达需管理员权限。</p>
        <p v-else-if="outputs.skipped.length" role="alert">尚有 {{outputs.skipped.length}} 张工单未排入，不可下达。</p>
        <form v-else @submit.prevent="run(issue)" class="ps-publish">
          <label>计划名称<input v-model.trim="label" maxlength="80" required></label>
          <label>下达原因<input required v-model.trim="reason" maxlength="300"></label>
          <label v-if="outputs.lateOrders"><input type="checkbox" v-model="ack" required> 已核实 {{outputs.lateOrders}} 张延期工单</label>
          <button class="ps-main" :disabled="working||!label||!reason||(!dirty&&baseline)||outputs.lateOrders&&!ack">确认下达</button>
        </form>
      </section>
    </template>
    <section v-if="tab==='versions'">
      <div class="ps-bar"><h3>下达记录</h3><button @click="run(()=>versionsPage(1))" :disabled="working">刷新记录</button></div>
      <div class="ps-scroll"><table>
        <thead><tr><th>版本</th><th>名称</th><th>基于</th><th>计划员</th><th>下达时间</th><th>调整原因</th><th>操作</th></tr></thead>
        <tbody><tr v-for="item in history" :key="item.id">
          <td>V{{item.id}}</td><td>{{item.label}}</td><td>{{item.baseId?'V'+item.baseId:'—'}}</td>
          <td>{{item.issuer}}</td><td>{{shortTime(item.publishedAt)}}</td><td>{{item.reason}}</td>
          <td><button class="ps-link" :disabled="working" @click="run(()=>restore(item.id))">读取方案</button></td>
        </tr><tr v-if="!history.length"><td colspan="7">{{working?'读取中…':'未找到已下达计划'}}</td></tr></tbody>
      </table></div>
      <div class="ps-bar">共 {{count}} 条
        <button :disabled="page===1||working" @click="run(()=>versionsPage(page-1))">上一页</button>
        <button :disabled="page*20>=count||working" @click="run(()=>versionsPage(page+1))">下一页</button>
      </div>
    </section>
    <dialog ref="source" aria-labelledby="ps-pool">
      <div class="ps-bar"><h3 id="ps-pool">选择需求</h3><button @click="source.close()">退出</button></div>
      <div class="ps-scroll"><table>
        <thead><tr><th>选择</th><th>需求编号</th><th>标题</th><th>客户</th><th>数量</th><th>要求日期</th><th>状态</th></tr></thead>
        <tbody><tr v-for="row in demand" :key="row.id">
          <td><input :aria-label="'选取 '+row.recordNo" type="checkbox" v-model="selection" :value="row.recordNo"></td>
          <td>{{row.recordNo}}</td><td>{{row.title}}</td><td>{{row.businessParty}}</td><td>{{row.quantity}}</td><td>{{row.dueDate||'待确认'}}</td><td>{{row.status}}</td>
        </tr><tr v-if="!demand.length"><td colspan="7">没有待选的需求</td></tr></tbody>
      </table></div>
      <div class="ps-bar"><span>请核实工时、物料齐套时间和机台。</span>
        <button :disabled="!selection.length||selection.length+draft.orders.length>250" @click="copyDemand()" class="ps-main">导入 {{selection.length}} 张</button>
      </div>
    </dialog>
  </article>
</template>
