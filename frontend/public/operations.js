/* 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
import {wireBatch} from './ledger-import.js';
import {buildPayload,csvEncode,paginate,localDate,basicHeader,display,decisionLabels} from './operations-utils.js';
const optionLabels={YES:'是',NO:'否',VERIFIED:'已核验',PENDING:'待处理',VALID:'有效',INVALID:'无效',LOW:'一般',MEDIUM:'中等',HIGH:'高',APPROVED:'已批准',PUBLIC:'公开',INTERNAL:'内部',CONFIDENTIAL:'机密',NORMAL:'正常',ALARM:'告警'};
const $=id=>document.getElementById(id);let schema=null,rows=[],report=null,page=1,busy=false,controller=null,ephemeralToken='';$('as-of').value=localDate();
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function authorization(){return basicHeader($('username').value,$('credential').value);}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function status(message,kind=''){ $('status').textContent=message;$('status').dataset.kind=kind;}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function invalidate() {
  clearDelta();
  report = null;
  $('movement').hidden = $('report').hidden = true;
  for (const id of ['result-body','metrics','page']) $(id).replaceChildren();
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function text(tag,value,className){const e=document.createElement(tag);e.textContent=display(value);if(className)e.className=className;return e;}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function request(path, body, login = false) {
  const current = new AbortController();
  controller = current;
  const timer = setTimeout(() => current.abort(), 15000);
  try {
    const headers = {};
    if (!login) headers.Authorization = authorization();
    if (body) headers['Content-Type'] = 'application/json';
    const response = await fetch(login ? '/api/auth/login' : '/api/operations-review/' + path, {
      method: body ? 'POST' : 'GET', headers, body: body ? JSON.stringify(body) : undefined,
      signal: current.signal, cache: 'no-store', credentials: 'omit'
    });
    current.signal.throwIfAborted();
    if (response.status === 401 || response.status === 403) {
      resetWorkspace();
      throw new Error(response.status === 401 ? '登录失效或凭据错误，请重新验证身份。' : '无权访问，已清除工作台数据。');
    }
    let data;
    try {
      data = await response.json();
    } catch {
      throw new Error('服务返回非 JSON，请检查 API 代理配置。');
    }
    current.signal.throwIfAborted();
    if (!response.ok) throw new Error(data.message || '请求失败：' + response.status);
    return login ? data : data.data;
  } finally {
    clearTimeout(timer);
    if (controller === current) controller = null;
  }
}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function login(){const username=$('username').value,password=$('credential').value;if(!username||!password)throw new Error('请填写完整账号密码');const data=await request('',{username,password},true);ephemeralToken=data.data?.token||data.token||'';if(!ephemeralToken)throw new Error('登录接口未返回令牌');$('credential').value='';$('username').value='';}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
async function guarded(fn){if(busy)return;busy=true;status('正在处理，请稍候…');for(const e of document.querySelectorAll('button,input,select'))e.disabled=e.id!=='end-review';try{await fn();}catch(e){if(e.name==='AbortError'&&e.message==='workspace-ended')return;status(e.name==='AbortError'?'请求超时或已取消，请检查服务后重试':e.message,'error');}finally{busy=false;for(const e of document.querySelectorAll('button,input,select'))e.disabled=false;$('add').disabled=rows.length>=100;if(report)renderReport();if(comparison)$('delta-csv').disabled=!matched().length;}}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function drawInputs(){if(!schema)return;const head=document.createElement('tr');for(const f of schema.fields){const th=text('th',f.label);th.title=f.key+(f.type==='NUMBER'?' · '+f.min+'至'+f.max+' · 小数位≤'+f.scale:'');head.append(th);}head.append(text('th','操作'));$('input-head').replaceChildren(head);$('input-body').replaceChildren();rows.forEach((row,index)=>{const tr=document.createElement('tr');for(const f of schema.fields){const td=document.createElement('td'),input=document.createElement(f.type==='ENUM'?'select':'input');if(f.type==='ENUM')for(const option of f.options){const o=text('option',optionLabels[option]||option);o.value=option;input.append(o);}else{input.type=f.type==='DATE'?'date':'text';input.maxLength=f.type==='ID'?80:200;if(f.type==='NUMBER')input.inputMode='decimal';}input.value=row[f.key]??'';input.setAttribute('aria-label',f.label+' · 第'+(index+1)+'条');input.addEventListener('input',()=>{row[f.key]=input.value;invalidate();status('输入已修改，请重新核算。');});td.append(input);tr.append(td);}const td=document.createElement('td'),remove=text('button','删除');remove.type='button';remove.setAttribute('aria-label','删除第'+(index+1)+'条');remove.onclick=()=>{rows.splice(index,1);invalidate();drawInputs();};td.append(remove);tr.append(td);$('input-body').append(tr);});if(!rows.length){const tr=document.createElement('tr'),td=text('td','尚无记录，请新增记录或载入虚构样例');td.colSpan=schema.fields.length+1;tr.append(td);$('input-body').append(tr);}$('add').disabled=rows.length>=100;}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function renderReport(){if(!report)return;$('movement').hidden=false;$('report').hidden=false;$('metrics').replaceChildren();for(const [k,label]of [['recordCount','总记录'],['holdCount','暂不满足'],['reviewCount','需复核'],['passCount','条件满足']]){const e=text('span',label);e.append(text('b',report[k]));$('metrics').append(e);}const h=document.createElement('tr');for(const label of ['编号','核算建议',...schema.columns.map(c=>c.label),'核对依据'])h.append(text('th',label));$('result-head').replaceChildren(h);const shown=paginate(report.results,page);page=shown.page;$('result-body').replaceChildren();for(const row of shown.rows){const tr=document.createElement('tr');tr.append(text('td',row.id),text('td',decisionLabels[row.decision]||row.decision,row.decision==='HOLD'?'invalid':row.decision==='REVIEW'?'warning':''));for(const c of schema.columns)tr.append(text('td',row[c.key]));tr.append(text('td',row.reason));$('result-body').append(tr);}$('page').textContent=shown.page+' / '+shown.pages;$('prev').disabled=shown.page===1;$('next').disabled=shown.page===shown.pages;}
/** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function download(content,name,type){const url=URL.createObjectURL(new Blob([content],{type})),a=document.createElement('a');a.href=url;a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);}
$('auth-form').onsubmit=event=>{event.preventDefault();guarded(async()=>{resetWorkspace(false); schema=await request('schema');importDesk.columns();$('workspace').hidden=false;$('notes').replaceChildren(text('p',schema.description),text('p',schema.notes),text('p','字段范围和全部业务参数见本项目 docs/OPERATIONS-REVIEW.md；本页不会保存业务记录。'));rows=schema.sample.records.map(r=>Object.fromEntries(Object.entries(r).map(([k,v])=>[k,String(v)])));drawInputs();status('工作台已加载。当前为虚构样例，请按真实业务数据填写后核算。','success');});};
$('sample').onclick=()=>{if(!schema||busy)return;invalidate();rows=schema.sample.records.map(r=>({...r}));drawInputs();status('虚构样例已载入，尚未核算。');};
$('add').onclick=()=>{if(!schema||busy||rows.length>=100)return;invalidate();const row=Object.fromEntries(schema.fields.map(f=>[f.key,f.type==='ENUM'?f.options[0]:'']));row.id='ITEM-'+crypto.randomUUID().slice(0,8);rows.push(row);drawInputs();};
$('clear').onclick=()=>{if(busy)return;clearDelta(true);invalidate();rows=[];drawInputs();status('数据已清空。');};
$('evaluate').onclick=()=>guarded(async()=>{invalidate();const payload=buildPayload(schema.fields,rows,$('as-of').value);report=await request('evaluate',payload);lastInput=payload;page=1;renderReport();status('核算完成，返回 '+report.recordCount+' 条结果；未审批、未过账、未执行任何业务操作。','success');});
$('as-of').addEventListener('input',()=>{invalidate();status('核对日期已修改，请重新核算。');});
for (const id of ['credential','username']) {
  $(id).addEventListener('input', () => {
    resetWorkspace(false);
    status('凭据已变更，请重新加载工作台。');
  });
}
$('prev').onclick=()=>{page--;renderReport();};$('next').onclick=()=>{page++;renderReport();};
$('export-json').onclick=()=>{if(report)download(JSON.stringify(report,null,2),'zhuatech-ai-production-scheduler-review.json','application/json;charset=utf-8');};
$('export-csv').onclick=()=>{if(!report)return;const keys=['id','decision',...schema.columns.map(c=>c.key),'reason'];const header=['编号','核算建议',...schema.columns.map(c=>c.label),'核对依据'];download(csvEncode([header,...report.results.map(r=>keys.map(k=>k==='decision'?decisionLabels[r[k]]:display(r[k])))]),'zhuatech-ai-production-scheduler-review.csv','text/csv;charset=utf-8');};
/* 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function resetWorkspace(eraseCredentials = true) {
  importDesk.discard();
  controller?.abort(new DOMException('workspace-ended','AbortError'));
  ephemeralToken = '';
  if (eraseCredentials) {
    $('credential').value = $('username').value = '';
  }
  schema = null;
  rows = [];
  page = 1;
  $('delta-query').value = $('input-scope').value = '';
  baseline = null;
  invalidate();
  $('workspace').hidden = true;
  $('delta-kind').value = '';
  $('as-of').value = localDate();
  for (const id of ['input-head','input-body','result-head','notes']) $(id).replaceChildren();
}
$('end-review').onclick = () => {
  resetWorkspace();
  status('本页数据和凭据已清除，原系统的登录状态不变。');
  $('username').focus();
};
window.addEventListener('pagehide', () => resetWorkspace());
window.addEventListener('pageshow',event=>{if(event.persisted)location.reload();});

/* 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
let baseline = null, lastInput = null, comparison = null;
const groups = ['恶化', '新增', '持续异常', '本期缺失', '改善', '指标变化', '未变化'];
const labels = { HOLD: '暂不满足', REVIEW: '需复核', PASS: '条件满足', '': '—' };

function clearDelta(reset = false) {
  comparison = lastInput = null;
  if (reset) {
    baseline = null;
    $('delta-query').value = '';
    $('input-scope').value = '';
  }
  $('delta-context').textContent = '';
  $('delta-body').replaceChildren();
  $('delta-summary').textContent = '';
  $('delta-view').hidden = true;
  $('baseline-info').textContent = baseline
    ? '基线：' + baseline.asOf + ' · ' + baseline.records.length + ' 条。修改明细后重新核算，再对照。'
    : '基线仅保留在当前页面，重新登录或离开后清除。';
}

function matched() {
  const filter = $('delta-kind').value;
  const state = $('input-scope').value;
  const query = $('delta-query').value.trim().toLowerCase();
  return comparison.changes.filter(row =>
    (!filter || row.group === filter) &&
    (!state || row.inputState === state) &&
    (!query || row.id.toLowerCase().includes(query))
  );
}

function drawDelta() {
  if (!comparison) return;
  const items = matched();
  const modified = comparison.changes.filter(row => row.inputState === '输入调整').length;
  $('delta-context').textContent = '基线 ' + comparison.baselineDate + ' → 本期 ' +
    comparison.currentDate + '　输入调整 ' + modified + ' 条。核算变化按结论和输出指标判断，不含录入项变化。';
  $('delta-summary').textContent = groups.map(g => g + ' ' + comparison.counts[g]).join('　') +
    '　当前显示 ' + items.length + ' 条';
  const body = $('delta-body');
  body.replaceChildren();
  for (const r of items) {
    const tr = document.createElement('tr');
    const describe = v => v.label + '：' + (v.before || '—') + ' → ' +
      (v.after || '—') + (v.delta ? '（差值 ' + v.delta + '）' : '');
    const metrics = r.fields.map(describe);
    const input = r.inputChanges.length ? r.inputChanges.map(describe).join('；') : r.inputState;
    for (const value of [r.id,r.group,labels[r.from],labels[r.to],input,metrics.join('；') || '—',r.reason]) {
      const td = document.createElement('td');
      td.textContent = value;
      tr.append(td);
    }
    body.append(tr);
  }
  if (!items.length) {
    const tr = document.createElement('tr');
    const td = text('td', '没有匹配记录，请调整筛选条件。', 'empty-row');
    td.colSpan = 7;
    tr.append(td);
    body.append(tr);
  }
  $('delta-csv').disabled = !items.length;
  $('delta-view').hidden = false;
}

$('pin-input').onclick = () => {
  if (!lastInput || busy) return;
  if (baseline && !confirm('用本次核算输入替换原有基线？')) return;
  baseline = lastInput;
  clearDelta();
  lastInput = baseline;
};
$('unpin-input').onclick = () => {
  const saved = lastInput;
  clearDelta(true);
  lastInput = saved;
};
$('compare-input').onclick = () => guarded(async () => {
  if (!baseline || !lastInput) throw Error('请先设定基线并完成本期核算。');
  comparison = null;
  $('delta-body').replaceChildren();
  $('delta-summary').textContent = '';
  $('delta-view').hidden = true;
  comparison = await request('movement', {baseline, current:lastInput});
  if (!comparison.changes.every(row => Array.isArray(row.inputChanges) && row.inputState)) {
    comparison = null;
    throw Error('两期对照缺少输入明细，请核对前后端版本。');
  }
  $('delta-query').value = '';
  $('input-scope').value = '';
  $('delta-kind').value = '';
  drawDelta();
  status('已按记录编号核对两期结果，缺失行未按恢复处理。','success');
});
$('delta-kind').onchange = drawDelta;
$('input-scope').onchange = drawDelta;
$('delta-query').oninput = drawDelta;
$('delta-csv').onclick = () => {
  if (!comparison || busy) return;
  const rows = [['基线日期','本期日期','编号','变化','原结论','新结论','录入变化','来源','字段','原值','新值','差值','本期依据']];
  for (const r of matched()) {
    const evidence = [
      ...r.inputChanges.map(value => ['输入', value]),
      ...r.fields.map(value => ['输出', value])
    ];
    if (!evidence.length) evidence.push(['结论', {}]);
    for (const [source, v] of evidence) {
      rows.push([comparison.baselineDate,comparison.currentDate,r.id,r.group,labels[r.from],
        labels[r.to],r.inputState,source,v.label,v.before,v.after,v.delta,r.reason]);
    }
  }
  download(csvEncode(rows),'zhuatech-ai-production-scheduler-movement.csv','text/csv;charset=utf-8');
};

const importDesk=wireBatch({
  state:()=>({schema,rows,date:$('as-of').value,busy}),
  apply:next=>{invalidate();rows=next;drawInputs();$('add').disabled=rows.length>=100;},
  notify:status,download,guard:guarded
});
