/* 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
import {validateField,buildPayload,csvEncode} from './operations-utils.js';

const limit=1024*1024;
const maxRows=100;
const normal=s=>String(s).normalize('NFKC').trim().toLowerCase();

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function parseRows(source){
  const text=source.replace(/^\uFEFF/u,'');
  if(new TextEncoder().encode(text).length>limit)throw Error('CSV 不能超过 1 MiB');
  if(/[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f]/u.test(text))throw Error('含控制字符，需 UTF-8 文本');
  const out=[];
  let buffer='',entry=[],quoted=false,closed=false,line=1,begin=1;
  const cell=()=>{if(entry.length>=80)throw Error('第 '+begin+' 行超过 80 列');entry.push(buffer);buffer='';closed=false};
  const finish=()=>{
    cell();
    if(entry.length!==1||entry[0].trim())out.push({line:begin,cells:entry});
    if(out.length>maxRows+1)throw Error('一次最多导入 100 行明细');
    entry=[];
  };
  for(let i=0;i<text.length;i++){
    const c=text[i];
    if(c==='"'){
      if(quoted&&text[i+1]==='"'){buffer+='"';i++}
      else if(quoted){quoted=false;closed=true}
      else if(!buffer&&!closed)quoted=true;
      else throw Error('第 '+line+' 行：引号必须从字段首位开始');
    }else if(c==='\n'||c==='\r'){
      if(c==='\r'&&text[i+1]==='\n')i++;
      if(quoted)buffer+='\n';else finish();
      line++;
      if(!quoted)begin=line;
    }else if(!quoted&&c===',')cell();
    else if(closed)throw Error('第 '+line+' 行：闭合引号后存在多余字符');
    else buffer+=c;
    if(buffer.length>8192)throw Error('第 '+begin+' 行：单元格超过 8192 字');
  }
  if(quoted)throw Error('第 '+begin+' 行：引号未闭合');
  if(closed||entry.length||buffer)finish();
  if(out.length<2)throw Error('CSV 必须包含表头和至少一条业务记录');
  return out;
}

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function templateFile(fields,rows=[]){
  return csvEncode([fields.map(x=>x.label+' ['+x.key+']'),...rows.map(r=>fields.map(x=>r[x.key]??''))]);
}

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
function headerKeys(fields,row,issues){
  const aliases=new Map();
  for(const field of fields)for(const name of [field.key,field.label,field.label+' ['+field.key+']']){
    const key=normal(name);
    if(aliases.has(key)&&aliases.get(key)!==field.key)aliases.set(key,null);
    else aliases.set(key,field.key);
  }
  const seen=new Set();
  const keys=row.cells.map((label,i)=>{
    const k=aliases.get(normal(label));
    if(!k)issues.push({line:row.line,column:i+1,field:'表头',message:'未知或歧义列，请使用本项目模板'});
    else if(seen.has(k))issues.push({line:row.line,column:i+1,field:label,message:'同一字段有多列'});
    else seen.add(k);
    return k;
  });
  for(const f of fields)if(!seen.has(f.key))issues.push({line:row.line,field:f.label,message:'缺少列'});
  return keys;
}

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function inspectTable(fields,current,date,content,mode='merge'){
  if(!['merge','replace','append'].includes(mode))throw Error('请确认合并方式');
  const issues=[];
  const [header,...lines]=parseRows(content);
  const keys=headerKeys(fields,header,issues);
  if(issues.length)return {issues,changes:[],rows:[]};
  const existing=new Map();
  current.forEach((row,i)=>{
    const key=normal(row.id||'');
    if(!key||existing.has(key)){
      if(mode!=='replace')issues.push({line:'原表 '+(i+1),field:'编号',message:'编号为空或重复，不能合并'});
      return;
    }
    existing.set(key,{row,index:i});
  });
  const inputs=new Map(),changes=[],next=mode==='replace'?[]:current.map(item=>({...item}));
  for(const {line,cells} of lines){
    const skip=issues.length;
    if(cells.length!==keys.length){
      issues.push({line,field:'列数',message:'应为 '+keys.length+' 列，实际 '+cells.length+' 列'});
      continue;
    }
    const row={};
    for(const field of fields){
      const i=keys.indexOf(field.key);
      const raw=cells[i];
      try{
        if(/[\r\t\n]/.test(raw)||/^[=+@-]/.test(raw.trimStart()))throw Error('不接受公式、换行或带符号的值');
        row[field.key]=validateField(field,raw);
      }catch(e){
        issues.push({line,column:i+1,field:field.label,
          message:e.message+(field.type==='ENUM'?'；可选 '+field.options.join(' / '):'')});
      }
    }
    if(!row.id)continue;
    const key=normal(row.id);
    if(inputs.has(key))issues.push({line,field:'编号',message:'与文件第 '+inputs.get(key)+' 行重复'});
    else inputs.set(key,line);
    const old=existing.get(key);
    if(old&&mode==='append')issues.push({line,field:'编号',message:'与现有第 '+(old.index+1)+' 条冲突'});
    if(skip!==issues.length)continue;
    const compare=mode==='replace'&&existing.size!==current.length?null:old;
    const delta=fields.filter(f=>compare&&row[f.key]!==String(compare.row[f.key]??''))
        .map(f=>({label:f.label,previous:String(compare.row[f.key]??''),current:row[f.key]}));
    if(old&&mode==='merge')next[old.index]=row;
    else next.push(row);
    changes.push({line,id:row.id,kind:!compare?'新增':delta.length?'更新':'相同',delta,row});
  }
  if(mode==='replace')current.forEach((row,i)=>{
    if(existing.size===current.length&&inputs.has(normal(row.id)))return;
    changes.push({line:'原表 '+(i+1),id:row.id||'无编号',kind:'移出',delta:[],row});
  });
  if(!issues.length){
    try{buildPayload(fields,next,date)}
    catch(e){issues.push({line:'汇总',field:'合并后',message:e.message})}
  }
  return {issues,changes,rows:issues.length?[]:next};
}

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
export function rejectSheet(issues) {
  return csvEncode([['行号','列号','名称','校验原因'],
    ...issues.map(x=>[x.line,x.column||'',x.field,x.message])]);
}
