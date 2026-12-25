/* 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
import {inspectTable,templateFile,rejectSheet} from './ledger-csv.js';

const pick=id=>document.getElementById('batch-'+id);
const modes={append:'仅追加',merge:'按编号更新并新增',replace:'替换全部'};

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function node(tag,value){
  const t=document.createElement(tag);
  t.textContent=value;
  return t;
}

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function wireBatch({state,apply,notify,download,guard}){
  let epoch=0,prior=null,plan=null;
  const view=pick('view');
  const unchanged=()=>{
    const s=state();
    return s.schema&&plan&&plan.stamp===JSON.stringify([s.date,s.rows])&&s.schema===plan.schema;
  };
  const dispose=()=>{
    plan=null;
    pick('file').value=pick('filter').value='';
    pick('confirm').checked=false;
    for(const id of ['thead','tbody','totals'])pick(id).replaceChildren();
  };
  const discard=()=>{
    epoch++;
    if(view.open)view.close();
    dispose();
    if(prior)prior=null;
    pick('back').hidden=true;
  };

  const columns=()=>{
    const s=state();
    if(!s.schema)return;
    pick('types').replaceChildren(...s.schema.fields.map(f=>
      node('li',f.label+' ['+f.key+']　'+
        (f.type==='DATE'?'YYYY-MM-DD':f.type==='NUMBER'?
          f.min+' 至 '+f.max+'，小数位不超过 '+f.scale:f.type==='ENUM'?f.options.join(' / '):'编号，按文本保存'))));
  };
  const downloadFile=(body,file)=>download(body,file+'.csv','text/csv;charset=utf-8');
  const render=()=>{
    if(!plan)return;
    const cols=plan.schema.fields;
    const invalid=plan.issues.length>0;
    const labels=invalid?['行号','列号','字段','校验原因']:['行号','处理','变更内容',...cols.map(c=>c.label)];
    const head=node('tr','');
    for(const h of labels)head.append(node('th',h));
    pick('thead').replaceChildren(head);
    const shown=invalid?plan.issues:plan.changes.filter(c=>!pick('filter').value||c.kind===pick('filter').value);
    const page=document.createDocumentFragment();
    for(const row of shown){
      const line=node('tr','');
      const values=invalid?[row.line,row.column??'—',row.field,row.message]:
        [row.line,row.kind,row.delta.map(d=>d.label+'：'+d.previous+' → '+d.current).join('；')||'—',...cols.map(c=>row.row[c.key]??'')];
      values.forEach((value,i)=>{
        const cell=node('td',value);
        if(i===1)cell.dataset.flag=invalid?'异常':row.kind;
        line.append(cell);
      });
      page.append(line);
    }
    if(!shown.length){
      const row=node('tr','');
      const cell=node('td','该类型没有记录');
      cell.colSpan=labels.length;row.append(cell);page.append(row);
    }
    pick('tbody').replaceChildren(page);
  };

  for(const cmd of ['blank','example','current']){
    pick(cmd).onclick=()=>{
      const {schema,rows,busy}=state();
      if(!schema||busy)return;
      const records=cmd==='blank'?[]:cmd==='example'?schema.sample.records:rows;
      if(cmd==='current'&&!records.length)return notify('当前无录入明细。','error');
      downloadFile(templateFile(schema.fields,records),schema.slug+'-'+cmd);
      notify('已下载 CSV，请按文本保留编号和数值。');
    };
  }

  pick('read').onclick=()=>guard(async()=>{
    const {schema,rows,date}=state(),turn=++epoch;
    if(!schema)throw Error('请先加载工作台');
    const file=pick('file').files[0],mode=pick('mode').value;
    if(!file||!/[.]csv$/i.test(file.name))throw Error('请选择 CSV 文件');
    if(file.size>1048576)throw Error('CSV 超过 1 MiB');
    const buffer=await file.arrayBuffer();
    if(epoch!==turn||schema!==state().schema)return;
    let content;
    try{content=new TextDecoder('utf-8',{fatal:true}).decode(buffer)}
    catch{throw Error('无法读取文件，请另存为 UTF-8 CSV')}
    const preview=inspectTable(schema.fields,rows,date,content,mode);
    plan={...preview,schema,mode,stamp:JSON.stringify([date,rows])};
    pick('filter').value='';
    pick('confirm').checked=false;
    pick('title').textContent=schema.title+' · '+modes[mode];
    const bad=!!plan.issues.length;
    const needs=mode==='replace'&&rows.length>0||plan.changes.some(c=>c.kind==='更新');
    pick('warning').hidden=bad||!needs;
    pick('filter').hidden=bad;
    pick('errors').hidden=!bad;
    pick('save').hidden=bad;
    pick('totals').textContent=bad?'发现 '+plan.issues.length+' 项错误，未导入。':
      ['新增','更新','相同','移出'].map(k=>k+' '+plan.changes.filter(x=>x.kind===k).length).join('　')+
      '　导入后共 '+plan.rows.length+' 条　核对日期 '+date;
    render();
    view.showModal();
    notify(bad?'校验未通过，当前表格不变。':'请核对明细后确认。',bad?'error':'');
  });
  pick('filter').onchange=render;
  pick('errors').onclick=()=>{if(plan?.issues.length)downloadFile(rejectSheet(plan.issues),'import-issues')};
  pick('exit').onclick=()=>view.close();
  view.onclose=dispose;
  pick('save').onclick=()=>{
    if(!plan||plan.issues.length||state().busy)return;
    if(!unchanged()){
      view.close();
      return notify('输入或日期已改变，请重新校验。','error');
    }
    if(!pick('warning').hidden&&!pick('confirm').checked){
      pick('totals').textContent='存在覆盖或删除，请先确认已核对变动。';
      pick('confirm').focus();return;
    }
    const {schema,date,rows}=state();
    const staged=plan.rows;
    prior={schema,date,rows:rows.map(row=>({...row})),expected:JSON.stringify(staged)};
    apply(staged);
    view.close();
    pick('back').hidden=false;
    notify('已导入 '+staged.length+' 条，请执行核算。保留原有基线。','success');
  };
  pick('back').onclick=()=>{
    if(!prior||state().busy)return;
    const {schema,date,rows}=state();
    if(schema!==prior.schema||date!==prior.date||JSON.stringify(rows)!==prior.expected)
      return notify('导入后已编辑数据或日期，不能覆盖之后的修改。','error');
    apply(prior.rows);
    discard();
    notify('已还原导入前的录入，请重新核算。');
  };
  return {discard,columns};
}
