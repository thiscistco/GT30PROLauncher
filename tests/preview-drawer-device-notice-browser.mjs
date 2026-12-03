import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try{for(const theme of ['light','dark']){
 const p=await b.newPage();await p.setViewport({width:390,height:800});await p.goto((process.env.PREVIEW_URL||'http://127.0.0.1:4182/')+'super-app.html#'+theme+'-drawer-idle');
 assert(await p.$eval('.drawer-preview-notice',e=>getComputedStyle(e).display!=='none' && /tidak dapat membaca aplikasi perangkat/i.test(e.textContent)));
 await p.evaluate(()=>location.hash='#light-super-idle');assert.equal(await p.$eval('.drawer-preview-notice',e=>getComputedStyle(e).display),'none');
 await p.evaluate(()=>location.hash='#light-drawer-idle');await p.addStyleTag({url:(process.env.PREVIEW_URL||'http://127.0.0.1:4182/')+'super-app-android.css'});
 assert.equal(await p.$eval('.drawer-preview-notice',e=>getComputedStyle(e).display),'none','native shell hides preview-only message');await p.close();
 }console.log('Browser preview discloses it cannot enumerate device apps; native shell hides notice');
}finally{await b.close()}
