const fs=require('fs'),vm=require('vm'),assert=require('assert');
const kt=fs.readFileSync(require('path').join(__dirname, '../app/src/main/java/org/example/jwaleatorio/MainActivity.kt'),'utf8');
const script=kt.split('private val AUTO_SCRIPT = """')[1].split('""".trimIndent()')[0].replaceAll("${'$'}",'$').replaceAll('$START_URL','https://www.jw.org/pt/biblioteca/videos/#pt/home');
new vm.Script(script);
let now=10000, nextId=1, timers=new Map(), page='early', clicks=[], phases=[], reports=[], listener={}, playingCalls=0;
function setTimeout(fn,delay=0){const id=nextId++; timers.set(id,{at:now+delay,fn});return id;}
function advance(ms){let end=now+ms;for(let i=0;i<20000;i++){let next=[...timers].filter(([,t])=>t.at<=end).sort((a,b)=>a[1].at-b[1].at)[0];if(!next){now=end;return;}now=next[1].at;timers.delete(next[0]);next[1].fn();}throw Error('timer loop');}
const list='https://www.jw.org/pt/biblioteca/videos/#pt/home';
const location={href:list,get hash(){return this.href.includes('#')?'#'+this.href.split('#')[1]:'';},reload(){reloaded=true;}};let reloaded=false;
const classList={add(){},remove(){},contains(){return false;}};
function elem(text,href,click){return {textContent:text,style:{},classList,getAttribute(n){return n==='href'?href:null;},getBoundingClientRect(){return {width:100,height:100};},click};}
const cat=elem('category','/categories/a',()=>{clicks.push(['cat',now]);page='item';location.href=list+'#/categories/a';});
const item=elem('item','/mediaitems/a',()=>{clicks.push(['item',now]);page='watch';location.href=list+'#/mediaitems/a';});
const watch=elem('Assistir agora',null,()=>{clicks.push(['watch',now]);page='waiting';});
const v={...elem('',null,()=>{}),tagName:'VIDEO',currentSrc:'',srcObject:null,paused:true,ended:false,readyState:0,buffered:{length:0},currentTime:0,querySelector(sel){return sel==='source[src]'?{getAttribute(){return 'https://example.test/video.mp4';}}:null;},addEventListener(){},play(){playingCalls++;return {then(){}};},closest(){return null;},parentElement:null};
const body={appendChild(){},classList};const document={body,head:{appendChild(){}},documentElement:{},createElement(){return elem('',null,()=>{});},getElementsByClassName(){return [];},querySelectorAll(sel){if(sel==='video')return page==='video'||page==='early'?[v]:[];if(sel==='a,button,[role="button"]')return page==='watch'||page==='waiting'?[watch]:[];if(sel.includes('mediaitems'))return page==='early'||page==='watch'?[item]:[];if(sel.includes('categories'))return page==='early'||page==='watch'?[cat]:[];return [];},addEventListener(n,fn){listener[n]=fn;}};
const ctx={document,location,history:{replaceState(a,b,url){location.href=url;}},Date:{now:()=>now},setTimeout,clearTimeout:id=>timers.delete(id),Math,Array,MutationObserver:class{observe(){} disconnect(){}},JWBridge:{state:b=>reports.push(b),phase:p=>phases.push(p)},addEventListener(){}};ctx.window=ctx;ctx.top=ctx;
vm.runInNewContext(script,ctx);
advance(5000);
assert.deepEqual(clicks,[],'no category, item or watch before the button exists');
assert.equal(playingCalls,0,'no featured video autoplay before official watch');
page='watch';const available=now;advance(250);
assert.deepEqual(clicks.map(c=>c[0]),['watch']);
assert(clicks[0][1]-available<=250);
advance(8000);assert.equal(clicks.length,1,'no duplicate during initialization');
page='video';advance(300);assert.equal(v.preload,'auto');assert.equal(playingCalls,1);
advance(3000);assert.equal(playingCalls,1,'pending play not repeated');
v.paused=false;v.readyState=2;listener.playing({target:v});advance(10);
assert.equal(reports.at(-1),true);assert(phases.includes('playing'));
location.href=list.split('#')[0]+'#pt/player';ctx.__jwNext();
assert.equal(location.href,list);assert(reloaded);assert.equal(reports.at(-1),false);
console.log('PASS: direct watch only; no category/item or featured autoplay; watch clicked within '+(clicks[0][1]-available)+' ms of availability in simulation; no duplicate watch or pending play; playback hides loading; restart restores home.');
