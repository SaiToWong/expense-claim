import { readdir, readFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const dist = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../frontend/dist');
const banned = ['localhost:8080', '127.0.0.1:8080', 'localhost:5173', 'loca.lt'];

async function walk(dir) {
  const entries = await readdir(dir, { withFileTypes: true });
  const files = [];
  for (const entry of entries) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      files.push(...await walk(full));
    } else {
      files.push(full);
    }
  }
  return files;
}

let files;
try {
  files = await walk(dist);
} catch (error) {
  console.error(`Same-origin check failed: cannot read ${dist}`);
  console.error(error instanceof Error ? error.message : error);
  process.exit(1);
}

let failed = false;
if (!files.some((file) => file.endsWith(`${path.sep}index.html`) || file.endsWith('/index.html'))) {
  console.error('Same-origin check failed: frontend/dist/index.html is missing');
  failed = true;
}

for (const file of files) {
  const text = await readFile(file);
  const haystack = text.toString('utf8');
  for (const token of banned) {
    if (haystack.includes(token)) {
      console.error(`Same-origin check failed: ${file} contains ${token}`);
      failed = true;
    }
  }
}

if (failed) {
  process.exit(1);
}

console.log('Same-origin check passed: built UI does not call localhost:8080.');
