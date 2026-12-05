/* Browser-only speech preview. Recognition may use a browser-provided service. */
(function () {
  'use strict';
  var home=document.getElementById('homeVoice'), fab=document.getElementById('appVoiceFab');
  var panel=document.getElementById('voiceReview'), box=document.getElementById('voiceTranscript');
  var status=document.getElementById('voicePreviewStatus'), screen=document.querySelector('.screen');
  if(!home || !fab || !panel || !box || !status || !screen) return;
  var mainScreen=screen, farmScreen=document.getElementById('farmPhoneScreen');
  var active=false, control=null, textAnimation=null, bodyAnimation=null, panelAnimation=null, liftAnimation=null, yesAnimation=null, noAnimation=null, frameAnimation=null, faceAnimation=null, recognition=null, listening=false, finalText='', partialText='', session=0, sharedOpen=false;
  var yes=document.getElementById('voiceApprove'), no=document.getElementById('voiceCancel'), frame=document.getElementById('voiceReviewFrame'), face=document.getElementById('voiceReviewFace'), mouth=document.getElementById('voiceReviewMouth'), textMouth=document.getElementById('voiceReviewTextMouth');
  if(!frame || !face || !mouth || !textMouth)return;
  var outside=document.getElementById('voiceOutsideCancel');
  var liftY=0,stageY=0;
  var closedTransforms=['translate(0px, 0px)','translate(0px, 0px)'],closedFrame={},openFrame={};
  function motionAllowed(){return !!(window.matchMedia && !window.matchMedia('(prefers-reduced-motion: reduce)').matches && box.animate);}
  function cancel(a){if(a)a.cancel();}
  var mouthMetrics=null;
  var inner=mouth.querySelector('.voice-mouth-inner');
  var outputSetting=document.getElementById('settingsVoiceOutput'),outputKey='gt30-voice-output', speaking=false,greetingShown=false,replyMode=false,utterance=null,speechTimer=null,poseTimer=null,greetingTimer=null,speechGeneration=0;
  var speechPose=null,simulation=false,simPose=null,simTimer=null,simAnimation=null;
  // Stylized letter groups, mirrored in VoiceMouthPose; spelling is not phonetic alignment.
  function poseFor(c){c=(c||' ').toLowerCase();return c==='o'?[.34,.80,1]:/[uq]/.test(c)?[.26,.60,.75]:/[mbp]/.test(c)?[.68,.32,-1]:/[wr]/.test(c)?[.34,.64,.90]:c==='a'?[.70,1]:/[ei]/.test(c)?[.78,.32]:/[fv]/.test(c)?[.68,.20]:/[ln]/.test(c)?[.68,.52]:/[tsdz]/.test(c)?[.70,.28]:/[cjx]/.test(c)?[.66,.38]:/[gkh]/.test(c)?[.62,.56]:c==='y'?[.72,.36]:/[\s.,!?]/.test(c)?[.68,.32,-1]:[.68,.30];}
  function syllablePose(step){
    if(!step)return poseFor(' ');var shape=poseFor(step.vowel);
    return step.partial && step.vowel!==' '?[shape[0],shape[1]*.65,shape[2]]:shape;
  }
  var yawnPoses=[null,poseFor('u'),poseFor('o'),[1,1],[1,1],poseFor('o'),poseFor('u'),null];
  var yawnOffsets=[0,.10,.25,.42,.60,.75,.90,1];
  function mouthGroup(width,height,gap,shape,full,center,start){
    if(!full && shape[2]===-1)return idleGroup(width,height,gap,center,start);
    var aw=Math.max(0,width-2*gap),ah=Math.max(0,height-2*gap),iw=aw*shape[0],ih=ah*shape[1];
    if(shape[2]){ih=Math.min(ih,aw/shape[2]);iw=ih*shape[2];}
    var w=full?width:iw+2*gap,h=full?height:ih+2*gap;
    return {left:center-w/2-start,width:w,height:h};
  }
  function idleGroup(width,height,gap,center,start){
    var w=Math.min(width,width*.68+2*gap),h=Math.min(height,height*.32+2*gap);
    return {left:center-w/2-start,width:w,height:h};
  }
  var idleTimer=null,idleAnimation=null,eyeAnimations=[],idleAllowed=false,userSpeaking=false,pointers=new Set();
  function canIdle(){return active && panel.classList.contains('text-surface-open') && !speaking && !greetingShown && !simulation && !userSpeaking && !pointers.size && motionAllowed() && !document.hidden;}
  function stopEyeAnimations(){eyeAnimations.forEach(function(a){a.cancel();});eyeAnimations=[];panel.classList.remove('yawn-eyes');}
  function cancelIdleCycle(){clearTimeout(idleTimer);idleTimer=null;if(idleAnimation){idleAnimation.cancel();idleAnimation=null;}mouth.classList.remove('is-idle-yawning');stopEyeAnimations();}
  function blinkThree(){
    if(!motionAllowed())return;stopEyeAnimations();panel.classList.add('yawn-eyes');
    var frames=[1,.12,1,.12,1,.12,1].map(function(v){return {transform:'scaleY('+v+')'};});
    eyeAnimations=[no,yes].map(function(e){return e.querySelector('span').animate(frames,{duration:720,easing:'linear'});});
    var last=eyeAnimations[eyeAnimations.length-1];last.onfinish=function(){if(eyeAnimations.includes(last))stopEyeAnimations();};
  }
  function yawnFrames(){return yawnOffsets.map(function(offset,i){return {offset:offset,left:mouth.style.getPropertyValue('--voice-yawn-'+i+'-left'),width:mouth.style.getPropertyValue('--voice-yawn-'+i+'-width'),height:mouth.style.getPropertyValue('--voice-yawn-'+i+'-height')};});}
  function armIdle(delay){
    if(!canIdle())return;
    idleTimer=setTimeout(function(){
      idleTimer=null;if(!canIdle())return;stopEyeAnimations();stopExpressionMotion();panel.classList.add('yawn-eyes');mouth.classList.add('is-idle-yawning');
      var current=mouth.animate(yawnFrames(),{duration:1800,easing:'linear'});idleAnimation=current;
      current.onfinish=function(){if(idleAnimation!==current)return;idleAnimation=null;mouth.classList.remove('is-idle-yawning');current.cancel();
        if(canIdle()){blinkThree();armIdle(8200);}else stopEyeAnimations();};
    },delay);
  }
  function syncIdle(){var allowed=canIdle();if(allowed===idleAllowed)return;idleAllowed=allowed;cancelIdleCycle();if(allowed)armIdle(10000);}
  function resetIdle(){cancelIdleCycle();idleAllowed=canIdle();if(idleAllowed)armIdle(10000);}
  document.addEventListener('pointerdown',function(e){if(!active)return;pointers.add(e.pointerId);resetIdle();},true);
  function releasePointer(e){if(!pointers.delete(e.pointerId))return;resetIdle();}
  document.addEventListener('pointerup',releasePointer,true);document.addEventListener('pointercancel',releasePointer,true);
  document.addEventListener('keydown',function(){if(active)resetIdle();},true);
  var expression='neutral';
  function expressionForReply(value){
    var text=(value||'').toLowerCase();
    if(/(?:^|[^\p{L}\p{N}])(?:tidak|tak|bukan|jangan|kurang|belum|not|never)(?:$|[^\p{L}\p{N}])/u.test(text))return 'neutral';
    var matches=[];
    if(/(?:^|[^\p{L}\p{N}])(?:sedih|berduka|duka|kehilangan|meninggal|sorrow|sad)(?:$|[^\p{L}\p{N}])/u.test(text))matches.push('sad');
    if(/(?:^|[^\p{L}\p{N}])(?:marah|kesal|geram|angry)(?:$|[^\p{L}\p{N}])/u.test(text))matches.push('angry');
    if(/(?:^|[^\p{L}\p{N}])(?:sayang|cinta|kasih sayang|love)(?:$|[^\p{L}\p{N}])/u.test(text))matches.push('love');
    if(/(?:^|[^\p{L}\p{N}])(?:terkejut|kaget|mengejutkan|wow|surprised)(?:$|[^\p{L}\p{N}])/u.test(text))matches.push('surprised');
    if(/(?:^|[^\p{L}\p{N}])(?:senang|gembira|bahagia|selamat|hore|asyik|happy)(?:$|[^\p{L}\p{N}])/u.test(text))matches.push('happy');
    if(/(?:^|[^\p{L}\p{N}])(?:bingung|kebingungan|confused)(?:$|[^\p{L}\p{N}])/u.test(text))matches.push('confused');
    if(/(?:^|[^\p{L}\p{N}])(?:heran|penasaran|wonder)(?:$|[^\p{L}\p{N}])/u.test(text))matches.push('wonder');
    if(/(?:^|[^\p{L}\p{N}])(?:takut|ketakutan|khawatir|fear|afraid)(?:$|[^\p{L}\p{N}])/u.test(text))matches.push('fear');
    if(/(?:^|[^\p{L}\p{N}])(?:tertawa|tawa|terbahak|terbahak-bahak|haha|hehe|laugh|laughing)(?:$|[^\p{L}\p{N}])/u.test(text))matches.push('laugh');
    if(/(?:^|[^\p{L}\p{N}])(?:bersalah|menyesal|penyesalan|guilty|remorse)(?:$|[^\p{L}\p{N}])/u.test(text))matches.push('guilt');
    if(matches.includes('laugh'))matches=matches.filter(function(item){return item!=='happy';});
    return matches.length===1?matches[0]:'neutral';
  }
  var expressionAnimations=[],pendingExpression=null;
  function stopExpressionMotion(){expressionAnimations.forEach(function(a){a.cancel();});expressionAnimations=[];pendingExpression=null;}
  function playExpressionMotion(){
    if(!pendingExpression || !active || !panel.classList.contains('text-surface-open') || !motionAllowed())return;
    var kind=pendingExpression;pendingExpression=null;
    expressionAnimations=[no,yes].map(function(eye,index){
      function transform(p){
        if(kind==='confused')return 'rotate('+((index?10:-10)*p)+'deg) scaleX('+(1-.15*p)+')';
        if(kind==='wonder')return 'scale('+(1+.12*p)+')';
        return 'scale('+(1+.08*p)+','+(1-.18*p)+')';
      }
      return eye.querySelector('span').animate([0,1,0,1,0].map(function(p){return {transform:transform(p)};}),{duration:1200,easing:'linear'});
    });
    var last=expressionAnimations[1];last.onfinish=function(){if(expressionAnimations.includes(last))stopExpressionMotion();};
  }
  var expressionMotionPreference=window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)');
  if(expressionMotionPreference && expressionMotionPreference.addEventListener)expressionMotionPreference.addEventListener('change',function(e){if(e.matches)stopExpressionMotion();});
  function setExpression(value){
    expression=value;var shown=greetingShown?'neutral':expression;
    if(panel.dataset.expression!==shown){stopExpressionMotion();if(['confused','wonder','fear'].includes(shown))pendingExpression=shown;}
    panel.dataset.expression=shown;mouth.dataset.expression=shown;playExpressionMotion();
  }
  var pitchAnimations=[];
  function stopSimulation(){pitchAnimations.forEach(function(a){a.cancel();});pitchAnimations=[];stopEyeAnimations();clearInterval(simTimer);simTimer=null;if(simAnimation){simAnimation.cancel();simAnimation=null;}simPose=null;simulation=false;mouth.classList.remove('is-simulating');document.querySelectorAll('[data-face-expression]').forEach(function(b){b.setAttribute('aria-pressed','false');});document.querySelectorAll('[data-mouth-pose]').forEach(function(b){b.setAttribute('aria-pressed','false');});}
  try {outputSetting.checked=localStorage.getItem(outputKey)!=='off';}catch(ignored){}
  outputSetting.addEventListener('change',function(){try{localStorage.setItem(outputKey,outputSetting.checked?'on':'off');}catch(ignored){}});
  function clearGreeting(){greetingShown=false;setExpression(expression);clearTimeout(greetingTimer);mouth.classList.remove('is-greeting');resizeText();}
  function showGreeting(){greetingShown=true;setExpression(expression);mouth.classList.add('is-greeting');resizeText();clearTimeout(greetingTimer);greetingTimer=setTimeout(clearGreeting,2500);}
  function stopSpeech(){speechGeneration++;clearTimeout(speechTimer);clearInterval(poseTimer);speechTimer=poseTimer=null;
    if(utterance && window.speechSynthesis)window.speechSynthesis.cancel();utterance=null;speaking=false;speechPose=null;mouth.classList.remove('is-speaking');if(active)resizeText();}
  function speak(text,done){
    stopSpeech();var voice=window.speechSynthesis && speechSynthesis.getVoices().find(function(v){return /^(id|in)(-|$)/i.test(v.lang) && v.localService;});
    if(!outputSetting.checked || !voice || !window.SpeechSynthesisUtterance){done(false);return;}
    var id=++speechGeneration,cursor=new window.voiceSpeechSyllables.Cursor(text),completed=false;utterance=new SpeechSynthesisUtterance(text);utterance.voice=voice;utterance.lang=voice.lang;
    function finish(success){if(completed || id!==speechGeneration)return;completed=true;stopSpeech();done(success);}
    utterance.onstart=function(){if(id!==speechGeneration)return;speaking=true;mouth.classList.add('is-speaking');syncIdle();
      if(motionAllowed())poseTimer=setInterval(function(){if(id!==speechGeneration)return;speechPose=syllablePose(cursor.next());resizeText();},100);
    };
    utterance.onboundary=function(e){if(id!==speechGeneration || !Number.isFinite(e.charIndex))return;cursor.seek(e.charIndex,Number.isFinite(e.charLength)?e.charIndex+e.charLength:0);if(motionAllowed()){speechPose=syllablePose(cursor.next());resizeText();}};utterance.onend=function(){finish(true);};utterance.onerror=function(){finish(false);};
    speechTimer=setTimeout(function(){finish(false);},60000);try{speechSynthesis.speak(utterance);}catch(e){finish(false);}
  }
  document.addEventListener('visibilitychange',function(){if(document.hidden && active)close(false,'Suara dihentikan saat preview tidak terlihat.');});
  var approvalTimer=null;
  function clearApproval(){clearTimeout(approvalTimer);approvalTimer=null;}
  function scheduleApproval(){clearApproval();if(!active || replyMode || !finalText.trim() || partialText)return;status.textContent='Otomatis dalam 5 detik; ucapkan setuju atau batal, atau tekan tombol. Hanya simulasi preview.';approvalTimer=setTimeout(function(){approvalTimer=null;if(active && !partialText)approve();},5000);}
  function resizeText(){
    if(mouthMetrics){
      var m=mouthMetrics;
      box.dataset.content=replyMode?'reply':'input';
      var width=m.width,height=m.height;
      var gap=Math.max(0,Math.min(screen.clientWidth*2.5/70.66972,Math.min(width,height)/3));
      var hasText=!!box.value.trim();
      var full=greetingShown || (hasText && !simPose && !speechPose);
      var shape=simPose || speechPose;
      var group=shape?mouthGroup(width,height,gap,shape,false,m.center,m.start):(full?mouthGroup(width,height,gap,poseFor('m'),true,m.center,m.start):idleGroup(width,height,gap,m.center,m.start));
      gap=Math.min(gap,group.width/2,group.height/2);
      mouth.style.left=group.left+'px';mouth.style.top=(m.baseTop-m.bodyTop)+'px';mouth.style.width=group.width+'px';mouth.style.height=group.height+'px';
      mouth.style.setProperty('--mouth-inset',gap+'px');
      // Expression curves are suppressed while the letter pose is speaking.
      var curved=!greetingShown && !speaking && !simPose && ['happy','love','sad','angry','confused','fear','laugh','guilt'].includes(expression);
      // Expression simulation uses a fixed sizing pose but still displays the curve.
      if(simulation && !speaking && !['neutral','surprised','wonder'].includes(expression) && !greetingShown)curved=true;
      mouth.dataset.curve=curved?(expression==='confused'?'zigzag':['sad','angry','fear','guilt'].includes(expression)?'frown':'smile'):'none';
      yawnPoses.forEach(function(pose,i){
        var g=pose?mouthGroup(width,height,gap,pose,false,m.center,m.start):(full?mouthGroup(width,height,gap,poseFor('m'),true,m.center,m.start):idleGroup(width,height,gap,m.center,m.start));
        mouth.style.setProperty('--voice-yawn-'+i+'-left',g.left+'px');
        mouth.style.setProperty('--voice-yawn-'+i+'-width',g.width+'px');
        mouth.style.setProperty('--voice-yawn-'+i+'-height',g.height+'px');
      });
      textMouth.hidden=!hasText;
      if(hasText){
        textMouth.style.left=m.bodyLeft+'px';textMouth.style.top=m.bodyTop+'px';textMouth.style.width=m.bodyWidth+'px';textMouth.style.height=m.bodyHeight+'px';
        textMouth.style.setProperty('--mouth-inset',m.lip+'px');
      }
      box.style.paddingTop=hasText?m.topPadding+'px':'0px';box.style.paddingBottom=hasText?m.bottomPadding+'px':'0px';
      box.style.paddingLeft=hasText?m.sidePadding+'px':'0px';box.style.paddingRight=hasText?m.sidePadding+'px':'0px';
    }
    box.style.overflowY=box.scrollHeight>box.clientHeight?'auto':'hidden';syncIdle();
  }
  function position(){
    if(!active || !control)return;
    var s=screen.getBoundingClientRect(),f=control.getBoundingClientRect(),scale=screen.offsetWidth?s.width/screen.offsetWidth:1;if(!scale)scale=1;
    var x=(f.left-s.left)/scale,y=(f.top-s.top)/scale,anchorSize=f.width/scale,w=screen.clientWidth,h=screen.clientHeight;
    var desired=parseFloat(getComputedStyle(fab).width)||76,gap=4*desired/76;
    var margin=w*(2.5/70.66972),controlMargin=w*(5/70.66972),textWidth=w-2*margin,start=margin;
    // Green takes the voice button's exact place; red is derived from it.
    var size=Math.max(1,Math.min(anchorSize,Math.max(1,Math.min(w,h))));
    var visualInset=Math.min(7,size*.18),frameInset=Math.min(3,size*.08),frameRound=Math.round(frameInset);
    [yes,no].forEach(function(child){child.style.width=size+'px';child.style.height=size+'px';child.style.position='absolute';});
    panel.style.padding='0px';panel.style.display='block';panel.style.gap='0px';
    var yesLeft=Math.max(0,Math.min(Math.max(0,w-size),x+(anchorSize-size)/2));
    var yesTop=Math.max(0,Math.min(Math.max(0,h-size),y+(anchorSize-size)/2));
    var noLeft=Math.max(0,w-size-yesLeft),noTop=yesTop;
    // At the exact centre mirroring would overlap. Preserve the horizontal
    // screen-distance rule and separate red vertically instead.
    var stacked=Math.abs(noLeft-yesLeft)<size+gap;
    if(stacked){
      var above=yesTop-size-gap,below=yesTop+size+gap;
      if(above>=0)noTop=above;
      else if(below+size<=h)noTop=below;
      else noTop=Math.max(0,Math.min(Math.max(0,h-size),above));
    }
    var left=Math.max(0,Math.min(noLeft,yesLeft)-gap),top=Math.max(0,Math.min(noTop,yesTop)-gap);
    var right=Math.min(w,Math.max(noLeft,yesLeft)+size+gap),bottom=Math.min(h,Math.max(noTop,yesTop)+size+gap);
    var panelWidth=Math.max(1,right-left),panelHeight=Math.max(1,bottom-top);
    panel.style.width=panelWidth+'px';panel.style.height=panelHeight+'px';
    panel.style.left=left+'px';panel.style.top=top+'px';panel.style.right='auto';panel.style.bottom='auto';
    no.style.left=(noLeft-left)+'px';no.style.top=(noTop-top)+'px';
    yes.style.left=(yesLeft-left)+'px';yes.style.top=(yesTop-top)+'px';
    // Inset the eye frame from the outer control bounds, preserving the
    // established plate gaps and mouth geometry relative to the frame.
    var frameLeft=Math.min(noLeft,yesLeft)+frameRound,frameRight=Math.max(noLeft,yesLeft)+size-frameRound;
    var frameTop=Math.min(noTop,yesTop)+frameRound,frameBottom=Math.max(noTop,yesTop)+size-frameRound;
    var unit=screen.clientWidth/70.66972,mouthGap=size*.08,mouthWidth=size*.46,mouthHeight=size*.24,mouthRise=2.5*unit;
    var mouthReserve=mouthHeight+2*margin,lineHeight=parseFloat(getComputedStyle(box).lineHeight)||26, charsPerLine=Math.max(4,Math.floor((textWidth-2*controlMargin)/(lineHeight*.5))), lineCount=String(box.value||'').split('\n').reduce(function(n,line){return n+Math.max(1,Math.ceil(line.length/charsPerLine));},0),contentHeight=Math.max(120+mouthReserve,lineCount*lineHeight+5*margin+mouthReserve);
    var textBottomMargin=Math.min(margin,Math.max(0,h-panelHeight)),textBottomLimit=h-textBottomMargin;
    var edgeInset=Math.max(0,controlMargin-visualInset),outer=Math.max(0,edgeInset-gap);
    var aboveSpace=top,belowSpace=Math.max(0,textBottomLimit-top-panelHeight),down=aboveSpace<contentHeight+outer && belowSpace>aboveSpace;
    panel.dataset.direction=down?'down':'up';
    var ax=x+anchorSize/2-left,ay=y+anchorSize/2-top;
    stageY=0;
    liftY=0;
    if(liftAnimation && liftAnimation.effect)liftAnimation.effect.setKeyframes([{transform:'translateY(0px)'},{transform:'translateY(0px)'}]);
    else if(panel.classList.contains('text-surface-open'))panel.style.transform='translateY(0px)';
    var eyeTop=frameTop,eyeFrameBottom=frameBottom;
    var mouthBottom=eyeFrameBottom-mouthRise;
    var mouthTop=mouthBottom-mouthHeight;
    var bodyLeft=start,bodyWidth=textWidth,bodyTop,bodyBottom;
    if(down){bodyTop=eyeFrameBottom;bodyBottom=bodyTop+Math.min(contentHeight,Math.max(0,textBottomLimit-eyeFrameBottom));}
    else{bodyBottom=eyeTop;bodyTop=bodyBottom-Math.min(contentHeight,Math.max(0,eyeTop-margin));}
    bodyTop=Math.max(margin,Math.min(textBottomLimit,bodyTop));
    bodyBottom=Math.max(bodyTop,Math.min(textBottomLimit,bodyBottom));
    var bodyHeight=Math.max(1,bodyBottom-bodyTop);
    var textTop=bodyTop,textBottom=bodyBottom;
    var lip=Math.max(0,Math.min(margin,Math.min(bodyWidth,bodyHeight)/3));
    var sidePadding=lip+12,topPadding=lip+8,bottomPadding=lip+8;
    box.style.paddingLeft=sidePadding+'px';box.style.paddingRight=sidePadding+'px';
    box.style.paddingTop=topPadding+'px';box.style.paddingBottom=bottomPadding+'px';
    box.style.transformOrigin=down?'center top':'center bottom';box.dataset.side=down?'below':'above';
    face.style.transformOrigin=box.style.transformOrigin;textMouth.style.transformOrigin=box.style.transformOrigin;
    box.style.minHeight='0px';box.style.left=bodyLeft+'px';box.style.width=Math.max(1,bodyWidth)+'px';box.style.top=bodyTop+'px';box.style.height=bodyHeight+'px';box.style.right='auto';box.style.bottom='auto';
    closedFrame={left:(ax-size/2+frameRound)+'px',top:(ay-size/2+frameRound)+'px',width:(size-2*frameRound)+'px',height:(size-2*frameRound)+'px'};
    openFrame={left:(frameLeft-left)+'px',top:(frameTop-top)+'px',width:(frameRight-frameLeft)+'px',height:(frameBottom-frameTop)+'px'};
    Object.assign(frame.style,openFrame);
    face.style.left=bodyLeft+'px';face.style.top=bodyTop+'px';face.style.width=Math.max(1,bodyWidth)+'px';face.style.height=bodyHeight+'px';
    var mouthCenter=w/2;
    mouth.style.top=(mouthTop-bodyTop)+'px';
    mouthMetrics={center:mouthCenter,start:start,baseTop:mouthTop,baseBottom:mouthBottom,eyeFrameBottom:eyeFrameBottom,bodyLeft:bodyLeft,bodyTop:bodyTop,bodyWidth:bodyWidth,bodyHeight:bodyHeight,textTop:textTop,textBottom:textBottom,margin:margin,width:mouthWidth,height:mouthHeight,mouthGap:mouthGap,lip:lip,topPadding:topPadding,sidePadding:sidePadding,bottomPadding:bottomPadding};
    closedTransforms=[{cx:noLeft-left+size/2,cy:noTop-top+size/2},{cx:yesLeft-left+size/2,cy:yesTop-top+size/2}].map(function(c){return 'translate('+(ax-c.cx)+'px, '+(ay-c.cy)+'px)';});
    resizeText();
  }
  function startRecognition(){
    var Recognition=window.SpeechRecognition || window.webkitSpeechRecognition;
    if(!window.isSecureContext || !Recognition){status.textContent='Pengenalan suara tidak tersedia: gunakan browser yang mendukung di koneksi aman (HTTPS). Anda dapat mengetik teks untuk simulasi.';return;}
    var current=++session, r;
    try {r=new Recognition(); recognition=r; r.lang='id-ID'; r.continuous=true; r.interimResults=true; listening=true;
      r.onspeechstart=function(){if(active && current===session){clearApproval();userSpeaking=true;mouth.classList.add('is-user-speaking');syncIdle();}};
      r.onspeechend=function(){if(active && current===session){userSpeaking=false;mouth.classList.remove('is-user-speaking');resetIdle();}};
      r.onresult=function(event){if(!active || current!==session)return;resetIdle(); var partial='';for(var i=event.resultIndex;i<event.results.length;i++){var result=event.results[i];if(result.isFinal){var segment=result[0].transcript.trim();var vote=segment.toLocaleLowerCase('id').replace(/[.!?,]+$/,'').trim();if(finalText.trim() && (vote==='setuju' || vote==='batal')){partialText='';clearApproval();if(vote==='batal')close(true,'Panel suara dibatalkan.');else approve();return;}finalText+=(finalText?' ':'')+segment;}else partial+=result[0].transcript;}partialText=partial;box.value=[finalText,partialText].filter(Boolean).join(' ');if(box.value)clearGreeting();position();resizeText();scheduleApproval();};
      r.onerror=function(event){if(current!==session)return;userSpeaking=false;mouth.classList.remove('is-user-speaking');syncIdle();listening=false;partialText='';box.value=finalText;position();resizeText();recognition=null;session++;if(finalText.trim())scheduleApproval();else status.textContent='Mikrofon/pengenalan gagal ('+(event.error || 'tidak diketahui')+'). Anda dapat mengetik untuk simulasi.';};
      r.onend=function(){if(current!==session)return;userSpeaking=false;mouth.classList.remove('is-user-speaking');syncIdle();listening=false;if(partialText){partialText='';box.value=finalText;resizeText();}recognition=null; if(active)status.textContent='Pengenalan berhenti. Periksa teks lalu tekan centang; X membatalkan.';};
      r.start();
      status.textContent='Browser meminta izin mikrofon. Suara dapat dikirim ke layanan pengenalan browser. Periksa teks dan tekan centang; hanya simulasi preview.';
    } catch(e){recognition=null;listening=false;status.textContent='Mikrofon tidak dapat dimulai. Anda dapat mengetik untuk simulasi.';}
  }
  function stopAnimations(){cancel(textAnimation);cancel(bodyAnimation);cancel(panelAnimation);cancel(liftAnimation);cancel(yesAnimation);cancel(noAnimation);cancel(frameAnimation);cancel(faceAnimation);textAnimation=bodyAnimation=panelAnimation=liftAnimation=yesAnimation=noAnimation=frameAnimation=faceAnimation=null;}
  function animatePanel(show,restore){
    var parts=[no,yes],animations=[noAnimation,yesAnimation];
    var current=parts.map(function(el){return getComputedStyle(el).transform;});
    var textNow=getComputedStyle(box).transform,panelNow=getComputedStyle(panel).transform,faceNow=getComputedStyle(face).transform;
    var frameWasAnimating=!!frameAnimation,fs=getComputedStyle(frame),frameNow={left:fs.left,top:fs.top,width:fs.width,height:fs.height};
    Object.assign(frame.style,frameNow);face.style.transform=faceNow==='none'?'':faceNow;
    parts.forEach(function(el,i){el.style.transform=current[i];});panel.style.transform=panelNow==='none'?'':panelNow;
    stopAnimations();
    function done(){if(!active){stopAnimations();panel.hidden=true;box.hidden=true;face.hidden=true;textMouth.hidden=true;face.style.transform='';screen.classList.remove('voice-control-open','shared-voice-open');panel.classList.remove('text-surface-open');panel.style.transform='';parts.forEach(function(el){el.style.transform='';});}}
    if(!motionAllowed() || !restore){if(show){Object.assign(frame.style,openFrame);face.style.transform='';yes.disabled=false;parts.forEach(function(el){el.style.transform='';});panel.style.transform='translateY('+liftY+'px)';box.style.pointerEvents='';panel.classList.add('text-surface-open');syncIdle();playExpressionMotion();}else done();return;}
    if(!show && !box.hidden){
      panel.classList.remove('text-surface-open');
      liftAnimation=panel.animate([{transform:panelNow==='none'?'translateY(0px)':panelNow},{transform:'translateY('+stageY+'px)'}],{duration:220,easing:'cubic-bezier(1,0,.8,1)',fill:'forwards'});
      textAnimation=box.animate([{transform:textNow==='none'?'scaleY(1)':textNow},{transform:'scaleY(0)'}],{duration:220,easing:'cubic-bezier(1,0,.8,1)',fill:'forwards'});
      bodyAnimation=textMouth.animate([{transform:textNow==='none'?'scaleY(1)':textNow},{transform:'scaleY(0)'}],{duration:220,easing:'cubic-bezier(1,0,.8,1)',fill:'forwards'});
      faceAnimation=face.animate([{transform:faceNow==='none'?'scaleY(1)':faceNow},{transform:'scaleY(0)'}],{duration:220,easing:'cubic-bezier(1,0,.8,1)',fill:'forwards'});
      var closing=textAnimation;closing.onfinish=function(){if(textAnimation===closing && !active){box.hidden=true;face.hidden=true;textMouth.hidden=true;textAnimation=null;closing.cancel();animatePanel(false,true);}};return;
    }
    if(show){
      yes.disabled=true;
      panel.classList.remove('text-surface-open');box.style.pointerEvents='none';
      textAnimation=box.animate([{transform:'scaleY(0)'},{transform:'scaleY(1)'}],{delay:320,duration:320,easing:'cubic-bezier(.2,0,0,1)',fill:'both'});
      bodyAnimation=textMouth.animate([{transform:'scaleY(0)'},{transform:'scaleY(1)'}],{delay:320,duration:320,easing:'cubic-bezier(.2,0,0,1)',fill:'both'});
      faceAnimation=face.animate([{transform:'scaleY(0)'},{transform:'scaleY(1)'}],{delay:320,duration:320,easing:'cubic-bezier(.2,0,0,1)',fill:'both'});
      var ta=textAnimation;ta.onfinish=function(){if(textAnimation===ta){textAnimation=null;ta.cancel();if(active){face.style.transform='';cancel(faceAnimation);faceAnimation=null;box.style.pointerEvents='';panel.classList.add('text-surface-open');syncIdle();playExpressionMotion();}}};
    }
    var opt={duration:320,easing:show?'cubic-bezier(.2,0,0,1)':'cubic-bezier(1,0,.8,1)',fill:'forwards'};
    animations=parts.map(function(el,i){
      var from=current[i]==='none'?(show?closedTransforms[i]:'translate(0px, 0px)'):current[i];
      var frames=[{transform:from},{transform:show?'translate(0px, 0px)':closedTransforms[i]}];
      return el.animate(frames,opt);
    });
    noAnimation=animations[0];yesAnimation=animations[1];
    var frameFrom=show&&!frameWasAnimating?closedFrame:frameNow;
    var frameTo=show?openFrame:closedFrame;
    frameAnimation=frame.animate([frameFrom,frameTo],opt);
    panelAnimation=panel.animate([{opacity:1},{opacity:1}],opt);
    if(show){liftAnimation=panel.animate([{transform:'translateY('+stageY+'px)'},{transform:'translateY('+liftY+'px)'}],{delay:320,duration:320,easing:'cubic-bezier(.2,0,0,1)',fill:'both'});
      var lift=liftAnimation;lift.onfinish=function(){if(liftAnimation===lift && active){panel.style.transform='translateY('+liftY+'px)';liftAnimation=null;lift.cancel();}};}
    var pa=panelAnimation;pa.onfinish=function(){if(panelAnimation===pa){if(!show)done();else {yes.disabled=false;Object.assign(frame.style,openFrame);cancel(frameAnimation);frameAnimation=null;cancel(panelAnimation);cancel(yesAnimation);cancel(noAnimation);panelAnimation=yesAnimation=noAnimation=null;parts.forEach(function(el){el.style.transform='';});}}};
  }
  function show(which,reply,simulated){
    if(active)return;
    stopAnimations();outsideGesture=null;active=true;control=which;sharedOpen=which===fab;finalText=partialText='';
    outside.hidden=false;panel.hidden=false;face.hidden=false;panel.removeAttribute('aria-hidden');panel.inert=false;box.hidden=false;box.removeAttribute('aria-hidden');box.style.pointerEvents='';
    screen.classList.add('voice-control-open');screen.classList.toggle('shared-voice-open',sharedOpen);box.placeholder='';
    simulation=!!simulated;replyMode=typeof reply==='string';setExpression(replyMode && !simulation?expressionForReply(reply):'neutral');box.readOnly=true;
    which.setAttribute('aria-expanded','true');position();animatePanel(true,true);
    if(replyMode){box.value=reply;position();resizeText();status.textContent=simulation?'Simulasi mulut tanpa mikrofon dan tanpa suara.':'Simulasi jawaban: bukan hasil model AI.';if(!simulation)speak(reply,function(){});}
    else if(!outputSetting.checked){showGreeting();startRecognition();}
    else speak('Halo bos, siap menjalankan perintah',function(success){if(!active)return;if(!success)showGreeting();startRecognition();});
  }
  function insideVoicePanel(x,y){return [box,panel].some(function(el){if(el.hidden)return false;var r=el.getBoundingClientRect();return x>=r.left && x<r.right && y>=r.top && y<r.bottom;});}
  var outsideGesture=null;
  outside.addEventListener('pointerdown',function(e){if(!active || e.button!==0)return;if(outsideGesture || !e.isPrimary){if(outsideGesture)outsideGesture.moved=true;return;}outsideGesture={id:e.pointerId,x:e.clientX,y:e.clientY,moved:false};e.preventDefault();if(outside.setPointerCapture)outside.setPointerCapture(e.pointerId);});
  outside.addEventListener('pointermove',function(e){if(outsideGesture && e.pointerId===outsideGesture.id && Math.hypot(e.clientX-outsideGesture.x,e.clientY-outsideGesture.y)>10)outsideGesture.moved=true;});
  outside.addEventListener('pointercancel',function(){outsideGesture=null;});
  outside.addEventListener('pointerup',function(e){if(!outsideGesture || e.pointerId!==outsideGesture.id)return;var g=outsideGesture;outsideGesture=null;if(!g.moved && active && !insideVoicePanel(e.clientX,e.clientY))close(true,'Panel suara dibatalkan; tidak ada perintah dijalankan.');});
  function stopRecognition(){session++;userSpeaking=false;mouth.classList.remove('is-user-speaking');listening=false;partialText='';var r=recognition;recognition=null;if(r){try{r.abort();}catch(e){}}}
  function close(restore,message){
    if(!active)return;clearApproval();var previous=control;active=false;pointers.clear();userSpeaking=false;idleAllowed=false;cancelIdleCycle();stopExpressionMotion();outsideGesture=null;outside.hidden=true;panel.classList.remove('text-surface-open');stopRecognition();stopSpeech();stopSimulation();clearGreeting();replyMode=false;box.readOnly=true;setExpression('neutral');box.value='';box.setAttribute('aria-hidden','true');box.style.pointerEvents='none';panel.setAttribute('aria-hidden','true');panel.inert=true;
    animatePanel(false,restore);
    if(previous){previous.setAttribute('aria-expanded','false');if(restore && !previous.hidden)previous.focus();}
    status.textContent=message || 'Simulasi suara selesai; tidak ada perintah yang dijalankan.';control=null;
  }
  function approve(){
    clearApproval();
    if(replyMode){close(true,'Simulasi jawaban selesai.');return;}
    if(listening && partialText){status.textContent='Tunggu hasil akhir pengenalan sebelum menekan centang.';return;}
    var text=box.value.trim().replace(/^yo(?=$|[\s,:.!?])(?:[\s,:.!?]+|$)/i,'').trim();
    var actions={'super app':'tabSuper','beranda':'tabHome','home':'tabHome','homescreen':'tabHome','jam':'openClockModule','jam dunia':'openClockModule','kalender':'openCalendarModule','catatan':'openNotesModule','jadwal mengajar':'openTimetableModule'};
    if(!text){status.textContent='Ucapkan perintah, misalnya buka kalender.';return;}
    var command=text.toLowerCase().trim().replace(/[.!?]+$/,'').replace(/^buka\s+/,'');var id=actions[command];
    if(!id){status.textContent='Perintah tidak dikenal di preview. Ucapkan perintah seperti buka kalender.';return;}
    close(true,'Perintah navigasi dijalankan hanya di preview.');
    if(id.startsWith('open'))document.getElementById('tabSuper').click();
    document.getElementById(id).click();
  }
  // Positions are fractions of an edge so they survive zoom and viewport changes.
  var positionKey='gt30-voice-position',savedPosition=null;
  try {var stored=JSON.parse(localStorage.getItem(positionKey));if(stored && ['left','right','top','bottom'].includes(stored.edge) && Number.isFinite(stored.fraction))savedPosition={edge:stored.edge,fraction:Math.max(0,Math.min(1,stored.fraction))};}catch(ignored){}
  function limits(){
    var left=fab.style.left,top=fab.style.top,right=fab.style.right,bottom=fab.style.bottom;
    fab.style.left='';fab.style.top='';fab.style.right='';fab.style.bottom='';
    var css=getComputedStyle(fab),mx=Math.max(0,parseFloat(css.right)||0),my=Math.max(0,parseFloat(css.bottom)||0),size=fab.offsetWidth,w=screen.clientWidth,h=screen.clientHeight;
    fab.style.left=left;fab.style.top=top;fab.style.right=right;fab.style.bottom=bottom;
    var x1=Math.min(w/2,mx+size/2),y1=Math.min(h/2,my+size/2);return {x1:x1,x2:w-x1,y1:y1,y2:h-y1,size:size};
  }
  function place(edge){
    if(!edge){fab.style.left='';fab.style.top='';fab.style.right='';fab.style.bottom='';return;}
    var q=limits(),x=edge.edge==='left'?q.x1:edge.edge==='right'?q.x2:q.x1+(q.x2-q.x1)*edge.fraction;
    var y=edge.edge==='top'?q.y1:edge.edge==='bottom'?q.y2:q.y1+(q.y2-q.y1)*edge.fraction;
    fab.style.left=(x-q.size/2)+'px';fab.style.top=(y-q.size/2)+'px';fab.style.right='auto';fab.style.bottom='auto';
  }
  function nearest(x,y){
    var q=limits();x=Math.max(q.x1,Math.min(q.x2,x));y=Math.max(q.y1,Math.min(q.y2,y));
    var d=[x-q.x1,q.x2-x,y-q.y1,q.y2-y],n=d.indexOf(Math.min.apply(null,d));
    return {edge:['left','right','top','bottom'][n],fraction:n<2?(q.y2===q.y1?.5:(y-q.y1)/(q.y2-q.y1)):(q.x2===q.x1?.5:(x-q.x1)/(q.x2-q.x1))};
  }
  function store(edge){savedPosition=edge;try{localStorage.setItem(positionKey,JSON.stringify(edge));}catch(ignored){}place(edge);status.textContent='Posisi tombol suara disimpan.';}
  fab.setAttribute('aria-keyshortcuts','Alt+ArrowLeft Alt+ArrowRight Alt+ArrowUp Alt+ArrowDown');
  fab.title='Panel suara. Ketuk, ketuk lagi dan tahan untuk memindahkan; Alt dan tombol panah untuk memilih tepi.';
  fab.addEventListener('keydown',function(e){var edge={ArrowLeft:'left',ArrowRight:'right',ArrowUp:'top',ArrowDown:'bottom'}[e.key];if(e.altKey && edge){e.preventDefault();store({edge:edge,fraction:.5});}});
  place(savedPosition);window.addEventListener('resize',function(){place(savedPosition);position();});
  function register(button){var held=false,down=false,dragging=false,second=false,pending=false,suppressClick=false,timer,tapTimer,pointerId,startX,startY,dx,dy,origin;
    function screenPoint(e){var r=screen.getBoundingClientRect(),k=r.width/screen.offsetWidth||1;return {x:(e.clientX-r.left)/k,y:(e.clientY-r.top)/k};}
    button.setAttribute('aria-expanded','false');
    button.addEventListener('pointerdown',function(e){if(e.button!==0 || active)return;down=true;held=false;dragging=false;suppressClick=false;pointerId=e.pointerId;second=pending;pending=false;clearTimeout(tapTimer);startX=e.clientX;startY=e.clientY;origin=savedPosition;
      var r=button.getBoundingClientRect(),k=screen.getBoundingClientRect().width/screen.offsetWidth||1;dx=(r.left+r.width/2-e.clientX)/k;dy=(r.top+r.height/2-e.clientY)/k;
      if(button.setPointerCapture)button.setPointerCapture(e.pointerId);
      timer=setTimeout(function(){if(!down)return;if(second && button===fab){dragging=true;status.textContent='Seret tombol suara di sepanjang tepi layar.';}else {held=true;show(button);}},500);
    });
    button.addEventListener('pointermove',function(e){if(!down || e.pointerId!==pointerId)return;
      if(dragging){var q=screenPoint(e);place(nearest(q.x+dx,q.y+dy));e.preventDefault();}
      else if(Math.hypot(e.clientX-startX,e.clientY-startY)>24){clearTimeout(timer);down=false;suppressClick=true;if(held)close(false);}
    });
    function release(e){if(!down || e.pointerId!==pointerId)return;down=false;clearTimeout(timer);
      if(dragging){suppressClick=true;if(e.type==='pointercancel')place(origin);else {var q=screenPoint(e);store(nearest(q.x+dx,q.y+dy));}return;}
      if(held){suppressClick=true;if(e.type==='pointercancel')close(false);else if(recognition){try{recognition.stop();}catch(err){}}return;}
      if(e.type==='pointercancel'){suppressClick=false;return;}
      suppressClick=true;if(second){show(button);return;}
      pending=true;tapTimer=setTimeout(function(){if(pending){pending=false;show(button);}},301);
    }
    button.addEventListener('pointerup',release);button.addEventListener('pointercancel',release);
    button.addEventListener('click',function(e){if(suppressClick){suppressClick=false;return;}if(e.detail===0 || !e.isTrusted)show(button);});
    return function(){clearTimeout(timer);clearTimeout(tapTimer);pending=false;down=false;dragging=false;suppressClick=false;};
  }
  var pitchSlider=document.getElementById('mouthPitchExample'),pitchValue=document.getElementById('mouthPitchValue');
  function simulatedPitchClip(pitch,phase){
    var cycles=1.25+pitch*1.5,upper=[],lower=[];
    for(var i=0;i<=32;i++){var x=i/32,y=Math.sin(x*Math.PI*2*cycles+phase)*Math.sin(Math.PI*x)*16*.8;upper.push((x*100)+'% '+(25+y)+'%');lower.unshift((x*100)+'% '+(75+y)+'%');}
    return 'polygon('+upper.concat(lower).join(',')+')';
  }
  function simulatePitchWave(){
    pitchAnimations.forEach(function(a){a.cancel();});pitchAnimations=[];
    var pitch=Number(pitchSlider.value)/100;pitchValue.value=pitchSlider.value;
    if(!simulation || !document.querySelector('[data-mouth-pose="pitch"][aria-pressed="true"]') || !motionAllowed())return;
    var frames=Array.from({length:9},function(_,i){return {clipPath:simulatedPitchClip(pitch,i*Math.PI/4)};});
    pitchAnimations=[mouth,inner].map(function(el){return el.animate(frames,{duration:1100-pitch*650,iterations:Infinity,easing:'linear'});});
  }
  pitchSlider.addEventListener('input',function(){pitchValue.value=pitchSlider.value;if(simulation)simulatePitchWave();});
  var simulationStatus=document.getElementById('mouthSimulationStatus');
  document.querySelectorAll('[data-mouth-pose]').forEach(function(button){button.addEventListener('click',function(){
    var selected=button.dataset.mouthPose;
    if(selected==='stop'){if(active && simulation)close(true,'Simulasi mulut selesai.');else stopSimulation();simulationStatus.textContent='Simulasi selesai.';return;}
    if(active && !simulation)close(false);
    if(!active)show(fab,'',true);
    stopSpeech();clearGreeting();stopSimulation();simulation=true;mouth.classList.add('is-simulating');
    document.querySelectorAll('[data-mouth-pose]').forEach(function(b){b.setAttribute('aria-pressed',String(b===button));});
    setExpression('neutral');simPose=selected==='yawn'?null:(selected==='talk' || selected==='pitch')?poseFor('m'):selected.startsWith('shape-')?poseFor(selected.slice(6)):syllablePose(new window.voiceSpeechSyllables.Cursor(selected).next());resizeText();
    if(selected==='yawn'){
      if(motionAllowed()){
        stopEyeAnimations();panel.classList.add('yawn-eyes');
        simAnimation=mouth.animate(yawnFrames(),{duration:1800,easing:'linear'});
        var simulatedYawn=simAnimation;simulatedYawn.onfinish=function(){if(simAnimation===simulatedYawn && simulation){simAnimation=null;simulatedYawn.cancel();blinkThree();}};
      } else {simPose=[1,1];resizeText();}
      simulationStatus.textContent='Menguap U-O-A-O-U, lalu berkedip tiga kali.';
    } else if(selected==='talk'){
      simulationStatus.textContent='Bicara simulasi tanpa audio; bentuk mulut mengikuti perkiraan suku kata.';
      if(motionAllowed()){var sample=document.getElementById('mouthTalkExample').value.trim()||'Halo bos, ada siap mengobrol',simCursor=new window.voiceSpeechSyllables.Cursor(sample);simTimer=setInterval(function(){var step=simCursor.next();if(!step){simCursor=new window.voiceSpeechSyllables.Cursor(sample);step=simCursor.next();}simPose=syllablePose(step);resizeText();},100);}
      else {simPose=poseFor('a');resizeText();simulationStatus.textContent+=' Animasi dikurangi: satu bentuk ditampilkan.';}
    } else if(selected==='pitch'){
      simulationStatus.textContent='Simulasi nada relatif tanpa mikrofon atau suara; ubah penggeser rendah–tinggi.';
      simulatePitchWave();
    } else simulationStatus.textContent='Bentuk '+button.textContent+'; bibir hitam dan bingkai luar bergerak bersama.';
  });});
  document.querySelectorAll('[data-face-expression]').forEach(function(button){button.addEventListener('click',function(){
    if(active && !simulation)close(false);
    if(!active)show(fab,'',true);
    stopSpeech();clearGreeting();stopSimulation();simulation=true;mouth.classList.add('is-simulating');
    setExpression(button.dataset.faceExpression);
    document.querySelectorAll('[data-face-expression]').forEach(function(b){b.setAttribute('aria-pressed',String(b===button));});
    simPose=null;resizeText();
    simulationStatus.textContent='Ekspresi '+button.textContent+'; simulasi tanpa mikrofon dan tanpa suara.';
  });});
  document.getElementById('simulateExpressionReply').addEventListener('click',function(){
    var value=document.getElementById('faceReplyExample').value.trim();
    if(!value){simulationStatus.textContent='Masukkan contoh teks jawaban dahulu.';return;}
    if(active)close(false);
    show(fab,value,true);stopSpeech();stopSimulation();simulation=true;mouth.classList.add('is-simulating');
    setExpression(expressionForReply(value));resizeText();
    var names={neutral:'netral',happy:'senang',sad:'sedih',surprised:'terkejut',love:'sayang',angry:'kesal',confused:'bingung',wonder:'heran',fear:'takut',laugh:'tertawa bahagia',guilt:'merasa bersalah'};
    simulationStatus.textContent='Ekspresi dari kata pada contoh: '+names[expression]+'. Hanya perkiraan, tanpa audio atau model AI.';
  });
  document.getElementById('simulateFaceReply').addEventListener('click',function(){if(active)close(false);show(fab,'Ini adalah contoh jawaban untuk melihat gerakan mulut. Preview tidak menjalankan model AI.');});
  var cancelHome=register(home),cancelFab=register(fab);document.getElementById('voiceApprove').addEventListener('click',approve);document.getElementById('voiceCancel').addEventListener('click',function(){close(true);});
  box.addEventListener('input',function(){resetIdle();if(box.value)clearGreeting();finalText=box.value;partialText='';position();resizeText();});window.addEventListener('resize',position);
  var pages=['drawerPage','superPage','clockPage','calendarPage','weatherPage','timetablePage','notesPage','pathDraw','systemPanelPreview','previewSettings','farmEditor'].map(function(id){return document.getElementById(id);}).filter(Boolean);
  function update(){
    cancelHome();cancelFab();if(active)close(false);else if(panelAnimation && sharedOpen){stopAnimations();box.hidden=true;face.hidden=true;textMouth.hidden=true;panel.hidden=true;screen.classList.remove('voice-control-open','shared-voice-open');sharedOpen=false;}
    var farm=document.getElementById('farmEditor'),next=farmScreen && farm && !farm.hidden ? farmScreen : mainScreen;
    if(next!==screen){screen.classList.remove('voice-control-open','shared-voice-open');screen=next;[status,outside,box,face,textMouth,panel,fab].forEach(function(el){screen.appendChild(el);});}
    if(farmScreen)farmScreen.dataset.voiceTheme=document.getElementById('superPage').dataset.theme||'light';
    place(savedPosition);home.hidden=pages.some(function(page){return !page.hidden;});
  }
  update();if(typeof MutationObserver!=='undefined'){var observer=new MutationObserver(update);pages.forEach(function(page){observer.observe(page,{attributes:true,attributeFilter:['hidden']});});
    new MutationObserver(function(){if(farmScreen)farmScreen.dataset.voiceTheme=document.getElementById('superPage').dataset.theme||'light';}).observe(document.getElementById('superPage'),{attributes:true,attributeFilter:['data-theme']});
    new MutationObserver(function(){place(savedPosition);position();}).observe(mainScreen,{attributes:true,attributeFilter:['data-button-size']});
  }
})();
