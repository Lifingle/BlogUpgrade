/**
 * NEON_CHAT_WIDGET — Cyberpunk floating chat button
 * Injects a fixed chat circle at bottom-right of every page.
 * Click navigates to /chat.
 * All CSS is self-contained with `ncb-` prefix to avoid collisions.
 */
(function () {
  'use strict';

  // ── Avoid double-injection ──
  if (document.getElementById('ncb-widget-root')) return;

  // ── Google Fonts (if not already loaded) ──
  if (!document.querySelector('link[href*="Orbitron"]')) {
    var fontLink = document.createElement('link');
    fontLink.href = 'https://fonts.googleapis.com/css2?family=Orbitron:wght@400;500;700;900&family=Rajdhani:wght@300;400;500;600;700&display=swap';
    fontLink.rel = 'stylesheet';
    document.head.appendChild(fontLink);
  }
  // Font Awesome (if not already loaded)
  if (!document.querySelector('link[href*="font-awesome"]') && !document.querySelector('link[href*="fontawesome"]')) {
    var faLink = document.createElement('link');
    faLink.href = 'https://cdn.jsdelivr.net/npm/font-awesome@4.7.0/css/font-awesome.min.css';
    faLink.rel = 'stylesheet';
    document.head.appendChild(faLink);
  }

  // ── Inject styles ──
  var style = document.createElement('style');
  style.textContent = [
    '/* ═══ NEON CHAT WIDGET ═══ */',
    '#ncb-widget-root {',
    '  position: fixed; bottom: 28px; right: 28px; z-index: 9999;',
    '  font-family: "Rajdhani", sans-serif;',
    '}',
    '.ncb-btn {',
    '  width: 58px; height: 58px; border-radius: 50%;',
    '  background: rgba(10,10,20,0.88);',
    '  border: 2px solid #00f0ff;',
    '  color: #00f0ff; font-size: 24px;',
    '  cursor: pointer; display: flex; align-items: center; justify-content: center;',
    '  box-shadow: 0 0 12px rgba(0,240,255,0.45), 0 0 40px rgba(0,240,255,0.12),',
    '              inset 0 0 12px rgba(0,240,255,0.06);',
    '  backdrop-filter: blur(12px);',
    '  -webkit-backdrop-filter: blur(12px);',
    '  transition: all 0.3s cubic-bezier(0.4,0,0.2,1);',
    '  position: relative;',
    '  animation: ncb-pulse 2.5s ease-in-out infinite;',
    '}',
    '.ncb-btn:hover {',
    '  transform: scale(1.12);',
    '  border-color: #d600ff; color: #d600ff;',
    '  box-shadow: 0 0 20px rgba(214,0,255,0.55), 0 0 60px rgba(214,0,255,0.18),',
    '              inset 0 0 18px rgba(214,0,255,0.08);',
    '}',
    '.ncb-btn::after {',
    '  content: ""; position: absolute; inset: -4px; border-radius: 50%;',
    '  border: 1px solid rgba(0,240,255,0.2);',
    '  animation: ncb-ring 3s ease-out infinite; pointer-events: none;',
    '}',
    '@keyframes ncb-pulse {',
    '  0%, 100% { box-shadow: 0 0 12px rgba(0,240,255,0.45), 0 0 40px rgba(0,240,255,0.12), inset 0 0 12px rgba(0,240,255,0.06); }',
    '  50% { box-shadow: 0 0 22px rgba(0,240,255,0.65), 0 0 60px rgba(0,240,255,0.22), inset 0 0 18px rgba(0,240,255,0.12); }',
    '}',
    '@keyframes ncb-ring {',
    '  0% { transform: scale(1); opacity: 0.6; }',
    '  100% { transform: scale(1.6); opacity: 0; }',
    '}',
    '.ncb-badge {',
    '  position: absolute; top: -4px; right: -4px;',
    '  min-width: 20px; height: 20px; border-radius: 10px;',
    '  background: #ff0044; color: #fff;',
    '  font-family: "Orbitron", monospace; font-size: 10px;',
    '  display: none; align-items: center; justify-content: center;',
    '  border: 2px solid rgba(10,10,20,0.9);',
    '  box-shadow: 0 0 8px rgba(255,0,68,0.6);',
    '  animation: ncb-badge-glow 1.5s ease-in-out infinite;',
    '  padding: 0 4px;',
    '}',
    '.ncb-badge.active {',
    '  display: flex;',
    '}',
    '@keyframes ncb-badge-glow {',
    '  0%, 100% { box-shadow: 0 0 6px rgba(255,0,68,0.5); }',
    '  50% { box-shadow: 0 0 14px rgba(255,0,68,0.85); }',
    '}',
    '.ncb-tooltip {',
    '  position: absolute; bottom: 68px; right: 0;',
    '  background: rgba(10,10,20,0.94);',
    '  border: 1px solid rgba(0,240,255,0.25);',
    '  color: #00f0ff; padding: 6px 14px; border-radius: 4px;',
    '  font-family: "Orbitron", monospace; font-size: 10px;',
    '  letter-spacing: 2px; text-transform: uppercase;',
    '  white-space: nowrap; pointer-events: none;',
    '  opacity: 0; transform: translateY(6px);',
    '  transition: all 0.25s;',
    '  box-shadow: 0 0 12px rgba(0,240,255,0.2);',
    '}',
    '.ncb-btn:hover .ncb-tooltip {',
    '  opacity: 1; transform: translateY(0);',
    '}',
    '/* Responsive */',
    '@media (max-width: 640px) {',
    '  #ncb-widget-root { bottom: 16px; right: 16px; }',
    '  .ncb-btn { width: 50px; height: 50px; font-size: 20px; }',
    '  .ncb-tooltip { bottom: 58px; font-size: 9px; padding: 5px 10px; }',
    '}',
  ].join('\n');
  document.head.appendChild(style);

  // ── Build DOM ──
  var root = document.createElement('div');
  root.id = 'ncb-widget-root';

  var btn = document.createElement('button');
  btn.className = 'ncb-btn';
  btn.setAttribute('aria-label', 'Open chat');
  btn.title = 'NEON_CHAT';

  var icon = document.createElement('i');
  icon.className = 'fa fa-comments';
  btn.appendChild(icon);

  var badge = document.createElement('span');
  badge.className = 'ncb-badge';
  badge.textContent = '0';
  badge.id = 'ncb-unread-badge';
  btn.appendChild(badge);

  var tooltip = document.createElement('span');
  tooltip.className = 'ncb-tooltip';
  tooltip.textContent = 'NEON_CHAT';
  btn.appendChild(tooltip);

  btn.addEventListener('click', function () {
    window.location.href = '/chat';
  });

  root.appendChild(btn);
  document.body.appendChild(root);

  // ── Fetch unread count ──
  function updateUnreadCount() {
    fetch('/api/chat/unread-count')
      .then(function(res) { return res.json(); })
      .then(function(result) {
        if (result.code === 200) {
          var count = result.data || 0;
          var badgeEl = document.getElementById('ncb-unread-badge');
          if (badgeEl) {
            if (count > 0) {
              badgeEl.textContent = count > 99 ? '99+' : count;
              badgeEl.classList.add('active');
            } else {
              badgeEl.classList.remove('active');
            }
          }
        }
      })
      .catch(function() {});
  }

  // Initial fetch
  updateUnreadCount();

  // Refresh every 5 seconds for real-time updates
  setInterval(updateUnreadCount, 5000);

  // Also update when page becomes visible (user switches back to tab)
  document.addEventListener('visibilitychange', function() {
    if (!document.hidden) {
      updateUnreadCount();
    }
  });
})();
