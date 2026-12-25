#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const docsDir = path.join(root, 'docs');
const files = [
  'README.md',
  ...fs.readdirSync(docsDir).filter((f) => f.endsWith('.md')).sort().map((f) => path.join('docs', f)),
];

const missing = [];
const badAnchors = [];
let links = 0;

for (const file of files) {
  const text = fs.readFileSync(path.join(root, file), 'utf8');
  for (const match of text.matchAll(/\[[^\]]*\]\(([^)]+)\)/g)) {
    const url = match[1].trim();
    if (/^(https?:|mailto:|#)/.test(url)) continue;
    links += 1;
    const [targetPath, anchor] = url.split('#');
    if (!targetPath) continue;
    const target = path.normalize(path.join(path.dirname(file), targetPath));
    if (!fs.existsSync(path.join(root, target))) {
      missing.push({ file, url, target });
      continue;
    }
    if (anchor && target.endsWith('.md')) {
      const content = fs.readFileSync(path.join(root, target), 'utf8');
      const headings = new Set();
      for (const heading of content.matchAll(/^#+\s+(.*)$/gm)) {
        const slug = heading[1].trim().toLowerCase().replace(/[^\p{L}\p{N} _-]/gu, '').replace(/ /g, '-');
        headings.add(slug);
      }
      if (!headings.has(anchor.toLowerCase())) badAnchors.push({ file, url, anchor });
    }
  }
}

if (missing.length !== 0 || badAnchors.length !== 0) {
  console.error(`Documentation link check failed: ${missing.length} missing, ${badAnchors.length} broken anchors.`);
  for (const item of missing) console.error(`  ${item.file}: ${item.url} -> missing ${item.target}`);
  for (const item of badAnchors) console.error(`  ${item.file}: ${item.url} -> missing anchor #${item.anchor}`);
  process.exitCode = 1;
} else {
  console.log(`Documentation link check passed: ${files.length} files, ${links} relative links, 0 missing, 0 broken anchors.`);
}
