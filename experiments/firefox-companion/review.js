function publicAddress(tab) {
    if (!tab || tab.incognito !== false || !tab.active) return null;
    try {
        const u = new URL(tab.url);
        if (u.protocol !== 'https:' || u.username || u.password) return null;
        return u.origin + u.pathname;
    } catch { return null; }
}

async function review() {
    const address = document.querySelector('#address');
    const copy = document.querySelector('#copy');
    const task = document.querySelector('#task');
    document.querySelector('#cancel').onclick = () => window.close();
    const active = async () => (await browser.tabs.query({active:true, currentWindow:true}))[0];
    const tab = await active();
    const url = publicAddress(tab);
    address.textContent = url || 'Only regular HTTPS tabs are supported.';
    if (!url) return;
    copy.disabled = false;
    copy.onclick = async () => {
        copy.disabled = true;
        try {
            const current = await active();
            if (current?.id !== tab.id || current.url !== tab.url || publicAddress(current) !== url) {
                address.textContent = 'Tab changed. Reopen to review.';
                return;
            }
            await navigator.clipboard.writeText(`${task.value.trim()}\nSelected URL: ${url}`);
            window.close();
        } catch { address.textContent = 'Copy failed. Nothing sent to Relay.'; }
    };
}
review();
