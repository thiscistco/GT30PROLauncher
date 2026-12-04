/* Mirrors VoiceSpeechSyllables.java. UTF-16 offsets match browser TTS boundaries. */
(function(root){
  'use strict';
  function vowel(c){c=(c||'').toLowerCase();if(/[aáàâ]/.test(c)&&c)return 'a';if(/[eéèê]/.test(c)&&c)return 'e';if(/[iíì]/.test(c)&&c)return 'i';if(/[oóò]/.test(c)&&c)return 'o';if(/[uúù]/.test(c)&&c)return 'u';return '';}
  function letter(c){return !!c && /[\p{L}\p{Nd}]/u.test(c);}
  function split(text){
    text=text||'';var out=[],pos=0,n=text.length;
    while(pos<n){
      var start=pos,word=letter(text[pos]);while(pos<n && letter(text[pos])===word)pos++;
      if(!word){out.push({start:start,end:pos,vowel:' '});continue;}
      var unitStart=start,at=start,nucleus='';
      while(at<pos){
        if(!vowel(text[at])){at++;continue;}
        var vowelStart=at,v=vowel(text[at++]);
        if(nucleus){
          var gapStart=unitStart;while(gapStart<vowelStart && !vowel(text[gapStart]))gapStart++;
          while(gapStart<vowelStart && vowel(text[gapStart]))gapStart++;
          var cut=vowelStart;
          if(gapStart<vowelStart){cut=vowelStart-1;if(vowelStart-gapStart>=2 && ['ng','ny','sy','kh'].includes(text.slice(vowelStart-2,vowelStart).toLowerCase()))cut=vowelStart-2;}
          out.push({start:unitStart,end:cut,vowel:nucleus});unitStart=cut;
        }
        nucleus=v;while(at<pos){var next=vowel(text[at]);if(!next)break;if(next===v || (v==='a' && (next==='i'||next==='u')) || (v==='o' && next==='i'))at++;else break;}
      }
      out.push({start:unitStart,end:pos,vowel:nucleus||' '});
    }
    return out;
  }
  function Cursor(text){this.units=split(text);this.index=0;this.phase=0;this.limit=this.units.length-1;this.bounded=false;this.hold=false;}
  Cursor.prototype.seek=function(start,end){
    this.index=0;while(this.index<this.units.length && this.units[this.index].end<=Math.max(0,start))this.index++;
    this.phase=0;this.hold=false;this.bounded=Number.isFinite(end) && end>start && this.index<this.units.length;this.limit=this.units.length-1;
    if(this.bounded){this.limit=this.index;while(this.limit+1<this.units.length && this.units[this.limit+1].start<end)this.limit++;}
  };
  Cursor.prototype.next=function(){
    if(this.index>=this.units.length)return null;
    var u=this.units[this.index];if(this.hold)return {vowel:u.vowel,partial:false};
    var partial=this.phase===1;this.phase=1-this.phase;
    if(partial){if(this.bounded && this.index>=this.limit)this.hold=true;else this.index++;}
    return {vowel:u.vowel,partial:partial};
  };
  root.voiceSpeechSyllables={split:split,Cursor:Cursor};
})(typeof window==='undefined'?globalThis:window);
