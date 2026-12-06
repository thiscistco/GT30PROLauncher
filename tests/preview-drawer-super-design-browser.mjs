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
  assert.equal(superState.visibility,'hidden','native super editor overlays the shell field');assert.equal(drawerState.visibility,'hidden','native drawer editor overlays the shell field');
  const mm=96/25.4;
  const geom={left:5*mm,right:5*mm,newWidth:width-10*mm,height:15*mm*scale,top:0.13159809*width+(15*mm-15*mm*scale)/2,padding:(9+5.7*scale)*mm};
  near(drawerState.field.left,geom.left);near(width-(drawerState.field.left+drawerState.field.width),geom.right);near(drawerState.field.width,geom.newWidth);near(drawerState.field.height,geom.height);near(drawerState.field.top,geom.top,1.2);
  near(drawerState.input.left-drawerState.field.left,geom.padding);near(drawerState.fontSize,4.8*mm*scale,.05);
  await page.close();
 }
 console.log('Super and drawer share search artwork at fixed 5mm margins and scaled control height, font and padding across sizes/themes/widths');
}finally{await browser.close();}
