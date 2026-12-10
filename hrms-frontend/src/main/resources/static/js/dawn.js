/* Night -> Day: golden horizon, soft sun disc, rays and a warm reveal. */
window.InfoCloudDawn=(flip,done)=>{
 const canvas=document.createElement('canvas');canvas.id='dawn-transition';canvas.setAttribute('aria-hidden','true');document.body.append(canvas);const ctx=canvas.getContext('2d');if(!ctx){canvas.remove();flip();done();return}
 let w,h;const fit=()=>{w=innerWidth;h=innerHeight;const d=Math.min(devicePixelRatio||1,2);canvas.width=Math.round(w*d);canvas.height=Math.round(h*d);ctx.setTransform(d,0,0,d,0,0)};fit();window.addEventListener('resize',fit);
 const particles=Array.from({length:70},()=>({x:Math.random(),y:Math.random(),r:1+Math.random()*2.5,phase:Math.random()*6.28}));const clamp=x=>Math.max(0,Math.min(1,x));const smooth=x=>{x=clamp(x);return x*x*(3-2*x)};let start=null,changed=false;
 function frame(now){if(start===null)start=now;const t=clamp((now-start)/2400),rise=smooth(t/.48),fade=1-smooth((t-.53)/.47),cover=smooth((t-.25)/.24)*fade;ctx.clearRect(0,0,w,h);
 const sx=w*.5,sy=h*(1.15-.62*rise),radius=Math.min(w,h)*(.075+.075*rise),reach=Math.hypot(w,h)*(.30+.52*rise);
 ctx.fillStyle=`rgba(30,17,15,${.18*rise*fade})`;ctx.fillRect(0,0,w,h);
 const sky=ctx.createLinearGradient(0,0,0,h);sky.addColorStop(0,`rgba(66,31,57,${.12*rise*fade})`);sky.addColorStop(.55,`rgba(214,97,32,${.30*rise*fade})`);sky.addColorStop(1,`rgba(255,183,78,${.76*rise*fade})`);ctx.fillStyle=sky;ctx.fillRect(0,0,w,h);
 const glow=ctx.createRadialGradient(sx,sy,0,sx,sy,reach);glow.addColorStop(0,`rgba(255,247,209,${.98*fade})`);glow.addColorStop(.23,`rgba(255,205,108,${.85*fade})`);glow.addColorStop(.55,`rgba(255,139,52,${.34*rise*fade})`);glow.addColorStop(1,'rgba(255,160,60,0)');ctx.fillStyle=glow;ctx.fillRect(0,0,w,h);
 ctx.save();ctx.translate(sx,sy);for(let i=0;i<18;i++){const a=i*Math.PI*2/18+t*.22;ctx.rotate(a);const ray=ctx.createLinearGradient(0,0,reach,0);ray.addColorStop(0,`rgba(255,238,187,${.20*rise*fade})`);ray.addColorStop(1,'rgba(255,238,187,0)');ctx.fillStyle=ray;ctx.beginPath();ctx.moveTo(0,0);ctx.lineTo(reach,-reach*.023);ctx.lineTo(reach,reach*.023);ctx.closePath();ctx.fill();ctx.rotate(-a)}ctx.fillStyle=`rgba(255,249,222,${fade})`;ctx.beginPath();ctx.arc(0,0,radius,0,Math.PI*2);ctx.fill();ctx.restore();
 for(const p of particles){ctx.globalAlpha=(.3+.3*Math.sin(p.phase+t*7))*rise*fade;ctx.fillStyle='#fff4ce';ctx.beginPath();ctx.arc(p.x*w+Math.sin(t*3+p.phase)*14,(p.y-t*.18)*h,p.r,0,Math.PI*2);ctx.fill()}ctx.globalAlpha=1;
 ctx.fillStyle=`rgba(255,245,218,${cover})`;ctx.fillRect(0,0,w,h);if(t>=.49&&!changed){flip();changed=true}if(t<1)requestAnimationFrame(frame);else{if(!changed)flip();canvas.remove();window.removeEventListener('resize',fit);done()}}
 requestAnimationFrame(frame);
};
