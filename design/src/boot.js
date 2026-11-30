(function boot(){
  var gh='',so='';
  GAL.forEach(function(grp){
    gh+='<h2>'+grp.g+'</h2>'+grp.i.map(function(i){return '<button type="button" data-act="gal" data-a="'+i[0]+'">'+i[1]+'</button>'}).join('');
    so+='<optgroup label="'+grp.g+'">'+grp.i.map(function(i){return '<option value="'+i[0]+'">'+i[1]+'</option>'}).join('')+'</optgroup>';
  });
  $('#gal').innerHTML=gh;$('#gsel').innerHTML=so;
  $('#sim').addEventListener('click',simulate);
  S.loading=true;render();setTimeout(function(){S.loading=false;render()},800);
})();
