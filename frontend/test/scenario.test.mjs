/* Copyright 2026 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
import test from 'node:test'
import assert from 'node:assert/strict'
import {payload,frozenRows,compare,planCsv} from '../src/components/scenario.mjs'

const date='2026-09-21T'
const make=(number,at,pred)=>({number,machine:'WC-01',start:date+at,setupAt:date+at,end:date+'15:00',
    family:'X1',minutes:20,delay:0,setupMinutes:0,frozen:false,predecessor:pred})
const lines=[make('A','08:00'),make('B','09:00','A'),make('C','10:00','B'),make('X','08:00')]
const result={assignments:lines,skipped:[]}

test('Single lock includes ancestors but not unrelated work',()=>{
  assert.deepEqual(frozenRows(result,{orders:lines,pins:[{number:'C'}]},null).map(row=>row.number),['A','B','C'])
})
test('Cutoff is inclusive and accounts for setup',()=>{
  const work={...result,assignments:[{...lines[1],setupAt:date+'08:45:00'},lines[2]]}
  const entries=frozenRows(work,{orders:lines,pins:[]},date+'08:45')
  assert.equal(entries[0].start,date+'09:00')
  assert.equal(entries.length,1)
})
test('Loading a snapshot never edits the older version',()=>{
  const machine={code:' WC-01 ',initialFamily:' X2 '}
  const edit={resources:[machine],orders:[{number:' A ',family:' W01 ',machines:'WC-01， WC-02'}]}
  const next=payload(edit)
  assert.deepEqual(next.orders[0].machines,['WC-01','WC-02'])
  assert.equal(next.resources[0].code,'WC-01')
  assert.equal(edit.orders[0].number,' A ')
})
test('Missing, added, moved and shifted work compare by job number',()=>{
  const now={assignments:[{...lines[1],machine:'WC-02'},{...lines[0],end:date+'16:00'},make('Z','16:01')],skipped:[{number:'C',reason:'无连续产能'}]}
  assert.deepEqual(compare(now,result).map(row=>row.change),['推迟完工','更换机台','转为未排','移除','新增'])
  assert.deepEqual(compare(result,result),[])
})
test('Export keeps version and reason, quote-safe and neutralized',()=>{
  const report=planCsv({...result,skipped:[{number:'+AA',reason:'复查 "卡具"',missingMinutes:20}]},{id:3,label:'=123'})
  assert.equal(report.charCodeAt(0),65279)
  assert.ok(report.includes("'=123")&&report.includes("'+AA")&&report.includes('""卡具""'))
  assert.ok(report.includes('2026-09-21 08:00'))
})
