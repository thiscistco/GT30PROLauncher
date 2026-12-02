import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [320,390,768]) {
  const page=await browser.newPage();await page.setViewport({width,height:950});const errors=[];page.on('pageerror',e=>errors.push(e.message));
  await page.goto(process.env.PREVIEW_URL || 'http://127.0.0.1:4173/',{waitUntil:'load'});
  await page.evaluate(()=>{localStorage.setItem('gt30-calendar-events-v1','retain-this');localStorage.setItem('gt30_super_example_v1','retain-this');});
  await page.click('#tabSuper');const f=await (await page.$('#superSharedFrame')).contentFrame();
  assert(!(await f.$eval('.super-header',e=>e.hidden)));assert.equal(await f.$eval('#superSearchInput',e=>e.getClientRects().length),1);
  assert.equal(await page.$eval('#superGrid',e=>e.getClientRects().length),0);assert.equal(await page.$eval('#superDock',e=>getComputedStyle(e).display),'none');
  await page.keyboard.press('Escape');await page.waitForFunction(()=>document.querySelector('#superPage').hidden);
  assert.deepEqual(await page.evaluate(()=>[localStorage.getItem('gt30-calendar-events-v1'),localStorage.getItem('gt30_super_example_v1')]),['retain-this','retain-this']);
  await page.$eval('#clockLed',e=>e.scrollIntoView({block:'center'}));await page.click('#clockLed');assert(!(await page.$eval('#clockPage',e=>e.hidden)));
  await page.keyboard.press('Escape');assert.deepEqual(errors,[]);await page.close();
 }
 console.log('Super App search and switch: hidden previous UI, saved data and other modules preserved');
} finally {await browser.close();}
