const assert=require('node:assert/strict');require('../preview/voice-syllables.js');const api=globalThis.voiceSpeechSyllables;
for(const [text,syllables,vowels] of [
 ['pripun ndoro',['pri','pun',' ','ndo','ro'],['i','u',' ','o','o']],
 ['senang membantu!',['se','nang',' ','mem','ban','tu','!'],['e','a',' ','e','a','u',' ']],
 ['bangun sayang',['ba','ngun',' ','sa','yang'],['a','u',' ','a','a']],
 ['air rumah',['air',' ','ru','mah'],['a',' ','u','a']],['MÉJA 12',['MÉ','JA',' ','12'],['e','a',' ',' ']],['',[],[]]
]){let units=api.split(text),last=0;assert.deepEqual(units.map(u=>text.slice(u.start,u.end)),syllables);assert.deepEqual(units.map(u=>u.vowel),vowels);for(const u of units){assert.equal(u.start,last);last=u.end;}assert.equal(last,text.length);}
const c=new api.Cursor('pripun ndoro');const take=(v,p)=>assert.deepEqual(c.next(),{vowel:v,partial:p});
take('i',false);take('i',true);take('u',false);take('u',true);take(' ',false);
c.seek(0,6);take('i',false);take('i',true);take('u',false);take('u',true);take('u',false);take('u',false);
c.seek(7,12);take('o',false);take('o',true);take('o',false);take('o',true);take('o',false);
c.seek(12,12);assert.equal(c.next(),null);c.seek(1,0);take('i',false);take('i',true);take('u',false);
console.log('Preview syllable segmentation, rhythm, punctuation and TTS bounds match Android fixtures');
