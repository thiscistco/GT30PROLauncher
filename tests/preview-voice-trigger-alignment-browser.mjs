import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 for(const theme of ['light','dark'])for(const width of [700,1100]) {
  const p=await browser.newPage();await p.setViewport({width,height:950});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
  await p.evaluate(theme=>{document.querySelector('#superPage').dataset.theme=theme;document.querySelector('#tabSuper').click()},theme);
  const frame=await(await p.$('#superSharedFrame')).contentFrame();await frame.evaluate(()=>document.querySelector('#openSettings').click());
  await p.waitForFunction(()=>!document.querySelector('#previewSettings').hidden);await p.$eval('#settingsTriggerOpen',e=>e.click());
  const rows=await p.evaluate(()=>[...document.querySelectorAll('.settings-trigger-row')].map(row=>{const label=row.querySelector('span').getBoundingClientRect(),input=row.querySelector('input').getBoundingClientRect();return {label:label.toJSON(),input:input.toJSON(),target:row.htmlFor};}));
  assert.equal(rows.length,3);assert.deepEqual(rows.map(x=>x.target),['settingsTriggerCommand','settingsTriggerTyping','settingsTriggerChat']);
  for(const r of rows) {assert(Math.abs(r.input.left-rows[0].input.left)<.2,JSON.stringify(rows));assert(Math.abs(r.input.width-rows[0].input.width)<.2,JSON.stringify(rows));assert(r.input.width>40);assert(r.label.bottom<=r.input.top+.2);}
  await p.close();
 }
 console.log('Trigger labels align and fields have identical widths across themes and viewports');
} finally {await browser.close();}
