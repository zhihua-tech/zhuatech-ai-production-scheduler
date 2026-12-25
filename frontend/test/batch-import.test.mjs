/* 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
import {test} from 'node:test'
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {parseRows,inspectTable,templateFile,rejectSheet} from '../public/ledger-csv.js'

const schema=JSON.parse(readFileSync(new URL('../../backend/src/main/resources/operations/schema.json',import.meta.url),'utf8'))
const fields=schema.fields
const current=schema.sample.records.map(row=>Object.fromEntries(Object.entries(row).map(([k,v])=>[k,String(v)])))
const date=schema.sample.asOf||'2027-03-05'
const first=current[0]
const measure=fields.find(f=>f.type==='NUMBER')
const fresh={...first,id:'QA-002a'}
const source=(rows,mode='append',cols=fields)=>inspectTable(fields,current,date,templateFile(cols,rows),mode)

test('template reflects the actual business schema and reordered columns round-trip',()=>{
  assert.deepEqual(source(current,'replace',[...fields].reverse()).rows,current)
  assert.equal(source(current,'merge').changes.every(row=>row.kind==='相同'),true)
  assert.equal(source([fresh]).rows.at(-1).id,fresh.id)
})
test('a single bad cell blocks every row without mutating the original',()=>{
  const before=JSON.stringify(current)
  const check=source([fresh,{...fresh,id:'QA-BAD',[measure.key]:'8E2'}])
  assert.equal(check.rows.length,0)
  assert.equal(check.issues[0].line,3)
  assert.equal(check.issues[0].field,measure.label)
  assert.equal(JSON.stringify(current),before)
})
test('rejects duplicate IDs, unknown columns, missing required headers and extra cells',()=>{
  for(const result of [source([fresh,{...fresh,id:fresh.id.toLowerCase()}]),source([first]),
       source([fresh],'append',fields.slice(1)),source([fresh],'replace',[...fields,fields[1]]),
       source([fresh],'append',[...fields,{key:'unknownCol',label:'其他列'}]),
       inspectTable(fields,current,date,templateFile(fields,[fresh]).trimEnd()+',unexpected')]){
    assert.ok(result.issues.length)
    assert.deepEqual(result.rows,[])
  }
})
test('diffs include before values and missing items while merge keeps original ordering',()=>{
  const update={...first,[measure.key]:String(first[measure.key])===String(measure.max)?String(measure.min):String(measure.max)}
  const sameId={...update,id:first.id.toLowerCase()}
  const preview=source([fresh,sameId],'merge')
  assert.deepEqual(preview.issues,[])
  assert.equal(preview.changes[1].kind,'更新')
  assert.equal(preview.rows[0].id,sameId.id)
  assert.equal(preview.rows.at(-1).id,fresh.id)
  const only=source([fresh],'replace')
  assert.equal(only.changes.filter(r=>r.kind==='移出').length,current.length)
  assert.ok(preview.changes[1].delta.some(x=>x.previous===first[measure.key]))
})
test('malformed quote, oversized cells, binary and excess rows fail before application',()=>{
  for(const data of ['a\n\0','"a"x\nb','a\n"b','a\nb"1','a\n'+'w'.repeat(8193),'x\n'+'2\n'.repeat(101)])
    assert.throws(()=>parseRows(data))
  assert.deepEqual(parseRows('\uFEFF"a,b",x\r\n"5""6",9\r\n')[1].cells,['5"6','9'])
  assert.equal(parseRows('x,y\n"q\nz",0\n a,4')[2].line,4)
})
test('boundary, malformed values and safe diagnostic export',()=>{
  const good=Array.from({length:100},(_,i)=>({...first,id:'N-'+i}))
  assert.equal(source(good,'replace').rows.length,100)
  assert.ok(source(good,'merge').issues.length)
  for(const val of ['1e2','+100','@Cell','0\n','-0','=1+3','9999999999999999999999999999999999999']){
    const err=source([{...fresh,[measure.key]:val}])
    assert.ok(err.issues.length)
    assert.ok(!rejectSheet(err.issues).includes('QA-002a'))
  }
})
