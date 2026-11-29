import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;if(!m||!process.env.CHROME_BIN)throw Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const p=await browser.newPage();
 await p.evaluateOnNewDocument(()=>{const D=Date;window.fakeDate=new D(2020,0,1,15,15,30).valueOf();window.fakeElapsed=1000;window.Date=class extends D{constructor(...a){super(...(a.length?a:[window.fakeDate]))}static now(){return window.fakeDate}};Object.defineProperty(performance,'now',{value:()=>window.fakeElapsed});});
 for(const [w,h] of [[320,560],[320,720],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await p.setViewport({width:w,height:h});await p.goto(pathToFileURL(resolve('preview/index.html')).href);
  await p.evaluate(()=>{localStorage.setItem('clock_timer_presets',JSON.stringify([{id:'one',name:'Tes',seconds:125}]));localStorage.removeItem('clock_timer_selected');location.reload()});await p.waitForSelector('#clockLed');
  await p.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click()},theme);
  const state=()=>p.evaluate(()=>{const inner=document.querySelector('.clock-hud-inner'),dot=document.querySelector('.clock-hud-timer-inner-marker'),text=document.getElementById('clockHudText'),b=text.getBBox();return {inner:Number(inner.getAttribute('r')),dotY:Number(dot.getAttribute('cy')),dotRadius:Number(dot.getAttribute('r')),dotStyle:getComputedStyle(dot).display,transform:dot.parentElement.getAttribute('transform'),text:text.textContent,width:b.width,aria:document.getElementById('clockHud').getAttribute('aria-label'),outerDot:getComputedStyle(document.querySelector('.clock-hud-marker')).display,lines:[...document.querySelectorAll('.clock-hud-marker-line')].map(e=>getComputedStyle(e).display)}});
  let s=await state();assert.equal(s.dotStyle,'none');assert.equal(s.text,'15:15:30');
  await p.click('[data-clock-tab=timer]');s=await state();assert.equal(s.dotStyle,'none');assert(s.lines.every(x=>x!=='none'));assert(120-s.dotY+s.dotRadius<s.inner,'indicator entirely inside inner circle');
  await p.click('.timer-preset input[role=switch]');await p.click('#previewTimerStart');s=await state();assert.equal(s.text,'00:02:05');assert.notEqual(s.dotStyle,'none');const finish=s.transform;assert.match(s.aria,/^Timer /);
  await p.evaluate(()=>window.fakeDate+=4000);await p.waitForFunction(()=>document.getElementById('clockHudText').textContent==='00:02:01');s=await state();assert.equal(s.transform,finish);
  await p.click('#previewTimerStart');s=await state();assert.match(s.aria,/^Timer dijeda/);await p.evaluate(()=>window.fakeDate+=120000);await new Promise(r=>setTimeout(r,120));assert.equal((await state()).text,'00:02:01');
  await p.click('[data-clock-tab=world]');assert.equal((await state()).dotStyle,'none');await p.click('[data-clock-tab=timer]');assert.equal((await state()).text,'00:02:01');await p.click('#previewTimerStart');await p.evaluate(()=>window.fakeDate+=121000);await p.waitForFunction(()=>document.getElementById('clockHudText').textContent==='00:00:00');await p.click('#previewTimerCancel');await p.click('#previewAlarmDeleteConfirm');assert.match((await state()).aria,/^Jam /);
  await p.click('[data-clock-tab=stopwatch]');s=await state();assert.equal(s.text,'00:00:00.000');assert.equal(s.dotStyle,'none');assert.equal(s.outerDot,'none');assert.notEqual(await p.$eval('.clock-hud-stopwatch-marker',e=>getComputedStyle(e).display),'none');assert(s.lines.every(x=>x==='none'));assert(s.width<=134.5);
  await p.click('#previewStopwatchStart');await p.evaluate(()=>window.fakeElapsed+=1234);await p.waitForFunction(()=>document.getElementById('clockHudText').textContent==='00:00:01.234');await p.click('#previewLap');assert.equal(await p.$$('#previewLaps .stopwatch-lap').then(x=>x.length),1);
  await p.click('#previewStopwatchStart');await p.evaluate(()=>window.fakeElapsed+=5000);await new Promise(r=>setTimeout(r,100));s=await state();assert.equal(s.text,'00:00:01.234');assert.match(s.aria,/^Stopwatch dijeda/);
  await p.click('[data-clock-tab=world]');assert.match((await state()).aria,/^Jam /);await p.click('[data-clock-tab=stopwatch]');assert.equal((await state()).text,'00:00:01.234');
  await p.click('#previewStopwatchStart');await p.evaluate(()=>window.fakeElapsed+=123*3600000);await p.waitForFunction(()=>document.getElementById('clockHudText').textContent==='123:00:01.234');assert((await state()).width<=134.5,'long elapsed time stays in HUD');
  await p.click('#previewReset');await p.click('#previewAlarmDeleteConfirm');s=await state();assert.equal(s.text,'00:00:00.000');assert.equal(await p.$$('#previewLaps .stopwatch-lap').then(x=>x.length),0);
 }
 console.log('Timer inner marker and stopwatch HUD: countdown, pause, resume, completion, laps, reset, long hours and tab changes OK');
} finally {await browser.close()}
