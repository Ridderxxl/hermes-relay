function control(rfb, command) {
    if (!rfb || rfb.viewOnly) return false;
    function ctrl(key, code) {
        rfb.sendKey(65507, 'ControlLeft', true);
        try { rfb.sendKey(key.charCodeAt(0), code); }
        finally { rfb.sendKey(65507, 'ControlLeft', false); }
    }
    if (/^tab:[1-9]$/.test(command)) {
        ctrl(command[4], 'Digit' + command[4]);
    } else if (command === 'new') {
        ctrl('t', 'KeyT');
    } else if (command === 'refresh') {
        ctrl('r', 'KeyR');
    } else {
        if (command.length > 1024 || /[^\x21-\x7e]|\\/.test(command) ||
            !/^https:\/\/[a-z\d.-]+(?::\d+)?(?:[/?#]|$)/i.test(command)) return false;
        ctrl('l', 'KeyL');
        for (const ch of command) rfb.sendKey(ch.charCodeAt(0));
        rfb.sendKey(65293, 'Enter');
    }
    return true;
}
