// Live M3-style status badges for the README: /api/badge?type=build|release|license|android|material|stars
// No auth token: responses are CDN-cached so GitHub's unauthenticated rate limit is not a concern.
const REPO = 'wized2/Fern';
const GH = 'https://api.github.com';
const FONT = "Roboto,'Segoe UI',Helvetica,Arial,sans-serif";
const T = require('./_theme.json');
const C = {
  label: [T.label.bg, T.label.fg],
  ok: [T.tonal.bg, T.tonal.fg],
  warn: [T.warn.bg, T.warn.fg],
  bad: [T.bad.bg, T.bad.fg],
  unk: [T.unknown.bg, T.unknown.fg],
};
const esc = (s) =>
  String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const tw = (s) => Math.round(String(s).length * 6);

function svg(label, value, tone, dot) {
  const H = 20, P = 8;
  const [vbg, vfg] = tone;
  const [lbg, lfg] = C.label;
  const lw = tw(label) + P * 2;
  const dw = dot ? 12 : 0;
  const vw = tw(value) + P * 2 + dw;
  const W = lw + vw;
  const l = esc(label), v = esc(value);
  return (
    '<svg xmlns="http://www.w3.org/2000/svg" width="' + W + '" height="' + H + '" viewBox="0 0 ' + W + ' ' + H +
    '" role="img" aria-label="' + l + ': ' + v + '"><title>' + l + ': ' + v + '</title>' +
    '<clipPath id="r"><rect width="' + W + '" height="' + H + '" rx="10"/></clipPath>' +
    '<g clip-path="url(#r)"><rect width="' + lw + '" height="' + H + '" fill="' + lbg + '"/>' +
    '<rect x="' + lw + '" width="' + vw + '" height="' + H + '" fill="' + vbg + '"/></g>' +
    (dot ? '<circle cx="' + (lw + P + 3) + '" cy="10" r="3" fill="' + vfg + '"/>' : '') +
    '<g font-family="' + FONT + '" font-size="11" font-weight="500">' +
    '<text x="' + P + '" y="14" fill="' + lfg + '" textLength="' + tw(label) + '" lengthAdjust="spacingAndGlyphs">' + l + '</text>' +
    '<text x="' + (lw + P + dw) + '" y="14" fill="' + vfg + '" textLength="' + tw(value) + '" lengthAdjust="spacingAndGlyphs">' + v + '</text></g></svg>'
  );
}

async function gh(path) {
  const r = await fetch(GH + path, {
    headers: { 'User-Agent': 'fern-badges', Accept: 'application/vnd.github+json' },
  });
  if (!r.ok) throw new Error('github ' + r.status);
  return r.json();
}

module.exports = async (req, res) => {
  const type = String((req.query && req.query.type) || '');
  let out;
  let ok = true;
  try {
    if (type === 'build') {
      const d = await gh('/repos/' + REPO + '/actions/workflows/build.yml/runs?branch=main&per_page=1');
      const run = d.workflow_runs && d.workflow_runs[0];
      if (!run) out = svg('build', 'no runs', C.unk);
      else if (run.status !== 'completed') out = svg('build', 'running', C.warn, true);
      else if (run.conclusion === 'success') out = svg('build', 'passing', C.ok, true);
      else if (run.conclusion === 'cancelled') out = svg('build', 'cancelled', C.unk, true);
      else out = svg('build', 'failing', C.bad, true);
    } else if (type === 'release') {
      const d = await gh('/repos/' + REPO + '/releases/latest');
      out = svg('release', d.tag_name, C.ok);
    } else if (type === 'stars') {
      const d = await gh('/repos/' + REPO);
      const n = d.stargazers_count;
      out = svg('stars', n >= 1000 ? (n / 1000).toFixed(1).replace(/\.0$/, '') + 'k' : String(n), C.ok);
    } else if (type === 'license') {
      out = svg('license', 'MIT', C.ok);
    } else if (type === 'android') {
      out = svg('Android', '8.0+', C.ok);
    } else if (type === 'material') {
      out = svg('Material You', '3', C.ok);
    } else {
      res.status(400).send('unknown type');
      return;
    }
  } catch (e) {
    ok = false;
    out = svg(type, 'n/a', C.unk);
  }
  res.setHeader('Content-Type', 'image/svg+xml; charset=utf-8');
  res.setHeader(
    'Cache-Control',
    ok ? 'public, max-age=300, s-maxage=600, stale-while-revalidate=3600' : 'public, max-age=60, s-maxage=60'
  );
  res.status(200).send(out);
};
