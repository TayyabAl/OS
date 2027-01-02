# Made-up data in the shape of a heavy user: an index left in the Inbox, daily readings, ticked calendar events.
import json,sys,time,datetime as d
kind=sys.argv[1]; now=int(sys.argv[2]); D=d.datetime.utcfromtimestamp(now); day=lambda n:(D+d.timedelta(n)).strftime('%Y-%m-%d'); T=[]
for i in range(1,14): T.append(dict(id=f'ix{i}x',t=f'* {i:02d}. Index entry {i} — 27 Dec → 6 Jan (11 din)',note='Details',p=4,at=now*1000))
for i in range(1,8): T.append(dict(id=f'f{i}',t=f'01. Reading – {i}0 baar (Din {i}/7) · Round 2 · Start 28 Dec',note='x\n\ny',p=2,proj='w',due=day(i-3),time='23:00',at=now*1000))
for i in range(1,15): T.append(dict(id=f'w{i}',t=f'07. Evening – {i} baar (Din {i}/14) · Start 31 Dec',p=2,proj='w',due=day(i),time='17:20'))
for i,t in enumerate(['06:45','15:00','16:45','20:00','20:45','21:00','21:30']): T.append(dict(id=f'r{i}',t=f'{i+2:02d}. Daily {i} · Start 27 Dec',p=2,proj='w',due=day(0),time=t,rep='every day')); T.append(dict(id=f'h-{i}',t=f'{i+2:02d}. Daily {i} · Start 27 Dec',p=2,proj='w',due=day(0),time=t,done=True,doneAt=now*1000,hist=True))
T+= [dict(id='m1',t='Milk',labels=['grocery'],p=4),dict(id='m2',t='Bread',labels=['grocery'],p=4)]
items=[dict(id='myday',kind='myday',v=dict(off='twice|morning'))]
# tasks at the same minute as the events, some without a priority, as on the phone that closed
h=D.strftime('%H:00')
for i in range(4): T.insert(0,dict(id=f'z{i}',t='Same minute '+str(i),p=4 if i<3 else 2,proj='w',due=day(0),time=h,order=i+1))
T.insert(0,dict(id='tw',t='13. Twin task · Start 27 Dec',note='365 din',p=2,proj='w',due=day(0),time=h,rep='every day at '+h+' ending 26 Dec 2027'))
T.insert(0,dict(id='z9',t='No time',p=4,due=day(0),order=9))
few=kind in('few','done','cal','picked','cards')
if few: T=T[:13]
if kind=='done': items[0]['v']['view']='Completed'
if kind=='cal': items[0]['v']['view']='Calendar'
if kind=='cards': items[0]['v']['look']='Cards'
if kind=='ticked' or few:
    s=(D.replace(minute=0,second=0,microsecond=0)); k=[f'Same event~{s:%Y-%m-%dT%H:%M}','Whole day~'+s.strftime('%Y-%m-%dT00:00')]; items.append(dict(id='events',kind='events',v=dict(list='\n'.join(k))))
o=dict(priora=1,tasks=T,projects=[dict(id='w',name='Wazaif',color='green',order=1),dict(id='p',name='Personal',color='red',order=2)],sections=[],name='Tayyab',welcomed=True,reminders=True,phoneCal=kind!='plain',more=dict(items=items),inbox='in',syncToken='abc')
if kind=='new':
    J=dict(from_='2026-12-01'); L=lambda a,n:dict(day=a,n=n,t='')
    a,b=day(-40),day(300)
    I=lambda i,k,log=None,**v:dict(id=i,kind=k,at=now*1000,v={x.rstrip('_'):str(y) for x,y in v.items()},log=log or [])
    items+=[I('g1','aim',[L(day(-20),4),L(day(-3),1),L(day(0),1)],name='50 lithium batteries sold',area='Sales',target=50,unit='batteries',from_=a,by=b,why='A steady income for the family'),
      I('g2','aim',name='Wazaif every day',area='Deen',link='t:r0',from_=a,by=b), I('g3','aim',name='A better job in BI',area='Career',steps='Update the CV\nApply to 20 companies\nTen interviews | practice\nSign',ok='Update the CV@'+day(-5),from_=a,by=b),
      I('g4','aim',name='Finish the personal list',area='Home',link='p:p',from_=a,by=b), I('g5','aim',name='Read more',area='Learning',from_=a,by=b),
      I('k1','know',title='X5 battery',topic='Batteries',text='Weight is 49 kg. Warranty is 3 years for the X5. It has a 5-inch screen and Wi-Fi.'), I('k2','know',title='Answer to: tubular is cheaper',topic='Sales',text='Lithium is sealed, charges faster and lasts more cycles.',aim='g1'), I('ix','index',t='Allah-us-Samad',list='Wazaif',note='1000 times after Isha'),
      I('t1','tune',title='Favourite naat',list='Naat',by='A channel',link='https://youtu.be/abcdefghijk'), I('t2','tune',title='Work music',list='While working',link='https://open.spotify.com/playlist/1'),
      I('c1','mycalc',name='My commission',formula='sale * 2% + 500'), I('kp','kept',name='Quotation Ahmed',form='emi',res='Every month: Rs 24,962',i_p=500000,i_r=18,i_n=24), I('q1','quote',to='Ahmed Traders',phone='03001234567',rows='ChargeX X5\t2\t250000\nInstallation\t1\t15000',less=5000,till=day(7),note='Three years warranty. Delivery in Rawalpindi and Islamabad.'),
      I('co','cost',[L(D.strftime('%Y-%m'),45000)],name='Rent'), I('vp','product',name='X8',price=400000,note='8.6 kWh, 5 years warranty')]
    items+=[I('mp','plist',name='Naats'),I('mt','tune',title='Tajdar-e-haram',list='Naats',link='https://youtu.be/abcdefghijk'),I('b1','branch',[L(day(-20),52),L(day(-2),61)],name='Bani branch'),I('sc','scan',title='Shop papers',text='Some text'),
      I('fr','frame',name='Branch plan March',f='eisenhowermatrix',b0='Answer the two bad reviews',b1='Learn SQL joins, train the new man'),I('l1','listing',title='',for_='Sale',type='Flat',soc='G-13',bld='Sky Plaza',floor='3',no='Flat 12',size='7 marla',price=18500000,rooms=3,owner='Aslam',phone='03001112223',state='Available'),I('l2','listing',for_='Sale',type='House',soc='Faisal Town',block='Block B',size='5 marla',price=21000000,state='Available'),
      I('cl1','client',name='Bilal',phone='03339998887',want='Buy',type='Flat',max=20000000,stage='New')]; o['contact']=dict(name='Tayyab',phone='03330000000',email='',web='')
    items+=[I('w1','wash',date=day(-2),back=day(0),n=6,what='Shirts'),I('st','stay',name='Hunza View',city='Hunza',price=7500),I('meal/'+day(0),'meal',B='Paratha and omelette',L='Chicken biryani',D='Something of my own'),I('of1','offer',brand='Haier',product='LED 43',old=80000,price=60000,from_=day(-3),place='Billboard')] #v343
    items+=[I('cl2','client',name='Sana',phone='03335557777',want='Buy',type='House',max=22000000,areas='Faisal Town',stage='Hot',next=day(-1)),I('de1','deal',name='Kamran, 10 marla house',stage='Token',price=32000000,pct=1,date=day(1))] #v350
    E=lambda a,n,t:dict(day=a,n=n,t=t)
    items+=[I('so1','society',name='G-13',where='Srinagar Highway',city='Islamabad',noc='Approved'),I('ra1','rate',ref='so1',for_='Plot sale',size='8 marla',price=32000000,date=day(-20),src='Kamran'),I('ra2','rate',ref='so1',for_='Plot sale',size='8 marla',price=35000000,date=day(-4),block='G-13/2'),I('ra3','rate',ref='so1',for_='Rent',size='8 marla',price=120000,date=day(-9)),I('so2','society',name='New City Phase 2',city='Wah'),
      I('dr1','doctor',name='Dr Ahmed Khan',spec='Skin',place='Shifa Hospital',city='Islamabad',phone='0511234567',mine=1,stars=5,g='4.3',exp='Listens well, waits 20 minutes',time='Mon to Fri, 5 to 9 pm',fee=3000),I('dr2','doctor',name='Dr Sara',spec='Teeth',city='Rawalpindi',stars=3),I('ag1','agent',name='Kamran',firm='City Estate',phone='03001112222',areas='G-13, G-14',stars=4,exp='Honest'),
      I('he1','helper',[E(day(0),0,'off'),E(day(0),2000,'advance')],name='Shazia',job='Maid',phone='03001112223',pay=15000,free=0,cut=1,stars=4),I('he2','helper',name='Aslam',job='Plumber',pay=1500,stars=5),I('love/her','loveher',perfume='Jasmine',colour='blue',dress='M',asked='A silver ring'),I('ls1','lovestory',name='Pehli mulaqat',date='2024-03-05',note='Chai aur baarish')] #v370
    o['flows']=[{'from':day(-9),'to':day(-4)}]
    o['more']['visits']=[dict(id='v1',who='me',title='Skin check',doctor='Dr Ahmed Khan',date=day(-30),said='Use the cream at night',fee=3000,next=day(5)),dict(id='v2',who='me',title='Blood test',date=day(-40))]; o['more']['vitals']=[dict(id='x1',who='me',kind='Blood pressure',at=(now-86400*3)*1000,a=128,b=84),dict(id='x2',who='me',kind='Blood pressure',at=now*1000,a=122,b=80)]
    T.append(dict(id='pt1',t='Fix the kitchen tap',p=2,at=now*1000,order=900)); T.append(dict(id='pt2',t='Lock the gas',p=4,at=now*1000,order=901)); T.append(dict(id='pt3',t='Print the report',p=3,due=day(0),at=now*1000,order=902)); items+=[I('sp1','spot',name='Home',type='Home',geo='33.6400,73.0700'),I('sp2','spot',name='Masjid e Noor',type='Masjid',geo='33.6500,73.0700'),I('sp3','spot',name='Office',type='Work',geo='33.7000,73.0500'),I('at/pt1','at',spot='sp1',way='in'),I('at/pt2','at',spot='sp1',way='out'),I('at/pt3','at',spot='sp3',way='in'),I('du1','dua',name='Ammi ki sehat',date=day(-20)),I('du2','dua',name='Job of Bilal',date=day(-40),ok=day(-3)),I('v1','vow',what='Return the book',who='Ali',by=day(-1)),I('v2','vow',what='Take the children to the park',who='Hamza',by=day(1))]+[I('j%d'%k,'joy',text=x,date=day(-k)) for k,x in enumerate(['Chai with an old friend','The client said yes','Rain in the evening','Ammi laughed a lot','Finished the whole list']*6)]+[I('word/'+day(-k),'word',w=x,date=day(-k)) for k,x in enumerate(['Shukr','Tired','Rain','Family','Work','Calm','Hope','Long','Chai','Progress','Friends','Patience'],1)]; items=items; o['more']['items']=items
    M=o['more']; M['favs']=['meals','grocery','counters','reputation','notes']; M['hidden']=['trips','car']; M['people']=[dict(id='me',name='Tayyab')]
    M['meds']=[dict(id='m1',who='me',name='Vitamin D',dose='1 tablet',times=['09:00','21:00'],stock=6,on=True),dict(id='m2',who='me',name='Paracetamol',times=[],on=True)]; o['trips']=[dict(id='t1',name='Hunza',**{'from':day(20),'to':day(24)})]
    o['memos']=[dict(id='n1',title='Wazifa rules',body='Read it 100 times.\nThen drink water.',at=now*1000)]
    o['focus']=dict(phase='Focus',end=(now+1500)*1000,left=0,round=1,task='z9',work=25,rest=5,long=15,rounds=4)
if kind=='up': o['cals']=['901']; T[0:0]=[]
if kind=='picked': o['cals']=['901','902']
json.dump(o,open('priora.json','w'))
