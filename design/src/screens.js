function paceInfo(){
  var sp=spentToday(),exp=Math.round(S.day.elapsed*S.day.budget),diff=exp-sp;
  if(S.mode==='empty')return {s:'ok',t:'A fresh day'};
  if(diff>25)return {s:'ok',t:fmt(diff)+' under your pace'};
  if(diff<-25)return {s:'over',t:fmt(-diff)+' over your pace'};
  return {s:'ok',t:'Right on pace'};
}
function rowHTML(t){
  var c=dispCat(t),meta=t.st==='ok'?c+' · '+t.t:(t.st==='guess'?'Guess: '+c+' · '+t.t:'Needs a category · '+t.t);
  var icon=c?catIcon(c):'<span class="ci" style="--c:var(--ink3)">'+ic('tag')+'</span>';
  var h='<div class="rowwrap'+(t._new?' new':'')+'"><button class="row rowbtn" type="button" data-act="open" data-a="'+t.id+'">'+icon+'<div class="tx"><div class="nm">'+esc(t.m)+'</div><div class="mt">'+esc(meta)+'</div></div><div class="am">'+fmt(t.amt)+'</div></button>';
  if(t.st==='guess')h+='<div class="gline"><button class="guess" type="button" data-act="confirm" data-a="'+t.id+'">Is this '+esc(t.guess)+'?</button></div>';
  return h+'</div>';
}
function hd(title,right){return '<div class="hd"><button class="icobtn" type="button" data-act="back" aria-label="Back">'+ic('back')+'</button><h1>'+title+'</h1>'+(right||'')+'</div>'}
function tog(key,name,mt){return '<button class="setrow" type="button" role="switch" aria-checked="'+(!!S.set[key])+'" data-act="set" data-a="'+key+'"><div class="tx"><div class="nm">'+name+'</div>'+(mt?'<div class="mt">'+mt+'</div>':'')+'</div><span class="sw'+(S.set[key]?' on':'')+'"></span></button>'}
function link(act,arg,icon,name,mt){return '<button class="setrow" type="button" data-act="'+act+'" data-a="'+arg+'">'+ic(icon)+'<div class="tx"><div class="nm">'+name+'</div>'+(mt?'<div class="mt">'+mt+'</div>':'')+'</div>'+ic('chev','s')+'</button>'}
function status(cls,t){return '<div class="status" data-s="'+cls+'"><i></i><span>'+t+'</span></div>'}

VIEWS.home=function(){
  var empty=S.mode==='empty',paused=S.mode==='paused';
  var sp=spentToday(),left=Math.max(S.day.budget-sp,0),y=8+204*(1-left/S.day.budget),pace=paceInfo(),py=8+204*S.day.elapsed;
  var prev=S.lastY==null?(y-12):S.lastY,tags=tagCount(),mleft=S.month.budget-monthSpent();
  var h='<div class="top"><div><div class="date">Monday, 23 Nov</div><h1 class="greet">'+(empty?'Welcome':'Good afternoon')+'</h1></div><div class="r"><button class="icobtn" type="button" data-act="push" data-a="settings" aria-label="Settings">'+ic('gear')+'</button><button class="icobtn" type="button" data-act="gal" data-a="queue" aria-label="Payments to review">'+ic('bell')+(tags?'<span class="badge"></span>':'')+'</button></div></div>';
  if(paused)h+='<div class="card warn banner"><div class="mrow" style="color:inherit"><b style="color:inherit">Capture paused</b>'+ic('alert')+'</div><div>Battery saver stopped payment capture. 2 payments may be missing.</div><div class="btns"><button class="cta w" type="button" data-act="fix">Fix it</button><button class="ghost" type="button" data-act="rescan">Rescan SMS</button></div></div>';
  h+='<section class="hero'+(empty?' emptyhero':'')+'" aria-label="Today\'s allowance"><div class="tw"><svg viewBox="0 0 220 220" role="img" aria-label="Water level showing how much of today\'s allowance is left, with a dashed line for your pace"><defs><clipPath id="tclip"><circle cx="110" cy="110" r="104"/></clipPath></defs><g clip-path="url(#tclip)"><g class="lvl js-lvl" data-t="'+(y-12)+'" style="transform:translateY('+prev+'px)"><path class="wave2" d="M0 14Q27.5 2 55 14T110 14T165 14T220 14T275 14T330 14T385 14T440 14V260H0Z"/><path class="wave1" d="M0 12Q27.5 0 55 12T110 12T165 12T220 12T275 12T330 12T385 12T440 12V260H0Z"/></g><line class="paceline" x1="0" x2="220" y1="'+py+'" y2="'+py+'"/></g><circle class="ringline" cx="110" cy="110" r="104"/></svg><div class="mid2"><div class="amount">'+fmt(left)+'</div><div class="sub">left to spend today</div></div></div>'+status(pace.s,pace.t)+'<div class="facts">'+fmt(sp)+' spent of '+fmt(S.day.budget)+'</div></section>';
  if(empty){
    h+='<div class="card soft"><h3 style="margin:0;font-size:18px">Start your first month</h3><div class="p2">Add an expense by hand, or let payments appear on their own once capture is on.</div><div class="btns"><button class="cta" type="button" data-act="add">Add expense</button><button class="ghost" type="button" data-act="push" data-a="onboarding">Turn on capture</button></div></div>';
    return h;
  }
  var bars=S.past.map(function(v,i){return '<div class="c"><div class="bw"><i style="height:'+Math.round(v/S.day.budget*100)+'%"></i></div><span>'+'TWTFSS'[i]+'</span></div>'}).join('');
  h+='<div class="card"><div class="sec"><h3>Last 7 days</h3><span>Daily limit '+fmt(S.day.budget)+'</span></div><div class="wk" role="img" aria-label="Spending over the last seven days, today is the last bar">'+bars+'<div class="c t"><div class="bw"><i style="height:'+Math.round(Math.min(sp/S.day.budget,1)*100)+'%"></i></div><span>Today</span></div></div><div class="mrow"><span>November</span><span><b>'+fmt(mleft)+'</b> left · '+S.month.daysLeft+' days to go</span></div><div class="track"><i style="width:'+Math.min(monthSpent()/S.month.budget*100,100)+'%"></i></div></div>';
  if(tags){var qq=S.txns.filter(function(t){return t.st!=='ok'}).slice(0,2);h+='<section><div class="sec"><h3>Needs a quick tag</h3><button type="button" data-act="gal" data-a="queue">'+(tags>2?'See all '+tags:'See all')+'</button></div><div class="stack" style="margin-top:8px">'+qq.map(tagCard).join('')+'</div></section>'}else{h+='<div class="nudge done">'+ic('check')+'<div class="t">All caught up<span>Nothing waiting for a category</span></div></div>'}
  h+='<button class="learn" type="button" data-act="push" data-a="habits">'+ic('spark')+'<span>Learned: weekday lunch, about ₹150 around 1 pm</span></button>';
  if(paused&&S.parseFail)h+='<div class="card"><b>Couldn\'t read 1 message</b><div class="mut">From HDFC at 1:14 pm. Add it by hand, or ignore it.</div><div class="btns"><button class="cta" type="button" data-act="add">Add by hand</button><button class="ghost" type="button" data-act="ignoreparse">Ignore</button></div></div>';
  var tt=todayTxns();
  h+='<section><div class="sec"><h3>Today</h3><button type="button" data-act="tab" data-a="activity">See all</button></div><div>'+(tt.length?tt.map(rowHTML).join(''):'<div class="mut" style="padding:12px 4px">Nothing yet today.</div>')+'</div></section>';
  return h;
};

function activityListHTML(){
  var f=S.filter,q=S.q.trim().toLowerCase(),h='';
  if(f==='Needs tagging'){
    var qs=S.txns.filter(function(t){return t.st!=='ok'});
    if(S.parseFail)h+='<div class="card"><div class="r" style="gap:12px">'+'<span class="ci" style="--c:var(--ink3)">'+ic('alert')+'</span><div class="tx" style="flex:1"><b>Couldn\'t read 1 message</b><div class="mut">From HDFC at 1:14 pm. We found an amount but no merchant.</div></div></div><div class="btns"><button class="cta" type="button" data-act="add">Add by hand</button><button class="ghost" type="button" data-act="ignoreparse">Ignore</button></div></div>';
    if(!qs.length)return h+'<div class="card soft"><b>All caught up</b><div class="p2">Nothing is waiting for a category.</div></div>';
    return h+qs.map(function(t){
      var g=t.guess,icon=g?catIcon(g):'<span class="ci" style="--c:var(--ink3)">'+ic('tag')+'</span>';
      var top='<div class="r" style="gap:12px">'+icon+'<div class="tx" style="flex:1;min-width:0"><div class="nm" style="font-weight:500">'+esc(t.m)+'</div><div class="mt" style="font-size:13px;color:var(--ink3)">'+esc(t.d)+', '+esc(t.t)+' · HDFC</div></div><div style="font-weight:600">'+fmt(t.amt)+'</div></div>';
      if(g)return '<div class="card">'+top+'<div class="mrow"><span>Looks like <b>'+g+'</b></span><span class="badge2'+(t.conf<70?' w':'')+'">'+t.conf+'% sure</span></div><div class="btns"><button class="cta" type="button" data-act="confirm" data-a="'+t.id+'">Confirm '+g+'</button><button class="ghost" type="button" data-act="change" data-a="'+t.id+'">Change</button></div></div>';
      return '<div class="card">'+top+'<div class="mut">No guess yet. Nothing like this in your history.</div><div class="btns"><button class="cta" type="button" data-act="change" data-a="'+t.id+'">Choose a category</button></div></div>';
    }).join('');
  }
  var list=S.txns.filter(function(t){
    if(f!=='All'&&!(t.st==='ok'&&t.cat===f))return false;
    if(q&&(t.m+' '+dispCat(t)).toLowerCase().indexOf(q)<0)return false;return true});
  if(!list.length)return '<div class="card soft"><b>No payments found</b><div class="p2">Try another word or clear the filter.</div></div>';
  var days=[];list.forEach(function(t){if(days.indexOf(t.d)<0)days.push(t.d)});
  return days.map(function(d){return '<div><div class="daylab">'+d+'</div>'+list.filter(function(t){return t.d===d}).map(rowHTML).join('')+'</div>'}).join('');
}
VIEWS.activity=function(){
  var tags=S.txns.filter(function(t){return t.st!=='ok'}).length;
  var fl=['All','Needs tagging'].concat(['Food','Transport','Groceries','Bills','Health']);
  var h='<div class="top"><h1 class="h1">Activity</h1><button class="icobtn" type="button" data-act="search" aria-label="Search payments">'+ic(S.search?'x':'search')+'</button></div>';
  if(S.search)h+='<input class="inp" id="q" type="search" placeholder="Search by merchant or category" aria-label="Search payments" value="'+esc(S.q)+'">';
  h+='<div class="chips x" role="group" aria-label="Filter">'+fl.map(function(c){return '<button class="chip" type="button" aria-pressed="'+(S.filter===c)+'" data-act="filter" data-a="'+c+'">'+(c==='Needs tagging'?'Needs tagging '+tags:c)+'</button>'}).join('')+'</div>';
  return h+'<div class="stack" id="alist">'+activityListHTML()+'</div>';
};

VIEWS.budgets=function(){
  var ms=monthSpent(),left=S.month.budget-ms,perDay=Math.max(left/S.month.daysLeft,0);
  var h='<div class="top"><h1 class="h1">Budgets</h1><button class="icobtn" type="button" data-act="push" data-a="cats" aria-label="Categories and merchants">'+ic('sliders')+'</button></div>';
  h+='<div class="card"><div class="mrow"><span>November limit</span><span>'+S.month.daysLeft+' days to go</span></div><div class="big">'+fmt(left)+' <span class="mut" style="font-family:var(--body);font-size:14px">left</span></div><div class="track"><i style="width:'+Math.min(ms/S.month.budget*100,100)+'%"></i><u style="left:'+S.month.elapsed*100+'%"></u></div><div class="mrow"><span>'+fmt(ms)+' of '+fmt(S.month.budget)+'</span><span>About '+fmt(perDay)+' a day</span></div></div>';
  var rows=CAT_ORDER.map(function(c){return {c:c,sp:catSpent(c),lim:S.cats[c].limit}}).sort(function(a,b){return b.sp/b.lim-a.sp/a.lim});
  var ovr=rows.filter(function(r){return r.sp>r.lim})[0],spare=rows.filter(function(r){return !ovr||r.c!==ovr.c}).filter(function(r){return r.lim-r.sp>=600}).sort(function(a,b){return (b.lim-b.sp)-(a.lim-a.sp)})[0];
  if(ovr&&spare&&!S.keepOver)h+='<div class="card warn"><div class="mrow" style="color:inherit"><b style="color:inherit">A gentle heads-up</b>'+ic('alert')+'</div><div>'+ovr.c+' is '+fmt(ovr.sp-ovr.lim)+' over. '+spare.c+' has '+fmt(spare.lim-spare.sp)+' to spare.</div><div class="btns"><button class="cta w" type="button" data-act="shift" data-a="'+ovr.c+'" data-b="'+spare.c+'">Move ₹500 to '+ovr.c+'</button><button class="ghost" type="button" data-act="keep">Keep as is</button></div></div>';
  h+='<div class="stack">'+rows.map(function(r){
    var p=r.sp/r.lim,over=p>1,close=p>=.8&&!over;
    var b=over?'<span class="badge2 w">Over by '+fmt(r.sp-r.lim)+'</span>':close?'<span class="badge2 w">Close to limit</span>':'<span class="badge2">On track</span>';
    return '<button class="card bcard" type="button" data-act="limit" data-a="'+r.c+'"><div class="r" style="gap:12px">'+catIcon(r.c,true)+'<div class="tx" style="flex:1"><div class="nm" style="font-weight:500">'+r.c+'</div><div class="mt" style="font-size:13px;color:var(--ink3)">'+fmt(r.sp)+' of '+fmt(r.lim)+'</div></div>'+b+'</div><div class="track'+(over?' o':'')+'"><i style="width:'+Math.min(p*100,100)+'%"></i><u style="left:'+S.month.elapsed*100+'%"></u></div></button>';
  }).join('')+'</div>';
  h+='<button class="ghost" type="button" data-act="addlimit">'+ic('plus')+'Add category limit</button>';
  return h+'<div class="group">'+tog('rollover','Carry over what is left','Unspent money in a category moves to next month.')+'</div>';
};

VIEWS.insights=function(){
  var wk=S.period==='week';
  var data=CAT_ORDER.map(function(c){return {c:c,v:wk?({Food:1450,Transport:620,Groceries:880,Bills:649,Shopping:0,Fun:240,Health:420})[c]:catSpent(c)}}).filter(function(x){return x.v>0}).sort(function(a,b){return b.v-a.v});
  var tot=data.map(function(x){return x.v}).reduce(sum,0),C=339.3,off=0;
  var segs=data.map(function(x){var len=x.v/tot*C,s='<circle cx="68" cy="68" r="54" fill="none" stroke="var(--c-'+CATS[x.c].k+')" stroke-width="16" stroke-dasharray="'+Math.max(len-3,1)+' '+C+'" stroke-dashoffset="'+(-off)+'"/>';off+=len;return s}).join('');
  var leg=data.slice(0,5).map(function(x){return '<div><i style="background:var(--c-'+CATS[x.c].k+')"></i>'+x.c+'<b>'+Math.round(x.v/tot*100)+'%</b></div>'}).join('');
  var days=wk?[62,80,45,70,55,95,40]:[55,72,60,68,64,100,48],names='MTWTFSS';
  var bars=days.map(function(v,i){return '<div class="c'+(v===100||v===95?' t':'')+'"><div class="bw"><i style="height:'+v+'%"></i></div><span>'+names[i]+'</span></div>'}).join('');
  var h='<div class="top"><h1 class="h1">Insights</h1></div><div class="seg" role="group" aria-label="Period"><button type="button" aria-pressed="'+!wk+'" data-act="period" data-a="month">Month</button><button type="button" aria-pressed="'+wk+'" data-act="period" data-a="week">Week</button></div>';
  h+='<div class="card"><div class="donutw"><div class="donut"><svg viewBox="0 0 136 136" role="img" aria-label="Spending by category">'+segs+'</svg><div class="mid2"><b>'+fmt(tot)+'</b>spent</div></div><div class="legend">'+leg+'</div></div></div>';
  var HM=[[0,1,0,1,1,1,0],[1,0,1,2,2,2,1],[1,1,2,2,3,3,2]],PN=['Morning','Midday','Evening'],DN=['Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday'],LV=['quiet','light','busy','busiest'];
  h+='<div class="card"><div class="sec"><h3>Spending rhythm</h3><span>Day and time</span></div><div class="hm" role="img" aria-label="Heatmap of spending by day and time of day. Friday and Saturday evenings are busiest."><span></span>'+names.split('').map(function(n){return '<span class="hl">'+n+'</span>'}).join('')+HM.map(function(r,ri){return '<span class="hl">'+PN[ri]+'</span>'+r.map(function(l,ci){return '<i class="l'+l+'" title="'+DN[ci]+' '+PN[ri].toLowerCase()+': '+LV[l]+'"></i>'}).join('')}).join('')+'</div><div class="hleg"><span>Quieter</span><i class="l0"></i><i class="l1"></i><i class="l2"></i><i class="l3"></i><span>Busier</span></div><div class="p2">Friday and Saturday evenings are your busiest time, about ₹1,100 on average.</div></div>';
  h+='<div class="tiles2"><div class="tile g"><b>−'+fmt(2100)+'</b><span>vs last '+(wk?'week':'month')+', overall</span></div><div class="tile"><b>Food −12%</b><span>Fewer delivery orders</span></div></div>';
  h+='<div class="card"><div class="sec"><h3>Top places</h3><span>November</span></div>'+[['Swiggy','Food',1820,'11 payments'],['BigBasket','Groceries',2210,'4 payments'],['Uber','Transport',1240,'7 payments']].map(function(m){return '<div class="row" style="min-height:56px">'+catIcon(m[1],true)+'<div class="tx"><div class="nm">'+m[0]+'</div><div class="mt">'+m[3]+'</div></div><div class="am">'+fmt(m[2])+'</div></div>'}).join('')+'</div>';
  h+='<button class="card soft bcard" type="button" data-act="push" data-a="habits"><div class="r" style="gap:12px">'+ic('spark')+'<div class="tx" style="flex:1"><b>What it has learned</b><div class="p2">3 habits and 2 recurring bills</div></div>'+ic('chev','s')+'</div></button>';
  return h;
};

VIEWS.txn=function(){
  var t=findTx(S.sel);if(!t)return hd('Payment');
  var d=S.draft,by=t.st==='ok'?(t.by==='habit'?'Tagged by habit: weekday lunch':t.by==='merchant'?'Tagged by a merchant rule':'Tagged by you'):'Not tagged yet';
  var h=hd('Payment');
  h+='<div style="text-align:center"><div class="big" style="font-size:56px">'+fmt(t.amt)+'</div><div class="mut">'+esc(t.d)+', '+esc(t.t)+'</div></div>';
  h+='<div class="stack"><div class="glab">Category</div><div class="chips x" role="group" aria-label="Category">'+CAT_ORDER.map(function(c){return '<button class="chip" type="button" aria-pressed="'+(d.cat===c)+'" data-act="dcat" data-a="'+c+'">'+c+'</button>'}).join('')+'</div></div>';
  h+='<div class="group"><div class="field"><span class="k">Merchant name</span></div><div style="padding:0 16px 16px"><input class="inp" id="dm" aria-label="Merchant name" value="'+esc(d.m)+'"></div><div class="field"><span class="k">Account</span><span class="v">'+esc(t.pay||'HDFC ••4821')+'</span></div><div style="padding:12px 16px 16px"><div class="k mut" style="margin-bottom:8px">Note</div><input class="inp" id="dn" aria-label="Note" placeholder="Team lunch" value="'+esc(d.note)+'"></div></div>';
  h+='<div class="group"><button class="setrow" type="button" role="switch" aria-checked="'+d.always+'" data-act="dalways"><div class="tx"><div class="nm">Always tag '+esc(d.m||'this merchant')+(d.cat?' as '+d.cat:'')+'</div><div class="mt">Next time it will be saved for you</div></div><span class="sw'+(d.always?' on':'')+'"></span></button>';
  h+='<button class="setrow" type="button" data-act="dsms">'+ic('msg')+'<div class="tx"><div class="nm">Original message</div><div class="mt">'+by+'</div></div>'+ic(d.sms?'x':'chev','s')+'</button>'+(d.sms?'<div style="padding:0 16px 16px"><div class="smsbox">'+esc(t.sms||'Added by hand.')+'</div></div>':'')+'</div>';
  if(d.always)h+='<div class="seg" role="group" aria-label="When the rule applies"><button type="button" aria-pressed="'+(d.when==='any')+'" data-act="dwhen" data-a="any">Any time</button><button type="button" aria-pressed="'+(d.when==='near')+'" data-act="dwhen" data-a="near">Around '+esc(t.t)+'</button></div>';
  h+='<div class="group"><button class="setrow" type="button" role="switch" aria-checked="'+d.excl+'" data-act="dexcl"><div class="tx"><div class="nm">Leave out of today\'s allowance</div><div class="mt">For one-off or shared payments.</div></div><span class="sw'+(d.excl?' on':'')+'"></span></button></div>';
  h+='<div class="sticky"><button class="cta block" type="button" data-act="dsave">Save changes</button><button class="ghost block" type="button" data-act="ddel" style="'+(S.delArm?'border-color:var(--warn);color:var(--warn)':'')+'">'+ic('trash')+(S.delArm?'Tap again to delete':'Delete payment')+'</button></div>';
  return h;
};

VIEWS.habits=function(){
  var h=hd('What it has learned')+'<div class="p2">Patterns from your payments. It uses them to guess a category. Edit or forget any of them.</div>';
  h+='<div class="card"><div class="mrow"><b>Save without asking above</b><b id="thrv">'+S.set.threshold+'%</b></div><input class="range" id="thr" type="range" min="60" max="99" step="1" value="'+S.set.threshold+'" aria-label="Auto-save confidence"><div class="mut">Below this, it asks you first.</div></div>';
  if(!S.habits.length)h+='<div class="card soft"><b>Nothing learned yet</b><div class="p2">Tag a few payments and patterns will appear here.</div></div>';
  h+=S.habits.map(function(x){
    var dots=x.dots.map(function(hr){return '<i style="left:'+(hr/24*100)+'%"></i>'}).join('');
    var on=x.active!==false;
    return '<div class="card"><div class="mrow"><b style="font-size:16px">'+x.name+'</b><span class="badge2'+(on?'':' m')+'">'+(on?x.conf+'% sure':'Paused')+'</span></div><div class="p2">'+x.when+' · '+x.amt+'</div><div class="r" style="gap:8px">'+catIcon(x.cat,true)+'<span>Tagged '+x.cat+' · seen '+x.n+' times</span></div><div class="tl" aria-hidden="true">'+dots+'<small style="left:0">12 am</small><small style="left:46%">12 pm</small><small style="right:0">12 am</small></div><div class="btns" style="margin-top:12px"><button class="ghost" type="button" data-act="hpause" data-a="'+x.id+'">'+(on?'Pause':'Resume')+'</button><button class="ghost" type="button" data-act="forget" data-a="'+x.id+'">'+ic('trash','s')+'Forget</button></div></div>';
  }).join('');
  if(S.emerge)h+='<div class="card soft"><div class="mrow"><b>A new pattern</b><span class="badge2">1 to review</span></div><div>Cult.fit, ₹1,299 on the 5th, three months in a row. Tag it Health automatically?</div><div class="btns"><button class="cta" type="button" data-act="emyes">Yes, automate</button><button class="ghost" type="button" data-act="emno">Not now</button></div></div>';
  h+='<div class="glab">Recurring bills found</div><div class="group">'+S.bills.map(function(b){return '<div class="setrow">'+catIcon(b.cat,true)+'<div class="tx"><div class="nm">'+b.n+'</div><div class="mt">'+b.when+'</div></div><b>'+fmt(b.amt)+'</b></div>'}).join('')+'</div>';
  return h;
};

VIEWS.cats=function(){
  var m=S.bTab==='Merchants';
  var h=hd('Categories','<button class="icobtn" type="button" data-act="newcat" aria-label="Add category">'+ic('plus')+'</button>');
  h+='<div class="seg" role="group" aria-label="View"><button type="button" aria-pressed="'+!m+'" data-act="btab" data-a="Categories">Categories</button><button type="button" aria-pressed="'+m+'" data-act="btab" data-a="Merchants">Merchants</button></div>';
  if(!m){
    h+='<div class="group">'+CAT_ORDER.map(function(c){var n=S.merchants.filter(function(x){return x.cat===c}).length;return '<button class="setrow" type="button" data-act="limit" data-a="'+c+'">'+catIcon(c)+'<div class="tx"><div class="nm">'+c+'</div><div class="mt">Limit '+fmt(S.cats[c].limit)+' · '+n+(n===1?' merchant':' merchants')+'</div></div>'+ic('chev','s')+'</button>'}).join('')+'</div>';
  }else{
    h+='<div class="card soft"><b>These look like the same place</b><div class="p2">SWIGGY INSTAMART and Swiggy</div><div class="btns"><button class="cta" type="button" data-act="merge">'+ic('merge','s')+'Merge into Swiggy</button></div></div>';
    h+='<div class="stack">'+S.merchants.map(function(x){return '<div class="card"><div class="r" style="gap:12px">'+catIcon(x.cat,true)+'<div class="tx" style="flex:1"><b>'+x.n+'</b><div class="mut">'+x.cat+'</div></div><span class="badge2 m">'+x.al.length+(x.al.length===1?' name':' names')+'</span></div><div class="mut" style="font-size:13px">'+x.al.map(esc).join(' · ')+'</div></div>'}).join('')+'</div>';
  }
  return h;
};

VIEWS.settings=function(){
  var h=hd('Settings');
  h+='<div class="glab">Capture</div><div class="group">'+tog('sms','Read payment SMS','Only bank and UPI messages. Everything stays on this phone.')+tog('notif','Notification access','Also catches UPI app alerts.')+'<div class="setrow" style="flex-direction:column;align-items:stretch;gap:8px"><div class="nm" style="font-weight:500">Pop-up style</div><div class="seg" role="group" aria-label="Pop-up style"><button type="button" aria-pressed="'+(S.set.popup==='ask')+'" data-act="popup" data-a="ask">Ask every time</button><button type="button" aria-pressed="'+(S.set.popup==='auto')+'" data-act="popup" data-a="auto">Save when sure</button></div></div></div>';
  h+='<div class="glab">Privacy</div><div class="group">'+tog('lock','App lock','Use your fingerprint or screen lock.')+tog('raw','Keep original message text','Off by default. Only amounts and merchants are stored.')+link('push','habits','spark','Learned habits','3 patterns')+'</div>';
  h+='<div class="glab">Data</div><div class="group">'+tog('backup','Back up to Google Drive','Encrypted, in your own account.')+link('export','x','download','Export as CSV')+link('rescan','x','refresh','Rescan past messages','Finds payments it missed')+link('push','cats','sliders','Categories and merchants')+'</div>';
  h+='<div class="group"><button class="setrow" type="button" data-act="reset" style="color:var(--warn)">'+ic('trash')+'<div class="tx"><div class="nm">'+(S.resetArm?'Tap again to reset':'Reset learned habits')+'</div><div class="mt" style="color:var(--ink3)">Your payments stay. It starts learning again.</div></div></button>'+link('push','onboarding','leaf','Show onboarding')+'</div>';
  return h;
};

VIEWS.onboarding=function(){
  var s=S.ob,dots='<div class="dots" aria-label="Step '+(s+1)+' of 3">'+[0,1,2].map(function(i){return '<i'+(i===s?' class="on"':'')+'></i>'}).join('')+'</div>';
  var on=Object.keys(S.perms).filter(function(k){return S.perms[k]}).length,h='';
  if(s===0){
    h='<div style="display:flex;flex-direction:column;gap:20px;min-height:100%;justify-content:space-between"><div class="illus" style="margin-top:32px"><svg viewBox="0 0 220 220" width="200" height="200" role="img" aria-label="A calm water circle"><defs><clipPath id="oc"><circle cx="110" cy="110" r="104"/></clipPath></defs><g clip-path="url(#oc)"><path class="wave2" d="M0 14Q27.5 2 55 14T110 14T165 14T220 14T275 14T330 14T385 14T440 14V260H0Z" transform="translate(0 90)"/><path class="wave1" d="M0 12Q27.5 0 55 12T110 12T165 12T220 12T275 12T330 12T385 12T440 12V260H0Z" transform="translate(0 94)"/></g><circle class="ringline" cx="110" cy="110" r="104"/></svg></div>'
    +'<div class="stack"><h1 class="h1" style="font-size:36px">Know where your money goes, without typing it in.</h1><div class="stack" style="gap:16px;margin-top:8px">'+[['msg','Notices payments on its own'],['spark','Learns your routine, so tagging gets faster'],['shield','Stays on your phone']].map(function(x){return '<div class="r" style="gap:12px"><span class="ci s" style="--c:var(--accent)">'+ic(x[0])+'</span><span class="p2">'+x[1]+'</span></div>'}).join('')+'</div></div>'
    +'<div class="stack">'+dots+'<button class="cta block" type="button" data-act="obnext">Get started</button><button class="ghost" type="button" data-act="obdone">Add expenses by hand</button></div></div>';
  }else if(s===1){
    var P=[['sms','msg','Read payment SMS','Only bank and UPI messages.','Personal chats and one-time codes are ignored.'],['notif','bell','Notification access','Catches UPI app alerts too.','Message previews and social alerts are ignored.'],['overlay','layers','Quick pop-up','Shows the tag card over other apps.','Fades away by itself if you ignore it.'],['battery','battery','Keep running','Stops the phone pausing capture.','Uses very little battery.']];
    h='<div class="stack" style="gap:20px"><div><h1 class="h1">Let it notice payments</h1><div class="p2" style="margin-top:8px">Every step is optional. You can add expenses by hand at any time.</div></div><div class="group">'+P.map(function(p){return '<div class="permrow"><span class="ci s" style="--c:var(--accent)">'+ic(p[1])+'</span><div class="tx"><div class="nm">'+p[2]+'</div><div class="mt">'+p[3]+'</div><div class="rea">'+ic('shield','s')+p[4]+'</div></div><button class="chip" type="button" aria-pressed="'+S.perms[p[0]]+'" data-act="perm" data-a="'+p[0]+'">'+(S.perms[p[0]]?ic('check','s')+'On':'Allow')+'</button></div>'}).join('')+'</div><div class="mut" style="text-align:center">'+on+' of 4 turned on</div>'+dots+'<button class="cta block" type="button" data-act="obnext">Continue</button><button class="ghost" type="button" data-act="obdone">Add manually instead</button></div>';
  }else{
    h='<div style="display:flex;flex-direction:column;gap:20px;min-height:100%;justify-content:center;text-align:center;align-items:center"><span class="ci" style="--c:var(--accent);width:72px;height:72px;border-radius:24px">'+ic('check')+'</span><h1 class="h1">You\'re set</h1><div class="p2">'+(on?on+' of 4 permissions are on.':'No permissions are on yet.')+' Try a test payment to see the pop-up.</div><div class="stack" style="width:100%">'+dots+'<button class="cta block" type="button" data-act="sim">Try a test payment</button><button class="ghost" type="button" data-act="obdone">Go to Home</button></div></div>';
  }
  return h;
};

VIEWS.other=function(){
  return '<div class="hostapp"><div class="mrow" style="color:inherit"><b style="color:inherit;font-size:18px">Maps</b><span>other app</span></div><div class="hb" style="height:48px"></div><div class="hb" style="height:300px"></div><div class="hb" style="height:56px"></div><div class="hb" style="height:56px"></div><div class="hb" style="height:56px"></div></div>';
};

VIEWS.notif=function(){
  var s=S.notif,cats=['Food','Groceries','Transport'];
  var n1=s?'<div class="notif"><div class="nh"><span>'+ic('wallet','s')+'Expense tracker</span><span>now</span></div><b>Saved: ₹142 at Swiggy</b><div class="mut">Tagged as '+s+'.</div><div class="btns"><button class="ghost" type="button" data-act="notundo">Undo</button></div></div>'
  :'<div class="notif"><div class="nh"><span>'+ic('wallet','s')+'Expense tracker</span><span>now</span></div><b>₹142 at Swiggy</b><div class="mut">Looks like Food. Tap a category to save.</div><div class="chips">'+cats.map(function(c,i){return '<button class="chip" type="button" aria-pressed="'+(i===0)+'" data-act="notcat" data-a="'+c+'">'+c+'</button>'}).join('')+'</div></div>';
  return '<div class="sys"><div class="clock">1:14</div><div class="clockd">Monday, 23 November</div>'+n1+'<div class="notif"><div class="nh"><span>'+ic('wallet','s')+'Expense tracker</span><span>9:02 am</span></div><b>₹200 at Metro card</b><div class="mut">Saved as Transport. Undo?</div><div class="btns"><button class="ghost" type="button" data-act="noop">Undo</button><button class="ghost" type="button" data-act="noop">Change</button></div></div><div class="mut" style="text-align:center;padding:0 24px">This is what appears when the pop-up permission is off. Confident guesses save themselves.</div></div>';
};

VIEWS.alerts=function(){
  return '<div class="sys"><div class="notif" style="margin-top:8px"><div class="nh"><span>'+ic('target','s')+'Budgets</span><span>now</span></div><b>80% of your Food limit used</b><div class="mut">₹4,800 of ₹6,000, with 7 days to go.</div><div class="btns"><button class="cta" type="button" data-act="tab" data-a="budgets">View budget</button><button class="ghost" type="button" data-act="noop">Dismiss</button></div></div>'
  +'<div class="glab" style="margin-top:12px">Inside the app</div>'
  +'<div class="card"><div class="r" style="gap:12px">'+catIcon('Food',true)+'<div class="tx" style="flex:1"><div class="nm" style="font-weight:500">Food</div><div class="mt" style="font-size:13px;color:var(--ink3)">₹4,800 of ₹6,000</div></div><span class="badge2 w">Close to limit</span></div><div class="track"><i style="width:80%"></i><u style="left:73%"></u></div><div class="mut">About ₹170 a day keeps you on track.</div></div>'
  +'<div class="card"><div class="r" style="gap:12px">'+catIcon('Shopping',true)+'<div class="tx" style="flex:1"><div class="nm" style="font-weight:500">Shopping</div><div class="mt" style="font-size:13px;color:var(--ink3)">₹2,690 of ₹2,500</div></div><span class="badge2 w">Over by ₹190</span></div><div class="track o"><i style="width:100%"></i><u style="left:73%"></u></div><div class="mut">No more shopping alerts this month unless you raise the limit.</div></div></div>';
};

VIEWS.widgets=function(){
  var left=Math.max(S.day.budget-spentToday(),0),lv=left/S.day.budget,y=4+76*(1-lv);
  var rows=['Food','Transport','Groceries'].map(function(c){var p=Math.min(catSpent(c)/S.cats[c].limit*100,100);return '<div><div class="mrow" style="font-size:13px"><span>'+c+'</span><span>'+fmt(catSpent(c))+'</span></div><div class="track"><i style="width:'+p+'%"></i></div></div>'}).join('');
  return '<div class="sys"><div class="clock" style="font-size:56px;margin-top:8px">1:14</div><div class="clockd">Monday, 23 November</div>'
  +'<div class="r" style="gap:12px;align-items:stretch"><div class="wg" style="width:150px;align-items:center;flex:none"><div class="mini"><svg viewBox="0 0 84 84"><defs><clipPath id="mc"><circle cx="42" cy="42" r="40"/></clipPath></defs><g clip-path="url(#mc)"><rect x="0" y="'+y+'" width="84" height="84" fill="var(--water)" opacity=".6"/></g><circle cx="42" cy="42" r="40" fill="none" stroke="var(--line)" stroke-width="1.5"/></svg><b>'+fmt(left)+'</b></div><div class="wl">left today</div></div>'
  +'<div class="wg" style="flex:1;justify-content:center"><div class="wl">Quick add</div><div class="chips">'+['Food','Transport','Groceries'].map(function(c){return '<button class="chip" type="button" data-act="wchip" data-a="'+c+'">'+c+'</button>'}).join('')+'</div></div></div>'
  +'<div class="wg"><div class="mrow"><b>Budgets</b><span>November</span></div>'+rows+'</div>'
  +'<div class="mut" style="text-align:center">Small, quick add, and budgets. Tapping a chip opens the pop-up with that category ready.</div></div>';
};

VIEWS.shortcuts=function(){
  return '<div class="sys"><div class="glab" style="margin-top:8px">Quick Settings tile</div><div class="tiles2"><button class="tile2 on" type="button" data-act="add">'+ic('wallet')+'<b style="font-weight:600">Add expense</b><span style="font-size:13px;opacity:.8">Tap to open</span></button><div class="tile2">'+ic('wifi')+'<b style="font-weight:600">Wi-Fi</b></div></div>'
  +'<div class="notif"><div class="nh"><span>'+ic('wallet','s')+'Expense tracker</span><span>pinned</span></div><b>'+fmt(Math.max(S.day.budget-spentToday(),0))+' left today</b><div class="btns"><button class="cta" type="button" data-act="add">Add expense</button><button class="ghost" type="button" data-act="tab" data-a="home">Open</button></div></div><div class="mut" style="padding:0 8px">Optional. Off by default.</div>'
  +'<div class="glab" style="margin-top:8px">Long-press the app icon</div><div class="menu"><button type="button" data-act="add">'+ic('plus')+'Add expense</button><button type="button" data-act="gal" data-a="queue">'+ic('spark')+'Review '+tagCount()+' untagged</button><button type="button" data-act="tab" data-a="budgets">'+ic('target')+'Budgets</button></div></div>';
};

function tagCard(t){
  var g=t.guess,icon=g?catIcon(g):'<span class="ci" style="--c:var(--ink3)">'+ic('tag')+'</span>';
  var top='<div class="r2">'+icon+'<div class="tx"><div class="nm">'+esc(t.m)+'</div><div class="mt">'+esc(t.d)+', '+esc(t.t)+'</div></div><div class="am">'+fmt(t.amt)+'</div></div>';
  if(g)return '<div class="card">'+top+'<div class="mrow"><span>Looks like <b>'+g+'</b></span><span class="badge2'+(t.conf<70?' w':'')+'">'+t.conf+'% sure</span></div><div class="btns"><button class="cta" type="button" data-act="confirm" data-a="'+t.id+'">Confirm</button><button class="ghost" type="button" data-act="change" data-a="'+t.id+'">Change</button></div></div>';
  return '<div class="card">'+top+'<div class="mut">No guess yet.</div><div class="btns"><button class="cta" type="button" data-act="change" data-a="'+t.id+'">Choose a category</button></div></div>';
}
VIEWS.skeleton=function(){return '<div role="status" class="vh">Loading your day</div><div class="top"><div><div class="sk" style="width:120px;height:16px"></div><div class="sk" style="width:200px;height:34px;margin-top:8px"></div></div><div class="sk" style="width:48px;height:48px;border-radius:24px"></div></div><div class="hero"><div class="sk" style="width:232px;height:232px;border-radius:50%"></div><div class="sk" style="width:180px;height:32px;border-radius:16px"></div></div><div class="sk" style="height:200px;border-radius:24px"></div><div class="sk" style="height:140px;border-radius:24px"></div>'};
