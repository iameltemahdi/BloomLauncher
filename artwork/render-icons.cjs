// Optional design-time step. The generated Android resources are checked in.
// Run with Node and sharp 0.35.6. Gradle does not need Node or any SVG library.
const fs = require('node:fs');
const path = require('node:path');
const sharp = require('sharp');
const res = path.join(__dirname, '../app/src/main/res');
const svg = name => fs.readFileSync(path.join(__dirname, 'lotus', name + '.svg'), 'utf8');
const png = async (input, file) => {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  await input.png({ compressionLevel: 9 }).toFile(file);
};

async function render() {
  const app = Buffer.from(svg('lotus-color'));
  // API 25 round icons use the same artwork with a circular background.
  const round = Buffer.from(svg('lotus-color').replace('rx="112"', 'rx="256"'));
  for (const [density, pixels] of Object.entries({ mdpi: 48, hdpi: 72, xhdpi: 96, xxhdpi: 144, xxxhdpi: 192 })) {
    const dir = path.join(res, 'mipmap-' + density);
    await png(sharp(app).resize(pixels), path.join(dir, 'ic_launcher.png'));
    await png(sharp(round).resize(pixels), path.join(dir, 'ic_launcher_round.png'));
  }
  await png(sharp(app).resize(512), path.join(__dirname, '../docs/icon.png'));

  const lotus = svg('lotus-color-symbol');
  const drawables = path.join(res, 'drawable-xxxhdpi');
  await png(sharp(Buffer.from(lotus)).resize(432), path.join(drawables, 'ic_bloom.png'));

  // Android themes every opaque pixel. Turn the dark contour into transparent gaps
  // between petals so the same mark works in both light and dark focus states.
  const symbol = sharp(Buffer.from(svg('lotus-black-white-symbol'))).resize(432).ensureAlpha();
  const { data, info } = await symbol.raw().toBuffer({ resolveWithObject: true });
  for (let i = 0; i < data.length; i += 4) {
    data[i + 3] = Math.round(data[i + 3] * data[i] / 255);
    data[i] = data[i + 1] = data[i + 2] = 255;
  }
  await png(sharp(data, { raw: info }), path.join(drawables, 'ic_bloom_mono.png'));

  // Preserve the original Bloom lettering. Inline the supplied paths so banner
  // rendering never depends on installed fonts or external image references.
  const mark = lotus.slice(lotus.indexOf('<defs>'), lotus.indexOf('</svg>'));
  const banner = fs.readFileSync(path.join(__dirname, 'banner.svg'), 'utf8')
    .replace('<image href="lotus/lotus-color-symbol.svg" width="512" height="512"/>', mark);
  await png(sharp(Buffer.from(banner)), path.join(drawables, 'tv_banner.png'));
}

render().catch(error => { console.error(error); process.exitCode = 1; });
