import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try{
 const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'no-preference'}]);
 await p.evaluateOnNewDocument(()=>{window.micCalls=0;window.SpeechRecognition=class{constructor(){micCalls++}start(){}abort(){}}});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4183/');await p.$eval('#mouthSimulator',e=>e.open=true);
 await p.$eval('[data-mouth-pose="pitch"]',e=>e.click());assert.equal(await p.evaluate(()=>micCalls),0);
 async function wave(value){return p.evaluate(value=>{let s=document.querySelector('#mouthPitchExample');s.value=value;s.dispatchEvent(new Event('input',{bubbles:true}));let mouth=document.querySelector('#voiceReviewMouth'),inner=mouth.querySelector('.voice-mouth-inner');let animations=[mouth,inner].map(e=>e.getAnimations().find(a=>a.effect.getKeyframes()[0]?.clipPath?.startsWith('polygon(')));return animations.map(a=>({duration:a.effect.getTiming().duration,clip:a.effect.getKeyframes()[0].clipPath}));},value);}
 let low=await wave(0),high=await wave(100);assert.equal(low.length,2);assert.equal(low[0].duration,1100);assert.equal(high[0].duration,450);assert.notEqual(low[0].clip,high[0].clip);assert.equal(high[0].clip,high[1].clip);
 await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.$eval('#mouthPitchExample',e=>e.dispatchEvent(new Event('input',{bubbles:true})));
 assert.equal(await p.$eval('#voiceReviewMouth',e=>e.getAnimations().filter(a=>a.effect.getKeyframes()[0]?.clipPath?.startsWith('polygon(')).length),0);
 await p.$eval('[data-mouth-pose="stop"]',e=>e.click());assert(await p.$eval('#voiceReview',e=>e.hidden));
 console.log('Relative pitch simulation changes both frames and respects reduced motion without microphone');
}finally{await b.close()}
