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
if kind=='up': o['cals']=['901']; T[0:0]=[]
if kind=='picked': o['cals']=['901','902']
json.dump(o,open('priora.json','w'))
