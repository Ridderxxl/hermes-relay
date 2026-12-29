import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {runInNewContext} from 'node:vm';
const src = readFileSync(new URL('../app/src/main/assets/browser-control.js', import.meta.url), 'utf8');
const keys = [];
const rfb = {sendKey: (...args) => keys.push(args)};
function act(cmd) { return runInNewContext(`(${src})(rfb, cmd)`, {rfb,cmd}); }
for (const url of ['javascript:alert(1)', 'file:///etc', 'https://x/\n', 'https://a:b@x/', 'tab:10']) {
  assert.equal(act(url), false);
}
assert.equal(keys.length, 0);
assert.equal(act('tab:2'), true);
assert.deepEqual(keys.splice(0), [[65507,'ControlLeft',true],[50,'Digit2'],[65507,'ControlLeft',false]]);
assert.equal(act('https://example.org/'), true);
assert.equal(keys[1][1], 'KeyL');
assert.equal(keys.at(-1)[1], 'Enter');
assert.equal(keys.slice(3,-1).map(k=>String.fromCharCode(k[0])).join(''), 'https://example.org/');
console.log('PASS browser input restrictions and shortcut sequences');
