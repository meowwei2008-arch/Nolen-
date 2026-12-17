const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const html = fs.readFileSync('index.html', 'utf8');
function section(a,b) { const start=html.indexOf(a);const end=html.indexOf(b,start);assert.ok(start>=0&&end>start);return html.slice(start,end); }
const serialize = section('function serializeBackup(state)', '/* 複習模式');
const parse = section('function parseBackupForRestore(text)', '/* ─── 第四階段');
const download = section('async function downloadFile(', 'function openCopyDialog');
const exportCode = section('async function exportJSON()', '/* ─── v1.6：');
const messages=[];const btn={disabled:false};let resolveNative, rejectNative;
let context=vm.createContext({Blob, Date, JSON, validateState:()=>true, migrateState:x=>x, unitPercent:()=>0,
  state:{units:[],words:{},examples:[],reviewHistory:[],settings:{}},
  window:{Capacitor:{isNativePlatform:()=>true},VocabNative:{saveFile:()=>new Promise((a,b)=>{resolveNative=a;rejectNative=b;})}},
  $:()=>btn,message:(...args)=>messages.push(args)});
vm.runInContext(serialize+parse+download+exportCode,context);
(async()=>{
  const state={units:[],words:{},examples:[],reviewHistory:[],settings:{voice:'en-US'}};
  for(let k=0;k<10000;k++) state.words[k]={en:'word'+k,zh:'繁體中文😀',bookmarked:k%2===0,forgetCount:k%5};
  const saved=context.serializeBackup(state);
  assert.deepEqual(JSON.parse(JSON.stringify(context.parseBackupForRestore(saved))),state);
  assert.throws(()=>context.serializeBackup({...state,large:'漢'.repeat(7*1024*1024)}),/20 MiB/);
  const pending=context.exportJSON();assert.equal(btn.disabled,true);assert.equal(messages.length,0);
  await context.exportJSON();assert.equal(messages.length,0);
  resolveNative({saved:true,path:'Download/Nolen/test.json'});await pending;assert.match(messages.pop()[0],/備份已儲存/);assert.equal(btn.disabled,false);
  const fail=context.exportJSON();rejectNative(new Error('write failed'));await fail;assert.match(messages.pop()[0],/備份失敗/);assert.equal(btn.disabled,false);
  const cancel=context.exportJSON();resolveNative({saved:false});await cancel;assert.match(messages.pop()[0],/已取消/);
  delete context.window.VocabNative;await context.exportJSON();assert.match(messages.pop()[0],/插件未載入/);
  console.log('PASS: UTF-8 roundtrip, export size limit, pending/double-click, native success/failure/cancel/missing plugin (mocked native)');
})().catch(e=>{console.error(e);process.exitCode=1});
