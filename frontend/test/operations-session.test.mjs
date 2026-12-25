/* 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
import test from 'node:test';
import assert from 'node:assert/strict';
import vm from 'node:vm';
import {readFile} from 'node:fs/promises';

const asset = file => readFile(new URL('../public/' + file, import.meta.url), 'utf8');
const source = [await asset('ledger-csv.js'),await asset('ledger-import.js'),await asset('operations.js')]
    .join('\n').replaceAll('export ','');
const markup = await asset('operations.html');
const utils = await asset('operations-utils.js');
const schema = JSON.parse(await readFile(new URL('../../backend/src/main/resources/operations/schema.json', import.meta.url), 'utf8'));
const basic = source.includes('return basicHeader(');
const shared = source.match(/const sessionKey = '([^']+)'/);
const waitTurn = () => new Promise(resolve => setImmediate(resolve));

function setup() {
  const listeners = {};
  const element = () => ({
    value:'', hidden:false, dataset:{}, children:[], textContent:'',
    replaceChildren(...nodes) { this.children = nodes; this.textContent = ''; },
    append(...nodes) { this.children.push(...nodes); },
    focus(){}, setAttribute(){}, addEventListener(name,fn){ this[name]=fn; }
  });
  const els = Object.fromEntries(Array.from(markup.matchAll(/ id="([^"]+)"/g), m => [m[1], {...element(), id:m[1]}]));
  const el = id => { assert.ok(els[id],id); return els[id]; };
  const mock = { code:200, token:'session-A', sent:[] };
  const context = vm.createContext({
    document:{ getElementById:el, createElement:element,createDocumentFragment:element, querySelectorAll:()=>Object.values(els) },
    window:{ addEventListener:(k,f)=>{listeners[k]=f;} },
    localStorage:{getItem:()=>mock.token},AbortController,DOMException,setTimeout,clearTimeout,
    TextDecoder,TextEncoder,btoa,confirm:()=>true,
    fetch: async (url,options) => {
      mock.sent.push(url);
      if (mock.delayed) return mock.delayed;
      const data=url.endsWith('/login')?{token:'session-test'}:url.endsWith('/schema')?schema:
        url.endsWith('/movement')?{counts:{},baselineDate:'2026-01-01',currentDate:'2026-01-02',changes:[{id:'X',inputState:'输入调整',inputChanges:[{label:'核对数量',before:'1',after:'2',delta:'1'}],group:'新增',fields:[],reason:'private'}]}:
        {recordCount:1,results:[{id:'X',decision:'PASS',reason:'private'}]};
      return {status:mock.code,ok:mock.code===200,json:async()=>({data})};
    }
  });
  vm.runInContext(utils.replaceAll('export ','')+'\n'+source.replace(/^import .*;$/gm,''),context);
  async function load(explicit=true) {
    if (explicit) { el('username').value='test'; el('credential').value='test-only'; }
    el('auth-form').onsubmit({preventDefault(){}});
    await waitTurn();
    assert.equal(el('workspace').hidden,false,el('status').textContent);
    await el('evaluate').onclick();
    assert.equal(el('report').hidden,false,el('status').textContent);
    el('pin-input').onclick();
    await el('compare-input').onclick();
    assert.equal(el('delta-body').children.length,1,el('status').textContent);
  }
  function empty() {
    assert.equal(el('workspace').hidden,true);
    for (const id of ['input-body','result-body','delta-body','metrics','delta-context']) assert.equal(el(id).children.length,0,id);
    assert.equal(el('delta-summary').textContent,'');
    assert.equal(vm.runInContext('[rows.length, schema, baseline, lastInput, report, comparison, ephemeralToken].filter(Boolean).length',context),0);
  }
  return {load,empty,mock,el,listeners};
}

test('handoff wipes all review data without ending primary login',async()=>{
  const {load,empty,el,mock}=setup();
  await load();
  el('end-review').onclick();
  empty();
  assert.equal(el('credential').value,'');
  assert.equal(mock.token,'session-A');
  await load();
  assert.doesNotMatch(el('status').textContent,/请先设定/);
});

test('credential edits preserve new input but remove previous review',async()=>{
  const {load,empty,el}=setup();
  await load();
  el('username').value='next';
  el('username').input();
  empty();
  assert.equal(el('username').value,'next');
});

for (const code of [401,403]) test('clear baseline, details and credentials on '+code,async()=>{
  const {load,empty,el,mock}=setup();
  await load();
  mock.code=code;
  await el('compare-input').onclick();
  empty();
  assert.equal(el('credential').value,'');
});

test('late response must not revive ended review',async()=>{
  const {load,empty,el,mock}=setup();
  await load();
  let release;
  mock.delayed=new Promise(resolve=>{release=resolve;});
  const pending=el('compare-input').onclick();
  assert.equal(el('end-review').disabled,false);
  el('end-review').onclick();
  release({status:200,ok:true,json:async()=>({data:{changes:[],counts:{}}})});
  await pending;
  empty();
  assert.match(el('status').textContent,/已清除/);
});

test('pagehide clears volatile workspace',async()=>{
  const {load,empty,listeners}=setup();
  await load();
  listeners.pagehide();
  empty();
});

if (shared && !basic) {
  test('shared session change prevents sending rows under a different user',async()=>{
    const {load,empty,el,mock}=setup();
    await load(false);
    mock.token='session-B';
    const count=mock.sent.length;
    await el('evaluate').onclick();
    assert.equal(mock.sent.length,count);
    empty();
  });
  test('logout in main tab removes results without another request',async()=>{
    const {load,empty,listeners}=setup();
    await load(false);
    listeners.storage({key:shared[1]});
    empty();
  });
}

test('input changes and result groups are filtered independently',async()=>{
  const {load,el}=setup();
  await load();
  assert.match(el('delta-body').children[0].children[4].textContent,/核对数量/);
  el('input-scope').value='输入相同';
  el('input-scope').onchange();
  assert.equal(el('delta-csv').disabled,true);
  assert.equal(el('delta-body').children[0].children[0].colSpan,7);
  el('input-scope').value='输入调整';
  el('delta-query').value='x';
  el('delta-query').oninput();
  assert.equal(el('delta-csv').disabled,false);
  el('delta-kind').value='改善';
  el('delta-kind').onchange();
  assert.equal(el('delta-csv').disabled,true);
  el('end-review').onclick();
  assert.equal(el('delta-query').value,'');
  assert.equal(el('input-scope').value,'');
});

test('Import is isolated, reversible and erased on session handoff',async()=>{
  const {el,load}=setup()
  await load()
  const panel=el('batch-view')
  panel.showModal=()=>{panel.open=true}
  panel.close=()=>{panel.open=false;panel.onclose()}
  const head=schema.fields.map(x=>x.key).join(',')
  const first=schema.fields.map(x=>schema.sample.records[0][x.key])
  first[0]='ROW-588'
  const csv=head+'\r\n'+first.join(',')+'\r\n'
  const read=async(mode,data)=>{
    el('batch-mode').value=mode
    el('batch-file').files=[{name:'worker.csv',size:data.length,arrayBuffer:async()=>new TextEncoder().encode(data)}]
    await el('batch-read').onclick()
    assert.equal(panel.open,true,el('status').textContent)
  }
  const initial=el('input-body').children.length
  assert.ok(initial>0)
  await read('merge',csv)
  assert.equal(el('batch-save').hidden,false)
  assert.equal(el('input-body').children.length,initial)
  el('batch-save').onclick()
  assert.equal(el('input-body').children.length,initial+1)
  assert.equal(el('report').hidden,true)
  el('batch-back').onclick()
  assert.equal(el('input-body').children.length,initial)
  await read('append',csv+first.join(','))
  assert.equal(el('batch-save').hidden,true)
  assert.equal(el('input-body').children.length,initial)
  el('batch-exit').onclick()
  await read('replace',csv)
  el('batch-save').onclick()
  assert.equal(panel.open,true)
  el('batch-confirm').checked=true
  el('batch-save').onclick()
  assert.equal(el('input-body').children.length,1)
  el('end-review').onclick()
  assert.ok(el('batch-back').hidden)
  assert.equal(el('batch-tbody').children.length,0)
})
