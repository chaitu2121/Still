(() => {
  const stage=document.getElementById('worldStage');
  const isMobile=window.matchMedia('(max-width: 760px)').matches;
  const forceVfx=new URLSearchParams(window.location.search).get('vfx')==='1';
  const prefersReduced=window.matchMedia('(prefers-reduced-motion: reduce)').matches&&!forceVfx;
  if(forceVfx)document.documentElement.classList.add('vfx-enabled');
  if(!stage)return;
  if(prefersReduced){
    stage.classList.add('world-ready','world-webgl-fallback','world-mobile-mode');
    const phone=stage.querySelector('.fallback-phone');
    const flip=document.getElementById('worldFlip');
    const hint=document.getElementById('worldHint');
    let flipped=false;
    flip?.addEventListener('click',()=>{
      flipped=!flipped;
      phone?.classList.toggle('flipped',flipped);
      if(hint)hint.textContent=flipped?'A different side. Same intention.':'A quieter kind of technology.';
      flip.innerHTML=flipped?'RETURN DEVICE <span>↗</span>':'TURN THE DEVICE <span>↗</span>';
    });
    return;
  }
  import('https://cdn.jsdelivr.net/npm/three@0.188.0/build/three.module.js')
    .then(THREE=>{
      try { (() => {
  const stage=document.getElementById('worldStage'),canvas=document.getElementById('still-world');
  if(!stage||!canvas)return;
  const reduced=matchMedia('(prefers-reduced-motion: reduce)').matches;
  const coarse=matchMedia('(pointer: coarse)').matches;
  const cores=navigator.hardwareConcurrency||6;
  const memory=navigator.deviceMemory||6;
  const lowPower=cores<=4||memory<=4;
  let renderer,scene,camera,phoneRig,orbRig,orbMaterial,particles,texture,ctx,screenCanvas,raf,resizeObserver;
  let elapsed=0,running=true,flipped=false,dragging=false,ptr={x:0,y:0},target={x:-.08,y:-.32},rotation={x:-.08,y:-.32};
  const clock=new THREE.Clock();
  const rounded=(w,h,r)=>{
    const s=new THREE.Shape();s.moveTo(-w/2+r,-h/2);s.lineTo(w/2-r,-h/2);s.quadraticCurveTo(w/2,-h/2,w/2,-h/2+r);
    s.lineTo(w/2,h/2-r);s.quadraticCurveTo(w/2,h/2,w/2-r,h/2);s.lineTo(-w/2+r,h/2);
    s.quadraticCurveTo(-w/2,h/2,-w/2,h/2-r);s.lineTo(-w/2,-h/2+r);s.quadraticCurveTo(-w/2,-h/2,-w/2+r,-h/2);return s;
  };
  function paintScreen(){
    if(!ctx)return;
    const timeText=document.getElementById('demoTime')?.textContent||'25:00';
    const caption=document.getElementById('demoCaption')?.textContent||'Make this moment count';
    ctx.clearRect(0,0,512,1024);ctx.save();ctx.beginPath();ctx.roundRect(0,0,512,1024,38);ctx.clip();
    const bg=ctx.createLinearGradient(0,0,512,1024);bg.addColorStop(0,'#fbf8f0');bg.addColorStop(1,'#eee7da');ctx.fillStyle=bg;ctx.fillRect(0,0,512,1024);
    ctx.strokeStyle='rgba(184,145,119,.13)';ctx.lineWidth=1.5;for(let i=0;i<4;i++){ctx.beginPath();ctx.arc(256,520,170+i*48,0,Math.PI*2);ctx.stroke();}
    ctx.fillStyle='#bd7058';ctx.beginPath();ctx.arc(256,72,5,0,Math.PI*2);ctx.fill();
    ctx.fillStyle='#292720';ctx.textAlign='center';ctx.font='italic 72px Georgia';ctx.fillText('Still',256,174);
    ctx.fillStyle='#948b7e';ctx.font='500 17px Arial';ctx.fillText('OATMEAL  /  ZEN STONE',256,207);
    ctx.fillStyle='#bd7058';ctx.font='700 15px Arial';ctx.fillText('MINDFUL FOCUS',256,448);
    ctx.strokeStyle='rgba(189,112,88,.2)';ctx.lineWidth=3;ctx.beginPath();ctx.arc(256,610,145,0,Math.PI*2);ctx.stroke();
    ctx.strokeStyle='#bd7058';ctx.lineWidth=5;ctx.lineCap='round';ctx.beginPath();ctx.arc(256,610,145,-Math.PI/2,Math.PI*.95);ctx.stroke();
    ctx.fillStyle='#25241f';ctx.font='300 78px Arial';ctx.fillText(timeText,256,632);
    ctx.fillStyle='#9a9185';ctx.font='20px Arial';ctx.fillText(caption.slice(0,29),256,675);
    ctx.fillStyle='#bd7058';ctx.beginPath();ctx.arc(256,820,47,0,Math.PI*2);ctx.fill();
    ctx.fillStyle='#fffaf2';ctx.beginPath();ctx.moveTo(247,796);ctx.lineTo(247,844);ctx.lineTo(284,820);ctx.closePath();ctx.fill();
    ctx.fillStyle='#9a9287';ctx.font='16px Arial';ctx.fillText('TIMER       TASKS       STATS',256,958);
    ctx.restore();texture.needsUpdate=true;
  }
  function createPhone(){
    phoneRig=new THREE.Group();
    const geometry=new THREE.ExtrudeGeometry(rounded(1.35,2.72,.19),{depth:.13,bevelEnabled:true,bevelSegments:5,steps:1,bevelSize:.035,bevelThickness:.035,curveSegments:14});
    geometry.translate(0,0,-.065);
    phoneRig.add(new THREE.Mesh(geometry,new THREE.MeshPhysicalMaterial({color:0x282a27,metalness:.8,roughness:.22,clearcoat:1,clearcoatRoughness:.14})));
    screenCanvas=document.createElement('canvas');screenCanvas.width=512;screenCanvas.height=1024;ctx=screenCanvas.getContext('2d');
    texture=new THREE.CanvasTexture(screenCanvas);texture.colorSpace=THREE.SRGBColorSpace;texture.anisotropy=4;paintScreen();
    const screen=new THREE.Mesh(new THREE.PlaneGeometry(1.235,2.56),new THREE.MeshBasicMaterial({map:texture,transparent:true,side:THREE.DoubleSide}));
    screen.position.z=.108;phoneRig.add(screen);
    const glass=new THREE.Mesh(new THREE.PlaneGeometry(1.235,2.56),new THREE.MeshPhysicalMaterial({color:0xffffff,transparent:true,opacity:.055,roughness:.12,clearcoat:1,side:THREE.DoubleSide}));
    glass.position.z=.112;phoneRig.add(glass);
    const speaker=new THREE.Mesh(new THREE.CapsuleGeometry(.09,.012,4,8),new THREE.MeshBasicMaterial({color:0x262723}));
    speaker.rotation.z=Math.PI/2;speaker.position.set(0,1.285,.116);phoneRig.add(speaker);
    const frontLens=new THREE.Mesh(new THREE.CircleGeometry(.023,24),new THREE.MeshBasicMaterial({color:0x53666c}));frontLens.position.set(.16,1.285,.118);phoneRig.add(frontLens);
    const back=new THREE.Mesh(new THREE.ShapeGeometry(rounded(1.23,2.58,.16)),new THREE.MeshPhysicalMaterial({color:0x30342f,metalness:.82,roughness:.28,clearcoat:1,side:THREE.DoubleSide}));
    back.position.z=-.083;phoneRig.add(back);
    const island=new THREE.Mesh(new THREE.ShapeGeometry(rounded(.56,.63,.12)),new THREE.MeshPhysicalMaterial({color:0x1d211f,metalness:.65,roughness:.3,side:THREE.DoubleSide}));
    island.position.set(-.3,.92,-.087);phoneRig.add(island);
    [-.47,-.13].forEach((x,i)=>{
      const y=1.08-i*.28;
      const rim=new THREE.Mesh(new THREE.TorusGeometry(.105,.018,12,40),new THREE.MeshStandardMaterial({color:0x9a9b8f,metalness:.85,roughness:.2}));
      rim.position.set(x,y,-.11);rim.rotation.x=Math.PI;phoneRig.add(rim);
      const core=new THREE.Mesh(new THREE.CircleGeometry(.084,32),new THREE.MeshStandardMaterial({color:0x31414a,metalness:.45,roughness:.1}));
      core.position.set(x,y,-.112);core.rotation.y=Math.PI;phoneRig.add(core);
    });
    [-.52,.18].forEach(y=>{const b=new THREE.Mesh(new THREE.BoxGeometry(.045,.27,.07),new THREE.MeshStandardMaterial({color:0x99958b,metalness:.9,roughness:.23}));b.position.set(.69,y,0);phoneRig.add(b);});
    phoneRig.position.set(isMobile ? .55 : .94,-.01,.38);phoneRig.rotation.set(-.06,-.35,.035);phoneRig.scale.setScalar(isMobile ? .92 : 1.02);scene.add(phoneRig);
  }
  const vertexShader=[
    'uniform float uTime;','varying vec3 vNormal;','varying vec3 vView;','varying vec3 vPos;',
    'void main(){','vPos=position;',
    'float a=sin(position.x*3.3+uTime*.42)*cos(position.y*3.0-uTime*.35);',
    'float b=sin(position.z*4.0+position.x*2.0+uTime*.28)*.45;',
    'float c=cos(position.y*5.2+position.z*2.4-uTime*.2)*.25;',
    'vec3 displaced=position+normal*((a+b+c)*.073);',
    'vec4 mv=modelViewMatrix*vec4(displaced,1.0);',
    'vNormal=normalize(normalMatrix*normal);vView=normalize(-mv.xyz);',
    'gl_Position=projectionMatrix*mv;','}'
  ].join('\n');
  const fragmentShader=[
    'uniform float uTime;','varying vec3 vNormal;','varying vec3 vView;','varying vec3 vPos;',
    'float hash(vec3 p){return fract(sin(dot(p,vec3(127.1,311.7,74.7)))*43758.5453);}',
    'float noise(vec3 p){vec3 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);',
    'return mix(mix(mix(hash(i),hash(i+vec3(1,0,0)),f.x),mix(hash(i+vec3(0,1,0)),hash(i+vec3(1,1,0)),f.x),f.y),',
    'mix(mix(hash(i+vec3(0,0,1)),hash(i+vec3(1,0,1)),f.x),mix(hash(i+vec3(0,1,1)),hash(i+vec3(1,1,1)),f.x),f.y),f.z);}',
    'void main(){float n=noise(vPos*3.2+vec3(uTime*.075,-uTime*.035,uTime*.045));',
    'float flow=sin((vPos.x*.85+vPos.y*.55+vPos.z*.28+n*.45)*6.2+uTime*.16);',
    'float vein=smoothstep(.25,.9,flow*.5+.5);',
    'vec3 deep=vec3(.055,.105,.095),sage=vec3(.22,.39,.32),clay=vec3(.67,.31,.22),pearl=vec3(.91,.78,.63);',
    'vec3 col=mix(deep,sage,smoothstep(.08,.72,n));col=mix(col,clay,vein*.52);col=mix(col,pearl,smoothstep(.70,.98,n)*.42);',
    'float fres=pow(1.0-max(dot(normalize(vNormal),normalize(vView)),0.0),2.2);',
    'col=mix(col,vec3(1.0,.78,.59),fres*.86);',
    'float spec=pow(max(dot(reflect(normalize(vec3(-.4,.6,1.0)),normalize(vNormal)),normalize(vView)),0.0),22.0);',
    'col+=vec3(1.0,.83,.67)*spec*.35;gl_FragColor=vec4(col,1.0);','}'
  ].join('\n');

  function buildScene(){
    const w=stage.clientWidth||560,h=stage.clientHeight||570;
    scene=new THREE.Scene();camera=new THREE.PerspectiveCamera(35,w/h,.1,100);camera.position.set(0,0,isMobile?8.65:7.8);
    renderer=new THREE.WebGLRenderer({canvas,alpha:true,antialias:!lowPower,powerPreference:'high-performance',stencil:false,depth:true});
    renderer.setPixelRatio(Math.min(devicePixelRatio||1,isMobile?1.6:(lowPower?1.25:1.75)));renderer.setSize(w,h,false);
    renderer.outputColorSpace=THREE.SRGBColorSpace;renderer.toneMapping=THREE.ACESFilmicToneMapping;renderer.toneMappingExposure=1.14;renderer.setClearColor(0,0);
    scene.add(new THREE.HemisphereLight(0xfff4e3,0x4b6157,2.05));
    const key=new THREE.DirectionalLight(0xffe4c8,3.3);key.position.set(-3,4,5);scene.add(key);
    const rim=new THREE.PointLight(0x7eaa92,18,9,2);rim.position.set(3,-1,2);scene.add(rim);
    const warm=new THREE.PointLight(0xd17d5e,13,8,2);warm.position.set(-3,1,-1);scene.add(warm);
    orbRig=new THREE.Group();orbRig.position.set(-.65,.1,-.9);orbRig.scale.setScalar(isMobile ? .88 : 1);scene.add(orbRig);
    orbMaterial=new THREE.ShaderMaterial({uniforms:{uTime:{value:0}},vertexShader,fragmentShader});
    const orbSegments=lowPower?64:(isMobile?96:120);
    const orb=new THREE.Mesh(new THREE.SphereGeometry(1.48,orbSegments,orbSegments),orbMaterial);orb.scale.set(1,1.02,.93);orbRig.add(orb);
    const ringGroup=new THREE.Group();orbRig.add(ringGroup);
    [{r:1.88,t:.009,color:0xc18a6b,rx:1.22,ry:-.26,rz:.18,op:.56},{r:2.10,t:.005,color:0x789586,rx:.42,ry:.6,rz:-.48,op:.48},{r:2.32,t:.004,color:0xbca78c,rx:1.53,ry:.1,rz:.55,op:.35}].forEach(q=>{
      const ring=new THREE.Mesh(new THREE.TorusGeometry(q.r,q.t,6,220),new THREE.MeshBasicMaterial({color:q.color,transparent:true,opacity:q.op,side:THREE.DoubleSide}));
      ring.rotation.set(q.rx,q.ry,q.rz);ringGroup.add(ring);
    });
    orbRig.userData.rings=ringGroup;
    const count=lowPower?190:(isMobile?360:480),positions=new Float32Array(count*3);
    for(let i=0;i<count;i++){const r=2.4+Math.random()*2.2,t=Math.random()*Math.PI*2,p=Math.acos(2*Math.random()-1);positions[3*i]=r*Math.sin(p)*Math.cos(t);positions[3*i+1]=r*Math.sin(p)*Math.sin(t);positions[3*i+2]=r*Math.cos(p)*.72;}
    const pg=new THREE.BufferGeometry();pg.setAttribute('position',new THREE.BufferAttribute(positions,3));
    particles=new THREE.Points(pg,new THREE.PointsMaterial({color:0xc18b6d,size:lowPower?.012:.016,transparent:true,opacity:.48,depthWrite:false,blending:THREE.AdditiveBlending,sizeAttenuation:true}));
    scene.add(particles);createPhone();
    if('ResizeObserver'in window){resizeObserver=new ResizeObserver(()=>{const nw=stage.clientWidth||560,nh=stage.clientHeight||570;camera.aspect=nw/nh;camera.updateProjectionMatrix();renderer.setSize(nw,nh,false);renderer.setPixelRatio(Math.min(devicePixelRatio||1,isMobile?1.6:(lowPower?1.25:1.75)));});resizeObserver.observe(stage);}
    else addEventListener('resize',()=>{const nw=stage.clientWidth||560,nh=stage.clientHeight||570;camera.aspect=nw/nh;camera.updateProjectionMatrix();renderer.setSize(nw,nh,false);renderer.setPixelRatio(Math.min(devicePixelRatio||1,isMobile?1.6:(lowPower?1.25:1.75)));});
  }
  function renderLoop(){
    raf=requestAnimationFrame(renderLoop);if(!running||!renderer)return;
    const dt=Math.min(.04,clock.getDelta());elapsed+=dt;orbMaterial.uniforms.uTime.value=elapsed;
    orbRig.rotation.y=Math.sin(elapsed*.12)*.16;orbRig.rotation.x=Math.cos(elapsed*.16)*.06;
    orbRig.userData.rings.rotation.y=elapsed*.055;orbRig.userData.rings.rotation.z=Math.sin(elapsed*.1)*.05;
    if(!dragging&&!flipped)target.y=-.32+Math.sin(elapsed*.19)*.11;
    rotation.x+=(target.x-rotation.x)*Math.min(1,dt*3.4);rotation.y+=(target.y-rotation.y)*Math.min(1,dt*3.4);
    phoneRig.rotation.x=rotation.x;phoneRig.rotation.y=rotation.y;phoneRig.rotation.z=.035+Math.sin(elapsed*.35)*.018;phoneRig.position.y=-.02+Math.sin(elapsed*.75)*.045;
    particles.rotation.y=elapsed*.018;particles.rotation.x=Math.sin(elapsed*.06)*.04;
    if(elapsed%0.3<dt)paintScreen();
    renderer.render(scene,camera);
  }
  function interactions(){
    canvas.addEventListener('pointerdown',e=>{dragging=true;ptr={x:e.clientX,y:e.clientY};try{canvas.setPointerCapture(e.pointerId);}catch(_){}});
    canvas.addEventListener('pointermove',e=>{if(!dragging)return;const dx=e.clientX-ptr.x,dy=e.clientY-ptr.y;ptr={x:e.clientX,y:e.clientY};target.y+=dx*.006;target.x=Math.max(-.45,Math.min(.45,target.x+dy*.004));});
    const release=()=>{dragging=false;};canvas.addEventListener('pointerup',release);canvas.addEventListener('pointercancel',release);canvas.addEventListener('lostpointercapture',release);
    document.getElementById('worldFlip')?.addEventListener('click',()=>{
      flipped=!flipped;target.y+=Math.PI;
      const hint=document.getElementById('worldHint');if(hint)hint.textContent=flipped?'A different side. Same intention.':'A quieter kind of technology.';
    });
    document.addEventListener('visibilitychange',()=>{
      if(document.hidden){running=false;if(raf)cancelAnimationFrame(raf);}
      else if(!reduced){running=true;clock.start();renderLoop();}
    });
    const io=new IntersectionObserver(entries=>{const visible=entries.some(e=>e.isIntersecting);if(!visible){running=false;if(raf)cancelAnimationFrame(raf);}else if(!reduced&&!document.hidden&&!running){running=true;clock.start();renderLoop();}},{threshold:.03});
    io.observe(stage);
  }
  function motionDesign(){
    const gsap=window.gsap,ST=window.ScrollTrigger;if(!gsap||!ST)return;gsap.registerPlugin(ST);
    gsap.from('.hero-copy .eyebrow',{y:20,autoAlpha:0,duration:.8,ease:'power3.out',delay:.12});
    gsap.from('.hero h1',{y:54,autoAlpha:0,duration:1.2,ease:'power4.out',delay:.2});
    gsap.from('.hero-copy > p,.hero-actions,.micro-note',{y:24,autoAlpha:0,duration:.9,stagger:.12,ease:'power3.out',delay:.42});
    gsap.from('.world-stage',{scale:.92,autoAlpha:0,rotateY:-8,duration:1.4,ease:'power3.out',delay:.25});
    gsap.utils.toArray('.feature').forEach((card,i)=>gsap.fromTo(card,{y:70,rotateX:7,scale:.94,autoAlpha:0},{y:0,rotateX:0,scale:1,autoAlpha:1,duration:1,ease:'power3.out',scrollTrigger:{trigger:card,start:'top 88%',once:true},delay:(i%3)*.07}));
    gsap.utils.toArray('.section-head,.ritual-copy,.flip-copy,.theme-copy,.closing-inner').forEach(el=>gsap.fromTo(el,{y:45,autoAlpha:0},{y:0,autoAlpha:1,duration:1.05,ease:'power3.out',scrollTrigger:{trigger:el,start:'top 84%',once:true}}));
    gsap.fromTo('.breath-stage',{scale:.76,rotate:-12},{scale:1,rotate:0,ease:'power2.out',scrollTrigger:{trigger:'#ritual',start:'top 80%',end:'center center',scrub:1}});
    gsap.to('.flip-lab',{y:-30,rotateZ:1.2,ease:'none',scrollTrigger:{trigger:'#flip',start:'top bottom',end:'bottom top',scrub:1}});
    gsap.fromTo('.theme-showcase',{y:55,rotateY:12,autoAlpha:0},{y:0,rotateY:0,autoAlpha:1,duration:1.2,ease:'power3.out',scrollTrigger:{trigger:'#themes',start:'top 75%',once:true}});
    ST.create({trigger:'.hero',start:'top top',end:'bottom top',scrub:1,onUpdate:self=>{if(!phoneRig)return;const p=self.progress;phoneRig.position.x=.94-p*.42;phoneRig.position.y=-.02-p*.22;phoneRig.rotation.z=.035+p*.12;orbRig.scale.setScalar(1-p*.12);orbRig.position.x=-.65-p*.12;}});
    const bar=document.getElementById('worldProgress');if(bar)gsap.to(bar,{width:'100%',ease:'none',scrollTrigger:{trigger:document.body,start:'top top',end:'bottom bottom',scrub:.25}});
    document.querySelectorAll('.button.primary,.nav-cta').forEach(el=>{
      el.addEventListener('pointermove',e=>{if(coarse)return;const r=el.getBoundingClientRect(),x=e.clientX-r.left-r.width/2,y=e.clientY-r.top-r.height/2;gsap.to(el,{x:x*.12,y:y*.16,duration:.35,ease:'power2.out'});});
      el.addEventListener('pointerleave',()=>gsap.to(el,{x:0,y:0,duration:.6,ease:'elastic.out(1,.45)'}));
    });
  }
  if(reduced){stage.classList.add('world-ready','world-webgl-fallback');return;}
  try{
    buildScene();interactions();renderLoop();
    requestAnimationFrame(()=>stage.classList.add('world-ready'));
    if(document.readyState==='complete')motionDesign();else addEventListener('load',motionDesign,{once:true});
  }catch(error){console.warn('Still 3D experience fallback:',error);stage.classList.add('world-ready','world-webgl-fallback');}
})(); }
      catch(error) {
        console.warn('Still 3D scene fell back:',error);
        stage.classList.add('world-ready','world-webgl-fallback');
      }
    })
    .catch(error=>{
      console.warn('Three.js could not load; showing static product scene:',error);
      stage.classList.add('world-ready','world-webgl-fallback');
    });
})();