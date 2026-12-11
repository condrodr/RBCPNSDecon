const mod=(n,m)=>((n%m)+m)%m;

module.exports=function addFigural(catalog){
 const groups=["Serial Gambar","Analogi Gambar","Penalaran Matriks"];
 const topicIds=groups.map(name=>catalog.topics.findIndex(topic=>topic[1]===name));
 if(topicIds.includes(-1))throw Error("Topik figural tidak lengkap");
 const originalTopics=new Map(catalog.questions.map(q=>[q.id,q.topic]));
 catalog.previousPacks=Object.fromEntries(Object.entries(catalog.packs).map(([level,packs])=>
  [level,packs.map(ids=>ids.slice())]));
 catalog.quizLevels.forEach((level,tier)=>{
  catalog.packs[level].forEach((pack,variant)=>{
   topicIds.forEach((topic,kind)=>{
    const q=makeQuestion(topic,kind,level,tier,variant);
    catalog.questions.push(q);
    const position=pack.findIndex(id=>originalTopics.get(id)===topic);
    if(position<0)throw Error("Paket tidak memiliki topik "+groups[kind]);
    pack[position]=q.id;
   });
  });
 });
};

function makeQuestion(topic,kind,level,tier,variant){
 const id=["figural-v2",topic,tier,variant].join(":");
 const turn=[1,3,2][variant];
 const tile=(dir,count=2,filled=false,mark=0)=>({dir:mod(dir,4),shape:variant,count,filled,mark});
 const shift=(base,steps)=>tile(
  base.dir+turn*steps,
  base.count,
  tier>=1 ? Boolean(Number(base.filled)^mod(steps,2)) : base.filled,
  tier>=3 ? mod(base.mark+steps,2) : base.mark
 );
 const base=tile(variant,1+variant);
 const rotation=["90° searah jarum jam","90° berlawanan arah jarum jam","180°"][variant];
 let rows,right,prompt,explanation;
 if(kind===0){
  prompt="Pilih gambar berikutnya pada deret.";
  const steps=tier>=2?[0,1,3,6,10]:[0,1,2,3,4];
  rows=[steps.slice(0,-1).map(step=>shift(base,step)).concat(null)];
  right=shift(base,steps.at(-1));
  explanation=tier>=2
   ? "Panah berputar dalam kelipatan "+rotation+". Besar langkah berturut-turut 1, 2, 3, lalu 4."
   : "Pada setiap langkah, panah berputar "+rotation+".";
  if(tier===1)explanation+=" Isian berganti penuh dan kosong.";
  if(tier===2)explanation+=" Arsiran berubah bila jumlah putaran dasar ganjil.";
  if(tier===3)explanation+=" Arsiran dan posisi titik berubah bila jumlah putaran dasar ganjil.";
 }else if(kind===1){
  prompt="Terapkan perubahan gambar kiri ke gambar kanan pada baris bawah.";
  const second=tile(base.dir+1,base.count+1,true,1);
  const transform=t=>{
   if(tier<2)return shift(t,1);
   const reflected=tile(-t.dir,t.count,!t.filled,1-t.mark);
   return tier===2?reflected:tile(reflected.dir+turn,reflected.count,reflected.filled,reflected.mark);
  };
  rows=[[base,transform(base)],[second,null]];
  right=transform(second);
  explanation=tier<2
   ? "Terapkan rotasi "+rotation+" pada kedua pasangan."+(tier===1?" Balik juga isi simbol.":"")
   : "Cerminkan gambar terhadap sumbu vertikal, pindahkan titik ke sisi seberang, dan balik isi simbol."
     +(tier===3?" Setelah dicerminkan, putar panah "+rotation+".":"");
 }else{
  prompt="Lengkapi petak kosong pada matriks.";
  const gridTile=(r,c)=>tile(
   base.dir+turn*c+(tier>=2?r*(c+1):r),
   tier>=1 ? 1+mod(variant+r,4):base.count,
   tier>=1 && mod(r+c,2)===1,
   tier>=3 ? mod(r,2)*mod(c,2) : 0
  );
  rows=Array.from({length:3},(_,r)=>Array.from({length:3},(_,c)=>r===2&&c===2?null:gridTile(r,c)));
  right=gridTile(2,2);
  explanation=tier>=2
   ? "Saat bergeser satu kolom, jumlah seperempat putaran searah jarum jam adalah "+turn+", "+(turn+1)+", dan "+(turn+2)+" masing-masing pada baris pertama, kedua, dan ketiga."
   : "Dalam setiap baris, panah mengikuti rotasi "+rotation+".";
  if(tier>=1)explanation+=" Jumlah simbol tetap dalam satu baris dan arsiran berselang-seling.";
  if(tier===3)explanation+=" Titik berada di kanan hanya jika baris dan kolom sama-sama berada di tengah.";
 }
 const distractors=[
  {...right,dir:mod(right.dir+1,4)},
  {...right,dir:mod(right.dir+3,4)},
  {...right,filled:!right.filled},
  tier>=2 ? {...right,mark:1-right.mark} : {...right,count:1+mod(right.count,4)}
 ];
 return {id,topic,level,prompt,visual:{rows,kind},options:[right,...distractors],explanation,weights:null};
}
