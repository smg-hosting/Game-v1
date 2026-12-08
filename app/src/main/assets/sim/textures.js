import * as THREE from 'three';

function makeCanvas(w, h) {
  const c = document.createElement('canvas');
  c.width = w;
  c.height = h;
  return c;
}

export function createRoadTexture(wet = false) {
  const c = makeCanvas(512, 512);
  const ctx = c.getContext('2d');
  ctx.fillStyle = wet ? '#1c2330' : '#2d333d';
  ctx.fillRect(0, 0, 512, 512);

  // Subtle asphalt aggregate noise
  for (let i = 0; i < 4500; i++) {
    const x = (Math.sin(i * 12.9898) * 43758.5453) % 1;
    const y = (Math.sin(i * 78.233) * 23421.631) % 1;
    const px = Math.abs(x) * 512;
    const py = Math.abs(y) * 512;
    const shade = (i % 3 === 0) ? 'rgba(255,255,255,0.05)' : 'rgba(0,0,0,0.09)';
    ctx.fillStyle = shade;
    ctx.fillRect(px, py, 2, 2);
  }

  // Bangladeshi red & white curb shoulders
  for (let y = 0; y < 512; y += 64) {
    ctx.fillStyle = (y / 64) % 2 === 0 ? '#d92b2b' : '#eef2f6';
    ctx.fillRect(0, y, 18, 64);
    ctx.fillRect(494, y, 18, 64);
  }

  // Side white edge lines
  ctx.fillStyle = '#e8edf5';
  ctx.fillRect(24, 0, 6, 512);
  ctx.fillRect(482, 0, 6, 512);

  // Center double yellow or dashed white lane divider
  ctx.fillStyle = '#f5c542';
  for (let y = 16; y < 512; y += 96) {
    ctx.fillRect(252, y, 8, 52);
  }
  // Secondary lane dashes
  ctx.fillStyle = 'rgba(255,255,255,0.65)';
  for (let y = 24; y < 512; y += 84) {
    ctx.fillRect(136, y, 5, 42);
    ctx.fillRect(371, y, 5, 42);
  }

  const tex = new THREE.CanvasTexture(c);
  tex.wrapS = THREE.RepeatWrapping;
  tex.wrapT = THREE.RepeatWrapping;
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}

export function createGrassTexture() {
  const c = makeCanvas(256, 256);
  const ctx = c.getContext('2d');
  ctx.fillStyle = '#2d5c2e';
  ctx.fillRect(0, 0, 256, 256);
  for (let i = 0; i < 1800; i++) {
    const px = Math.abs(Math.sin(i * 19.3) * 1000) % 256;
    const py = Math.abs(Math.cos(i * 41.7) * 1000) % 256;
    ctx.fillStyle = i % 2 === 0 ? '#376f37' : '#244b26';
    ctx.fillRect(px, py, 3, 5);
  }
  const tex = new THREE.CanvasTexture(c);
  tex.wrapS = THREE.RepeatWrapping;
  tex.wrapT = THREE.RepeatWrapping;
  tex.repeat.set(48, 48);
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}

export function createBuildingTexture(baseColor, windowColor, accentColor) {
  const c = makeCanvas(256, 512);
  const ctx = c.getContext('2d');
  ctx.fillStyle = baseColor;
  ctx.fillRect(0, 0, 256, 512);

  // Horizontal floor bands
  for (let y = 32; y < 440; y += 64) {
    ctx.fillStyle = 'rgba(0,0,0,0.14)';
    ctx.fillRect(0, y, 256, 6);
    for (let x = 22; x < 230; x += 56) {
      ctx.fillStyle = windowColor;
      ctx.fillRect(x, y + 14, 34, 38);
      ctx.strokeStyle = 'rgba(255,255,255,0.22)';
      ctx.lineWidth = 2;
      ctx.strokeRect(x, y + 14, 34, 38);
    }
  }
  // Ground floor shop band
  ctx.fillStyle = accentColor;
  ctx.fillRect(0, 444, 256, 68);
  ctx.fillStyle = '#111827';
  ctx.fillRect(16, 456, 224, 48);

  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}

export function createSignTexture(title, subtitle, bg, fg = '#ffffff') {
  const c = makeCanvas(512, 160);
  const ctx = c.getContext('2d');
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, 512, 160);
  ctx.strokeStyle = '#ffffff';
  ctx.lineWidth = 6;
  ctx.strokeRect(6, 6, 500, 148);
  ctx.fillStyle = fg;
  ctx.font = 'bold 44px sans-serif';
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText(title, 256, subtitle ? 58 : 80);
  if (subtitle) {
    ctx.font = 'bold 26px sans-serif';
    ctx.fillStyle = '#fde047';
    ctx.fillText(subtitle, 256, 114);
  }
  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}

export function createBoxLogoTexture(bgColor, label = 'Delivery Express') {
  const c = makeCanvas(256, 256);
  const ctx = c.getContext('2d');
  ctx.fillStyle = bgColor;
  ctx.fillRect(0, 0, 256, 256);
  ctx.strokeStyle = 'rgba(255,255,255,0.28)';
  ctx.lineWidth = 10;
  ctx.strokeRect(12, 12, 232, 232);

  // Cube icon
  ctx.fillStyle = '#ffffff';
  ctx.beginPath();
  ctx.moveTo(128, 48);
  ctx.lineTo(176, 74);
  ctx.lineTo(176, 126);
  ctx.lineTo(128, 152);
  ctx.lineTo(80, 126);
  ctx.lineTo(80, 74);
  ctx.closePath();
  ctx.fill();

  ctx.strokeStyle = bgColor;
  ctx.lineWidth = 5;
  ctx.beginPath();
  ctx.moveTo(80, 74);
  ctx.lineTo(128, 100);
  ctx.lineTo(176, 74);
  ctx.moveTo(128, 100);
  ctx.lineTo(128, 152);
  ctx.stroke();

  ctx.fillStyle = '#ffffff';
  ctx.font = 'bold 26px sans-serif';
  ctx.textAlign = 'center';
  ctx.fillText(label, 128, 200);

  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}

export function createPlateTexture() {
  const c = makeCanvas(256, 128);
  const ctx = c.getContext('2d');
  ctx.fillStyle = '#f8fafc';
  ctx.fillRect(0, 0, 256, 128);
  ctx.strokeStyle = '#0f172a';
  ctx.lineWidth = 8;
  ctx.strokeRect(6, 6, 244, 116);
  ctx.fillStyle = '#0f172a';
  ctx.font = 'bold 30px sans-serif';
  ctx.textAlign = 'center';
  ctx.fillText('ঢাকা মেট্রো-ল', 128, 46);
  ctx.font = 'bold 34px sans-serif';
  ctx.fillText('৬৪-৩৫৫৬', 128, 92);
  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}
