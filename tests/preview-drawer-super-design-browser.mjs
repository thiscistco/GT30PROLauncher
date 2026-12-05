import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(actual,expected,tolerance=1.2)=>assert(Math.abs(actual-expected)<=tolerance,`${actual} != ${expected}`);
const base=process.env.PREVIEW_URL||'http://127.0.0.1:4182/';
try{
 for(const width of [240,320,390,720])for(const theme of ['light','dark'])for(const [size,scale] of [['small',.8],['medium',1],['large',1.1]]){
  const page=await browser.newPage();await page.setViewport({width,height:900});
  await page.goto(base+'super-app.html#'+theme+'-super-idle');
  await page.addStyleTag({url:base+'super-app-android.css'});
  await page.evaluate(size=>document.documentElement.dataset.buttonSize=size,size);
  await page.evaluate(()=>document.fonts.ready);
  async function state(){return page.evaluate(()=>{
   const field=document.querySelector('.search-field'),input=document.querySelector('#superSearchInput'),icon=document.querySelector('.search-icon'),rect=e=>e.getBoundingClientRect().toJSON(),css=e=>getComputedStyle(e);
   return {field:rect(field),input:rect(input),icon:rect(icon),bg:css(field).backgroundColor,shadow:css(field).boxShadow,radius:css(field).borderRadius,font:css(input).fontFamily,fontSize:parseFloat(css(input).fontSize),ink:css(input).color,visibility:css(input).visibility,placeholder:getComputedStyle(input,'::placeholder').color};
  });}
  const superState=await state();await page.evaluate(theme=>location.hash='#'+theme+'-drawer-idle',theme);const drawerState=await state();
  for(const key of ['bg','shadow','radius','font','fontSize','ink','placeholder'])assert.equal(drawerState[key],superState[key],key);
  for(const part of ['field','input','icon'])for(const key of ['left','top','width','height'])near(drawerState[part][key],superState[part][key],.02);
  assert.equal(superState.visibility,'visible');assert.equal(drawerState.visibility,'hidden','only native drawer editor should be accessible');
  const mm=96/25.4, control=15*mm, gap=8+mm, voice=76;
  const natural=54+3.73178185*width/100-control/2, cap=Math.max(0,(width-2-width*1.76879/100-1.05*(3*control+gap+voice))/2), anchor=Math.min(natural,cap);
  const group=3*control+gap;
  const left=Math.max(0,anchor+group*(1-scale)/2), right=Math.max(0,anchor+(voice-voice*scale)/2);
  const geom={left,right,newWidth:width-left-right,height:15*mm*scale,top:Math.round(width*9.3/70.66972)+Math.trunc((Math.round(15*mm)-Math.round(15*mm*scale))/2),padding:Math.round((6+5.7*scale+3)*mm)};
  near(drawerState.field.left,geom.left);near(width-(drawerState.field.left+drawerState.field.width),geom.right);near(drawerState.field.width,geom.newWidth);near(drawerState.field.height,geom.height);near(drawerState.field.top,geom.top,1.6);
  near(drawerState.input.left-drawerState.field.left,geom.padding);near(drawerState.fontSize,4.8*mm*scale,.05);
  await page.close();
 }
 console.log('Super and drawer share visible search artwork and geometry, native overlay aligns to the scaled page switch and voice button across sizes/themes/widths');
}finally{await browser.close();}
