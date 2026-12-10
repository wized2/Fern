// Regenerates the README hero buttons from api/_theme.json (same palette as the live status badges).
// Usage: node assets/badges/generate.js
const fs = require('fs');
const path = require('path');
const T = require('../../api/_theme.json');
const FONT = "Roboto, 'Google Sans', 'Segoe UI', Helvetica, Arial, sans-serif";
const ICONS = {
  download: '<path d="M5 20h14v-2H5v2zM19 9h-4V3H9v6H5l7 7 7-7z"/>',
  add: '<path d="M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"/>',
  globe: '<g fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="9"/><ellipse cx="12" cy="12" rx="4" ry="9"/><path d="M3 12h18"/></g>',
  book: '<path d="M18 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2zM6 4h5v8l-2.5-1.5L6 12V4z"/>',
};
// file, label, icon, palette key
const BUTTONS = [
  ['download', 'Download APK', 'download', 'primary'],
  ['obtainium', 'Add to Obtainium', 'add', 'tonal'],
  ['website', 'Website', 'globe', 'tonal'],
  ['docs', 'Docs', 'book', 'tonal'],
];
for (const [file, label, icon, key] of BUTTONS) {
  const { bg, fg } = T[key];
  const tw = Math.round(label.length * 7.1);
  const w = 16 + 18 + 8 + tw + 24;
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="40" viewBox="0 0 ${w} 40" role="img" aria-label="${label}">
  <title>${label}</title>
  <rect width="${w}" height="40" rx="20" fill="${bg}"/>
  <g transform="translate(16 11) scale(0.75)" fill="${fg}" color="${fg}">${ICONS[icon]}</g>
  <text x="42" y="25" fill="${fg}" font-family="${FONT}" font-size="14" font-weight="500" letter-spacing="0.1" textLength="${tw}" lengthAdjust="spacingAndGlyphs">${label}</text>
</svg>
`;
  fs.writeFileSync(path.join(__dirname, file + '.svg'), svg);
}
console.log('wrote ' + BUTTONS.length + ' buttons');
