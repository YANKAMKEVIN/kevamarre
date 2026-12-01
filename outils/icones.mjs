// Rend les PNG des icônes à partir des SVG de outils/icones/ : node outils/icones.mjs
// (Playwright + Chromium requis ; à relancer seulement si les SVG changent.)
import { createRequire } from 'node:module';
import { readFileSync, mkdirSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

// Playwright est installé hors du dépôt (NODE_PATH) : on passe par require.
const { chromium } = createRequire(import.meta.url)('playwright');
const here = dirname(fileURLToPath(import.meta.url));
const src = join(here, 'icones');
const res = join(here, '..', 'androidApp', 'src', 'main', 'res');
const ios = join(here, '..', 'iosApp', 'iosApp', 'Assets.xcassets');
const browser = await chromium.launch();

async function render(svgName, out, size, { radius = 0, transparent = true } = {}) {
  const svg = readFileSync(join(src, svgName), 'utf8');
  const page = await browser.newPage({ viewport: { width: size, height: size }, deviceScaleFactor: 1 });
  const clip = radius ? `border-radius:${radius}%;overflow:hidden;` : '';
  await page.setContent(
    `<html><body style="margin:0;background:transparent"><div style="width:${size}px;height:${size}px;${clip}">` +
      svg.replace(/width="\d+" height="\d+"/, `width="${size}" height="${size}"`) +
      '</div></body></html>',
  );
  mkdirSync(dirname(out), { recursive: true });
  await page.screenshot({ path: out, omitBackground: transparent, clip: { x: 0, y: 0, width: size, height: size } });
  await page.close();
}

const densities = { mdpi: 1, hdpi: 1.5, xhdpi: 2, xxhdpi: 3, xxxhdpi: 4 };
for (const [name, k] of Object.entries(densities)) {
  await render('icone-pince.svg', join(res, `mipmap-${name}`, 'ic_launcher.png'), 48 * k, { radius: 22 });
  await render('icone-pince.svg', join(res, `mipmap-${name}`, 'ic_launcher_round.png'), 48 * k, { radius: 50 });
  await render('fond.svg', join(res, `mipmap-${name}`, 'ic_launcher_background.png'), 108 * k, { transparent: false });
  await render('premier-plan-pince.svg', join(res, `mipmap-${name}`, 'ic_launcher_foreground.png'), 108 * k);
}
for (const name of ['xhdpi', 'xxhdpi', 'xxxhdpi']) {
  await render('demarrage.svg', join(res, `drawable-${name}`, 'splash_icon.png'), 288 * densities[name]);
}
await render('icone-pince.svg', join(ios, 'AppIcon.appiconset', 'AppIcon-512@2x.png'), 1024, { transparent: false });
for (const file of ['splash-2732x2732.png', 'splash-2732x2732-1.png', 'splash-2732x2732-2.png']) {
  await render('demarrage-ios.svg', join(ios, 'Splash.imageset', file), 2732, { transparent: false });
}
// Aperçus des deux propositions (pour choisir).
await render('icone-pince.svg', join(src, 'apercu-pince.png'), 512, { radius: 22 });
await render('icone-noeud.svg', join(src, 'apercu-noeud.png'), 512, { radius: 22 });
await browser.close();
console.log('Icônes rendues.');
