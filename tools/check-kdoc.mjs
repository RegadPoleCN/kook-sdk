#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const siteDir = path.join(root, 'build', 'kdoc-site');
const modules = ['kook-core', 'kook-http', 'kook-gateway', 'kook-webhook', 'kook-framework'];
const sourceLinkPrefix = 'https://github.com/RegadPoleCN/kook-sdk/';

const errors = [];
let htmlFiles = 0;
let relativeLinks = 0;
let sourceLinks = 0;

if (!fs.existsSync(path.join(siteDir, 'index.html'))) {
  console.error('KDoc site check failed: build/kdoc-site/index.html not found. Run "./gradlew kdocSite" first.');
  process.exitCode = 1;
} else {
  const rootIndex = fs.readFileSync(path.join(siteDir, 'index.html'), 'utf8');
  for (const moduleName of modules) {
    const moduleIndex = path.join(siteDir, moduleName, 'index.html');
    if (!fs.existsSync(moduleIndex)) {
      errors.push(`missing module page: ${moduleName}/index.html`);
      continue;
    }
    if (!rootIndex.includes(`href="${moduleName}/index.html"`)) {
      errors.push(`root index.html does not link to ${moduleName}/index.html`);
    }
  }

  const checkHtml = (file) => {
    htmlFiles += 1;
    const rel = path.relative(siteDir, file).split(path.sep).join('/');
    const text = fs.readFileSync(file, 'utf8');
    if (/file:\/\//i.test(text)) errors.push(`${rel}: contains file:// URL`);
    if (/(?:href|src)="[A-Za-z]:[\\/]/.test(text) || /(?:href|src)="\\/.test(text)) {
      errors.push(`${rel}: contains absolute local path`);
    }
    for (const match of text.matchAll(/(?:href|src)="([^"]+)"/g)) {
      const url = match[1].trim();
      if (!url || /^(https?:|mailto:|#|data:|javascript:)/.test(url)) {
        if (url.startsWith(sourceLinkPrefix)) sourceLinks += 1;
        continue;
      }
      relativeLinks += 1;
      const clean = url.split('#')[0].split('?')[0];
      if (!clean) continue;
      if (clean.startsWith('/')) {
        errors.push(`${rel}: root-relative link ${url}`);
        continue;
      }
      const target = path.resolve(path.dirname(file), decodeURIComponent(clean));
      if (!target.startsWith(siteDir + path.sep) && target !== siteDir) {
        errors.push(`${rel}: link escapes site ${url}`);
        continue;
      }
      if (!fs.existsSync(target)) errors.push(`${rel}: missing target ${url}`);
    }
  };

  const walk = (dir) => {
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      const full = path.join(dir, entry.name);
      if (entry.isDirectory()) walk(full);
      else if (entry.name.endsWith('.html')) checkHtml(full);
    }
  };
  walk(siteDir);
  if (sourceLinks === 0) errors.push('no GitHub source links found in generated HTML');
}

if (errors.length !== 0) {
  console.error(`KDoc site check failed: ${errors.length} problem(s).`);
  for (const item of errors.slice(0, 50)) console.error(`  ${item}`);
  if (errors.length > 50) console.error(`  ... and ${errors.length - 50} more`);
  process.exitCode = 1;
} else {
  console.log(`KDoc site check passed: ${modules.length} modules, ${htmlFiles} HTML files, ${relativeLinks} relative links, ${sourceLinks} GitHub source links, 0 broken.`);
}
