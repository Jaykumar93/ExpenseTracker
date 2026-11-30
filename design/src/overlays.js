var MORE=['Shopping','Fun','Health'];
function chipsFor(act,cur,list){return list.map(function(c){return '<button class="chip" type="button" aria-pressed="'+(cur===c)+'" data-act="'+act+'" data-a="'+c+'">'+c+'</button>'}).join('')}
function amtText(a){return fmt(parseInt(a,10)||0)}
function sheetInner(){
  var o=S.sheet;if(!o)return '';
  if(o.t==='capture'){
    var base=['Food','Groceries','Transport','Bills'],list=base.concat(o.more||MORE.indexOf(o.cat)>=0?MORE:[]);
    return '<div class="grip"></div><div class="sh-top"><span>'+ic('msg','s')+' HDFC · 1:14 pm</span><button class="later" type="button" data-act="later">Later</button></div>'
    +'<div class="sh-main"><div><div class="nm">Swiggy</div><div class="src">Paid by UPI</div></div><div class="sh-amt">₹142</div></div>'
    +'<div class="why">'+(o.cat==='Food'?'Looks like Food. You usually pay for lunch around now.':'You picked '+o.cat+'. It will remember this for Swiggy.')+'</div>'
    +'<div class="chips" role="group" aria-label="Category">'+chipsFor('capcat',o.cat,list)+(o.more||MORE.indexOf(o.cat)>=0?'':'<button class="chip" type="button" data-act="capmore">More</button>')+'</div>'
    +(o.noteOpen?'<div><label class="mut" for="cnote">Note</label><input class="inp" id="cnote" placeholder="Team lunch" value="'+esc(o.note)+'" style="margin-top:6px"></div>':'')
    +'<div class="btns"><button class="cta" type="button" data-act="capsave" style="flex:2;min-height:56px;font-size:16px">Save as '+o.cat+'</button>'+(o.noteOpen?'':'<button class="ghost" type="button" data-act="capnote" style="min-height:56px">'+ic('edit','s')+'Note</button>')+'</div><div class="timer" aria-hidden="true"><i></i></div>';
  }
  if(o.t==='quick'){
    var keys=['1','2','3','4','5','6','7','8','9','00','0','del'];
    return '<div class="grip"></div><div class="sh-top"><b style="font-size:18px;color:var(--ink)">Add expense</b><button class="icobtn" type="button" data-act="close" aria-label="Close">'+ic('x')+'</button></div>'
    +'<div class="amtbig" id="amtbig" tabindex="-1" role="status" style="'+((parseInt(o.amt,10)||0)?'':'color:var(--ink3)')+'">'+amtText(o.amt)+'</div><div class="err" role="alert">'+(o.err?'Enter an amount first':'')+'</div>'
    +'<div class="chips" style="justify-content:center">'+[50,100,500].map(function(n){return '<button class="chip" type="button" data-act="qadd" data-a="'+n+'" aria-label="Add '+n+' rupees">+₹'+n+'</button>'}).join('')+'</div>'
    +'<div class="pad">'+keys.map(function(k){return '<button class="keyb" type="button" data-act="pad" data-a="'+k+'" aria-label="'+(k==='del'?'Delete':k)+'">'+(k==='del'?ic('back'):k)+'</button>'}).join('')+'</div>'
    +'<div class="chips x" role="group" aria-label="Category">'+chipsFor('qcat',o.cat,CAT_ORDER)+'</div>'
    +'<div class="seg" role="group" aria-label="Paid with">'+['Cash','UPI','Card'].map(function(p){return '<button type="button" aria-pressed="'+((o.pay||'Cash')===p)+'" data-act="qpay" data-a="'+p+'">'+p+'</button>'}).join('')+'</div>'
    +'<div><label class="mut" for="qnote">Note</label><input class="inp" id="qnote" placeholder="Optional" value="'+esc(o.note)+'" style="margin-top:6px"></div>'
    +'<div class="shsticky"><button class="cta block" type="button" data-act="qsave" style="min-height:56px;font-size:16px">Save expense</button></div>';
  }
  if(o.t==='catpick'){
    var t=findTx(o.id);
    return '<div class="grip"></div><div><b style="font-size:18px">Choose a category</b><div class="mut">'+esc(t?t.m:'')+' · '+fmt(t?t.amt:0)+'</div></div><div class="chips">'+chipsFor('pickcat','',CAT_ORDER)+'</div><button class="ghost" type="button" data-act="close">Cancel</button>';
  }
  if(o.t==='limit'){
    var c=o.cat;
    return '<div class="grip"></div><div class="sh-top"><b style="font-size:18px;color:var(--ink)">'+(o.adding?'Add a limit':c+' limit')+'</b><button class="icobtn" type="button" data-act="close" aria-label="Close">'+ic('x')+'</button></div>'
    +(o.adding?'<div class="chips x" role="group" aria-label="Category">'+chipsFor('lcat',c,CAT_ORDER)+'</div>':'<div class="r" style="gap:12px">'+catIcon(c)+'<div><div class="mut">Spent so far</div><b>'+fmt(catSpent(c))+'</b></div></div>')
    +'<label class="mut" for="lamt">Monthly limit</label><div class="stepper"><button class="icobtn" type="button" data-act="lstep" data-a="-500" aria-label="Lower by 500">−</button><input class="inp" id="lamt" inputmode="numeric" aria-label="Monthly limit in rupees" aria-invalid="'+(!!o.err)+'" value="'+(o.amt||0).toLocaleString('en-IN')+'"><button class="icobtn" type="button" data-act="lstep" data-a="500" aria-label="Raise by 500">+</button></div>'
    +'<div class="err" role="alert">'+(o.err?'Enter a limit above zero':'')+'</div>'
    +'<div><div class="mut" style="margin-bottom:8px">Warn me at</div><div class="chips">'+[70,80,90].map(function(p){return '<button class="chip" type="button" aria-pressed="'+(o.thr===p)+'" data-act="lthr" data-a="'+p+'">'+p+'%</button>'}).join('')+'</div></div>'
    +'<div class="btns"><button class="ghost" type="button" data-act="close">Cancel</button><button class="cta" type="button" data-act="lsave">Save limit</button></div>';
  }
  return '';
}
function openSheet(o){
  var s={amt:'0',cat:'Food',note:'',more:false,err:false,thr:80};
  for(var k in o)s[k]=o[k];
  if(o.t==='limit'){s.amt=S.cats[o.cat]?S.cats[o.cat].limit:0;s.thr=80}
  S.sheet=s;
  var ov=$('#ov');
  ov.innerHTML='<div class="scrim" data-act="close"></div><div class="sheet" role="dialog" aria-modal="true" aria-label="'+(s.t==='capture'?'Tag this payment':s.t==='quick'?'Add expense':s.t==='limit'?'Set a limit':'Choose a category')+'" id="sheetbody" tabindex="-1">'+sheetInner()+'</div>';
  S._ret=document.activeElement;$('#scr').inert=true;$('#nav').inert=true;ov.classList.add('on');
  requestAnimationFrame(function(){requestAnimationFrame(function(){ov.classList.add('open');var sb=$('#sheetbody');if(sb)sb.focus({preventScroll:true})})});
  clearTimeout(S._ct);if(s.t==='capture')S._ct=setTimeout(function(){closeSheet()},20000);
}
function closeSheet(instant){
  var ov=$('#ov');S.sheet=null;clearTimeout(S._ct);ov.classList.remove('open');$('#scr').inert=false;$('#nav').inert=false;if(!instant&&S._ret&&document.contains(S._ret)&&S._ret.focus)S._ret.focus({preventScroll:true});
  if(instant){ov.classList.remove('on');ov.innerHTML='';return}
  setTimeout(function(){if(!S.sheet){ov.classList.remove('on');ov.innerHTML=''}},340);
}
function refreshSheet(){var b=$('#sheetbody');if(b)b.innerHTML=sheetInner()}
function showPill(o){
  var p=$('#pill');S.pill=o;
  p.innerHTML=catIcon(o.cat,true)+'<div class="tx"><b>Saved as '+o.cat+'</b><span>'+fmt(o.amt)+' · '+esc(o.m)+'</span></div><button class="chip" type="button" data-act="pillundo">Undo</button>';
  p.classList.add('on');clearTimeout(S._pt);S._pt=setTimeout(hidePill,6000);
}
function hidePill(){$('#pill').classList.remove('on');clearTimeout(S._pt)}
function flagNew(){setTimeout(function(){S.txns.forEach(function(t){delete t._new})},900)}
function sheetAct(n,a,b,el){
  var o=S.sheet;
  switch(n){
    case 'close':closeSheet();break;
    case 'later':addTx({m:'Swiggy',guess:'Food',conf:91,st:'guess',amt:142,t:'1:14 pm'});S.txns[0]._new=true;flagNew();closeSheet();render();toast('Saved to your review list');break;
    case 'capcat':o.cat=a;refreshSheet();break;
    case 'capmore':o.more=true;refreshSheet();break;
    case 'capnote':o.noteOpen=true;refreshSheet();var cn=$('#cnote');if(cn)cn.focus();break;
    case 'capsave':addTx({m:'Swiggy',cat:o.cat,amt:142,t:'1:14 pm',note:o.note,sms:'HDFC Bank: Rs.142.00 debited from a/c XX4821 to SWIGGY*8812 via UPI. Ref 619520014.'});S.txns[0]._new=true;flagNew();var cc=o.cat;closeSheet();render();toast('Saved to '+cc+'. Your lunch habit got stronger.');break;
    case 'qcat':o.cat=a;refreshSheet();break;
    case 'qpay':o.pay=a;refreshSheet();break;
    case 'qadd':o.amt=String(Math.min((parseInt(o.amt,10)||0)+parseInt(a,10),9999999));o.err=false;refreshSheet();break;
    case 'pad':
      if(a==='del')o.amt=o.amt.length>1?o.amt.slice(0,-1):'0';
      else if(o.amt.length<7)o.amt=(o.amt==='0'?'':o.amt)+a;
      if(!o.amt)o.amt='0';o.err=false;refreshSheet();break;
    case 'qsave':
      var v=parseInt(o.amt,10)||0;if(!v){o.err=true;refreshSheet();var ab=$('#amtbig');if(ab)ab.focus();return}
      addTx({m:(o.note||'').trim()||'Cash expense',cat:o.cat,amt:v,t:'Just now',pay:o.pay||'Cash'});S.txns[0]._new=true;flagNew();var qc=o.cat;closeSheet();render();toast('Saved to '+qc);break;
    case 'pickcat':
      var t=findTx(o.id);if(t){t.cat=a;t.st='ok';t.by='you'}closeSheet();render();toast((t?t.m:'Payment')+' saved to '+a);break;
    case 'lcat':o.cat=a;o.amt=S.cats[a].limit;refreshSheet();break;
    case 'lstep':o.amt=Math.max((parseInt(o.amt,10)||0)+parseInt(a,10),0);o.err=false;refreshSheet();break;
    case 'lthr':o.thr=parseInt(a,10);refreshSheet();break;
    case 'lsave':
      var lv=parseInt(o.amt,10)||0;if(lv<=0){o.err=true;refreshSheet();var la=$('#lamt');if(la)la.focus();return}
      S.cats[o.cat].limit=lv;var lc=o.cat,lt=o.thr;closeSheet();render();toast(lc+' limit set to '+fmt(lv)+'. Warning at '+lt+'%.');break;
    case 'pillundo':
      hidePill();toast('Undone');break;
  }
}
