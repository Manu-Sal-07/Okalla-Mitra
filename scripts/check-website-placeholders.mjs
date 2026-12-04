// Blocks `firebase deploy --only hosting` while legal pages still contain placeholders.
import { readdirSync, readFileSync } from 'node:fs';
const dir = new URL('../website/', import.meta.url);
const bad = readdirSync(dir).filter((f) => f.endsWith('.html'))
  .filter((f) => /__[A-Z_]+__/.test(readFileSync(new URL(f, dir), 'utf8')));
if (bad.length) {
  console.error(`Fill in placeholders (__CONTACT_EMAIL__, __OPERATOR_NAME__) in: ${bad.join(', ')}`);
  process.exit(1);
}
console.log('website: no placeholders left');
