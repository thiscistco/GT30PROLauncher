import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for (const theme of ['light','dark']) {
  const p=await b.newPage();await p.setViewport({width:1000,height:1000});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  await p.evaluate(()=>{localStorage.removeItem('gt30-shared-button-size');document.querySelector('#tabSuper').click();});
  const f=await(await p.$('#superSharedFrame')).contentFrame();await f.evaluate(()=>document.querySelector('#openSettings').click());
  await p.waitForFunction(()=>!document.querySelector('#previewSettings').hidden);
  await p.evaluate(t=>{document.querySelector('#systemPanelPreview').dataset.settingsTheme=t},theme);
  assert.equal(await p.$eval('#settingsButtonSize',el=>getComputedStyle(el).display),'none');
  for (const selector of ['#systemPanelBack','[data-size="small"]','#settingsTriggerSave']) {
   const shadow=await p.$eval(selector,el=>getComputedStyle(el).boxShadow);
   assert(shadow && shadow!=='none' && !shadow.includes('inset'),`${theme} raised shadow missing: ${selector}: ${shadow}`);
   const alphas=[...shadow.matchAll(/rgba\([^)]*,\s*([\d.]+)\)/g)].map(x=>Number(x[1]));
   assert(alphas.some(a=>a>=.5),`${theme} raised shadow contrast too low: ${selector}: ${shadow}`);
  }
  const cdp=await p.createCDPSession();await cdp.send('DOM.enable');await cdp.send('CSS.enable');
  const doc=await cdp.send('DOM.getDocument');
  for(const selector of ['#systemPanelBack','#settingsTriggerSave']) {
   const {nodeId}=await cdp.send('DOM.querySelector',{nodeId:doc.root.nodeId,selector});
   await cdp.send('CSS.forcePseudoState',{nodeId,forcedPseudoClasses:['active']});
   assert((await p.$eval(selector,el=>getComputedStyle(el).boxShadow)).includes('inset'),`${theme} ${selector} pressed should be inset`);
   await cdp.send('CSS.forcePseudoState',{nodeId,forcedPseudoClasses:[]});
  }
  for (const size of ['small','medium','large']) {
   await p.$eval(`[data-size="${size}"]`,el=>el.click());
   const info=await p.$eval(`[data-size="${size}"]`,el=>({pressed:el.getAttribute('aria-pressed'),label:el.getAttribute('aria-label'),shadow:getComputedStyle(el).boxShadow,color:getComputedStyle(el).color,bg:getComputedStyle(el).backgroundColor,other:[...el.parentElement.querySelectorAll('button')].filter(x=>x!==el).map(x=>x.getAttribute('aria-pressed'))}));
   assert.equal(info.pressed,'true');assert(info.label);assert(info.shadow.includes('inset'));assert(info.other.every(x=>x==='false'));assert.notEqual(info.bg,'rgb(159, 61, 18)');assert.notEqual(info.color,'rgb(255, 255, 255)');
   assert.equal(await p.$eval('#settingsButtonSize',el=>el.value),size);
  }
  await p.reload({waitUntil:'load'});assert.equal(await p.$eval('[data-size="large"]',el=>el.getAttribute('aria-pressed')),'true');
  await p.close();
 }
 console.log('Settings icon controls: accessible names, neutral inset selection, synchronization and persistence in both themes OK');
} finally {await b.close();}
