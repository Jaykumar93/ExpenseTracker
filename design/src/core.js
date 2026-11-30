'use strict';
var $=function(s,r){return (r||document).querySelector(s)};
var $$=function(s,r){return Array.prototype.slice.call((r||document).querySelectorAll(s))};
var fmt=function(n){return '₹'+Math.round(n).toLocaleString('en-IN')};
var esc=function(s){return String(s==null?'':s).replace(/[&<>"]/g,function(c){return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]})};
var ic=function(n,c){return '<svg class="i'+(c?' '+c:'')+'" aria-hidden="true"><use href="#'+n+'"/></svg>'};
var CATS={Food:{ic:'food',k:'food'},Transport:{ic:'train',k:'transport'},Groceries:{ic:'cart',k:'groceries'},Bills:{ic:'bill',k:'bills'},Shopping:{ic:'bag',k:'shopping'},Fun:{ic:'smile',k:'fun'},Health:{ic:'heart',k:'health'}};
var CAT_ORDER=Object.keys(CATS);
var catIcon=function(c,s){return '<span class="ci'+(s?' s':'')+'" style="--c:var(--c-'+CATS[c].k+')">'+ic(CATS[c].ic)+'</span>'};
var sum=function(a,b){return a+b};

var S={
  screen:'home',stack:[],gid:'home',mode:'normal',filter:'All',search:false,q:'',period:'month',bTab:'Categories',
  day:{budget:1700,elapsed:.39},month:{budget:34000,base:19190,elapsed:.73,daysLeft:7},
  past:[1200,980,1450,820,1630,740],
  txns:[
    {id:'metro',m:'Metro card',cat:'Transport',amt:200,t:'9:02 am',d:'Today',st:'ok',by:'habit',sms:'HDFC Bank: Rs.200.00 debited from a/c XX4821 on 23-Nov-26 to METRO CARD via UPI. Ref 619482330.'},
    {id:'zomato',m:'Zomato',cat:'',guess:'Food',conf:58,amt:310,t:'11:05 am',d:'Today',st:'guess',sms:'HDFC Bank: Rs.310.00 debited from a/c XX4821 on 23-Nov-26 to ZOMATO via UPI. Ref 619488121.'},
    {id:'apollo',m:'Apollo Pharmacy',cat:'',guess:'Health',conf:66,amt:420,t:'6:20 pm',d:'Yesterday',st:'guess',sms:'HDFC Bank: Rs.420.00 debited from a/c XX4821 on 22-Nov-26 to APOLLO PHARMACY via UPI. Ref 619102245.'},
    {id:'upi',m:'Unknown UPI',cat:'',guess:'',conf:0,amt:90,t:'3:10 pm',d:'Yesterday',st:'none',sms:'HDFC Bank: Rs.90.00 debited from a/c XX4821 on 22-Nov-26 to VPA 98xxxxxx21@ybl. Ref 619077310.'},
    {id:'bb',m:'BigBasket',cat:'Groceries',amt:880,t:'7:40 pm',d:'Yesterday',st:'ok',by:'merchant',sms:'HDFC Bank: Rs.880.00 debited from a/c XX4821 to BIGBASKET*PAY via UPI. Ref 619033912.'},
    {id:'netflix',m:'Netflix',cat:'Bills',amt:649,t:'8:02 am',d:'Yesterday',st:'ok',by:'habit',sms:'HDFC Bank: Rs.649.00 debited for NETFLIX.COM via e-mandate. Ref 618990210.'},
    {id:'swiggy1',m:'Swiggy',cat:'Food',amt:168,t:'1:10 pm',d:'Sat 21 Nov',st:'ok',by:'habit',sms:'HDFC Bank: Rs.168.00 debited from a/c XX4821 to SWIGGY*8812 via UPI. Ref 618711004.'},
    {id:'uber',m:'Uber',cat:'Transport',amt:214,t:'9:45 pm',d:'Sat 21 Nov',st:'ok',by:'merchant',sms:'HDFC Bank: Rs.214.00 debited from a/c XX4821 to UBER INDIA via UPI. Ref 618702331.'}
  ],
  cats:{Food:{limit:6000,base:4200},Transport:{limit:2500,base:1700},Groceries:{limit:5000,base:3100},Bills:{limit:8000,base:6200},Shopping:{limit:2500,base:2690},Fun:{limit:3000,base:900},Health:{limit:2000,base:400}},
  habits:[
    {id:'lunch',name:'Weekday lunch',when:'Mon to Fri, 12:45 to 2:00 pm',amt:'₹100 to ₹200',cat:'Food',conf:94,n:42,dots:[12.8,13.1,13.3,13.5,12.9,13.7,13.2]},
    {id:'commute',name:'Morning commute',when:'Mon to Fri, 8:30 to 9:30 am',amt:'₹200',cat:'Transport',conf:88,n:36,dots:[8.6,8.9,9,9.2,8.8,9.1]},
    {id:'sunday',name:'Sunday top-up',when:'Sundays, evening',amt:'₹500 to ₹1,200',cat:'Groceries',conf:71,n:11,dots:[18,19,19.5,20,18.5]}
  ],
  bills:[{n:'Netflix',amt:649,when:'18th every month',cat:'Bills'},{n:'Jio recharge',amt:299,when:'3rd every month',cat:'Bills'}],
  merchants:[
    {n:'Swiggy',cat:'Food',al:['SWIGGY*8812','Swiggy Bangalore']},{n:'Zomato',cat:'Food',al:['ZOMATO ORDER','Zomato Ltd']},
    {n:'BigBasket',cat:'Groceries',al:['BIGBASKET*PAY','BB Daily']},{n:'Metro card',cat:'Transport',al:['METRO CARD','BMRCL']},
    {n:'Uber',cat:'Transport',al:['UBER INDIA','Uber Trip']},{n:'Netflix',cat:'Bills',al:['NETFLIX.COM']}
  ],
  set:{sms:true,notif:true,popup:'ask',lock:true,raw:false,backup:false,threshold:90,rollover:true},
  ob:0,perms:{sms:false,notif:false,overlay:false,battery:false},
  sel:null,draft:null,delArm:false,resetArm:false,parseFail:true,notif:null,lastY:null,_last:null,loading:false,emerge:true,keepOver:false
};
var GAL=[
  {g:'Main',i:[['home','Home','Today at a glance. The tide is what is left of your day.'],['activity','Activity','Every payment, grouped by day, with search and filters.'],['queue','Review queue','Guesses to confirm and messages it could not read.'],['budgets','Budgets','Monthly and per-category limits, with a pace marker.'],['insights','Insights','Where money goes, by category and weekday.']]},
  {g:'Capture',i:[['cap-card','Capture card','Slides over any app when a payment SMS arrives.'],['cap-pill','Auto-saved pill','For confident guesses. Saves itself, with Undo.'],['cap-quick','Add expense','Manual entry with a number pad. Works with no SMS access.']]},
  {g:'Details',i:[['txn','Transaction detail','Edit, teach a merchant rule, or see the original message.'],['habits','Learned habits','Everything it has learned. Edit or forget any of it.'],['cats','Categories and merchants','Limits, and messy merchant names merged into one.'],['limit','Set a limit','Per-category limit with a warning level.'],['settings','Settings','Capture sources, privacy, backup and reset.'],['onboarding','Onboarding','Optional permissions, with a manual path always open.']]},
  {g:'States',i:[['home-empty','Empty Home','A first-run invitation, not an apology.'],['home-paused','Capture paused','A recoverable banner and an unreadable message.']]},
  {g:'Outside the app',i:[['notif','Notification fallback','What shows if the pop-up permission is off.'],['alerts','Limit alerts','A gentle heads-up at 80 percent, and over-limit state.'],['widgets','Widgets','Small, quick add and budgets, on the home screen.'],['shortcuts','Tile and shortcuts','Quick Settings tile, pinned notification, long-press menu.']]}
];
var NOTE={};GAL.forEach(function(g){g.i.forEach(function(x){NOTE[x[0]]=[x[1],x[2]]})});

function todayTxns(){return S.mode==='empty'?[]:S.txns.filter(function(t){return t.d==='Today'})}
function spentToday(){return todayTxns().filter(function(t){return !t.excl}).map(function(t){return t.amt}).reduce(sum,0)}
function tagCount(){return S.mode==='empty'?0:S.txns.filter(function(t){return t.st!=='ok'}).length}
function catSpent(c){return S.cats[c].base+todayTxns().filter(function(t){return t.st==='ok'&&t.cat===c}).map(function(t){return t.amt}).reduce(sum,0)}
function monthSpent(){return S.month.base+spentToday()}
function dispCat(t){return t.st==='ok'?t.cat:(t.guess||'')}
function findTx(id){return S.txns.filter(function(t){return t.id===id})[0]}

var VIEWS={};
var NONAV={txn:1,habits:1,cats:1,settings:1,onboarding:1,other:1,notif:1,alerts:1,widgets:1,shortcuts:1};
var TABS=[['home','home','Home'],['activity','list','Activity'],['add','plus','Add'],['budgets','target','Budgets'],['insights','chart','Insights']];
function navHTML(){
  return TABS.map(function(t){
    if(t[0]==='add')return '<button type="button" class="add" data-act="add" aria-label="Add expense">'+ic('plus')+'</button>';
    return '<button type="button" data-act="tab" data-a="'+t[0]+'"'+(S.screen===t[0]?' aria-current="page"':'')+'>'+ic(t[1])+t[2]+'</button>';
  }).join('');
}
function render(){
  var sc=$('#scr'),keep=S._last===S.screen?sc.scrollTop:0;
  sc.innerHTML=(S.loading&&S.screen==='home'?VIEWS.skeleton:(VIEWS[S.screen]||VIEWS.home))();
  sc.className=(NONAV[S.screen]?'nonav':'')+(S.screen==='other'?' host0':'');
  sc.style.padding=S.screen==='other'?'0':'';
  var nv=$('#nav');nv.hidden=!!NONAV[S.screen];if(!NONAV[S.screen])nv.innerHTML=navHTML();
  sc.scrollTop=keep;S._last=S.screen;
  var n=NOTE[S.gid]||NOTE.home;$('#capt').textContent=n[0];$('#capd').textContent=n[1];
  $$('#gal button').forEach(function(b){b.setAttribute('aria-current',b.dataset.a===S.gid?'true':'false')});
  $('#gsel').value=S.gid;
  var l=$('.js-lvl');
  if(l){var tgt=l.getAttribute('data-t');requestAnimationFrame(function(){requestAnimationFrame(function(){l.style.transform='translateY('+tgt+'px)';S.lastY=tgt})})}
}
function go(id){S.screen=id;S.stack=[];S.gid=({home:'home',activity:'activity',budgets:'budgets',insights:'insights'})[id]||S.gid;if(id==='home'&&S.mode!=='normal')S.gid=S.mode==='empty'?'home-empty':'home-paused';render()}
function push(id){S.stack.push(S.screen);S.screen=id;S.gid=({txn:'txn',habits:'habits',cats:'cats',settings:'settings',onboarding:'onboarding'})[id]||S.gid;render()}
function back(){S.screen=S.stack.length?S.stack.pop():'home';S.gid=S.screen;render()}
function toast(m){var t=$('#toast');t.textContent=m;t.classList.add('on');clearTimeout(toast._h);toast._h=setTimeout(function(){t.classList.remove('on')},3600)}

function gotoGal(id){
  closeSheet(true);hidePill();S.gid=id;S.stack=[];S.mode='normal';S.delArm=false;S.resetArm=false;S.notif=null;
  var m={home:'home','home-empty':'home','home-paused':'home',activity:'activity',queue:'activity',budgets:'budgets',insights:'insights',habits:'habits',cats:'cats',settings:'settings',onboarding:'onboarding',notif:'notif',alerts:'alerts',widgets:'widgets',shortcuts:'shortcuts'};
  if(id==='home-empty')S.mode='empty';
  if(id==='home-paused')S.mode='paused';
  if(id==='activity')S.filter='All';
  if(id==='queue')S.filter='Needs tagging';
  if(id==='onboarding')S.ob=0;
  if(id==='txn'){S.sel='zomato';initDraft();S.screen='txn';S.stack=['activity'];render();return}
  if(id==='cap-card'||id==='cap-pill'||id==='cap-quick'||id==='limit'){
    S.screen=id==='limit'?'budgets':'other';render();
    if(id==='cap-card')openSheet({t:'capture'});
    if(id==='cap-pill')showPill({m:'Swiggy',cat:'Food',amt:142,id:null});
    if(id==='cap-quick')openSheet({t:'quick'});
    if(id==='limit')openSheet({t:'limit',cat:'Shopping'});
    return;
  }
  S.screen=m[id];render();
}
function initDraft(){var t=findTx(S.sel);S.draft={cat:t?dispCat(t):'',m:t?t.m:'',note:t&&t.note||'',always:false,sms:false,when:'any',excl:!!(t&&t.excl)};S.delArm=false}
function confirmTx(id){var t=findTx(id);if(!t)return;t.cat=t.guess;t.st='ok';t.by='habit';render();toast(t.m+' saved to '+t.cat)}
function saveDraft(){
  var t=findTx(S.sel);if(!S.draft.cat){toast('Choose a category first');return}
  t.cat=S.draft.cat;t.st='ok';t.by='you';t.note=S.draft.note;t.excl=S.draft.excl;t.m=(S.draft.m||t.m).trim()||t.m;
  if(S.draft.always){var f=S.merchants.filter(function(x){return x.n===t.m})[0];if(f)f.cat=t.cat;else S.merchants.push({n:t.m,cat:t.cat,al:[t.m.toUpperCase()]});back();toast(t.m+' will be tagged as '+t.cat+' from now on');return}
  back();toast('Changes saved');
}
function deleteTx(){
  if(!S.delArm){S.delArm=true;render();return}
  S.txns=S.txns.filter(function(t){return t.id!==S.sel});S.delArm=false;back();toast('Payment deleted');
}
function addTx(o){
  S.txns.unshift({id:'n'+Date.now(),m:o.m,cat:o.cat||'',guess:o.guess||'',conf:o.conf||0,amt:o.amt,t:o.t||'Just now',d:'Today',st:o.st||'ok',by:o.by||'you',sms:o.sms||'Added by hand.',note:o.note||'',pay:o.pay||''});
  if(S.mode==='empty')S.mode='normal';
}
function simulate(){openSheet({t:'capture'})}

function act(n,a,b,el){
  switch(n){
    case 'tab':go(a);break;
    case 'push':push(a);break;
    case 'back':back();break;
    case 'gal':gotoGal(a);break;
    case 'add':openSheet({t:'quick'});break;
    case 'sim':simulate();break;
    case 'open':S.sel=a;initDraft();push('txn');break;
    case 'confirm':confirmTx(a);break;
    case 'change':openSheet({t:'catpick',id:a});break;
    case 'filter':S.filter=a;render();break;
    case 'search':S.search=!S.search;S.q='';render();if(S.search)setTimeout(function(){var i=$('#q');if(i)i.focus()},0);break;
    case 'period':S.period=a;render();break;
    case 'btab':S.bTab=a;render();break;
    case 'dcat':S.draft.cat=a;render();break;
    case 'dalways':S.draft.always=!S.draft.always;render();break;
    case 'dsms':S.draft.sms=!S.draft.sms;render();break;
    case 'dsave':saveDraft();break;
    case 'ddel':deleteTx();break;
    case 'limit':openSheet({t:'limit',cat:a});break;
    case 'addlimit':openSheet({t:'limit',cat:'Food',adding:true});break;
    case 'set':S.set[a]=!S.set[a];render();if(a==='sms'&&!S.set.sms)toast('Capture from SMS is off. Add expenses by hand any time.');break;
    case 'popup':S.set.popup=a;render();break;
    case 'rescan':toast('Scanned your inbox. Found 2 payments that were missing.');if(S.mode==='paused'){S.mode='normal';S.gid='home';render()}break;
    case 'reset':if(!S.resetArm){S.resetArm=true;render();return}S.resetArm=false;S.habits=[];render();toast('Learned habits cleared');break;
    case 'forget':S.habits=S.habits.filter(function(h){return h.id!==a});render();toast('Forgotten. It will learn again from new payments.');break;
    case 'perm':S.perms[a]=!S.perms[a];render();break;
    case 'obnext':S.ob=Math.min(S.ob+1,2);render();break;
    case 'obback':S.ob=Math.max(S.ob-1,0);render();break;
    case 'obdone':go('home');S.gid='home';break;
    case 'fix':S.mode='normal';S.gid='home';render();toast('Capture is running again');break;
    case 'ignoreparse':S.parseFail=false;render();break;
    case 'notcat':S.notif=a;render();break;
    case 'notundo':S.notif=null;render();break;
    case 'wchip':openSheet({t:'quick',cat:a});break;
    case 'merge':toast('Merged. Future payments land under one name.');break;
    case 'newcat':toast('Name, icon and colour picker opens here');break;
    case 'export':toast('Exported 63 payments to CSV');break;
    case 'backup':toast('Backed up to your Google Drive');break;
    case 'hpause':S.habits.forEach(function(h){if(h.id===a)h.active=(h.active===false)});render();toast(S.habits.filter(function(h){return h.id===a})[0].active===false?'Paused. It will ask instead of guessing.':'Resumed');break;
    case 'emyes':S.habits.push({id:'cult',name:'Cult.fit membership',when:'5th of every month',amt:'₹1,299',cat:'Health',conf:90,n:3,dots:[9,9.5,10]});S.emerge=false;render();toast('Done. Future Cult.fit payments are tagged Health.');break;
    case 'emno':S.emerge=false;render();break;
    case 'shift':S.cats[a].limit+=500;S.cats[b].limit=Math.max(S.cats[b].limit-500,0);render();toast('Moved ₹500 from '+b+' to '+a);break;
    case 'keep':S.keepOver=true;render();break;
    case 'dexcl':S.draft.excl=!S.draft.excl;render();break;
    case 'dwhen':S.draft.when=a;render();break;
    case 'noop':break;
  }
}
document.addEventListener('click',function(e){
  var t=e.target;
  if(t.closest('#theme')){var d=$('#theme').getAttribute('aria-pressed')!=='true';document.documentElement.setAttribute('data-theme',d?'dark':'light');$('#theme').setAttribute('aria-pressed',d?'true':'false');$('#theme').textContent=d?'Light mode':'Dark mode';return}
  var el=t.closest('[data-act]');if(!el)return;
  if(el.closest('#ov')||el.closest('#pill')){sheetAct(el.dataset.act,el.dataset.a,el.dataset.b,el);return}
  act(el.dataset.act,el.dataset.a,el.dataset.b,el);
});
document.addEventListener('input',function(e){
  var t=e.target;
  if(t.id==='q'){S.q=t.value;var l=$('#alist');if(l)l.innerHTML=activityListHTML()}
  else if(t.id==='dm'){S.draft.m=t.value}
  else if(t.id==='dn'){S.draft.note=t.value}
  else if(t.id==='thr'){S.set.threshold=+t.value;$('#thrv').textContent=t.value+'%'}
  else if(t.id==='lamt'){S.sheet.amt=parseInt(t.value.replace(/[^0-9]/g,''),10)||0}
  else if(t.id==='qnote'||t.id==='cnote'){S.sheet.note=t.value}
});
document.addEventListener('change',function(e){if(e.target.id==='gsel')gotoGal(e.target.value)});
document.addEventListener('keydown',function(e){if(e.key==='Escape'&&S.sheet)closeSheet()});
