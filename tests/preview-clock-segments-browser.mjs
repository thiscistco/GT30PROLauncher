import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const modulePath=process.env.PUPPETEER_MODULE;if(!modulePath||!process.env.CHROME_BIN)throw Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(modulePath.startsWith('/')?pathToFileURL(modulePath).href:modulePath);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();
 await page.evaluateOnNewDocument(()=>{const RealDate=Date;window.__clockFake=new RealDate(2020,0,1,15,15,30).valueOf();window.Date=class extends RealDate {constructor(...args){super(...(args.length?args:[window.__clockFake]));}static now(){return window.__clockFake;}};});
 for(const [width,height] of [[320,560],[320,720],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await page.setViewport({width,height});await page.goto(pathToFileURL(resolve('preview/index.html')).href);
  await page.evaluate(()=>{localStorage.setItem('clock_timer_presets',JSON.stringify([{id:'timer-1',name:'Uji',seconds:3723}]));localStorage.removeItem('clock_timer_selected');location.reload();});await page.waitForSelector('#clockLed');
  await page.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click();},theme);
  const probe=()=>page.evaluate(()=>{const dot=document.querySelector('.clock-hud-marker'),face=document.querySelector('.clock-hud-face'),inner=document.querySelector('.clock-hud-inner');return {dot:getComputedStyle(dot).display,face:Number(face.getAttribute('r')),inner:Number(inner.getAttribute('r')),cy:Number(face.getAttribute('cy')),aria:document.getElementById('clockHud').getAttribute('aria-label'),lines:['hour','minute','second'].map((name)=>{let e=document.querySelector('.clock-hud-'+name+'-marker');return {display:getComputedStyle(e).display,stroke:Number(getComputedStyle(e).strokeWidth.replace('px','')),start:Number(e.getAttribute('y1')),end:Number(e.getAttribute('y2')),transform:e.parentNode.getAttribute('transform')};})};});
  const check=async(h,m,s)=>{const p=await probe(),l=p.lines;assert.equal(p.dot,'none');assert(l.every(x=>x.display!=='none'));assert(l[0].stroke===l[1].stroke && l[1].stroke===l[2].stroke);assert(Math.abs((p.cy-l[0].start)-p.inner)<.001 && Math.abs((p.cy-l[2].end)-p.face)<.001);assert(Math.abs(l[0].end-l[1].start)<.001 && Math.abs(l[1].end-l[2].start)<.001);const angles=[((h%12)+m/60+s/3600)*30,(m+s/60)*6,s*6];for(let i=0;i<3;i++){const n=Number(l[i].transform.match(/^rotate\(([^ ]+)/)[1]);assert(Math.abs(n-angles[i])<.0001,JSON.stringify({angles,p}));}return p;};
  await check(15,15,30);await page.click('[data-clock-tab=alarm]');await check(15,15,30);await page.click('[data-clock-tab=timer]');await check(15,15,30);
  await page.click('.timer-preset input[role=switch]');await page.click('#previewTimerStart');await check(1,2,3);
  await page.evaluate(()=>window.__clockFake+=4000);await page.waitForFunction(()=>document.getElementById('clockHudText').textContent==='01:01:59',{timeout:3000});await check(1,1,59);
  await page.click('#previewTimerStart');let frozen=await check(1,1,59);assert.match(frozen.aria,/^Timer dijeda /);await page.evaluate(()=>window.__clockFake+=30000);await new Promise(r=>setTimeout(r,100));await check(1,1,59);
  await page.click('[data-clock-tab=world]');await check(15,16,4);await page.click('[data-clock-tab=timer]');await check(1,1,59);await page.click('#previewTimerCancel');await page.click('#previewAlarmDeleteConfirm');await check(15,16,4);
  await page.click('[data-clock-tab=stopwatch]');let p=await probe();assert.equal(p.dot,'none');assert(p.lines.every(x=>x.display==='none'));assert.notEqual(await page.$eval('.clock-hud-stopwatch-marker',e=>getComputedStyle(e).display),'none');await page.click('[data-clock-tab=world]');await check(15,16,4);
 }
 console.log('HUD world/alarm/timer: equal-width radial segments, proportional angles, countdown and pause; stopwatch line');
} finally {await browser.close();}
