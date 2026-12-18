const $=id=>document.getElementById(id), call=(c,s='')=>Phone.action(c,s)
let cfg=JSON.parse(localStorage.draft||'null')||{points:[[26.9124,75.7873]],route:false,speed:5,altitude:0,accuracy:5,timer:0,loop:false}
let state={},live=false,timer,layer=L.layerGroup(),dot,follow=false
const map=L.map('map',{zoomControl:false}).setView(cfg.points[0],13)
map.attributionControl.setPrefix(false)
L.control.zoom({position:'bottomright'}).addTo(map)
const tiles=L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap contributors</a>'}).addTo(map)
let warned=false
tiles.on('tileerror',()=>{if(!warned){warned=true;notice('Map unavailable • Check internet or enter coordinates')}})
layer.addTo(map)
map.on('click',e=>pick([e.latlng.lat,e.latlng.lng])).on('dragstart',()=>follow=false)
function notice(t){clearTimeout(timer);if($('sheet').open){$('note').textContent=t;return}
 $('toast').textContent=t;$('toast').hidden=false;timer=setTimeout(()=>$('toast').hidden=true,4300)}
function dismiss(){if(!$('sheet').open)return false;$('sheet').close();return true}
function show(title,html=''){$('heading').textContent=title;$('panel').innerHTML=html;$('note').textContent='';$('sheet').showModal()}
function item(text,fn){let b=document.createElement('button');b.textContent=text;b.onclick=fn;$('panel').append(b)}
const valid=p=>p.length===2&&Math.abs(p[0])<=90&&Math.abs(p[1])<=180
const fmt=p=>p.map(n=>n.toFixed(5)).join(',  ')
function pick(p){
 if(live)return notice('Stop GPS before editing')
 if(!valid(p))return notice('Invalid coordinates')
 if(cfg.route){if(cfg.points.length>=10000)return notice('Maximum 10,000 points');cfg.points.push(p)}
 else cfg.points=[p]
 draw()
}
function mode(route){if(cfg.route===route)return
 if(!route&&cfg.points.length>1){show('Switch to single pin?','<p>Only the last point will remain in the editor. Save your route first to keep it.</p>');item('Keep last point',()=>{dismiss();cfg.points=cfg.points.slice(-1);cfg.route=false;draw()});return}
 cfg.route=route;draw()}
function undo(){if(cfg.points.length>1){cfg.points.pop();draw()}}
function fit(){follow=true;if(live)map.panTo(state.pos);else if(cfg.points.length===1)map.setView(cfg.points[0],15);else map.fitBounds(cfg.points,{padding:[50,70],maxZoom:17})}
function draw(){
 layer.clearLayers()
 let pts=cfg.points
 $('pin').className='grow '+(!cfg.route?'active':'');$('route').className='grow '+(cfg.route?'active':'')
 $('undo').hidden=!cfg.route;$('undo').disabled=pts.length<2
 if(pts.length>1)L.polyline(cfg.loop?[...pts,pts[0]]:pts,{color:'#1264e5',weight:5}).addTo(layer)
 pts.forEach((p,i)=>{if(pts.length<100||i===0||i===pts.length-1)L.circleMarker(p,{radius:i===pts.length-1?10:6,color:'#fff',weight:3,fillColor:i===0?'#092842':'#1664fa',fillOpacity:1}).addTo(layer)})
 try{localStorage.draft=JSON.stringify(cfg)}catch(e){notice('Storage full • Delete old saves')}
 render()
}
function render(){
 $('start').disabled=!!state.restoring
 $('real').textContent=state.restoring?'Checking…':'◎ Real Location'
 if($('restoreInfo') && $('sheet').open){
  $('restoreInfo').textContent=state.restored||'Simulation is off. The map shows your saved test pin.'
  $('restoreInfo').className=(state.restored||'').startsWith('Real location checked')?'good':''
  $('retryReal').disabled=!!state.restoring
 }
 powerUpdate()
 const line=$('providers')
 line.textContent=live?(state.providers||'Checking Android providers…'):(cfg.multi===false?'Android GPS':'Android GPS + Network + Fused')
 line.style.color=live&&/Unavailable|failed|Non-mock|Stale|Different|No fix|Unconfirmed/.test(line.textContent)?'#ffcc88':'#aabcce'
 const g=$('googleState')
 g.textContent=live?(cfg.google===false?'Google mock mode off':'Google • '+(state.fused||'Connecting…')):(cfg.google===false?'Google mock mode off':'Google Play services enabled')
 g.className=live && !g.textContent.includes('Mock verified')?'warn':''
 $('testPoint').hidden=!live||cfg.route
 $('modes').hidden=live;$('pad').hidden=!live||cfg.route||state.paused
 $('setup').textContent=live?(state.paused?'Paused':'● Live'):state.loc&&state.gps&&state.mock?'✓ Ready':'Setup'
 $('coords').textContent=fmt(live?state.pos:cfg.points[cfg.points.length-1])
 $('hint').textContent=!live&&state.restored?'Simulation off • Map shows test pin • Tap Real Location for status':live?((state.paused?'Paused • Holding pin':state.done?'At destination • Holding pin':cfg.route?cfg.speed+' km/h':'Drag the joystick to move')+(state.left?' • '+clock(state.left)+' left':'')):
 cfg.route?cfg.points.length+' points • Tap map to add • '+cfg.speed+' km/h':'Tap the map to set a test location'
 $('start').className='grow '+(live?'stop':'primary');$('start').textContent=live?'■ Stop GPS':'▶ Start GPS'
 $('options').hidden=false
 $('options').textContent=live?(state.paused?'Resume':'Pause'):'Settings'
}
function statusUpdate(raw){
 state=JSON.parse(raw)
 let changed=live!==!!state.pos
 live=!!state.pos
 if(changed){
  if(live||!$('restoreInfo'))dismiss()
  if(live){cfg=JSON.parse(Phone.session());follow=true;remember('history',new Date().toLocaleString())}
  else if(dot){dot.remove();dot=null}
  draw()
 }
 if(live){
  if(!dot)dot=L.circleMarker(state.pos,{radius:9,color:'#082b40',weight:4,fillColor:'#51ffc9',fillOpacity:1}).addTo(map)
  dot.setLatLng(state.pos)
  if(follow&&!map.getBounds().pad(-.18).contains(state.pos))map.panTo(state.pos)
 }
 if($('allowloc'))for(let k of ['loc','mock','gps','notify'])$('allow'+k).textContent=state[k]?'✓ Done':'Open'
 render()
}
function setup(){
 show('Device setup','<p>NovaGPS uses Android’s test GPS provider. Other apps using GPS or Google Play services may receive simulated coordinates until you stop. Location access enables the foreground service. Allow notifications to control simulations. Use Battery & service to save a Start shortcut.</p>')
 for(let [key,name] of Object.entries({loc:'Location access',notify:'Notifications (optional)',gps:'Device location',mock:'Mock location app'})){
  $('panel').insertAdjacentHTML('beforeend','<div class="row"><div class="grow">'+name+'</div><button id="allow'+key+'">Open</button></div>')
  $('allow'+key).onclick=()=>{if(!state[key])call(key)}
 }
 $('panel').insertAdjacentHTML('beforeend','<p>Tap Build number 7 times in About phone to enable Developer options. Choose Select mock location app → NovaGPS. If access was denied, use App settings.</p>')
 item('App settings',()=>call('settings'));item('Done',dismiss);Phone.poll()
}
function begin(){
 if(live)return call('stop')
 if(cfg.route&&cfg.points.length<2)return notice('Add a second point on the map')
 if(!state.loc||!state.mock||!state.gps)return setup()
 call('start',JSON.stringify(cfg))
}
function searchPlace(){
 let q=$('query').value.trim();$('query').blur()
 if(live)return notice("Stop GPS before editing");if(!q)return
 if(/^[-+0-9., ]+$/.test(q)){let p=q.split(/[, ]+/).map(Number);if(!valid(p))return notice('Use latitude, longitude');pick(p);map.setView(p,15);return}
 notice('Searching…');Phone.search(q)
}
function results(raw){
 if(live)return
 $('toast').hidden=true
 let list=JSON.parse(raw)
 if(!list.length)return notice('No places found')
 show('Choose a place')
 list.forEach(([a,b,name])=>item(name||fmt([a,b]),()=>{dismiss();pick([a,b]);map.setView([a,b],15)}))
}
function options(){
 if(live)return call('pause')
 show('Simulation settings','<div class="row"><button class="grow" onclick="$(\'speed\').value=5">Walk</button><button class="grow" onclick="$(\'speed\').value=18">Cycle</button><button class="grow" onclick="$(\'speed\').value=50">Drive</button></div>')
 const fields={speed:['Speed (km/h)',0.1,350],accuracy:['Accuracy (m)',1,5000],altitude:['Altitude (m)',-500,12000],timer:['Auto-stop (minutes, 0 = off)',0,1440]}
 for(let [key,[name,min,max]] of Object.entries(fields))$('panel').insertAdjacentHTML('beforeend','<label>'+name+'<input id="'+key+'" type="number" step="'+(key==='timer'?1:'any')+'" required min="'+min+'" max="'+max+'" value="'+cfg[key]+'"></label>')
 $('panel').insertAdjacentHTML('beforeend','<label><input type="checkbox" id="repeat" '+(cfg.loop?'checked':'')+'> Loop route back to start</label>')
 $('panel').insertAdjacentHTML('beforeend','<label><input type="checkbox" id="googleMode" '+(cfg.google!==false?'checked':'')+'> Google Play services mock mode</label><small>Affects other apps using fused location until you stop. Mock verified means Google returned a matching mock point. Other apps can ignore it.</small>')
 $('panel').insertAdjacentHTML('beforeend','<label><input type="checkbox" id="multi" '+(cfg.multi!==false?'checked':'')+'> Android Network + Fused</label><small>Send the same test point to GPS, Network and Fused. Stop before using real navigation. Match means a recent Android mock reading within 5 m.</small>')
 $('panel').insertAdjacentHTML('beforeend','<label><input type="checkbox" id="screenOff" '+(cfg.screenOff!==false?'checked':'')+'> Keep simulation running with screen off</label><small>Uses extra battery during the session. Android can still delay updates in deep sleep.</small>')
 item('Apply settings',()=>{
  for(let k in fields)if(!$(k).checkValidity())return notice(fields[k].join(' • '))
  for(let k in fields)cfg[k]=Number($(k).value)
  cfg.screenOff=$('screenOff').checked;cfg.multi=$('multi').checked;cfg.google=$('googleMode').checked;cfg.loop=$('repeat').checked;dismiss();draw()
 })
 item('Import GPX',()=>{dismiss();call('import')})
 item('Export current GPX',exportGpx)
 item('About NovaGPS',()=>show('NovaGPS 1.5','<p>Developed by Novacraft Technology for authorized GPS testing. Routes use straight lines between points. Map tiles are fetched from OpenStreetMap. Searches use Android Geocoder. Saves and history stay on this device.</p><h4>Leaflet license</h4><div id="license"></div>')||fetch('LICENSE').then(r=>r.text()).then(t=>$('license').textContent=t))
}
function exportGpx(){
 const xml='<?xml version="1.0" encoding="UTF-8"?><gpx version="1.1" creator="NovaGPS" xmlns="http://www.topografix.com/GPX/1/1"><trk><trkseg>'+cfg.points.map(([a,b])=>'<trkpt lat="'+a+'" lon="'+b+'"/>').join('')+'</trkseg></trk></gpx>'
 dismiss();call('export',xml)
}
function loadGpx(xml){
 if(live||/<!DOCTYPE/i.test(xml))return notice('Cannot import this file')
 const doc=new DOMParser().parseFromString(xml,'application/xml')
 if(doc.documentElement.localName!=='gpx')return notice('Invalid GPX')
 for(let tag of ['trkpt','rtept','wpt']){
  let nodes=doc.getElementsByTagNameNS('*',tag)
  if(!nodes.length)continue
  if(nodes.length>10000)return notice('Maximum 10,000 points')
  let pts=Array.from(nodes,n=>['lat','lon'].map(k=>parseFloat(n.getAttribute(k))))
  if(!pts.every(valid))return notice('Invalid coordinates')
  cfg.points=pts;cfg.route=pts.length>1;draw();fit();return
 }
 notice('No points found')
}
function collection(k){return JSON.parse(localStorage.getItem(k)||'[]')}
function remember(k,name){
 let list=collection(k);list.unshift({name,cfg})
 if(k==='history')list=list.slice(0,15)
 try{localStorage.setItem(k,JSON.stringify(list));return true}catch(e){notice('Storage full • Remove older entries');return false}
}
function savePlace(){
 show('Save '+(cfg.route?'route':'pin'),'<p><input id="name" style="width:100%" maxlength="64" placeholder="Give it a name"></p>')
 item('Save to device',()=>{if(remember('places',$('name').value.trim()||fmt(cfg.points[0]))){dismiss();notice('Saved')}})
}
function library(k='places'){
 show('On this device','<div class="row"><button onclick="library()">Saved</button><button onclick="library(\'history\')">History</button></div>')
 let list=collection(k)
 if(!list.length)notice(k==='places'?'Save a pin or route to see it here.':'No sessions yet.')
 list.forEach(({name,cfg:entry},i)=>{
  let row=document.createElement('div');row.className='row'
  let open=document.createElement('button');open.className='grow';open.style.overflowWrap='anywhere';open.textContent=name+' • '+entry.points.length+' pt'
  open.onclick=()=>{if(live)return notice('Stop GPS first');cfg=entry;dismiss();draw();fit()}
  let del=document.createElement('button');del.textContent='Delete';del.onclick=()=>{if(del.textContent==='Delete'){del.textContent='Sure?';return}list.splice(i,1);localStorage.setItem(k,JSON.stringify(list));library(k)}
  row.append(open,del);$('panel').append(row)
 })
}
let stick,origin
function steer(e){
 if(!origin)return
 let dx=e.clientX-origin.x,dy=origin.y-e.clientY,d=Math.max(40,Math.hypot(dx,dy))
 stick=[dy/d,dx/d];$('pad').style.transform='translate('+dx/d*8+'px,'+(-dy/d*8)+'px)'
}
$('pad').onpointerdown=e=>{let r=$('pad').getBoundingClientRect();origin={x:r.left+r.width/2,y:r.top+r.height/2};$('pad').setPointerCapture(e.pointerId);steer(e)}
$('pad').onpointermove=steer
$('pad').onlostpointercapture=()=>{origin=stick=null;$('pad').style.transform=''}
setInterval(()=>{
 if(!live||state.paused||cfg.route||!stick||document.hidden)return
 let p=state.pos,f=cfg.speed/3.6*.2/111195
 p[0]=Math.max(-89.99,Math.min(89.99,p[0]+f*stick[0]))
 p[1]=(p[1]+f*stick[1]/Math.cos(p[0]*Math.PI/180)+540)%360-180
 call('move',JSON.stringify(p));dot.setLatLng(p)
},200)
draw();if(cfg.route)fit()
Phone.poll();setInterval(()=>{if(!document.hidden)Phone.poll()},800)

function sharePin(){
 const pin=(live?state.pos:cfg.points[cfg.points.length-1]).slice()
 if(!valid(pin))return notice('Choose a valid map point')
 const payload=JSON.stringify(pin)
 show('Share map pin','<p id="shareCoords"></p><small>This sends a fixed Google Maps link. It will not update as you move. Choose a chat and confirm in WhatsApp.</small>')
 $('shareCoords').textContent=fmt(pin)
 for(const [key,title] of [['whatsapp','WhatsApp'],['business','WhatsApp Business'],['preview','Preview in Maps'],['other','More apps']]){
   item(title,()=>call(key,payload))
 }
}
function testPoint(){
 show('Fresh GPS test','<p id="fresh">Waiting for a new Google location reading…</p><small>Checks this pin on your phone. WhatsApp may use a different reading. No message is sent.</small>')
 const android=document.createElement('p')
 android.textContent=state.providers||'Checking Android providers…'
 $('panel').prepend(android)
 const label=$('fresh')
 setTimeout(()=>{if(label.isConnected&&label.textContent.startsWith('Waiting'))label.textContent='No response. Check Play services and retry.'},14000)
 call('testPoint')
}
function testResult(text){if($('fresh'))$('fresh').textContent=text}

function clock(seconds){
 const s=Math.max(0,Math.floor(seconds||0))
 return [Math.floor(s/3600),Math.floor(s/60)%60,s%60].map(n=>String(n).padStart(2,'0')).join(':')
}
function powerUpdate(){
 const battery=state.level>=0?state.level+'%':'—'
 $('power').textContent=live?'● '+(state.health==='Delayed'?'Delayed':state.paused?'Paused':'Service')+' · '+battery+' ›':'Battery & service'
 if(!$('sheet').open||!$('metrics'))return
 const put=(id,v)=>$(id).textContent=v
 put('optim',state.optimized?'Optimized':'Exempt')
 put('saver',state.saver?'On':'Off')
 put('alertsLabel',state.alerts?'Notifications enabled':'Allow notifications')
 put('shortcutDesc',state.shortcut?'Saved start • '+state.shortcut:'No Start shortcut saved')
 $('unpin').hidden=!state.shortcut
 if(!live){put('summary',state.summary||'No sessions yet');return}
 put('health',state.health||'Checking')
 put('run',clock(state.run))
 put('lastTick',((state.age||0)/1000).toFixed(1)+' s ago')
 put('updates',String(state.updates||0))
 put('batteryNow',battery+(state.charging?' plugged in':''))
 const delta=state.level-state.baseline
 put('change',state.level>=0&&state.baseline>=0?(delta>0?'+':'')+delta+' pp':'—')
 put('remaining',state.left?clock(state.left):'Off')
 put('wake',state.awake?'Held':'Off')
 put('gaps',(state.gaps||0)+' gaps over 5 s • Longest interval '+((state.longest||0)/1000).toFixed(1)+' s')
}
function powerPanel(){
 const metrics=[['optim','Optimization'],['saver','Battery saver']]
 if(live)metrics.unshift(['health','Service'],['run','Elapsed'],['lastTick','Last update'],['updates','Update cycles'],['batteryNow','Phone battery'],['change','Net change'],['remaining','Auto-stop'],['wake','CPU wake lock'])
 show('Battery & service','<div id="metrics">'+metrics.map(([id,label])=>'<div><small>'+label+'</small><b id="'+id+'">—</b></div>').join('')+'</div>'+
 (live?'<small id="gaps"></small><p id="powerInfo">Net change is in percentage points (pp) for the whole phone since Start, including charging. Service health tracks the update loop.</p>':'<p id="summary"></p>')+
 '<div class="row"><input id="minutes" type="number" min="0" max="1440" step="1" required value="'+(live?Math.ceil((state.left||0)/60):cfg.timer)+'"><button class="grow" onclick="setMinutes()">Set timer (min)</button></div><small>0 turns off auto-stop. The timer counts down even while paused.</small>'+
 (live?'':'<label><input id="sleep" type="checkbox" '+(cfg.screenOff!==false?'checked':'')+' onchange="cfg.screenOff=this.checked;draw()"> Keep running with screen off</label>')+
 '<p>Screen-off updates use more battery. If updates stall, find NovaGPS in Android battery settings and review optimization.</p><button onclick="call(\'battery\')">Battery optimization settings</button><button id="alertsLabel" onclick="call(\'alerts\')"></button><small id="shortcutDesc"></small>'+
 (live?'':'<button onclick="saveStart()">Save current setup to notification</button><small>Start uses this snapshot. Save again after changing your pin, route or settings.</small>')+
 '<button id="unpin" onclick="call(\'unpin\')">Remove Start shortcut</button>')
 powerUpdate()
}
function setMinutes(){
 const n=$('minutes')
 if(!n.checkValidity())return notice('Choose 0 to 1440 whole minutes')
 if(live)call('timer',String(Number(n.value)))
 else{cfg.timer=Number(n.value);draw()}
 notice(Number(n.value)?'Auto-stop set for '+n.value+' min':'Auto-stop off')
}
function saveStart(){
 if(cfg.route&&cfg.points.length<2)return notice('Add another route point first')
 if(!state.alerts)return call('alerts')
 if(!state.gps||!state.mock||!state.loc)return notice('Complete device setup first')
 call('shortcut',JSON.stringify(cfg))
}

function realLocation(){
 show('Real Location','<p>Simulation band karne par active WhatsApp Live Location se aapki asli jagah dikh sakti hai. Agar aisa nahi chahte, pehle WhatsApp mein Stop sharing karein.</p><p>NovaGPS will stop the test for all apps and check a fresh location. Your saved pin stays on the map. No message will be sent.</p>')
 item('Stop simulation & check location',checkReal)
 item('Cancel',dismiss)
 if(!live && (state.restoring||state.restored))realProgress()
}
function checkReal(){
 call('real')
 realProgress()
 $('restoreInfo').textContent='Checking device location…'
 $('retryReal').disabled=true
}
function realProgress(){
 show('Real Location','<p id="restoreInfo" role="status"></p><small>The map shows your test pin. Open WhatsApp → Attach → Location to check the current position. Previously sent pins stay fixed.</small>')
 item('Check again',checkReal)
 $('panel').lastElementChild.id='retryReal'
 item('Developer options',()=>call('mock'))
 item('Location settings',()=>call('gps'))
 item('App permissions',()=>call('settings'))
 item('Done',dismiss)
 Phone.poll()
}
