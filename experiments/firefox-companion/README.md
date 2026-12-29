# One-tab handoff experiment

Load manifest.json as a temporary Firefox add-on in a test profile. On a regular HTTPS tab, open the action, inspect the path, add a task and choose Copy. Paste into the intended chat and review before sending. Copy uses the system clipboard, which may be visible to other software or synced. Cancel instead for sensitive pages. There is no network transport, persistent permission or background agent in the add-on. This is URL handoff, not live local tab control. Android distribution and device support have not been verified.

The companion in an existing non-supervised Relay chat is under More → Shared browser. Enter the DNS name only for a trusted Tailscale HTTPS server on 8443 serving stock noVNC with app/ui.js. Remote resize affects every viewer. The URL box is input only; it is not a trusted display of the current location. Check Chromium before interacting. The shared desktop is not tab-isolated. Do not use for private browsing, secrets or payment. Chat disconnects the local viewer; it does not stop another connected operator. Delegate creates a chat draft, not an autonomous job.

Run `node scripts/test-tab-handoff.mjs` and `node scripts/test-browser-control.mjs` from the repository root.
