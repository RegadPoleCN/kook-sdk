
import fs from 'node:fs';
import path from 'node:path';

const ROOT = process.cwd();
const API_DIR = path.join(ROOT, 'kook-http/src/main/kotlin/top/regadpole/kook/http/api');
const OUT_API = path.join(ROOT, 'kook-java/src/main/java/top/regadpole/kook/java/api');
const OUT_REQ = path.join(ROOT, 'kook-java/src/main/java/top/regadpole/kook/java/request');

function readAll(dir) {
  return fs.readdirSync(dir).filter(f => f.endsWith('.kt')).map(f => ({
    file: f, src: fs.readFileSync(path.join(dir, f), 'utf8')
  }));
}

function matchParen(s, openIdx) {
  let depth = 0;
  for (let i = openIdx; i < s.length; i++) {
    const c = s[i];
    if (c === '(' || c === '[' || c === '<') depth++;
    else if (c === ')' || c === ']' || c === '>') {
      depth--;
      if (depth === 0) return i;
    }
  }
  return -1;
}

function splitTopLevel(s) {
  const out = [];
  let depth = 0, cur = '';
  for (let i = 0; i < s.length; i++) {
    const c = s[i];
    if (c === '(' || c === '[' || c === '<') depth++;
    else if (c === ')' || c === ']' || c === '>') depth--;
    if (c === ',' && depth === 0) { out.push(cur); cur = ''; continue; }
    cur += c;
  }
  if (cur.trim()) out.push(cur);
  return out;
}

function stripAnnotations(s) {
  let t = s.replace(/@SerialName\("[^"]*"\)/g, '')
           .replace(/@Serializable\(with\s*=\s*[^)]*\)/g, '')
           .replace(/@Serializable/g, '');
  t = t.replace(/\b(public|internal|private|protected|override|final|open)\b/g, ' ');
  t = t.replace(/\b(val|var)\b/g, ' ');
  return t.replace(/\s+/g, ' ').trim();
}

function parseParams(text) {
  if (!text.trim()) return [];
  return splitTopLevel(text).map(raw => {
    const t = stripAnnotations(raw).replace(/\s+/g, ' ').trim();
    if (!t) return null;
    const eq = t.indexOf('=');
    const decl = eq >= 0 ? t.slice(0, eq).trim() : t;
    const def = eq >= 0 ? t.slice(eq + 1).trim() : null;
    const colon = decl.indexOf(':');
    const name = decl.slice(0, colon).trim();
    const type = decl.slice(colon + 1).trim();
    return { name, type, optional: eq >= 0, default: def };
  }).filter(Boolean);
}

const PRIM = { 'Int': 'int', 'Long': 'long', 'Boolean': 'boolean', 'Double': 'double', 'Float': 'float' };
const BOX = { 'Int': 'Integer', 'Long': 'Long', 'Boolean': 'Boolean', 'Double': 'Double', 'Float': 'Float' };

function mapType(kt, optional) {
  let t = kt.trim();
  const nullable = t.endsWith('?');
  if (nullable) t = t.slice(0, -1).trim();
  if (t === 'String') return 'String';
  if (t === 'ByteArray') return 'byte[]';
  if (t === 'JsonElement') return 'kotlinx.serialization.json.JsonElement';
  if (PRIM[t]) return (optional || nullable) ? BOX[t] : PRIM[t];
  if (t.startsWith('List<')) return 'java.util.List<' + mapType(t.slice(5, -1).trim(), true) + '>';
  if (t.startsWith('KookPage<')) return 'KookPage<' + mapType(t.slice(9, -1).trim(), true) + '>';
  return t;
}

const apiFiles = readAll(API_DIR);
const apis = [];
const dataClasses = new Map();

for (const { src } of apiFiles) {
  const cm = src.match(/public class (\w+) internal constructor/);
  if (cm) {
    const cls = { name: cm[1], methods: [] };
    const re = /public suspend fun (\w+)\(/g;
    let m;
    while ((m = re.exec(src)) !== null) {
      const openIdx = src.indexOf('(', m.index + 'public suspend fun '.length);
      const closeIdx = matchParen(src, openIdx);
      const params = parseParams(src.slice(openIdx + 1, closeIdx));
      const rest = src.slice(closeIdx + 1);
      let ret = 'Unit';
      const rm = rest.match(/^\s*:\s*([^={]+)/);
      if (rm) ret = rm[1].trim();
      cls.methods.push({ name: m[1], params, ret });
    }
    apis.push(cls);
  }
  const dre = /public data class (\w+)\(/g;
  let dm;
  while ((dm = dre.exec(src)) !== null) {
    const openIdx = src.indexOf('(', dm.index + 'public data class '.length);
    const closeIdx = matchParen(src, openIdx);
    dataClasses.set(dm[1], parseParams(src.slice(openIdx + 1, closeIdx)));
  }
}

const requestTypes = new Set();
for (const a of apis) for (const m of a.methods) for (const p of m.params) {
  const base = p.type.replace(/\?$/, '');
  if (dataClasses.has(base)) requestTypes.add(base);
}

fs.mkdirSync(OUT_REQ, { recursive: true });
fs.mkdirSync(OUT_API, { recursive: true });

const builderNames = [];
for (const name of [...requestTypes].sort()) {
  const params = dataClasses.get(name);
  // ListQuery 保留 Query 后缀，其余统一叫 Request：KookChannelListQuery / KookMessageCreateRequest。
  const cls = 'Kook' + name;
  const L = [];
  L.push('// SPDX-License-Identifier: AGPL-3.0-or-later');
  L.push('');
  L.push('package top.regadpole.kook.java.request;');
  L.push('');
  L.push('import top.regadpole.kook.http.api.' + name + ';');
  L.push('');
  L.push('/**');
  L.push(' * ' + name + ' 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。');
  L.push(' */');
  L.push('public final class ' + cls + ' {');
  L.push('');
  for (const p of params) L.push('    private ' + mapType(p.type, p.optional) + ' ' + p.name + ';');
  L.push('');
  L.push('    public ' + cls + '() {');
  L.push('    }');
  L.push('');
  for (const p of params) {
    const jt = mapType(p.type, p.optional);
    L.push('    public ' + cls + ' ' + p.name + '(' + jt + ' value) {');
    L.push('        this.' + p.name + ' = value;');
    L.push('        return this;');
    L.push('    }');
    L.push('');
  }
  L.push('    public ' + name + ' build() {');
  L.push('        return new ' + name + '(' + params.map(p => 'this.' + p.name).join(', ') + ');');
  L.push('    }');
  L.push('}');
  fs.writeFileSync(path.join(OUT_REQ, cls + '.java'), L.join('\n') + '\n');
  builderNames.push(cls + ' -> ' + name);
}

const modelDir = path.join(ROOT, 'kook-core/src/main/kotlin/top/regadpole/kook/model');
const modelNames = new Set();
for (const f of fs.readdirSync(modelDir)) {
  const s = fs.readFileSync(path.join(modelDir, f), 'utf8');
  for (const x of s.matchAll(/(?:class|interface|value class) (\w+)/g)) modelNames.add(x[1]);
}

let totalMethods = 0;
for (const api of apis) {
  const pkg = 'top.regadpole.kook.http.api.' + api.name;
  const imports = new Set();
  const need = (t) => {
    let base = t.replace(/\?$/, '').trim();
    if (base.startsWith('List<')) base = base.slice(5, -1).trim();
    if (base.startsWith('KookPage<')) {
      imports.add('top.regadpole.kook.model.KookPage');
      base = base.slice(9, -1).trim();
    }
    if (modelNames.has(base)) { imports.add('top.regadpole.kook.model.' + base); return; }
    if (dataClasses.has(base)) { imports.add('top.regadpole.kook.http.api.' + base); return; }
    if (base === 'JsonElement') imports.add('kotlinx.serialization.json.JsonElement');
  };
  for (const m of api.methods) {
    for (const p of m.params) need(p.type);
    need(m.ret);
  }
  const L = [];
  L.push('// SPDX-License-Identifier: AGPL-3.0-or-later');
  L.push('');
  L.push('package top.regadpole.kook.java.api;');
  L.push('');
  L.push('import top.regadpole.kook.java.Bridge;');
  for (const imp of [...imports].sort()) L.push('import ' + imp + ';');
  L.push('');
  L.push('/**');
  L.push(' * ' + api.name + ' 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。');
  L.push(' */');
  L.push('public final class ' + api.name + ' {');
  L.push('');
  L.push('    private final ' + pkg + ' delegate;');
  L.push('');
  L.push('    public ' + api.name + '(' + pkg + ' delegate) {');
  L.push('        this.delegate = delegate;');
  L.push('    }');
  L.push('');
  L.push('    public ' + pkg + ' delegate() {');
  L.push('        return delegate;');
  L.push('    }');
  L.push('');
  for (const m of api.methods) {
    totalMethods++;
    const rt = m.ret.trim();
    const voidRet = rt === 'Unit';
    const jret = voidRet ? 'void' : mapType(rt, false);
    const jparams = m.params.map(p => mapType(p.type, p.optional) + ' ' + p.name).join(', ');
    L.push('    public ' + jret + ' ' + m.name + '(' + jparams + ') {');
    const call = 'delegate.' + m.name + '(' + m.params.map(p => p.name).concat(['cont']).join(', ') + ')';
    if (voidRet) {
      L.push('        Bridge.blocking(cont -> {');
      L.push('            ' + call + ';');
      L.push('            return kotlin.Unit.INSTANCE;');
      L.push('        });');
    } else {
      L.push('        return Bridge.blocking(cont -> ' + call + ');');
    }
    L.push('    }');
    L.push('');
  }
  L.push('}');
  fs.writeFileSync(path.join(OUT_API, api.name + '.java'), L.join('\n') + '\n');
}

console.log('apis=' + apis.length + ' methods=' + totalMethods);
console.log('builders=' + builderNames.length);
console.log('apiNames=' + apis.map(a => a.name).sort().join(','));
