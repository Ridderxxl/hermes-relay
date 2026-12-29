import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {runInNewContext} from 'node:vm';
const src = readFileSync(new URL('../experiments/firefox-companion/review.js', import.meta.url), 'utf8');
const tab = {active:true, id:2, incognito:false, url:'https://example.invalid/path?secret=1#fragment'};
async function open(initial, next) {
    let copies = [];
    const pages = [initial, next];
    const fields = {'#address':{}, '#copy':{disabled:true}, '#task':{value:'Read'}, '#cancel':{}};
    await runInNewContext(src, {URL, document:{querySelector:k=>fields[k]}, browser:{tabs:{query:async()=>[pages.shift()]}},
        navigator:{clipboard:{writeText:async text=>copies.push(text)}}, window:{close(){}}});
    assert.deepEqual(copies, []);
    await fields['#copy'].onclick?.();
    return copies;
}
assert.deepEqual(await open(tab,tab), ['Read\nSelected URL: https://example.invalid/path']);
for (const change of [{incognito:true},{incognito:undefined},{active:false},{url:'file:///tmp/'},{url:'https://a:b@example.invalid/'}]) {
    const denied = {...tab,...change};
    assert.deepEqual(await open(denied,denied), []);
}
assert.deepEqual(await open(tab,{...tab,id:3}), []);
assert.deepEqual(await open(tab,{...tab,url:tab.url+'x'}), []);
console.log('PASS private, inactive, changed, credentialed and non-HTTPS tabs blocked');
