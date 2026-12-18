from playwright.sync_api import sync_playwright
import os
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.environ.get('CHROME'),args=['--no-sandbox'])
 page=b.new_page(viewport={'width':360,'height':740})
 page.set_default_timeout(2000)
 errors=[]
 page.on('pageerror',lambda e:errors.append(str(e)))
 page.route('https://test.local/**',lambda r:r.fulfill(path='out/assets/'+r.request.url.split('/')[-1]))
 page.route('https://tile.openstreetmap.org/**',lambda r:r.fulfill(status=204))
 page.add_init_script("""window.Phone={poll(){statusUpdate(JSON.stringify(this.st||{gps:true,mock:true,loc:true,notify:true,alerts:true,optimized:true}))},action(k,v){this[k]=v},session(){return this.start}}""")
 page.goto('https://test.local/index.html')
 try:
  page.fill('#query','26.91741, 75.79000');page.click('form button')
  page.click('#share')
  for title,cmd in [('WhatsApp','whatsapp'),('WhatsApp Business','business'),('More apps','other'),('Preview in Maps','preview')]:
   page.get_by_text(title,exact=True).click()
   assert page.evaluate('JSON.parse(Phone.'+cmd+')')==[26.91741,75.79]
  page.evaluate('dismiss()')
  page.click('#power')
  page.fill('#minutes','12');page.get_by_text('Set timer (min)',exact=True).click()
  page.uncheck('#sleep');page.get_by_text('Save current setup to notification').click()
  assert page.evaluate('JSON.parse(Phone.shortcut).timer===12 && !JSON.parse(Phone.shortcut).screenOff')
  page.check('#sleep');page.evaluate('dismiss()')
  page.click('#route');page.fill('#query','26.95, 75.85');page.click('form button')
  assert page.evaluate('cfg.points.length')==2
  page.click('#options');page.get_by_text('Drive',exact=True).click();page.get_by_text('Apply settings').click()
  assert page.evaluate('cfg.speed')==50
  page.click('#start');page.evaluate('Phone.st={pos:[26.91,75.78],providers:"GPS Match · Network Match · Fused Match",fused:"Accepted • Mock verified"};Phone.poll()');page.click('#options')
  assert 'Mock verified' in page.inner_text('#googleState')
  assert "Network Match" in page.inner_text("#providers")
  page.click('#start');page.evaluate('Phone.st=null;Phone.poll()')
  page.evaluate('exportGpx();loadGpx(Phone.export)')
  assert page.evaluate('cfg.points.length')==2
  page.get_by_text('Save',exact=True).click();page.fill('#name','test');page.get_by_text('Save to device').click()
  page.evaluate('library()');assert 'test' in page.inner_text('#panel')
  page.evaluate('dismiss();setup();Phone.poll()')
  page.evaluate('dismiss();cfg.route=false;cfg.points=[cfg.points[0]];draw();begin();Phone.st={pos:[26.91,75.78],providers:"GPS Match · Network Match · Fused Match",fused:"Accepted • Mock verified"};Phone.poll()')
  page.evaluate('Object.assign(Phone.st,{paused:true,level:78,baseline:81,run:72,left:90,health:"Running",awake:true,age:300,updates:96});Phone.poll()')
  assert page.is_hidden('#pad') and page.inner_text('#options')=='Resume'
  page.click('#power')
  assert page.inner_text('#change')=='-3 pp' and page.inner_text('#remaining')=='00:01:30'
  page.fill('#minutes','0');page.get_by_text('Set timer (min)',exact=True).click()
  assert page.evaluate('Phone.timer==="0"')
  page.evaluate('dismiss();Phone.st.paused=false;Phone.poll()')
  page.click('#testPoint')
  assert page.evaluate("Phone.testPoint===''")
  page.evaluate("testResult('Fresh mock match')")
  assert 'Fresh mock match' in page.inner_text('#fresh')
  page.evaluate('dismiss()')
  page.click('#share')
  page.evaluate("Phone.st.pos=[27,76];Phone.poll()")
  page.get_by_text('WhatsApp',exact=True).click()
  assert page.evaluate('JSON.parse(Phone.whatsapp)')==[26.91,75.78]
  page.evaluate('dismiss()')
  page.mouse.move(300,490);page.locator('#pad').hover();page.mouse.down();page.mouse.move(320,470);page.wait_for_timeout(430);page.mouse.up()
  assert page.evaluate('!!Phone.move')
  page.click('#real');page.get_by_text('Cancel',exact=True).click()
  assert page.evaluate('Phone.real===undefined')
  page.click('#real');page.get_by_text('Stop simulation & check location',exact=True).click()
  assert page.evaluate("Phone.real===''")
  page.evaluate("Phone.st={restoring:true,restored:'Waiting for a fresh device location…'};Phone.poll()")
  assert page.is_visible('#restoreInfo') and page.is_disabled('#start')
  page.evaluate("Phone.st={restoring:false,restored:'Reset not confirmed.'};Phone.poll()")
  assert page.inner_text('#restoreInfo')=='Reset not confirmed.'
  page.click('#retryReal')
  page.evaluate("Phone.st={restoring:false,restored:'Real location checked • Accuracy ±8 m'};Phone.poll()")
  assert page.is_visible('#restoreInfo.good') and not page.is_disabled('#start')
  page.get_by_text('Done',exact=True).click()
  print('UI tests passed')
 finally:print(errors);assert not errors
