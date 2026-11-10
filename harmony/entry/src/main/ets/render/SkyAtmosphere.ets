/**
 * 墨云天气 · 鸿蒙版大气渲染器
 * 与 Android 版 SkyAtmosphereRenderer 同源同参数：六主题（墨韵/星云/流光/晨曦/暮霭/朝霞）
 * × 天气（晴/多云/阴/雨/雷/雪/雾/霾/沙）× 一天中的小时 × 昼夜。
 * 纯 Canvas 2D 绘制，无第三方引擎；主界面、桌面卡片、分享图共用同一套算法。
 */

export type ThemeKey = 'classic' | 'nebula' | 'flow' | 'dawn' | 'dusk' | 'sunrise';

export interface PaintBundle {
  theme: ThemeKey;
  weather: string;
  hour: number;
  night: boolean;
  time: number;
  width: number;
  height: number;
}

interface Palette {
  top: string; mid: string; bottom: string;
  glow: string; sun: string; moon: string;
  cloud: string; shade: string; rim: string;
  ground: string; haze: string; accent: string;
  sunX: number; sunY: number; bodyVisible: boolean;
}

interface Star { x: number; y: number; r: number; a: number; ph: number; sp: number; }

function hex(r: number, g: number, b: number): string {
  const rr = Math.max(0, Math.min(255, Math.round(r)));
  const gg = Math.max(0, Math.min(255, Math.round(g)));
  const bb = Math.max(0, Math.min(255, Math.round(b)));
  return `#${rr.toString(16).padStart(2, '0')}${gg.toString(16).padStart(2, '0')}${bb.toString(16).padStart(2, '0')}`;
}

function rgba(r: number, g: number, b: number, a: number): string {
  return `rgba(${Math.round(r)},${Math.round(g)},${Math.round(b)},${Math.max(0, Math.min(1, a)).toFixed(3)})`;
}

export function normalizeTheme(t: string): ThemeKey {
  if (t === 'nebula' || t === 'flow' || t === 'dawn' || t === 'dusk' || t === 'sunrise') return t;
  return 'classic';
}

export function nightOf(hour: number): boolean {
  return hour < 6 || hour >= 19;
}

function paletteOf(theme: ThemeKey, hour: number, night: boolean, weather: string): Palette {
  const rain = weather.indexOf('雨') >= 0 || weather.indexOf('雷') >= 0;
  const overcast = weather.indexOf('阴') >= 0 || rain;
  const snow = weather.indexOf('雪') >= 0;
  const fog = weather.indexOf('雾') >= 0;
  const haze = weather.indexOf('霾') >= 0;
  const sand = weather.indexOf('沙') >= 0 || weather.indexOf('尘') >= 0;
  const phase = ((hour + 12) % 24) / 24;
  const sunX = 0.5 + Math.sin((phase - 0.25) * 6.283) * 0.42;
  const sunY = 0.66 - Math.max(0, Math.sin((phase - 0.25) * 6.283)) * 0.46;

  let p: Palette;
  switch (theme) {
    case 'nebula':
      p = night
        ? { top: hex(6, 8, 24), mid: hex(16, 14, 44), bottom: hex(28, 22, 62), glow: hex(110, 78, 190), sun: hex(255, 236, 210), moon: hex(226, 232, 255), cloud: hex(120, 104, 172), shade: hex(58, 48, 96), rim: hex(180, 168, 236), ground: hex(8, 10, 22), haze: hex(30, 22, 60), accent: hex(150, 120, 255), sunX: 0.72, sunY: 0.28, bodyVisible: false }
        : { top: hex(44, 52, 96), mid: hex(86, 96, 150), bottom: hex(150, 142, 190), glow: hex(190, 176, 230), sun: hex(255, 244, 220), moon: hex(240, 240, 255), cloud: hex(196, 190, 224), shade: hex(120, 116, 158), rim: hex(255, 238, 210), ground: hex(38, 40, 70), haze: hex(150, 146, 190), accent: hex(168, 140, 240), sunX, sunY, bodyVisible: false };
      break;
    case 'flow':
      p = night
        ? { top: hex(4, 12, 26), mid: hex(6, 30, 48), bottom: hex(10, 48, 58), glow: hex(46, 232, 190), sun: hex(220, 244, 255), moon: hex(210, 236, 255), cloud: hex(26, 62, 74), shade: hex(8, 26, 36), rim: hex(120, 240, 210), ground: hex(4, 10, 18), haze: hex(20, 60, 64), accent: hex(80, 250, 210), sunX, sunY, bodyVisible: false }
        : { top: hex(18, 44, 74), mid: hex(26, 90, 104), bottom: hex(44, 132, 128), glow: hex(120, 250, 220), sun: hex(255, 248, 226), moon: hex(236, 248, 255), cloud: hex(68, 130, 136), shade: hex(24, 60, 72), rim: hex(170, 252, 232), ground: hex(10, 26, 34), haze: hex(56, 120, 122), accent: hex(70, 240, 200), sunX, sunY, bodyVisible: true };
      break;
    case 'dawn':
      p = night
        ? { top: hex(6, 10, 24), mid: hex(18, 26, 46), bottom: hex(38, 46, 66), glow: hex(240, 186, 140), sun: hex(255, 226, 186), moon: hex(226, 234, 255), cloud: hex(58, 66, 88), shade: hex(26, 32, 48), rim: hex(200, 180, 160), ground: hex(6, 10, 18), haze: hex(40, 50, 70), accent: hex(255, 190, 140), sunX, sunY, bodyVisible: false }
        : { top: hex(58, 84, 132), mid: hex(122, 152, 190), bottom: hex(246, 196, 158), glow: hex(255, 206, 158), sun: hex(255, 238, 206), moon: hex(244, 246, 255), cloud: hex(230, 210, 196), shade: hex(150, 152, 166), rim: hex(255, 226, 190), ground: hex(40, 52, 68), haze: hex(210, 190, 178), accent: hex(255, 184, 132), sunX, sunY, bodyVisible: true };
      break;
    case 'dusk':
      // 暮霭：灰调厚云、无日月（严格保持 Android 版基准观感）
      p = night
        ? { top: hex(18, 20, 24), mid: hex(34, 36, 42), bottom: hex(54, 56, 62), glow: hex(120, 116, 110), sun: hex(0, 0, 0), moon: hex(200, 206, 220), cloud: hex(104, 106, 112), shade: hex(56, 58, 64), rim: hex(150, 150, 156), ground: hex(10, 12, 16), haze: hex(70, 72, 78), accent: hex(150, 150, 158), sunX, sunY, bodyVisible: false }
        : { top: hex(176, 180, 186), mid: hex(198, 201, 205), bottom: hex(214, 216, 218), glow: hex(238, 236, 232), sun: hex(0, 0, 0), moon: hex(0, 0, 0), cloud: hex(226, 228, 230), shade: hex(158, 162, 168), rim: hex(248, 248, 246), ground: hex(120, 124, 128), haze: hex(206, 208, 210), accent: hex(200, 202, 206), sunX, sunY, bodyVisible: false };
      break;
    case 'sunrise':
      p = night
        ? { top: hex(10, 8, 22), mid: hex(30, 18, 40), bottom: hex(62, 34, 56), glow: hex(255, 150, 110), sun: hex(255, 200, 150), moon: hex(228, 232, 255), cloud: hex(80, 52, 74), shade: hex(38, 24, 38), rim: hex(255, 176, 138), ground: hex(8, 6, 14), haze: hex(54, 30, 50), accent: hex(255, 150, 110), sunX, sunY, bodyVisible: false }
        : { top: hex(54, 62, 116), mid: hex(178, 118, 142), bottom: hex(255, 176, 128), glow: hex(255, 190, 120), sun: hex(255, 232, 180), moon: hex(0, 0, 0), cloud: hex(255, 206, 172), shade: hex(176, 120, 132), rim: hex(255, 226, 176), ground: hex(42, 36, 48), haze: hex(255, 184, 140), accent: hex(255, 168, 108), sunX, sunY, bodyVisible: true };
      break;
    default:
      p = night
        ? { top: hex(8, 14, 20), mid: hex(18, 28, 36), bottom: hex(38, 48, 56), glow: hex(120, 150, 160), sun: hex(230, 240, 248), moon: hex(232, 240, 250), cloud: hex(50, 62, 70), shade: hex(24, 32, 38), rim: hex(150, 170, 178), ground: hex(8, 12, 16), haze: hex(40, 50, 58), accent: hex(120, 150, 160), sunX, sunY, bodyVisible: false }
        : { top: hex(150, 172, 182), mid: hex(186, 200, 206), bottom: hex(224, 228, 226), glow: hex(250, 246, 232), sun: hex(255, 250, 236), moon: hex(0, 0, 0), cloud: hex(238, 240, 240), shade: hex(150, 162, 168), rim: hex(255, 252, 244), ground: hex(96, 108, 112), haze: hex(216, 222, 224), accent: hex(160, 180, 188), sunX, sunY, bodyVisible: true };
  }

  // 天气修正：阴雨压暗、雪提亮、雾霾发白黄、沙尘偏赭
  if (overcast && !snow) {
    p.top = mix(p.top, hex(96, 102, 108), 0.35);
    p.mid = mix(p.mid, hex(132, 136, 140), 0.35);
    p.bottom = mix(p.bottom, hex(170, 172, 174), 0.30);
    p.cloud = mix(p.cloud, hex(150, 152, 156), 0.30);
  }
  if (snow) {
    p.top = mix(p.top, hex(170, 180, 192), 0.28);
    p.mid = mix(p.mid, hex(200, 206, 214), 0.30);
    p.bottom = mix(p.bottom, hex(228, 232, 238), 0.28);
  }
  if (fog) {
    p.top = mix(p.top, hex(206, 210, 214), 0.42);
    p.mid = mix(p.mid, hex(220, 222, 224), 0.50);
    p.bottom = mix(p.bottom, hex(232, 234, 234), 0.52);
  }
  if (haze) {
    p.top = mix(p.top, hex(196, 190, 172), 0.38);
    p.mid = mix(p.mid, hex(214, 206, 186), 0.42);
  }
  if (sand) {
    p.top = mix(p.top, hex(196, 166, 122), 0.38);
    p.mid = mix(p.mid, hex(214, 184, 138), 0.42);
  }
  return p;
}

function parseHex(c: string): number[] {
  const r = parseInt(c.substring(1, 3), 16);
  const g = parseInt(c.substring(3, 5), 16);
  const b = parseInt(c.substring(5, 7), 16);
  return [r, g, b];
}

function mix(a: string, b: string, f: number): string {
  const pa = parseHex(a); const pb = parseHex(b);
  return hex(pa[0] + (pb[0] - pa[0]) * f, pa[1] + (pb[1] - pa[1]) * f, pa[2] + (pb[2] - pa[2]) * f);
}

function seeded(seed: number): number {
  let s = seed % 2147483647;
  if (s <= 0) s += 2147483646;
  return (s * 16807) % 2147483647 / 2147483647;
}

function starList(count: number): Star[] {
  const list: Star[] = [];
  for (let i = 0; i < count; i++) {
    list.push({
      x: seeded(i * 31 + 7), y: seeded(i * 53 + 11) * 0.82,
      r: 0.6 + seeded(i * 71 + 3) * 1.7,
      a: 100 + Math.floor(seeded(i * 97 + 5) * 140),
      ph: seeded(i * 13 + 1) * 6.28,
      sp: 0.5 + seeded(i * 17 + 9) * 1.8
    });
  }
  return list;
}

export function render(ctx: CanvasRenderingContext2D, p: PaintBundle): void {
  const w = p.width; const h = p.height;
  if (w <= 0 || h <= 0) return;
  const theme = normalizeTheme(p.theme);
  const pal = paletteOf(theme, p.hour, p.night, p.weather);
  const t = p.time;

  // 天空
  const sky = ctx.createLinearGradient(0, 0, 0, h);
  sky.addColorStop(0, pal.top);
  sky.addColorStop(0.48, pal.mid);
  sky.addColorStop(0.78, pal.bottom);
  sky.addColorStop(1, pal.bottom);
  ctx.fillStyle = sky;
  ctx.fillRect(0, 0, w, h);

  // 地平线柔光
  const glow = ctx.createRadialGradient(w * 0.5, h * 0.72, 0, w * 0.5, h * 0.72, w * 0.85);
  glow.addColorStop(0, withAlpha(pal.glow, 0.27));
  glow.addColorStop(0.55, withAlpha(pal.glow, 0.07));
  glow.addColorStop(1, withAlpha(pal.glow, 0));
  ctx.fillStyle = glow;
  ctx.fillRect(0, h * 0.30, w, h);

  // 主题中层
  if (theme === 'nebula') {
    drawNebula(ctx, w, h, pal, p.night, t);
    if (!(pal.cloud.length && p.weather.indexOf('阴') >= 0)) drawStars(ctx, w, h, p.night, t);
  } else if (theme === 'flow') {
    drawAurora(ctx, w, h, p.night, t, p.weather);
  } else if (theme === 'dawn') {
    if (!p.night) drawMist(ctx, w, h, pal, t);
  } else if (theme === 'dusk') {
    drawDuskSea(ctx, w, h, pal, t);
  } else if (theme === 'sunrise') {
    if (!p.night) drawRays(ctx, w, h, pal, t);
  } else if (p.night) {
    drawStars(ctx, w, h, true, t);
  }

  // 日月
  if (pal.bodyVisible) drawBody(ctx, w, h, pal, p.night);

  // 云
  drawClouds(ctx, w, h, theme, pal, t, p.weather);

  // 地面
  if (theme === 'classic') drawHills(ctx, w, h, pal, p.night);
  if (theme === 'dusk' || theme === 'dawn' || theme === 'sunrise') {
    const g = ctx.createLinearGradient(0, h * 0.84, 0, h);
    g.addColorStop(0, withAlpha(pal.ground, 0));
    g.addColorStop(1, withAlpha(pal.ground, p.night ? 0.62 : 0.43));
    ctx.fillStyle = g;
    ctx.fillRect(0, h * 0.84, w, h * 0.16);
  }

  // 降水与雾
  drawPrecip(ctx, w, h, pal, t, p.weather);

  // 压暗收口
  const grade = ctx.createLinearGradient(0, 0, 0, h);
  grade.addColorStop(0, 'rgba(0,0,0,0.20)');
  grade.addColorStop(0.16, 'rgba(0,0,0,0)');
  grade.addColorStop(0.70, 'rgba(0,0,0,0)');
  grade.addColorStop(1, 'rgba(0,0,0,0.33)');
  ctx.fillStyle = grade;
  ctx.fillRect(0, 0, w, h);
}

function withAlpha(c: string, a: number): string {
  const p = parseHex(c);
  return rgba(p[0], p[1], p[2], a);
}

function drawStars(ctx: CanvasRenderingContext2D, w: number, h: number, night: boolean, t: number): void {
  const list = starList(night ? 260 : 80);
  for (let i = 0; i < list.length; i++) {
    const s = list[i];
    const tw = 0.55 + 0.45 * Math.sin(t * s.sp + s.ph);
    ctx.fillStyle = `rgba(255,255,250,${(s.a * tw / 255 * (night ? 1 : 0.45)).toFixed(3)})`;
    ctx.beginPath();
    ctx.arc(s.x * w, s.y * h, s.r, 0, Math.PI * 2);
    ctx.fill();
  }
}

function drawNebula(ctx: CanvasRenderingContext2D, w: number, h: number, pal: Palette, night: boolean, t: number): void {
  const colors = night
    ? ['#6048c8', '#3478c4', '#b4489c', '#286096']
    : ['#9a8ace', '#7ea8d4', '#cc98be', '#8ca8cc'];
  for (let i = 0; i < 8; i++) {
    const cx = (0.08 + seeded(i * 23 + 3) * 0.84 + Math.sin(t * 0.03 + i) * 0.015) * w;
    const cy = (0.10 + seeded(i * 41 + 7) * 0.50 + Math.cos(t * 0.024 + i) * 0.012) * h;
    const rad = (0.16 + seeded(i * 61 + 11) * 0.26) * w;
    const g = ctx.createRadialGradient(cx, cy, 0, cx, cy, rad);
    g.addColorStop(0, withAlpha(colors[i % colors.length], night ? 0.24 : 0.15));
    g.addColorStop(0.55, withAlpha(colors[i % colors.length], 0.08));
    g.addColorStop(1, withAlpha(colors[i % colors.length], 0));
    ctx.fillStyle = g;
    ctx.beginPath();
    ctx.arc(cx, cy, rad, 0, Math.PI * 2);
    ctx.fill();
  }
  // 尘埃带
  ctx.strokeStyle = night ? 'rgba(198,182,255,0.20)' : 'rgba(198,210,255,0.10)';
  ctx.lineWidth = h * 0.05;
  ctx.beginPath(); ctx.moveTo(-w * 0.1, h * 0.74); ctx.lineTo(w * 1.12, h * 0.26); ctx.stroke();
  ctx.strokeStyle = night ? 'rgba(232,220,255,0.30)' : 'rgba(232,238,255,0.16)';
  ctx.lineWidth = h * 0.014;
  ctx.beginPath(); ctx.moveTo(w * 0.04, h * 0.80); ctx.lineTo(w * 1.04, h * 0.36); ctx.stroke();
  // 核心高光
  const core = ctx.createRadialGradient(w * 0.64, h * 0.32, 0, w * 0.64, h * 0.32, w * 0.24);
  core.addColorStop(0, withAlpha(pal.accent, 0.17));
  core.addColorStop(1, withAlpha(pal.accent, 0));
  ctx.fillStyle = core;
  ctx.beginPath(); ctx.arc(w * 0.64, h * 0.32, w * 0.24, 0, Math.PI * 2); ctx.fill();
  // 流星
  const cycle = t % 9;
  if (cycle < 1.4) {
    const f = cycle / 1.4;
    const sx = w * (0.18 + f * 0.50); const sy = h * (0.16 + f * 0.20);
    ctx.strokeStyle = `rgba(224,234,255,${((1 - f) * 0.82).toFixed(3)})`;
    ctx.lineWidth = 2.4;
    ctx.beginPath(); ctx.moveTo(sx, sy); ctx.lineTo(sx - w * 0.10, sy - h * 0.055); ctx.stroke();
  }
}

function drawAurora(ctx: CanvasRenderingContext2D, w: number, h: number, night: boolean, t: number, weather: string): void {
  const strength = (weather.indexOf('雨') >= 0 || weather.indexOf('阴') >= 0 || weather.indexOf('雪') >= 0) ? 0.45 : 1;
  const colors = [
    ['rgba(56,240,192,0.34)', 'rgba(32,216,176,0.46)'],
    ['rgba(160,112,255,0.27)', 'rgba(128,80,224,0.40)'],
    ['rgba(48,232,216,0.20)', 'rgba(48,216,200,0.33)']
  ];
  for (let band = 0; band < 3; band++) {
    const yBase = h * (0.24 + band * 0.10);
    const amp = h * (0.07 + band * 0.015);
    const shift = t * (0.10 + band * 0.05) + band * 1.7;
    const g = ctx.createLinearGradient(0, 0, w, 0);
    g.addColorStop(0, 'rgba(255,255,255,0)');
    g.addColorStop(0.25, colors[band][0]);
    g.addColorStop(0.65, colors[band][1]);
    g.addColorStop(1, 'rgba(255,255,255,0)');
    ctx.strokeStyle = g;
    ctx.lineWidth = h * (0.055 + band * 0.02);
    ctx.globalAlpha = strength;
    ctx.beginPath();
    for (let x = -w * 0.1; x <= w * 1.1; x += w * 0.04) {
      const y = yBase + Math.sin(x / w * 4.2 + shift) * amp + Math.sin(x / w * 9 + shift * 1.6) * amp * 0.35;
      if (x <= -w * 0.1 + 1) ctx.moveTo(x, y); else ctx.lineTo(x, y);
    }
    ctx.stroke();
    ctx.globalAlpha = 1;
  }
}

function drawMist(ctx: CanvasRenderingContext2D, w: number, h: number, pal: Palette, t: number): void {
  for (let i = 0; i < 4; i++) {
    const y = h * (0.52 + i * 0.10) + Math.sin(t * 0.05 + i) * h * 0.012;
    const g = ctx.createLinearGradient(0, y - h * 0.06, 0, y + h * 0.06);
    g.addColorStop(0, withAlpha(pal.haze, 0));
    g.addColorStop(0.5, withAlpha(pal.haze, 0.18));
    g.addColorStop(1, withAlpha(pal.haze, 0));
    ctx.fillStyle = g;
    ctx.fillRect(0, y - h * 0.06, w, h * 0.12);
  }
}

function drawDuskSea(ctx: CanvasRenderingContext2D, w: number, h: number, pal: Palette, t: number): void {
  const rows = [0.52, 0.62, 0.72];
  for (let layer = 0; layer < rows.length; layer++) {
    const drift = Math.sin(t * (0.02 + layer * 0.006)) * w * 0.02;
    for (let i = 0; i < 16; i++) {
      const cx = (seeded(layer * 97 + i * 13 + 1) * 1.2 - 0.1) * w + drift;
      const cy = (rows[layer] + (seeded(layer * 59 + i * 7 + 5) - 0.5) * 0.10) * h;
      const rx = w * (0.12 + seeded(layer * 31 + i * 11 + 3) * 0.16);
      const ry = h * (0.030 + seeded(layer * 71 + i * 17 + 9) * 0.045) * (1 + layer * 0.25);
      const c = i % 3 === 0 ? pal.shade : pal.cloud;
      const g = ctx.createRadialGradient(cx, cy, 0, cx, cy, Math.max(rx, ry));
      g.addColorStop(0, withAlpha(c, 0.30));
      g.addColorStop(0.6, withAlpha(c, 0.12));
      g.addColorStop(1, withAlpha(c, 0));
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.ellipse(cx, cy, rx, ry, 0, 0, Math.PI * 2);
      ctx.fill();
    }
  }
  const g = ctx.createLinearGradient(0, h * 0.58, 0, h);
  g.addColorStop(0, withAlpha(pal.haze, 0));
  g.addColorStop(0.45, withAlpha(pal.haze, 0.27));
  g.addColorStop(1, withAlpha(pal.haze, 0.55));
  ctx.fillStyle = g;
  ctx.fillRect(0, h * 0.58, w, h * 0.42);
}

function drawRays(ctx: CanvasRenderingContext2D, w: number, h: number, pal: Palette, t: number): void {
  const cx = w * 0.5; const cy = h * 0.78;
  for (let i = 0; i < 7; i++) {
    const angle = (-128 + i * 16) * (Math.PI / 180) + Math.sin(t * 0.05 + i) * 0.02;
    const len = h * 1.1; const spread = 0.06;
    ctx.fillStyle = withAlpha(pal.accent, 0.10 + (i % 3) * 0.03);
    ctx.beginPath();
    ctx.moveTo(cx, cy);
    ctx.lineTo(cx + Math.cos(angle - spread) * len, cy + Math.sin(angle - spread) * len);
    ctx.lineTo(cx + Math.cos(angle + spread) * len, cy + Math.sin(angle + spread) * len);
    ctx.closePath();
    ctx.fill();
  }
  const g = ctx.createRadialGradient(cx, cy, 0, cx, cy, w * 0.5);
  g.addColorStop(0, withAlpha(pal.accent, 0.35));
  g.addColorStop(1, withAlpha(pal.accent, 0));
  ctx.fillStyle = g;
  ctx.beginPath(); ctx.arc(cx, cy, w * 0.5, 0, Math.PI * 2); ctx.fill();
}

function drawBody(ctx: CanvasRenderingContext2D, w: number, h: number, pal: Palette, night: boolean): void {
  const x = pal.sunX * w; const y = pal.sunY * h;
  const r = w * 0.14;
  const g = ctx.createRadialGradient(x, y, 0, x, y, r);
  g.addColorStop(0, withAlpha(night ? pal.moon : pal.sun, 0.43));
  g.addColorStop(0.45, withAlpha(night ? pal.moon : pal.sun, 0.13));
  g.addColorStop(1, withAlpha(night ? pal.moon : pal.sun, 0));
  ctx.fillStyle = g;
  ctx.beginPath(); ctx.arc(x, y, r, 0, Math.PI * 2); ctx.fill();
  ctx.fillStyle = night ? pal.moon : pal.sun;
  ctx.globalAlpha = 0.9;
  ctx.beginPath(); ctx.arc(x, y, w * (night ? 0.036 : 0.044), 0, Math.PI * 2); ctx.fill();
  ctx.globalAlpha = 1;
}

function drawClouds(ctx: CanvasRenderingContext2D, w: number, h: number, theme: ThemeKey, pal: Palette, t: number, weather: string): void {
  let density = 2;
  if (weather.indexOf('阴') >= 0) density = 13;
  else if (weather.indexOf('雨') >= 0 || weather.indexOf('雷') >= 0 || weather.indexOf('雪') >= 0) density = 12;
  else if (weather.indexOf('云') >= 0) density = 8;
  else if (weather.indexOf('雾') >= 0 || weather.indexOf('霾') >= 0) density = 7;
  else if (weather.indexOf('沙') >= 0) density = 7;
  else if (theme === 'classic') density = 5;

  for (let i = 0; i < density; i++) {
    const layer = i % 3;
    const cx = (0.05 + seeded(i * 37 + 3) * 0.95 + Math.sin(t * 0.02 + i) * 0.008) * w;
    const cy = (0.10 + seeded(i * 61 + 7) * 0.52 + Math.sin(t * 0.015 + i) * 0.004) * h;
    const scale = 0.06 + seeded(i * 29 + 11) * 0.11;
    const core = 3 + Math.floor(seeded(i * 17 + 5) * 4);
    for (let j = 0; j < core; j++) {
      const dx = (seeded(i * 101 + j * 13 + 1) - 0.5) * scale * 2.2 * w;
      const dy = (seeded(i * 71 + j * 19 + 7) - 0.5) * scale * 0.7 * h;
      const rx = scale * w * (0.45 + seeded(i * 43 + j * 23 + 9) * 0.75);
      const ry = scale * h * (0.16 + seeded(i * 83 + j * 31 + 3) * 0.22);
      const alpha = (0.55 + seeded(i * 11 + j * 41 + 5) * 0.45) * (layer === 0 ? 0.34 : layer === 1 ? 0.58 : 0.82);
      const g = ctx.createRadialGradient(cx + dx - rx * 0.25, cy + dy - ry * 0.35, 0,
        cx + dx - rx * 0.25, cy + dy - ry * 0.35, Math.max(rx, ry) * 1.05);
      g.addColorStop(0, withAlpha(pal.rim, Math.min(1, alpha + 0.08)));
      g.addColorStop(0.42, withAlpha(pal.cloud, alpha));
      g.addColorStop(0.75, withAlpha(pal.shade, alpha * 0.45));
      g.addColorStop(1, withAlpha(pal.shade, 0));
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.ellipse(cx + dx, cy + dy, rx, ry, 0, 0, Math.PI * 2);
      ctx.fill();
    }
  }
}

function drawHills(ctx: CanvasRenderingContext2D, w: number, h: number, pal: Palette, night: boolean): void {
  for (let layer = 0; layer < 3; layer++) {
    const baseY = h * (0.80 + layer * 0.055);
    ctx.fillStyle = withAlpha(mix(pal.ground, night ? '#04080c' : '#46545a', 0.55 - layer * 0.12), 0.62 + layer * 0.12);
    ctx.beginPath();
    ctx.moveTo(-w * 0.05, baseY);
    let x = -w * 0.05;
    while (x < w * 1.05) {
      const nx = x + w * (0.10 + seeded(layer * 89 + Math.floor(x / (w * 0.1)) * 7) * 0.10);
      const peak = baseY - h * (0.03 + seeded(layer * 47 + Math.floor(nx / (w * 0.1)) * 11) * 0.05) * (1 - layer * 0.2);
      ctx.quadraticCurveTo((x + nx) / 2, peak, nx, baseY);
      x = nx;
    }
    ctx.lineTo(w * 1.05, h + 2);
    ctx.lineTo(-w * 0.05, h + 2);
    ctx.closePath();
    ctx.fill();
  }
}

function drawPrecip(ctx: CanvasRenderingContext2D, w: number, h: number, pal: Palette, t: number, weather: string): void {
  const rain = weather.indexOf('雨') >= 0 || weather.indexOf('雷') >= 0;
  const snow = weather.indexOf('雪') >= 0;
  const thunder = weather.indexOf('雷') >= 0;
  const fog = weather.indexOf('雾') >= 0 || weather.indexOf('霾') >= 0;
  const sand = weather.indexOf('沙') >= 0 || weather.indexOf('尘') >= 0;

  if (rain) {
    ctx.strokeStyle = 'rgba(198,214,232,0.46)';
    ctx.lineWidth = 1.6;
    const count = thunder ? 150 : 110;
    for (let i = 0; i < count; i++) {
      const phase = ((seeded(i * 7 + 1) + t * (0.35 + seeded(i * 3 + 5) * 0.5)) % 1);
      const x = seeded(i * 13 + 9) * w;
      const y = phase * h * 1.2 - h * 0.1;
      const len = h * (0.030 + seeded(i * 17 + 3) * 0.035);
      ctx.beginPath(); ctx.moveTo(x, y); ctx.lineTo(x - w * 0.012, y + len); ctx.stroke();
    }
    if (thunder) {
      const window = t % 7;
      if (window < 0.22) {
        ctx.fillStyle = `rgba(235,240,255,${((0.22 - window) / 0.22 * 0.6).toFixed(3)})`;
        ctx.fillRect(0, 0, w, h);
        ctx.strokeStyle = 'rgba(240,246,255,0.9)';
        ctx.lineWidth = 2.6;
        ctx.beginPath();
        let bx = w * 0.62; let by = 0;
        ctx.moveTo(bx, by);
        while (by < h * 0.62) {
          by += h * (0.05 + seeded(Math.floor(by) + 3) * 0.08);
          bx += (seeded(Math.floor(by) + 11) - 0.5) * w * 0.10;
          ctx.lineTo(bx, by);
        }
        ctx.stroke();
      }
    }
  }
  if (snow) {
    for (let i = 0; i < 120; i++) {
      const phase = ((seeded(i * 11 + 7) + t * (0.10 + seeded(i * 5 + 3) * 0.18)) % 1);
      const x = seeded(i * 23 + 13) * w + Math.sin(t * 0.6 + i) * w * 0.012;
      const y = phase * h;
      ctx.fillStyle = `rgba(255,255,255,${(0.59 + (i % 4) * 0.10).toFixed(2)})`;
      ctx.beginPath(); ctx.arc(x, y, 1.3 + (i % 3) * 0.8, 0, Math.PI * 2); ctx.fill();
    }
  }
  if (fog || sand) {
    const tint = sand ? 'rgba(214,186,142,' : 'rgba(222,226,228,';
    for (let i = 0; i < 5; i++) {
      const y = h * (0.30 + i * 0.14) + Math.sin(t * 0.04 + i) * h * 0.01;
      const g = ctx.createLinearGradient(0, y - h * 0.10, 0, y + h * 0.10);
      g.addColorStop(0, tint + '0)');
      g.addColorStop(0.5, tint + '0.34)');
      g.addColorStop(1, tint + '0)');
      ctx.fillStyle = g;
      ctx.fillRect(0, y - h * 0.10, w, h * 0.20);
    }
  }
}
