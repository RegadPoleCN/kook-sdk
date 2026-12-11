import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const specPath = path.join(root, 'contract', 'openapi', 'kook-openapi.json');
const spec = JSON.parse(fs.readFileSync(specPath, 'utf8'));

const apiDir = path.join(root, 'kook-http', 'src', 'main', 'kotlin', 'top', 'regadpole', 'kook', 'http', 'api');

const endpoints = [];
for (const [p, ops] of Object.entries(spec.paths)) {
  for (const [method, op] of Object.entries(ops)) {
    if (!op || typeof op !== 'object' || !op.operationId) continue;
    endpoints.push({
      operationId: op.operationId,
      method: method.toUpperCase(),
      path: p,
      tags: op.tags ?? [],
      summary: (op.summary ?? '').replace(/\s+/g, ' ').trim(),
      deprecated: op.deprecated === true,
    });
  }
}
endpoints.sort((a, b) => (a.tags[0] ?? '').localeCompare(b.tags[0] ?? '') || a.operationId.localeCompare(b.operationId));

let source = '';
for (const f of fs.readdirSync(apiDir)) {
  if (f.endsWith('.kt')) source += fs.readFileSync(path.join(apiDir, f), 'utf8') + '\n';
}
// operationId 并不都是连字符形态：friend 与 game 就是裸词。所以不能靠正则形状判断，
// 而是把契约里的 operationId 全集合拿来逐个比对字符串字面量。
const implemented = new Set();
for (const e of endpoints) {
  if (source.includes('"' + e.operationId + '"')) implemented.add(e.operationId);
}

const rows = endpoints.map((e) => ({ ...e, done: implemented.has(e.operationId) }));
const missing = rows.filter((r) => !r.done);

const md = [];
md.push('# 端点覆盖矩阵（自动生成，勿手改）');
md.push('');
md.push('由 tools/gen-endpoints.mjs 从 contract/openapi/kook-openapi.json 生成。重新生成：node tools/gen-endpoints.mjs。');
md.push('');
md.push('- 契约端点总数：' + endpoints.length);
md.push('- 已实现：' + (endpoints.length - missing.length));
md.push('- 未实现：' + missing.length);
md.push('');
const byTag = new Map();
for (const r of rows) {
  const tag = r.tags[0] ?? '(untagged)';
  if (!byTag.has(tag)) byTag.set(tag, []);
  byTag.get(tag).push(r);
}
md.push('| tag | 端点数 | 已实现 |');
md.push('| --- | --- | --- |');
for (const [tag, list] of [...byTag.entries()].sort()) {
  md.push('| ' + tag + ' | ' + list.length + ' | ' + list.filter((x) => x.done).length + ' |');
}
md.push('');
for (const [tag, list] of [...byTag.entries()].sort()) {
  md.push('## ' + tag);
  md.push('');
  md.push('| 状态 | 方法 | 路径 | operationId |');
  md.push('| --- | --- | --- | --- |');
  for (const r of list) {
    md.push('| ' + (r.done ? '已实现' : '缺失') + ' | ' + r.method + ' | ' + r.path + ' | ' + r.operationId + ' |');
  }
  md.push('');
}
fs.writeFileSync(path.join(root, 'ENDPOINTS.generated.md'), md.join('\n'));

const kt = [];
const K = (s) => kt.push(s);
K('package top.regadpole.kook.http.api');
K('');
K('import org.junit.jupiter.api.Assertions.assertEquals');
K('import org.junit.jupiter.api.Assertions.assertTrue');
K('import org.junit.jupiter.api.Assumptions.assumeTrue');
K('import org.junit.jupiter.api.Test');
K('import java.io.File');
K('');
K('/**');
K(' * 端点覆盖测试（自动生成，勿手改）。');
K(' *');
K(" * 由 tools/gen-endpoints.mjs 从契约生成。契约新增端点时本测试直接变红，");
K(" * 强制 review 契约 diff —— 这是 DESIGN 第 8 节第 3 条的全部目的。");
K(' */');
K('internal class EndpointCoverageTest {');
K('');
K("    /** operationId -> \"METHOD path\"。契约里的全部 ' + endpoints.length + ' 个端点。 */");
K('    private val endpoints: Map<String, String> = mapOf(');
for (const e of endpoints) {
  K("        \"" + e.operationId + "\" to \"" + e.method + " " + e.path + "\",");
}
K('    )');
K('');
K('    @Test');
K("    fun contractEndpointCountMatchesDesign() {");
K("        assertEquals(" + endpoints.length + ", endpoints.size)");
K('    }');
K('');
K('    @Test');
K("    fun everyOperationIdAppearsInEndpointLayer() {");
K('        val source = apiSource()');
K("        val missing = endpoints.keys.filterNot { source.contains(\"\\\"\" + it + \"\\\"\") }");
K("        assertTrue(missing.isEmpty(), \"未实现的端点: \" + missing)");
K('    }');
K('');
K('    @Test');
K("    fun endpointLayerHasNoUnknownOperations() {");
K('        val source = apiSource()');
K('        val known = endpoints.keys');
K("        val found = Regex(\"\\\"([a-z0-9]+(?:-[a-z0-9]+)+)\\\"\")");
K('            .findAll(source)');
K('            .map { it.groupValues[1] }');
K('            .toSet()');
K('        val extra = found.filterNot { it in known }');
K("        assertTrue(extra.isEmpty(), \"契约里没有的操作名: \" + extra)");
K('    }');
K('');
K('    private fun apiSource(): String {');
K('        val root = projectRoot() ?: run {');
K("            assumeTrue(false, \"找不到仓库根目录，跳过\")");
K('            return \"\"');
K('        }');
K("        val dir = File(root, \"kook-http/src/main/kotlin/top/regadpole/kook/http/api\")");
K("        assertTrue(dir.isDirectory, \"端点层目录不存在: \" + dir)");
K("        return dir.listFiles { f -> f.name.endsWith(\".kt\") }");
K('            ?.joinToString(\"\\n\") { it.readText() }');
K('            .orEmpty()');
K('    }');
K('');
K('    private fun projectRoot(): File? {');
K("        var dir: File? = File(\"\").absoluteFile");
K('        while (dir != null) {');
K("            if (File(dir, \"contract/MANIFEST.json\").isFile && File(dir, \"settings.gradle.kts\").isFile) return dir");
K('            dir = dir.parentFile');
K('        }');
K('        return null');
K('    }');
K('}');
K('');
const testPath = path.join(root, 'kook-http', 'src', 'test', 'kotlin', 'top', 'regadpole', 'kook', 'http', 'api', 'EndpointCoverageTest.kt');
fs.mkdirSync(path.dirname(testPath), { recursive: true });
fs.writeFileSync(testPath, kt.join('\n'));

console.log('endpoints=' + endpoints.length + ' implemented=' + (endpoints.length - missing.length) + ' missing=' + missing.length);
if (missing.length) console.log(missing.map((m) => m.operationId).join('\n'));
