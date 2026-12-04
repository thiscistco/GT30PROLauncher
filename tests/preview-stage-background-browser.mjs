import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [320,390,768,1280]){
  const p=await b.newPage();await p.setViewport({width,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(pathToFileURL(resolve('preview/index.html')).href,{waitUntil:'load'});
  const state=()=>p.evaluate(()=>{let s=document.querySelector('.stage'),f=document.querySelector('#farmEditor'),wp=document.querySelector('#wallpaper'),superPage=document.querySelector('#superPage'),ruler=document.querySelector('.ruler'),rulerBox=document.querySelector('.ruler-box'),get=e=>{let x=getComputedStyle(e);return {bg:x.backgroundColor,border:x.borderTopColor,radius:x.borderTopLeftRadius,shadow:x.boxShadow,padding:x.paddingTop}};return {stage:get(s),farm:get(f),wallpaper:getComputedStyle(wp).backgroundImage,superBg:getComputedStyle(superPage).backgroundColor,ruler:ruler.getBoundingClientRect().width,screen:document.documentElement.clientWidth,scroll:document.documentElement.scrollWidth,scrollable:rulerBox.scrollWidth>=rulerBox.clientWidth}});
  let home=await state();assert.deepEqual(home.stage,home.farm);assert.match(home.wallpaper,/gt30pro-internals/);assert(Math.abs(home.ruler-100*96/25.4*1.516*.5)<.1);assert(home.scroll<=home.screen);assert(home.scrollable);
  await p.click('#tabSuper');let sup=await state();assert.deepEqual(sup.stage,home.stage);assert.equal(sup.superBg,'rgb(229, 229, 229)');assert.equal(sup.wallpaper,home.wallpaper);
  await p.click('#tabFarmEditor');let game=await state();assert.deepEqual(game.stage,game.farm);await p.click('#tabHome');
  await p.evaluate(()=>document.getElementById('farmEditor').dataset.theme='dark');let dark=await state();assert.deepEqual(dark.stage,dark.farm);assert.equal(dark.stage.bg,'rgb(25, 25, 25)');assert.equal(dark.wallpaper,home.wallpaper);
  await p.close();
 }
 console.log('Preview Homescreen/Super App panel matches Game, preserves wallpaper, calibrated ruler and responsive bounds');
}finally{await b.close();}
