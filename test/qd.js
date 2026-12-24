const {Server,sleep}=require('./common.js');const [dir,port,ver,expect,java,...args]=process.argv.slice(2)
;(async()=>{const s=new Server(dir,java,args);try{await s.start();
 if(expect=='aside'){const m=await s.ask('quickdraft test',/standing aside[^\n]*|A player is required[^\n]*/,30000);s.ok(m&&/standing aside/.test(m[0]),m&&m[0]);await s.stop();console.log(s.fails?'FAILED':'ALL PASSED');process.exit(s.fails)}
const spots=expect=='aside'?[[0,0]]:[[0,0],[3072,-2048]]
 if(expect!='aside')for(const [x,z] of spots){s.say(`forceload add ${x-128} ${z-128} ${x+127} ${z+127}`)
  for(const [a,b] of [[-128,-128],[127,127],[-128,127],[127,-128],[0,0],[60,-60]])while(!await s.ask(`execute if loaded ${x+a} 60 ${z+b} run say LOADED`,/LOADED/,3000));}
 console.log('  terrain ready');await sleep(3000);const bot=await s.join(port,ver)
 for(const [x,z] of spots){s.say(`tp Tester ${x} 150 ${z}`);await sleep(4000)
  for(const scale of [0,1,2,3,4]){const m=await s.ask(`execute as Tester at Tester run quickdraft test ${scale}`,/(Map scale.*)|(standing aside.*)|(does nothing.*)|(Unknown or incomplete.*)/,90000)
   const t=m&&(m[1]||m[2]||m[3]||m[4]);if(expect=='aside'){s.ok(/standing aside/.test(t),`${t}`);break}s.ok(/colours identical/.test(t),`(${x},${z}) ${t}`)}
  if(expect=='aside')break}
 s.say('give Tester map');await sleep(1000);const it=bot.inventory.items().find(i=>i.name=='map');await bot.equip(it,'hand');bot.activateItem();await sleep(4000)
 s.ok(bot.inventory.items().some(i=>i.name=='filled_map'),'a real map can be made and held')
 s.ok(!/Exception|Mixin apply.*failed/.test(s.log.replace(/.*(Advancement|update check|version check).*/gi,'')),'no errors in the log')
 bot.quit();await sleep(500);await s.stop()
}catch(e){console.log('ERROR',e.message);s.fails++;try{s.p.kill('SIGKILL')}catch{}}
console.log(s.fails?`${s.fails} FAILED`:'ALL PASSED');process.exit(s.fails?1:0)})()
