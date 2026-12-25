import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const specPath = path.join(root, 'contract', 'openapi', 'kook-openapi.json');
const spec = JSON.parse(fs.readFileSync(specPath, 'utf8'));

const apiDir = path.join(root, 'kook-http', 'src', 'main', 'kotlin', 'top', 'regadpole', 'kook', 'http', 'api');
const testDir = path.join(root, 'kook-http', 'src', 'test', 'kotlin', 'top', 'regadpole', 'kook', 'http', 'api');

const tagToApiFile = {
  asset: 'AssetApi.kt',
  badge: 'BadgeApi.kt',
  blacklist: 'BlacklistApi.kt',
  channel: 'ChannelApi.kt',
  'channel-user': 'ChannelUserApi.kt',
  'direct-message': 'DirectMessageApi.kt',
  friend: 'FriendApi.kt',
  game: 'GameApi.kt',
  gateway: 'GatewayApi.kt',
  guild: 'GuildApi.kt',
  'guild-emoji': 'GuildEmojiApi.kt',
  'guild-role': 'GuildRoleApi.kt',
  intimacy: 'IntimacyApi.kt',
  invite: 'InviteApi.kt',
  message: 'MessageApi.kt',
  oauth: 'OAuthApi.kt',
  template: 'TemplateApi.kt',
  thread: 'ThreadApi.kt',
  user: 'UserApi.kt',
  'user-chat': 'UserChatApi.kt',
  voice: 'VoiceApi.kt',
};

function fail(message) {
  console.error(message);
  process.exit(1);
}

const endpoints = [];
for (const [p, ops] of Object.entries(spec.paths)) {
  for (const [method, op] of Object.entries(ops)) {
    if (!op || typeof op !== 'object' || !op.operationId) continue;
    const address = op['x-address'];
    if (typeof address !== 'string' || !address.startsWith('/')) {
      fail('operation ' + op.operationId + ' 缺少合法 x-address');
    }
    const tag = (op.tags && op.tags[0]) || '(untagged)';
    if (!tagToApiFile[tag]) fail('tag 未映射到 API 文件: ' + tag + ' (' + op.operationId + ')');
    endpoints.push({
      operationId: op.operationId,
      method: method.toUpperCase(),
      path: p,
      address,
      expectedPath: address.startsWith('/api/v3') ? address.slice('/api/v3'.length) : address,
      tag,
      summary: (op.summary || '').replace(/\s+/g, ' ').trim(),
      deprecated: op.deprecated === true,
    });
  }
}
endpoints.sort((a, b) => (a.tag).localeCompare(b.tag) || a.operationId.localeCompare(b.operationId));

function toCamelCase(value) {
  return value.split('-').map((part, index) => index === 0 ? part : part.charAt(0).toUpperCase() + part.slice(1)).join('');
}

function kotlinString(value) {
  return '"' + String(value).replace(/\\/g, '\\\\').replace(/"/g, '\\"') + '"';
}

function buildSkeleton(tag, list) {
  const className = tagToApiFile[tag].replace(/\.kt$/, '');
  const lines = [];
  lines.push('// SPDX-License-Identifier: AGPL-3.0-or-later');
  lines.push('');
  lines.push('package top.regadpole.kook.http.api');
  lines.push('');
  lines.push('/** ' + tag + '：由 tools/gen-endpoints.mjs 生成的骨架，待补全实现。 */');
  lines.push('public class ' + className + ' internal constructor() {');
  for (const e of list) {
    lines.push('');
    lines.push('    /** ' + e.method + ' ' + e.address + ' */');
    lines.push('    public suspend fun ' + toCamelCase(e.operationId) + '(): Unit {');
    lines.push('        TODO("未实现：' + e.operationId + '")');
    lines.push('    }');
  }
  lines.push('}');
  lines.push('');
  return lines.join('\n');
}

fs.mkdirSync(apiDir, { recursive: true });
let createdSkeletons = 0;
for (const [tag, fileName] of Object.entries(tagToApiFile)) {
  const fullPath = path.join(apiDir, fileName);
  if (fs.existsSync(fullPath)) continue;
  fs.writeFileSync(fullPath, buildSkeleton(tag, endpoints.filter((e) => e.tag === tag)), 'utf8');
  createdSkeletons++;
}

const sourceByTag = new Map();
for (const [tag, fileName] of Object.entries(tagToApiFile)) {
  const fullPath = path.join(apiDir, fileName);
  sourceByTag.set(tag, fs.existsSync(fullPath) ? fs.readFileSync(fullPath, 'utf8') : '');
}

const rows = endpoints.map((e) => {
  const source = sourceByTag.get(e.tag) || '';
  const todo = 'TODO("未实现：' + e.operationId + '")';
  const done = source.includes('"' + e.operationId + '"') &&
    source.includes('"' + e.expectedPath + '"') &&
    !source.includes(todo);
  return { ...e, done };
});
const missing = rows.filter((r) => !r.done);

const md = [];
md.push('# 端点覆盖矩阵（自动生成，勿手改）');
md.push('');
md.push('由 tools/gen-endpoints.mjs 从 contract/openapi/kook-openapi.json 生成。重新生成：node tools/gen-endpoints.mjs。');
md.push('');
md.push('- 契约端点总数：' + endpoints.length);
md.push('- 已实现：' + (endpoints.length - missing.length));
md.push('- 未实现：' + missing.length);
md.push('- 生成骨架：' + createdSkeletons);
md.push('');
md.push('| 状态 | 方法 | 路径 | operationId | tag | 摘要 |');
md.push('| --- | --- | --- | --- | --- | --- |');
const cell = (v) => String(v == null ? '' : v).replace(/\|/g, '\\|').replace(/\r?\n/g, ' ');
for (const r of rows) {
  md.push('| ' + (r.done ? 'OK' : 'MISSING') + ' | ' + r.method + ' | ' + cell(r.address) + ' | ' + cell(r.operationId) + ' | ' + cell(r.tag) + ' | ' + cell(r.summary) + ' |');
}
md.push('');
md.push('endpoints=' + endpoints.length + ' implemented=' + (endpoints.length - missing.length) + ' missing=' + missing.length + ' createdSkeletons=' + createdSkeletons);
md.push('');
fs.writeFileSync(path.join(root, 'ENDPOINTS.generated.md'), md.join('\n'), 'utf8');

function generatedEndpointCoverageTest() {
  const lines = [];
  lines.push('// SPDX-License-Identifier: AGPL-3.0-or-later');
  lines.push('');
  lines.push('package top.regadpole.kook.http.api');
  lines.push('');
  lines.push('import org.junit.jupiter.api.Assertions.assertEquals');
  lines.push('import org.junit.jupiter.api.Assertions.assertTrue');
  lines.push('import org.junit.jupiter.api.Test');
  lines.push('import java.io.File');
  lines.push('');
  lines.push('/**');
  lines.push(' * 端点覆盖测试（自动生成，勿手改）。');
  lines.push(' *');
  lines.push(' * 由 tools/gen-endpoints.mjs 从契约生成。契约新增端点时本测试直接变红，');
  lines.push(' * 强制 review 契约 diff —— 契约变更必须先过人工确认，不能被生成器静默吸收。');
  lines.push(' */');
  lines.push('internal class EndpointCoverageTest {');
  lines.push('');
  lines.push('    /** operationId -> "METHOD expectedPath"（expectedPath 为去掉 /api/v3 前缀的 x-address）。 */');
  lines.push('    private val endpoints: Map<String, String> = mapOf(');
  for (const r of rows) lines.push('        ' + kotlinString(r.operationId) + ' to ' + kotlinString(r.method + ' ' + r.expectedPath) + ',');
  lines.push('    )');
  lines.push('');
  lines.push('    /** tag -> API 文件名。 */');
  lines.push('    private val tagToApiFile: Map<String, String> = mapOf(');
  const tags = [...new Set(endpoints.map((e) => e.tag))].sort();
  for (const tag of tags) lines.push('        ' + kotlinString(tag) + ' to ' + kotlinString(tagToApiFile[tag]) + ',');
  lines.push('    )');
  lines.push('');
  lines.push('    /** operationId -> tag。 */');
  lines.push('    private val operationTags: Map<String, String> = mapOf(');
  for (const r of rows) lines.push('        ' + kotlinString(r.operationId) + ' to ' + kotlinString(r.tag) + ',');
  lines.push('    )');
  lines.push('');
  lines.push('    @Test');
  lines.push('    fun contractEndpointCountMatchesDesign() {');
  lines.push('        assertEquals(' + endpoints.length + ', endpoints.size)');
  lines.push('    }');
  lines.push('');
  lines.push('    @Test');
  lines.push('    fun everyOperationIdAppearsInEndpointLayer() {');
  lines.push('        val missing = endpoints.entries.filterNot { (id, signature) ->');
  lines.push('            val file = apiFile(id) ?: return@filterNot true');
  lines.push('            val source = file.readText()');
  lines.push('            val path = signature.substringAfter(\' \')');
  lines.push('            source.contains(quoted(id)) &&');
  lines.push('                source.contains(quoted(path)) &&');
  lines.push('                !source.contains("TODO(\\"未实现：" + id + "\\")")');
  lines.push('        }.map { it.key }');
  lines.push('        assertTrue(missing.isEmpty(), "未实现或路径不符的端点: " + missing)');
  lines.push('    }');
  lines.push('');
  lines.push('    @Test');
  lines.push('    fun endpointLayerHasNoUnknownOperations() {');
  lines.push('        val found = Regex("\\"([a-z0-9]+(?:-[a-z0-9]+)+)\\"")');
  lines.push('            .findAll(apiSource())');
  lines.push('            .map { it.groupValues[1] }');
  lines.push('            .toSet()');
  lines.push('        val extra = found.filterNot { it in endpoints.keys }');
  lines.push('        assertTrue(extra.isEmpty(), "契约里没有的操作名: " + extra)');
  lines.push('    }');
  lines.push('');
  lines.push('    @Test');
  lines.push('    fun everyEndpointHasExpectedMethodAndPath() {');
  lines.push('        val wrong = mutableListOf<String>()');
  lines.push('        for ((id, signature) in endpoints) {');
  lines.push('            val method = signature.substringBefore(\' \')');
  lines.push('            val path = signature.substringAfter(\' \')');
  lines.push('            val source = apiFile(id)?.readText().orEmpty()');
  lines.push('            val found = Regex("http\\\\.(get|post|postAnonymous)\\\\(\\\\s*\\"" + Regex.escape(path) + "\\"")');
  lines.push('                .find(source)?.groupValues?.get(1)');
  lines.push('            val matched = when (method) {');
  lines.push('                "GET" -> found == "get"');
  lines.push('                else -> found == "post" || found == "postAnonymous"');
  lines.push('            }');
  lines.push('            if (!matched) wrong.add(id + ": expected " + method + " " + path + ", found " + found)');
  lines.push('        }');
  lines.push('        assertTrue(wrong.isEmpty(), "方法与路径不匹配的端点: " + wrong)');
  lines.push('    }');
  lines.push('');
  lines.push('    private fun apiFile(operationId: String): File? {');
  lines.push('        val tag = operationTags[operationId] ?: return null');
  lines.push('        val name = tagToApiFile[tag] ?: return null');
  lines.push('        val dir = apiDir() ?: return null');
  lines.push('        val file = File(dir, name)');
  lines.push('        return if (file.isFile) file else null');
  lines.push('    }');
  lines.push('');
  lines.push('    private fun quoted(value: String): String = "\\"" + value + "\\""');
  lines.push('');
  lines.push('    private fun apiSource(): String {');
  lines.push('        val dir = apiDir() ?: return ""');
  lines.push('        return dir.listFiles { f -> f.name.endsWith(".kt") }');
  lines.push('            ?.joinToString("\\n") { it.readText() }');
  lines.push('            .orEmpty()');
  lines.push('    }');
  lines.push('');
  lines.push('    private fun apiDir(): File? {');
  lines.push('        val root = projectRoot() ?: return null');
  lines.push('        val dir = File(root, "kook-http/src/main/kotlin/top/regadpole/kook/http/api")');
  lines.push('        return if (dir.isDirectory) dir else null');
  lines.push('    }');
  lines.push('');
  lines.push('    private fun projectRoot(): File? {');
  lines.push('        var dir: File? = File("").absoluteFile');
  lines.push('        while (dir != null) {');
  lines.push('            if (File(dir, "contract/MANIFEST.json").isFile && File(dir, "settings.gradle.kts").isFile) return dir');
  lines.push('            dir = dir.parentFile');
  lines.push('        }');
  lines.push('        return null');
  lines.push('    }');
  lines.push('}');
  lines.push('');
  return lines.join('\n');
}

function generatedApiParityTest() {
  const lines = [];
  lines.push('// SPDX-License-Identifier: AGPL-3.0-or-later');
  lines.push('');
  lines.push('package top.regadpole.kook.http.api');
  lines.push('');
  lines.push('import org.junit.jupiter.api.Assertions.assertTrue');
  lines.push('import org.junit.jupiter.api.Test');
  lines.push('import java.io.File');
  lines.push('');
  lines.push('/**');
  lines.push(' * 契约与端点层的一致性测试（自动生成，勿手改）。');
  lines.push(' *');
  lines.push(' * 与 EndpointCoverageTest 使用同一张 operationId -> API 文件映射，但独立断言，');
  lines.push(' * 防止覆盖测试被删除或绕过时失去最后一道契约守卫。');
  lines.push(' */');
  lines.push('internal class ApiParityTestGenerated {');
  lines.push('');
  lines.push('    /** operationId -> API 文件名。 */');
  lines.push('    private val operationFiles: Map<String, String> = mapOf(');
  for (const r of rows) lines.push('        ' + kotlinString(r.operationId) + ' to ' + kotlinString(tagToApiFile[r.tag]) + ',');
  lines.push('    )');
  lines.push('');
  lines.push('    @Test');
  lines.push('    fun everyContractOperationHasImplementation() {');
  lines.push('        val missing = operationFiles.filterNot { (id, fileName) ->');
  lines.push('            val file = apiFile(fileName) ?: return@filterNot true');
  lines.push('            file.readText().contains(quoted(id))');
  lines.push('        }.keys');
  lines.push('        assertTrue(missing.isEmpty(), "缺少实现的端点: " + missing)');
  lines.push('    }');
  lines.push('');
  lines.push('    @Test');
  lines.push('    fun everyImplementationIsNotStub() {');
  lines.push('        val stubs = operationFiles.filter { (id, fileName) ->');
  lines.push('            val file = apiFile(fileName) ?: return@filter true');
  lines.push('            file.readText().contains("TODO(\\"未实现：" + id + "\\")")');
  lines.push('        }.keys');
  lines.push('        assertTrue(stubs.isEmpty(), "仍是 TODO 的端点: " + stubs)');
  lines.push('    }');
  lines.push('');
  lines.push('    private fun quoted(value: String): String = "\\"" + value + "\\""');
  lines.push('');
  lines.push('    private fun apiFile(fileName: String): File? {');
  lines.push('        val root = projectRoot() ?: return null');
  lines.push('        val file = File(root, "kook-http/src/main/kotlin/top/regadpole/kook/http/api/" + fileName)');
  lines.push('        return if (file.isFile) file else null');
  lines.push('    }');
  lines.push('');
  lines.push('    private fun projectRoot(): File? {');
  lines.push('        var dir: File? = File("").absoluteFile');
  lines.push('        while (dir != null) {');
  lines.push('            if (File(dir, "contract/MANIFEST.json").isFile && File(dir, "settings.gradle.kts").isFile) return dir');
  lines.push('            dir = dir.parentFile');
  lines.push('        }');
  lines.push('        return null');
  lines.push('    }');
  lines.push('}');
  lines.push('');
  return lines.join('\n');
}

fs.mkdirSync(testDir, { recursive: true });
fs.writeFileSync(path.join(testDir, 'EndpointCoverageTest.kt'), generatedEndpointCoverageTest(), 'utf8');
fs.writeFileSync(path.join(testDir, 'ApiParityTest.generated.kt'), generatedApiParityTest(), 'utf8');

console.log('endpoints=' + endpoints.length + ' implemented=' + (endpoints.length - missing.length) + ' missing=' + missing.length + ' createdSkeletons=' + createdSkeletons);
if (missing.length) {
  console.error('missing:\n' + missing.map((m) => m.operationId + ' ' + m.method + ' ' + m.address).join('\n'));
  process.exitCode = 1;
}
