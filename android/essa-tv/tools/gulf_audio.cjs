// Render the approved Web Audio voices once, not on Android's game thread.
const {chromium}=require('playwright'),fs=require('node:fs'),path=require('node:path');
const input=fs.readFileSync(path.join(__dirname,'../../../previews/rush13/controls.js'),'utf8');
const voices=input.slice(input.indexOf('const tones='),input.indexOf('const recent='));
(async()=>{
 const b=await chromium.launch({channel:'chrome',headless:true});
 try {
  const p=await b.newPage();
  await p.addScriptTag({content:voices});
  const names=['laser','hit','explode','hurt','warn','charge','enemy','pickup','jump','land','near','coin','power','boss','finish','lost','won'];
  for(let seat=0;seat<4;seat++)for(let i=0;i<4;i++)names.push('gun'+i+'p'+seat);
  for(const name of names){
   const data=await p.evaluate(async name=>{
     const [key,seat]=name.startsWith('gun')?name.split('p'):[name,0];
     const bus=new OfflineAudioContext(1,Math.ceil(32000*(tones[key][2]+.01)),32000);
     beep(bus,key,0,+seat);
     return Array.from((await bus.startRendering()).getChannelData(0),x=>Math.round(x*32767));
   },name);
   const buf=Buffer.alloc(44+2*data.length);
   buf.write('RIFF');buf.writeUInt32LE(buf.length-8,4);buf.write('WAVEfmt ',8);
   buf.writeUInt32LE(16,16);buf.writeUInt16LE(1,20);buf.writeUInt16LE(1,22);
   buf.writeUInt32LE(32000,24);buf.writeUInt32LE(64000,28);buf.writeUInt16LE(2,32);buf.writeUInt16LE(16,34);
   buf.write('data',36);buf.writeUInt32LE(buf.length-44,40);data.forEach((v,i)=>buf.writeInt16LE(v,44+2*i));
   fs.writeFileSync(path.join(__dirname,'../Gulf',name+'.wav'),buf)
  }
 }finally{await b.close()}
})().catch(e=>{console.error(e);process.exitCode=1})
